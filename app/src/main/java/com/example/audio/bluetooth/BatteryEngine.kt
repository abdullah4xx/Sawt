package com.example.audio.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Multi-source real battery telemetry aggregator combining:
 * 1) Android OS / HFP battery level reporting (getBatteryLevel + ACTION_BATTERY_LEVEL_CHANGED)
 * 2) Standard BLE GATT Battery Service (0x180F / 0x2A19) with strict timeouts
 * 3) Pluggable BLE advertisement decoders (Fast Pair, Proximity Pairing) gated by RSSI proximity
 *
 * Strictly honest: marks unknown/unsupported/stale/disconnected explicitly and never fabricates %.
 */
class BatteryEngine(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val hfpCache = ConcurrentHashMap<String, BatteryReading>()
    private val gattCache = ConcurrentHashMap<String, BatteryReading>()
    private val advCache = ConcurrentHashMap<String, AdvEntry>()
    private val activeGattClients = ConcurrentHashMap<String, BluetoothGatt>()
    private val gattTimeoutRunnables = ConcurrentHashMap<String, Runnable>()
    @Volatile
    private var latestProximityAdv: AdvEntry? = null

    private data class AdvEntry(
        val frame: ParsedTelemetryFrame,
        val rssi: Int,
        val updatedAtMs: Long,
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
            // Never overwrite a previously known valid reading with UNSUPPORTED.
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
        // Only treat randomized-MAC proximity broadcasts as fallback candidates when very close
        // (avoids binding a stranger's nearby earbuds to the user's active device).
        if (rssi >= RSSI_MIN_PROXIMITY_DBM) {
            val prev = latestProximityAdv
            if (prev == null || nowMs - prev.updatedAtMs > PROXIMITY_LOCK_MS || rssi >= prev.rssi - 4) {
                latestProximityAdv = entry
            }
        }
    }

    /** Attempts standard reflected BluetoothDevice.getBatteryLevel() cleanly (safe on all OEMs). */
    @SuppressLint("MissingPermission")
    fun pollSystemBatteryLevel(device: BluetoothDevice, nowMs: Long) {
        val level = runCatching {
            val method = device.javaClass.getMethod("getBatteryLevel")
            (method.invoke(device) as? Int) ?: -1
        }.getOrDefault(-1)
        if (level in 0..100) {
            val prev = hfpCache[device.address]
            // Preserve genuine timestamp on unchanged cached readings? No — OS returning a valid
            // 0..100 level is a live reading; only record UNSUPPORTED when absent.
            if (prev == null || prev.percent != level || nowMs - prev.updatedAtMs >= HFP_REFRESH_MS) {
                recordHfpBattery(device.address, level, nowMs)
            }
        } else {
            recordHfpBattery(device.address, -1, nowMs)
        }
    }

    /**
     * Reads standard BLE GATT Battery Service (0x180F / 0x2A19) for BLE / dual-mode audio devices.
     * Enforces a hard timeout and always dispatches [onUpdated] on the main thread.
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
                val service = gatt.getService(BATTERY_SERVICE_UUID)
                val characteristic = service?.getCharacteristic(BATTERY_LEVEL_CHAR_UUID)
                if (characteristic == null) {
                    gattCache[address] = BatteryReading(
                        percent = null,
                        status = BatteryDataStatus.UNSUPPORTED,
                        source = BatterySource.BLE_GATT_BAS,
                        reliability = BatteryReliability.NONE,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    cleanupGatt(address, gatt)
                    notifyMain()
                    return
                }
                runCatching { gatt.readCharacteristic(characteristic) }
            }

            @Deprecated("Deprecated in API 33, still called on API 24-32")
            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int,
            ) {
                if (activeGattClients[address] !== gatt) return
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                    status == BluetoothGatt.GATT_SUCCESS &&
                    characteristic.uuid == BATTERY_LEVEL_CHAR_UUID
                ) {
                    val value = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, 0)
                    handleGattValue(address, value)
                    notifyMain()
                }
                cleanupGatt(address, gatt)
            }

            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int,
            ) {
                if (activeGattClients[address] !== gatt) return
                if (status == BluetoothGatt.GATT_SUCCESS &&
                    characteristic.uuid == BATTERY_LEVEL_CHAR_UUID &&
                    value.isNotEmpty()
                ) {
                    handleGattValue(address, value[0].toInt() and 0xFF)
                    notifyMain()
                }
                cleanupGatt(address, gatt)
            }
        }

        val gatt = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, callback)
            }
        }.getOrNull()

        if (gatt != null) {
            activeGattClients[address] = gatt
            val timeout = Runnable { cleanupGatt(address, gatt) }
            gattTimeoutRunnables[address] = timeout
            mainHandler.postDelayed(timeout, GATT_TIMEOUT_MS)
        }
    }

    private fun handleGattValue(address: String, value: Int?) {
        if (value != null && value in 0..100) {
            gattCache[address] = BatteryReading(
                percent = value,
                status = BatteryDataStatus.AVAILABLE,
                source = BatterySource.BLE_GATT_BAS,
                reliability = BatteryReliability.HIGH,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
    }

    private fun cleanupGatt(address: String, gatt: BluetoothGatt?) {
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

    fun buildSnapshot(
        address: String,
        isConnected: Boolean,
        isActiveOutput: Boolean,
        allowProximityFallback: Boolean,
        nowMs: Long,
    ): BatterySnapshot {
        if (!isConnected) {
            val prevMain = (gattCache[address] ?: hfpCache[address])?.copy(status = BatteryDataStatus.DISCONNECTED)
            return BatterySnapshot(main = prevMain, lastUpdatedMs = prevMain?.updatedAtMs ?: 0L)
        }

        val directAdv = advCache[address]
        val advEntry = directAdv ?: if (isActiveOutput && allowProximityFallback) {
            latestProximityAdv?.takeIf { nowMs - it.updatedAtMs <= STALE_THRESHOLD_MS }
        } else {
            null
        }
        val advFresh = advEntry?.takeIf { nowMs - it.updatedAtMs <= STALE_THRESHOLD_MS }

        val mainCandidate = gattCache[address]?.takeIf { it.percent != null }
            ?: hfpCache[address]?.takeIf { it.percent != null }
            ?: gattCache[address]
            ?: hfpCache[address]

        val mainReading = mainCandidate?.let { reading ->
            if (reading.percent != null && nowMs - reading.updatedAtMs > STALE_THRESHOLD_MS) {
                reading.copy(status = BatteryDataStatus.STALE)
            } else {
                reading
            }
        }

        val adv = advEntry?.frame
        val advTs = advEntry?.updatedAtMs ?: 0L
        val advStatus = if (advFresh != null) BatteryDataStatus.AVAILABLE else BatteryDataStatus.STALE

        val left = adv?.leftBattery?.let {
            BatteryReading(it, adv.isLeftCharging, advStatus, adv.source, adv.reliability, advTs)
        }
        val right = adv?.rightBattery?.let {
            BatteryReading(it, adv.isRightCharging, advStatus, adv.source, adv.reliability, advTs)
        }
        val case = adv?.caseBattery?.let {
            BatteryReading(it, adv.isCaseCharging, advStatus, adv.source, adv.reliability, advTs)
        }

        val lastTs = maxOf(mainReading?.updatedAtMs ?: 0L, if (adv != null) advTs else 0L)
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
        isActiveOutput: Boolean,
        allowProximityFallback: Boolean,
        nowMs: Long,
    ): String? {
        val direct = advCache[address]?.takeIf { nowMs - it.updatedAtMs <= STALE_THRESHOLD_MS }
        if (direct != null) return direct.frame.protocolSubHint
        if (isActiveOutput && allowProximityFallback) {
            return latestProximityAdv?.takeIf { nowMs - it.updatedAtMs <= STALE_THRESHOLD_MS }?.frame?.protocolSubHint
        }
        return null
    }

    fun release() {
        gattTimeoutRunnables.values.forEach { mainHandler.removeCallbacks(it) }
        gattTimeoutRunnables.clear()
        activeGattClients.values.forEach { gatt ->
            runCatching { gatt.disconnect() }
            runCatching { gatt.close() }
        }
        activeGattClients.clear()
    }

    companion object {
        val BATTERY_SERVICE_UUID: UUID = UUID.fromString("0000180F-0000-1000-8000-00805F9B34FB")
        val BATTERY_LEVEL_CHAR_UUID: UUID = UUID.fromString("00002A19-0000-1000-8000-00805F9B34FB")
        const val STALE_THRESHOLD_MS = 5 * 60_000L
        const val HFP_REFRESH_MS = 60_000L
        const val GATT_TIMEOUT_MS = 10_000L
        const val RSSI_MIN_PROXIMITY_DBM = -65
        const val PROXIMITY_LOCK_MS = 15_000L
    }
}
