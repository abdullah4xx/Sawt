package com.example.audio.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.visual.AudioDeviceVisualCategory
import com.example.audio.visual.DeviceVisualResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Independent Bluetooth Audio Device Intelligence Engine.
 * Manages real device discovery, active output tracking, profile proxies (A2DP / HFP),
 * multi-source battery monitoring, passive battery-friendly BLE telemetry scanning,
 * audio codec introspection, smart auto play/pause & wear-detection triggers, and alerts.
 */
class BluetoothDeviceIntelligenceEngine(
    context: Context,
    private val onAutoPauseRequested: () -> Unit = {},
    private val onAutoResumeRequested: () -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bluetoothManager = appContext.getSystemService(BluetoothManager::class.java)
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val notificationManager = appContext.getSystemService(NotificationManager::class.java)
    private val batteryEngine = BatteryEngine(appContext)
    private val prefsStore = DevicePreferencesStore(appContext)

    private val deviceRecords = prefsStore.loadDeviceRecords().toMutableMap()
    private val notifiedLowBattery = mutableSetOf<String>()

    private var a2dpProxy: BluetoothA2dp? = null
    private var headsetProxy: BluetoothHeadset? = null
    private var receiverRegistered = false
    private var bleScanCallback: ScanCallback? = null
    private var bleScanStopJob: Job? = null
    private var lastActiveConnected = false
    private var lastInEarState: Boolean? = null

    private val _state = MutableStateFlow(
        BluetoothEngineState(
            hasPermission = hasConnectPermission(),
            isBluetoothEnabled = isAdapterEnabled(),
            history = deviceRecords.values.sortedByDescending { it.lastSeenMs },
            smartSettings = prefsStore.loadSmartSettings(),
        ),
    )
    val state: StateFlow<BluetoothEngineState> = _state.asStateFlow()

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = proxy as? BluetoothA2dp
                BluetoothProfile.HEADSET -> headsetProxy = proxy as? BluetoothHeadset
            }
            refresh()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = null
                BluetoothProfile.HEADSET -> headsetProxy = null
            }
            refresh()
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        @Suppress("DEPRECATION")
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> refresh()
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    if (_state.value.smartSettings.autoPlayPauseOnConnection) {
                        onAutoPauseRequested()
                    }
                    refresh()
                }
                ACTION_BATTERY_LEVEL_CHANGED -> {
                    val device = extractBluetoothDevice(intent)
                    val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                    if (device != null && level in 0..100) {
                        batteryEngine.recordHfpBattery(device.address, level, System.currentTimeMillis())
                    }
                    refresh()
                }
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
                -> {
                    val device = extractBluetoothDevice(intent)
                    if (action == BluetoothDevice.ACTION_ACL_CONNECTED && device != null) {
                        maybeNotifyConnection(device, connected = true)
                        batteryEngine.readGattBatteryService(device) { refresh() }
                        startPassiveBleBurstScan(durationMs = 10_000L)
                    }
                    refresh()
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED,
                BluetoothDevice.ACTION_BOND_STATE_CHANGED,
                -> {
                    val device = extractBluetoothDevice(intent)
                    if (action == BluetoothDevice.ACTION_ACL_DISCONNECTED && device != null) {
                        notifiedLowBattery.remove(device.address)
                        maybeNotifyConnection(device, connected = false)
                    }
                    refresh()
                }
            }
        }
    }

    fun start() {
        createNotificationChannel()
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
                addAction(ACTION_BATTERY_LEVEL_CHANGED)
            }
            runCatching {
                ContextCompat.registerReceiver(appContext, systemReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
                receiverRegistered = true
            }
        }
        bindProfileProxiesIfPermitted()
        refresh()
    }

    fun onPermissionsUpdated() {
        bindProfileProxiesIfPermitted()
        refresh()
        startPassiveBleBurstScan(durationMs = 10_000L)
    }

    private fun bindProfileProxiesIfPermitted() {
        if (!hasConnectPermission()) return
        val adapter = bluetoothManager?.adapter ?: return
        if (a2dpProxy == null) {
            runCatching { adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.A2DP) }
        }
        if (headsetProxy == null) {
            runCatching { adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HEADSET) }
        }
    }

    @SuppressLint("MissingPermission")
    fun refresh(requestBleScan: Boolean = false) {
        val permitted = hasConnectPermission()
        val adapter = bluetoothManager?.adapter
        val enabled = adapter?.isEnabled == true
        val nowMs = System.currentTimeMillis()

        if (!permitted || !enabled || adapter == null) {
            _state.value = _state.value.copy(
                hasPermission = permitted,
                isBluetoothEnabled = enabled,
                isBleScanning = false,
                devices = emptyList(),
                activeDevice = null,
                history = deviceRecords.values.sortedByDescending { it.lastSeenMs },
                lastScanAtMs = nowMs,
            )
            return
        }

        val a2dpConnected = runCatching { a2dpProxy?.connectedDevices.orEmpty() }.getOrDefault(emptyList())
        val hfpConnected = runCatching { headsetProxy?.connectedDevices.orEmpty() }.getOrDefault(emptyList())
        val bonded = runCatching { adapter.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        val btOutputs = AudioIntelligence.getBluetoothOutputDevices(audioManager)

        val candidates = LinkedHashMap<String, BluetoothDevice>()
        (a2dpConnected + hfpConnected + bonded).forEach { dev ->
            if (DeviceIdentification.isAudioDevice(dev)) {
                candidates[dev.address] = dev
            }
        }

        val discovered = candidates.values.map { device ->
            val address = device.address
            val isA2dp = a2dpConnected.any { it.address == address }
            val isHfp = hfpConnected.any { it.address == address }
            val isConnected = isA2dp || isHfp
            val hwName = runCatching { device.name }.getOrNull().orEmpty().ifBlank { address }

            val matchingOutput = btOutputs.firstOrNull { info ->
                val pName = info.productName?.toString().orEmpty()
                pName.isNotBlank() && hwName.equals(pName, ignoreCase = true)
            } ?: if (isConnected && btOutputs.size == 1 && (a2dpConnected.size + hfpConnected.size <= 2)) {
                btOutputs.firstOrNull()
            } else {
                null
            }
            val isActive = matchingOutput != null && isConnected

            if (isConnected) {
                batteryEngine.pollSystemBatteryLevel(device, nowMs)
            }

            val record = deviceRecords[address]
            val updatedRecord = (record ?: DevicePreferenceRecord(address = address)).copy(
                lastKnownHardwareName = hwName,
                lastSeenMs = if (isConnected) nowMs else (record?.lastSeenMs ?: 0L),
            )
            if (isConnected) {
                deviceRecords[address] = updatedRecord
            }

            val battery = batteryEngine.buildSnapshot(address, isConnected, isActive, nowMs)
            val protoSubHint = batteryEngine.getProtocolSubHint(address, isActive, nowMs)
            val hint = DeviceIdentification.buildHint(
                device = device,
                audioOutput = matchingOutput,
                battery = battery,
                protocolSubHint = protoSubHint,
                userOverride = record?.visualOverride,
            )
            val visualSpec = DeviceVisualResolver.resolve(hint)
            val audioCaps = AudioIntelligence.inspectCapabilities(
                device = device,
                audioOutput = matchingOutput,
                audioManager = audioManager,
                a2dpProxy = a2dpProxy,
                isHfpConnected = isHfp,
                isA2dpConnected = isA2dp,
            )

            val btClass = runCatching { device.bluetoothClass }.getOrNull()
            DiscoveredAudioDevice(
                address = address,
                hardwareName = hwName,
                customName = record?.customName,
                isConnected = isConnected,
                isActiveOutput = isActive,
                isPaired = runCatching { device.bondState == BluetoothDevice.BOND_BONDED }.getOrDefault(false),
                isFavorite = record?.isFavorite ?: false,
                majorDeviceClass = btClass?.majorDeviceClass ?: 0,
                deviceClass = btClass?.deviceClass ?: 0,
                deviceType = runCatching { device.type }.getOrDefault(BluetoothDevice.DEVICE_TYPE_UNKNOWN),
                battery = battery,
                audio = audioCaps,
                visualSpec = visualSpec,
                userVisualOverride = record?.visualOverride,
                lastSeenMs = updatedRecord.lastSeenMs,
            )
        }.sortedWith(
            compareByDescending<DiscoveredAudioDevice> { it.isActiveOutput }
                .thenByDescending { it.isConnected }
                .thenByDescending { it.isFavorite }
                .thenBy { it.displayName.lowercase() },
        )

        prefsStore.saveDeviceRecords(deviceRecords)
        val active = discovered.firstOrNull { it.isActiveOutput } ?: discovered.firstOrNull { it.isConnected }
        handleSmartTriggers(active)

        _state.value = _state.value.copy(
            hasPermission = true,
            isBluetoothEnabled = true,
            devices = discovered,
            activeDevice = active,
            history = deviceRecords.values.sortedByDescending { it.lastSeenMs },
            lastScanAtMs = nowMs,
        )

        if (requestBleScan && active != null) {
            candidates[active.address]?.let { activeBt ->
                batteryEngine.readGattBatteryService(activeBt) { refresh(requestBleScan = false) }
            }
            startPassiveBleBurstScan(durationMs = 10_000L)
        }
    }

    /** Short, battery-friendly BLE burst scan (never continuous polling). */
    @SuppressLint("MissingPermission")
    fun startPassiveBleBurstScan(durationMs: Long = 10_000L) {
        if (!hasScanPermission() || !isAdapterEnabled()) return
        val scanner: BluetoothLeScanner = bluetoothManager?.adapter?.bluetoothLeScanner ?: return
        stopBleScan()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val record = result.scanRecord ?: return
                val now = System.currentTimeMillis()
                val parsed = DeviceProtocolPluginRegistry.parse(record, now) ?: return
                batteryEngine.recordAdvertisementFrame(result.device?.address, parsed, now)
                refresh(requestBleScan = false)
            }
        }
        bleScanCallback = callback
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        runCatching {
            scanner.startScan(null, settings, callback)
            _state.value = _state.value.copy(isBleScanning = true)
            bleScanStopJob = scope.launch {
                delay(durationMs)
                stopBleScan()
            }
        }.onFailure {
            bleScanCallback = null
            _state.value = _state.value.copy(isBleScanning = false)
        }
    }

    @SuppressLint("MissingPermission")
    fun stopBleScan() {
        bleScanStopJob?.cancel()
        bleScanStopJob = null
        val cb = bleScanCallback ?: return
        bleScanCallback = null
        runCatching { bluetoothManager?.adapter?.bluetoothLeScanner?.stopScan(cb) }
        _state.value = _state.value.copy(isBleScanning = false)
    }

    private fun handleSmartTriggers(active: DiscoveredAudioDevice?) {
        val smart = _state.value.smartSettings
        val nowConnected = active != null

        // Auto-resume on reconnect (auto-pause already fires on ACTION_AUDIO_BECOMING_NOISY)
        if (!lastActiveConnected && nowConnected && smart.autoPlayPauseOnConnection) {
            // Do not blindly blast music when opening the app; only trigger on genuine live transitions.
            if (lastActiveConnected != nowConnected && _state.value.lastScanAtMs > 0L) {
                onAutoResumeRequested()
            }
        }
        lastActiveConnected = nowConnected

        // In-ear wear detection (when supported by live BLE telemetry)
        if (smart.wearDetectionEnabled && active != null) {
            val lEar = active.battery.leftInEar
            val rEar = active.battery.rightInEar
            if (lEar != null || rEar != null) {
                val worn = (lEar == true) || (rEar == true)
                val prev = lastInEarState
                if (prev != null && prev != worn) {
                    if (worn) onAutoResumeRequested() else onAutoPauseRequested()
                }
                lastInEarState = worn
            }
        }

        // Low-battery alert once per connection session per device
        if (smart.lowBatteryAlertsEnabled && active != null) {
            val lowest = active.battery.primaryPercent
            if (lowest != null && lowest in 1..smart.lowBatteryThreshold && !notifiedLowBattery.contains(active.address)) {
                notifiedLowBattery.add(active.address)
                postNotification(
                    id = active.address.hashCode(),
                    title = appContext.getString(R.string.audio_dev_notif_low_bat_title, active.displayName),
                    body = appContext.getString(R.string.audio_dev_notif_low_bat_body, active.displayName, lowest),
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun maybeNotifyConnection(device: BluetoothDevice, connected: Boolean) {
        if (!_state.value.smartSettings.connectionNotificationsEnabled) return
        val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { device.address }
        val statusText = appContext.getString(if (connected) R.string.audio_dev_connected else R.string.audio_dev_disconnected)
        postNotification(
            id = device.address.hashCode() + 17,
            title = name,
            body = statusText,
        )
    }

    private fun postNotification(id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val notif = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.auxio_ink_icon_dark)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching { notificationManager?.notify(id, notif) }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.audio_dev_title),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            runCatching { notificationManager?.createNotificationChannel(channel) }
        }
    }

    fun toggleFavorite(address: String) {
        val current = deviceRecords[address] ?: DevicePreferenceRecord(address = address)
        deviceRecords[address] = current.copy(isFavorite = !current.isFavorite)
        prefsStore.saveDeviceRecords(deviceRecords)
        refresh(requestBleScan = false)
    }

    fun renameDevice(address: String, customName: String?) {
        val current = deviceRecords[address] ?: DevicePreferenceRecord(address = address)
        deviceRecords[address] = current.copy(customName = customName?.trim()?.takeIf { it.isNotEmpty() })
        prefsStore.saveDeviceRecords(deviceRecords)
        refresh(requestBleScan = false)
    }

    fun setVisualOverride(address: String, category: AudioDeviceVisualCategory?) {
        val current = deviceRecords[address] ?: DevicePreferenceRecord(address = address)
        deviceRecords[address] = current.copy(visualOverride = category)
        prefsStore.saveDeviceRecords(deviceRecords)
        refresh(requestBleScan = false)
    }

    fun updateSmartSettings(transform: (SmartAudioSettings) -> SmartAudioSettings) {
        val updated = transform(_state.value.smartSettings)
        prefsStore.saveSmartSettings(updated)
        _state.value = _state.value.copy(smartSettings = updated)
    }

    fun hasConnectPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun hasScanPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    private fun isAdapterEnabled(): Boolean =
        runCatching { bluetoothManager?.adapter?.isEnabled == true }.getOrDefault(false)

    @Suppress("DEPRECATION")
    private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

    fun release() {
        stopBleScan()
        batteryEngine.release()
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(systemReceiver) }
            receiverRegistered = false
        }
        val adapter = bluetoothManager?.adapter
        a2dpProxy?.let { proxy -> runCatching { adapter?.closeProfileProxy(BluetoothProfile.A2DP, proxy) } }
        headsetProxy?.let { proxy -> runCatching { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, proxy) } }
        a2dpProxy = null
        headsetProxy = null
    }

    companion object {
        private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        private const val CHANNEL_ID = "sawt_audio_devices"
    }
}
