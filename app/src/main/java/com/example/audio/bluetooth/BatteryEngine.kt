package com.example.audio.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Multi-source real battery telemetry aggregator combining:
 * 1) Android OS untethered metadata (BluetoothDevice.getMetadata keys 10..15, 18..19) when permitted by OEM
 * 2) Android OS / HFP battery level reporting (getBatteryLevel + ACTION_BATTERY_LEVEL_CHANGED)
 * 3) Standard BLE GATT Battery Service (all 0x180F / 0x2A19 instances, not just the first)
 * 4) Pluggable BLE advertisement decoders (Apple Continuity AirPods/Beats 0x004C, Google Fast Pair 0xFE2C)
 *
 * Strictly honest: marks unknown/unsupported/stale/disconnected explicitly and never fabricates %.
 */
class BatteryEngine(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val hfpCache = ConcurrentHashMap<String, BatteryReading>()
    private val metaCache = ConcurrentHashMap<String, MetaBatteryEntry>()
    private val gattCache = ConcurrentHashMap<String, GattBatteryEntry>()
    private val advCache = ConcurrentHashMap<String, AdvEntry>()
    private val familyProximityAdv = ConcurrentHashMap<String, AdvEntry>()
    private val activeGattClients = ConcurrentHashMap<String, BluetoothGatt>()
    private val gattTimeoutRunnables = ConcurrentHashMap<String, Runnable>()
    private val gattPendingReads = ConcurrentHashMap<String, ArrayDeque<GattReadItem>>()
    private val gattAccumulated = ConcurrentHashMap<String, MutableList<Pair<String, Int>>>()

    private data class AdvEntry(
        val frame: ParsedTelemetryFrame,
        val rssi: Int,
        val updatedAtMs: Long,
    )

    private data class MetaBatteryEntry(
        val left: BatteryReading? = null,
        val right: BatteryReading? = null,
        val case: BatteryReading? = null,
        val main: BatteryReading? = null,
        val updatedAtMs: Long = 0L,
    )

    private data class GattBatteryEntry(
        val left: BatteryReading? = null,
        val right: BatteryReading? = null,
        val case: BatteryReading? = null,
        val main: BatteryReading? = null,
        val updatedAtMs: Long = 0L,
    )

    private data class GattReadItem(
        val characteristic: BluetoothGattCharacteristic,
        val label: String,
    )

    fun recordHfpBattery(address: String, percent: Int, nowMs: Long) {
        if (percent in 0..100) {
            hfpCache[address] = BatteryReading(
                percent = percent,
                isCharging = false,
                status = BatteryDataStatus.AVAILABLE,
                source = BatterySource.HFP_SYSTEM,
                reliability = BatteryReliability.HIGH,
                updatedAtMs = nowMs,
            )
        } else {
            hfpCache.putIfAbsent(
                address,
                BatteryReading(
                    percent = null,
                    status = BatteryDataStatus.UNSUPPORTED,
                    source = BatterySource.HFP_SYSTEM,
                    reliability = BatteryReliability.NONE,
                    updatedAtMs = nowMs,
                ),
            )
        }
    }

    fun recordAdvertisementFrame(
        address: String?,
        frame: ParsedTelemetryFrame,
        rssi: Int,
        nowMs: Long,
    ) {
        val entry = AdvEntry(frame = frame, rssi = rssi, updatedAtMs = nowMs)
        if (!address.isNullOrBlank()) {
            advCache[address] = entry
        }
        // Group randomized-MAC proximity broadcasts by protocol family so an Apple AirPods
        // frame never gets overwritten by (or wrongly attributed to) a Fast Pair headset.
        if (rssi >= RSSI_MIN_PROXIMITY_DBM) {
            val prev = familyProximityAdv[frame.protocolFamily]
            val shouldReplace = prev == null ||
                nowMs - prev.updatedAtMs > PROXIMITY_LOCK_MS ||
                rssi >= prev.rssi - 6
            if (shouldReplace) {
                familyProximityAdv[frame.protocolFamily] = entry
            }
        }
    }

    /** Attempts standard reflected BluetoothDevice.getBatteryLevel() cleanly (safe on all OEMs). */
    @SuppressLint("MissingPermission")
    fun pollSystemBatteryLevel(device: BluetoothDevice, nowMs: Long) {
        val level = runCatching {
            val method = getBatteryLevelMethod ?: return@runCatching -1
            (method.invoke(device) as? Int) ?: -1
        }.getOrDefault(-1)
        if (level in 0..100) {
            val prev = hfpCache[device.address]
            if (prev == null || prev.percent != level || nowMs - prev.updatedAtMs >= HFP_REFRESH_MS) {
                recordHfpBattery(device.address, level, nowMs)
            }
        } else {
            recordHfpBattery(device.address, -1, nowMs)
        }
        pollSystemMetadataBattery(device, nowMs)
    }

    /**
     * Safely probes Android @SystemApi BluetoothDevice.getMetadata(int) for untethered
     * Left / Right / Case / Main battery levels. On builds where BLUETOOTH_PRIVILEGED is
     * enforced, reflection throws SecurityException and fails silently.
     */
    @SuppressLint("MissingPermission")
    private fun pollSystemMetadataBattery(device: BluetoothDevice, nowMs: Long) {
        val getMeta = getMetadataMethod ?: return

        fun readInt(key: Int): Int? = runCatching {
            val bytes = getMeta.invoke(device, key) as? ByteArray ?: return null
            bytes.toString(Charsets.UTF_8).trim().toIntOrNull()?.takeIf { it in 0..100 }
        }.getOrNull()

        fun readBool(key: Int): Boolean = runCatching {
            val bytes = getMeta.invoke(device, key) as? ByteArray ?: return false
            bytes.toString(Charsets.UTF_8).trim().equals("true", ignoreCase = true)
        }.getOrDefault(false)

        val lPct = readInt(METADATA_UNTETHERED_LEFT_BATTERY)
        val rPct = readInt(METADATA_UNTETHERED_RIGHT_BATTERY)
        val cPct = readInt(METADATA_UNTETHERED_CASE_BATTERY)
        val mPct = readInt(METADATA_MAIN_BATTERY)
        if (lPct == null && rPct == null && cPct == null && mPct == null) return

        fun make(pct: Int?, chg: Boolean): BatteryReading? = pct?.let {
            BatteryReading(
                percent = it,
                isCharging = chg,
                status = BatteryDataStatus.AVAILABLE,
                source = BatterySource.OS_METADATA,
                reliability = BatteryReliability.HIGH,
                updatedAtMs = nowMs,
            )
        }

        metaCache[device.address] = MetaBatteryEntry(
            left = make(lPct, readBool(METADATA_UNTETHERED_LEFT_CHARGING)),
            right = make(rPct, readBool(METADATA_UNTETHERED_RIGHT_CHARGING)),
            case = make(cPct, readBool(METADATA_UNTETHERED_CASE_CHARGING)),
            main = make(mPct, readBool(METADATA_MAIN_CHARGING)),
            updatedAtMs = nowMs,
        )
    }

    /**
     * Reads ALL standard BLE GATT Battery Service (0x180F / 0x2A19) instances for BLE / dual-mode
     * audio devices so dual-earbud / case characteristics are all captured instead of only the first.
     */
    @SuppressLint("MissingPermission")
    fun readGattBatteryService(
        device: BluetoothDevice,
        onUpdated: () -> Unit,
    ) {
        if (device.type == BluetoothDevice.DEVICE_TYPE_CLASSIC) return
        val address = device.address
        cleanupGatt(address, activeGattClients[address])

        val notifyMain = {
            mainHandler.post(onUpdated)
            Unit
        }

        fun readNextCharacteristic(gatt: BluetoothGatt) {
            val queue = gattPendingReads[address]
            val next = queue?.removeFirstOrNull()
            if (next == null) {
                commitGattResults(address)
                cleanupGatt(address, gatt)
                notifyMain()
                return
            }
            val started = runCatching { gatt.readCharacteristic(next.characteristic) }.getOrDefault(false)
            if (!started) {
                readNextCharacteristic(gatt)
            }
        }

        fun recordCharacteristicValue(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: Int?) {
            val currentLabel = characteristic.getDescriptor(USER_DESC_UUID)?.let { desc ->
                @Suppress("DEPRECATION")
                desc.value?.toString(Charsets.UTF_8)?.trim()
            }.orEmpty().lowercase()
            if (value != null && value in 0..100) {
                val list = gattAccumulated.getOrPut(address) { mutableListOf() }
                list.add(currentLabel to value)
            }
            readNextCharacteristic(gatt)
        }

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (activeGattClients[address] !== gatt) {
                    runCatching { gatt.close() }
                    return
                }
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    cleanupGatt(address, gatt)
                    return
                }
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    runCatching { gatt.discoverServices() }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    cleanupGatt(address, gatt)
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (activeGattClients[address] !== gatt) return
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    cleanupGatt(address, gatt)
                    return
                }
                val basChars = gatt.services
                    .filter { it.uuid == BATTERY_SERVICE_UUID }
                    .flatMap { svc -> svc.characteristics.filter { it.uuid == BATTERY_LEVEL_CHAR_UUID } }

                if (basChars.isEmpty()) {
                    gattCache[address] = GattBatteryEntry(
                        main = BatteryReading(
                            percent = null,
                            status = BatteryDataStatus.UNSUPPORTED,
                            source = BatterySource.BLE_GATT_BAS,
                            reliability = BatteryReliability.NONE,
                            updatedAtMs = System.currentTimeMillis(),
                        ),
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    cleanupGatt(address, gatt)
                    notifyMain()
                    return
                }

                gattAccumulated[address] = mutableListOf()
                gattPendingReads[address] = ArrayDeque(
                    basChars.mapIndexed { idx, ch -> GattReadItem(ch, "idx_$idx") },
                )
                readNextCharacteristic(gatt)
            }

            @Deprecated("Deprecated in API 33, still called on API 24-32")
            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int,
            ) {
                if (activeGattClients[address] !== gatt) return
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    @Suppress("DEPRECATION")
                    val value = if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == BATTERY_LEVEL_CHAR_UUID) {
                        characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, 0)
                    } else null
                    recordCharacteristicValue(gatt, characteristic, value)
                }
            }

            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int,
            ) {
                if (activeGattClients[address] !== gatt) return
                val pct = if (status == BluetoothGatt.GATT_SUCCESS &&
                    characteristic.uuid == BATTERY_LEVEL_CHAR_UUID &&
                    value.isNotEmpty()
                ) {
                    value[0].toInt() and 0xFF
                } else null
                recordCharacteristicValue(gatt, characteristic, pct)
            }
        }

        @Suppress("DEPRECATION")
        val gatt = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, callback)
            }
        }.getOrNull()

        if (gatt != null) {
            activeGattClients[address] = gatt
            val timeout = Runnable {
                commitGattResults(address)
                cleanupGatt(address, gatt)
            }
            gattTimeoutRunnables[address] = timeout
            mainHandler.postDelayed(timeout, GATT_TIMEOUT_MS)
        }
    }

    private fun commitGattResults(address: String) {
        val readings = gattAccumulated.remove(address) ?: return
        if (readings.isEmpty()) return
        val now = System.currentTimeMillis()
        fun make(pct: Int) = BatteryReading(
            percent = pct,
            status = BatteryDataStatus.AVAILABLE,
            source = BatterySource.BLE_GATT_BAS,
            reliability = BatteryReliability.HIGH,
            updatedAtMs = now,
        )

        var left: BatteryReading? = null
        var right: BatteryReading? = null
        var case: BatteryReading? = null
        var main: BatteryReading? = null

        if (readings.size == 1) {
            main = make(readings[0].second)
        } else {
            val unlabeled = mutableListOf<Int>()
            for ((desc, pct) in readings) {
                when {
                    desc.contains("left") -> left = make(pct)
                    desc.contains("right") -> right = make(pct)
                    desc.contains("case") || desc.contains("box") || desc.contains("cradle") -> case = make(pct)
                    else -> unlabeled.add(pct)
                }
            }
            if (left == null && right == null && unlabeled.size >= 2) {
                left = make(unlabeled[0])
                right = make(unlabeled[1])
                if (case == null && unlabeled.size >= 3) {
                    case = make(unlabeled[2])
                }
            } else if (main == null && left == null && right == null && unlabeled.isNotEmpty()) {
                main = make(unlabeled[0])
            }
        }
        gattCache[address] = GattBatteryEntry(left, right, case, main, updatedAtMs = now)
    }

    private fun cleanupGatt(address: String, gatt: BluetoothGatt?) {
        gattPendingReads.remove(address)
        gattAccumulated.remove(address)
        val removed = if (gatt != null) {
            if (activeGattClients.remove(address, gatt)) {
                gattTimeoutRunnables.remove(address)?.let { mainHandler.removeCallbacks(it) }
                gatt
            } else {
                null
            }
        } else {
            gattTimeoutRunnables.remove(address)?.let { mainHandler.removeCallbacks(it) }
            activeGattClients.remove(address)
        } ?: return
        runCatching { removed.disconnect() }
        runCatching { removed.close() }
    }

    private fun resolveBestAdvEntry(
        address: String,
        hardwareName: String,
        allowProximityFallback: Boolean,
        nowMs: Long,
    ): AdvEntry? {
        val direct = advCache[address]
        if (direct != null) return direct
        if (!allowProximityFallback) return null

        val lower = hardwareName.lowercase()
        val isAppleName = lower.contains("airpod") ||
            lower.contains("beats") ||
            lower.contains("powerbeats")

        val preferredFamilies = if (isAppleName) {
            listOf(ProximityPairingProtocolPlugin.FAMILY, FastPairBatteryProtocolPlugin.FAMILY)
        } else {
            listOf(FastPairBatteryProtocolPlugin.FAMILY, ProximityPairingProtocolPlugin.FAMILY)
        }

        return preferredFamilies.firstNotNullOfOrNull { family ->
            familyProximityAdv[family]?.takeIf { nowMs - it.updatedAtMs <= STALE_THRESHOLD_MS }
        }
    }

    fun buildSnapshot(
        address: String,
        hardwareName: String,
        isConnected: Boolean,
        allowProximityFallback: Boolean,
        nowMs: Long,
    ): BatterySnapshot {
        if (!isConnected) {
            val prevMain = (metaCache[address]?.main ?: gattCache[address]?.main ?: hfpCache[address])
                ?.copy(status = BatteryDataStatus.DISCONNECTED)
            return BatterySnapshot(main = prevMain, lastUpdatedMs = prevMain?.updatedAtMs ?: 0L)
        }

        val advEntry = resolveBestAdvEntry(address, hardwareName, allowProximityFallback, nowMs)
        val advFresh = advEntry?.takeIf { nowMs - it.updatedAtMs <= STALE_THRESHOLD_MS }
        val meta = metaCache[address]
        val gatt = gattCache[address]

        fun stalify(r: BatteryReading?): BatteryReading? = r?.let {
            if (it.percent != null && nowMs - it.updatedAtMs > STALE_THRESHOLD_MS) {
                it.copy(status = BatteryDataStatus.STALE)
            } else it
        }

        val adv = advEntry?.frame
        val advTs = advEntry?.updatedAtMs ?: 0L
        val advStatus = if (advFresh != null) BatteryDataStatus.AVAILABLE else BatteryDataStatus.STALE

        val advLeft = adv?.leftBattery?.let {
            BatteryReading(it, adv.isLeftCharging, advStatus, adv.source, adv.reliability, advTs)
        }
        val advRight = adv?.rightBattery?.let {
            BatteryReading(it, adv.isRightCharging, advStatus, adv.source, adv.reliability, advTs)
        }
        val advCase = adv?.caseBattery?.let {
            BatteryReading(it, adv.isCaseCharging, advStatus, adv.source, adv.reliability, advTs)
        }
        val advMain = adv?.mainBattery?.let {
            BatteryReading(it, adv.isMainCharging, advStatus, adv.source, adv.reliability, advTs)
        }

        val left = stalify(advLeft) ?: stalify(meta?.left) ?: stalify(gatt?.left)
        val right = stalify(advRight) ?: stalify(meta?.right) ?: stalify(gatt?.right)
        val case = stalify(advCase) ?: stalify(meta?.case) ?: stalify(gatt?.case)

        val mainCandidate = advMain
            ?: meta?.main?.takeIf { it.percent != null }
            ?: gatt?.main?.takeIf { it.percent != null }
            ?: hfpCache[address]?.takeIf { it.percent != null }
            ?: gatt?.main
            ?: hfpCache[address]
        val mainReading = stalify(mainCandidate)

        val lastTs = listOfNotNull(
            left?.updatedAtMs,
            right?.updatedAtMs,
            case?.updatedAtMs,
            mainReading?.updatedAtMs,
        ).maxOrNull() ?: 0L

        return BatterySnapshot(
            left = left,
            right = right,
            case = case,
            main = mainReading,
            isCaseOpen = advFresh?.frame?.isCaseOpen,
            leftInEar = advFresh?.frame?.leftInEar,
            rightInEar = advFresh?.frame?.rightInEar,
            lastUpdatedMs = lastTs,
        )
    }

    fun getProtocolSubHint(
        address: String,
        hardwareName: String,
        allowProximityFallback: Boolean,
        nowMs: Long,
    ): String? =
        resolveBestAdvEntry(address, hardwareName, allowProximityFallback, nowMs)
            ?.takeIf { nowMs - it.updatedAtMs <= STALE_THRESHOLD_MS }
            ?.frame?.protocolSubHint

    fun getDetectedModelName(
        address: String,
        hardwareName: String,
        allowProximityFallback: Boolean,
        nowMs: Long,
    ): String? =
        resolveBestAdvEntry(address, hardwareName, allowProximityFallback, nowMs)
            ?.takeIf { nowMs - it.updatedAtMs <= STALE_THRESHOLD_MS }
            ?.frame?.modelName

    fun release() {
        gattTimeoutRunnables.values.forEach { mainHandler.removeCallbacks(it) }
        gattTimeoutRunnables.clear()
        gattPendingReads.clear()
        gattAccumulated.clear()
        activeGattClients.values.forEach { gatt ->
            runCatching { gatt.disconnect() }
            runCatching { gatt.close() }
        }
        activeGattClients.clear()
    }

    companion object {
        val BATTERY_SERVICE_UUID: UUID = UUID.fromString("0000180F-0000-1000-8000-00805F9B34FB")
        val BATTERY_LEVEL_CHAR_UUID: UUID = UUID.fromString("00002A19-0000-1000-8000-00805F9B34FB")
        val USER_DESC_UUID: UUID = UUID.fromString("00002901-0000-1000-8000-00805F9B34FB")

        private val getBatteryLevelMethod by lazy(LazyThreadSafetyMode.PUBLICATION) {
            runCatching { BluetoothDevice::class.java.getMethod("getBatteryLevel") }.getOrNull()
        }

        private val getMetadataMethod by lazy(LazyThreadSafetyMode.PUBLICATION) {
            runCatching { BluetoothDevice::class.java.getMethod("getMetadata", Int::class.javaPrimitiveType) }.getOrNull()
        }

        private const val METADATA_UNTETHERED_LEFT_BATTERY = 10
        private const val METADATA_UNTETHERED_RIGHT_BATTERY = 11
        private const val METADATA_UNTETHERED_CASE_BATTERY = 12
        private const val METADATA_UNTETHERED_LEFT_CHARGING = 13
        private const val METADATA_UNTETHERED_RIGHT_CHARGING = 14
        private const val METADATA_UNTETHERED_CASE_CHARGING = 15
        private const val METADATA_MAIN_BATTERY = 18
        private const val METADATA_MAIN_CHARGING = 19

        const val STALE_THRESHOLD_MS = 5 * 60_000L
        const val HFP_REFRESH_MS = 60_000L
        const val GATT_TIMEOUT_MS = 10_000L
        // Relaxed from -65 dBm so earbuds worn in-ear, in a pocket, or on a desk are picked up reliably.
        const val RSSI_MIN_PROXIMITY_DBM = -84
        const val PROXIMITY_LOCK_MS = 20_000L
    }
}
