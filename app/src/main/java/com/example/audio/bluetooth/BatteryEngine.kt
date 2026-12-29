package com.example.audio.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Multi-source real battery telemetry aggregator combining:
 * 1) Android OS / HFP battery level reporting (getBatteryLevel + ACTION_BATTERY_LEVEL_CHANGED)
 * 2) Standard BLE GATT Battery Service (0x180F / 0x2A19)
 * 3) Pluggable BLE advertisement decoders (Fast Pair, Proximity Pairing)
 *
 * Strictly honest: marks unknown/unsupported/stale/disconnected explicitly and never fabricates %.
 */
class BatteryEngine(private val context: Context) {
    private val hfpCache = ConcurrentHashMap<String, BatteryReading>()
    private val gattCache = ConcurrentHashMap<String, BatteryReading>()
    private val advCache = ConcurrentHashMap<String, ParsedTelemetryFrame>()
    private val advUpdatedAt = ConcurrentHashMap<String, Long>()
    private val activeGattClients = ConcurrentHashMap<String, BluetoothGatt>()
    private var latestGlobalAdv: Pair<ParsedTelemetryFrame, Long>? = null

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

    fun recordAdvertisementFrame(address: String?, frame: ParsedTelemetryFrame, nowMs: Long) {
        if (!address.isNullOrBlank()) {
            advCache[address] = frame
            advUpdatedAt[address] = nowMs
        }
        latestGlobalAdv = frame to nowMs
    }

    /** Attempts standard reflected BluetoothDevice.getBatteryLevel() cleanly (safe on all OEMs). */
    @SuppressLint("MissingPermission")
    fun pollSystemBatteryLevel(device: BluetoothDevice, nowMs: Long) {
        val level = runCatching {
            val method = device.javaClass.getMethod("getBatteryLevel")
            (method.invoke(device) as? Int) ?: -1
        }.getOrDefault(-1)
        recordHfpBattery(device.address, level, nowMs)
    }

    /**
     * Reads standard BLE GATT Battery Service (0x180F / 0x2A19) for BLE / dual-mode audio devices.
     * Closes existing handles safely to avoid leaking Android's limited GATT slots.
     */
    @SuppressLint("MissingPermission")
    fun readGattBatteryService(
        device: BluetoothDevice,
        onUpdated: () -> Unit,
    ) {
        if (device.type == BluetoothDevice.DEVICE_TYPE_CLASSIC) return
        val address = device.address
        // Close stale client if any before opening a fresh read
        activeGattClients.remove(address)?.let { runCatching { it.close() } }

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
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
                    onUpdated()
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
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                    status == BluetoothGatt.GATT_SUCCESS &&
                    characteristic.uuid == BATTERY_LEVEL_CHAR_UUID
                ) {
                    val value = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, 0)
                    handleGattValue(address, value)
                    onUpdated()
                }
                cleanupGatt(address, gatt)
            }

            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int,
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS &&
                    characteristic.uuid == BATTERY_LEVEL_CHAR_UUID &&
                    value.isNotEmpty()
                ) {
                    handleGattValue(address, value[0].toInt() and 0xFF)
                    onUpdated()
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

    private fun cleanupGatt(address: String, gatt: BluetoothGatt) {
        activeGattClients.remove(address)
        runCatching { gatt.disconnect() }
        runCatching { gatt.close() }
    }

    fun buildSnapshot(
        address: String,
        isConnected: Boolean,
        isActiveOutput: Boolean,
        nowMs: Long,
    ): BatterySnapshot {
        if (!isConnected) {
            val prevMain = (gattCache[address] ?: hfpCache[address])?.copy(status = BatteryDataStatus.DISCONNECTED)
            return BatterySnapshot(main = prevMain, lastUpdatedMs = prevMain?.updatedAtMs ?: 0L)
        }

        // Direct MAC match first; if this is the active output device, also allow fresh BLE proximity broadcast
        // (note: Continuity BLE ads use randomized private MACs, so only bind to active TWS output).
        val directAdv = advCache[address]?.let { it to (advUpdatedAt[address] ?: 0L) }
        val advPair = directAdv ?: if (isActiveOutput) latestGlobalAdv else null
        val advFresh = advPair?.takeIf { nowMs - it.second <= STALE_THRESHOLD_MS }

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

        val adv = advPair?.first
        val advTs = advPair?.second ?: 0L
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
            isCaseOpen = advFresh?.first?.isCaseOpen,
            leftInEar = advFresh?.first?.leftInEar,
            rightInEar = advFresh?.first?.rightInEar,
            lastUpdatedMs = lastTs,
        )
    }

    fun getProtocolSubHint(address: String, isActiveOutput: Boolean, nowMs: Long): String? {
        val direct = advCache[address]?.takeIf { nowMs - (advUpdatedAt[address] ?: 0L) <= STALE_THRESHOLD_MS }
        if (direct != null) return direct.protocolSubHint
        if (isActiveOutput) {
            return latestGlobalAdv?.takeIf { nowMs - it.second <= STALE_THRESHOLD_MS }?.first?.protocolSubHint
        }
        return null
    }

    fun release() {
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
    }
}
