package com.example.audio.bluetooth

import android.content.Context
import com.example.audio.visual.AudioDeviceVisualCategory
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local device-only persistence for audio device favorites, custom nicknames,
 * manual visual-category overrides, smart audio toggles, and connection history.
 */
class DevicePreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSmartSettings(): SmartAudioSettings =
        SmartAudioSettings(
            autoPlayPauseOnConnection = prefs.getBoolean(KEY_AUTO_PLAY_PAUSE, true),
            wearDetectionEnabled = prefs.getBoolean(KEY_WEAR_DETECTION, true),
            lowBatteryAlertsEnabled = prefs.getBoolean(KEY_LOW_BAT_ALERTS, true),
            lowBatteryThreshold = prefs.getInt(KEY_LOW_BAT_THRESHOLD, 20).coerceIn(5, 40),
            connectionNotificationsEnabled = prefs.getBoolean(KEY_CONN_NOTIFS, false),
        )

    fun saveSmartSettings(settings: SmartAudioSettings) {
        prefs.edit()
            .putBoolean(KEY_AUTO_PLAY_PAUSE, settings.autoPlayPauseOnConnection)
            .putBoolean(KEY_WEAR_DETECTION, settings.wearDetectionEnabled)
            .putBoolean(KEY_LOW_BAT_ALERTS, settings.lowBatteryAlertsEnabled)
            .putInt(KEY_LOW_BAT_THRESHOLD, settings.lowBatteryThreshold.coerceIn(5, 40))
            .putBoolean(KEY_CONN_NOTIFS, settings.connectionNotificationsEnabled)
            .apply()
    }

    fun loadDeviceRecords(): Map<String, DevicePreferenceRecord> {
        val raw = prefs.getString(KEY_DEVICE_RECORDS, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val result = LinkedHashMap<String, DevicePreferenceRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val address = obj.optString("address")
                if (address.isBlank()) continue
                val overrideName = obj.optString("visualOverride").takeIf { it.isNotBlank() }
                val overrideCat = overrideName?.let { name ->
                    AudioDeviceVisualCategory.entries.firstOrNull { it.name == name }
                }
                result[address] = DevicePreferenceRecord(
                    address = address,
                    customName = obj.optString("customName").takeIf { it.isNotBlank() },
                    isFavorite = obj.optBoolean("isFavorite", false),
                    visualOverride = overrideCat,
                    lastSeenMs = obj.optLong("lastSeenMs", 0L),
                    lastKnownHardwareName = obj.optString("hardwareName", ""),
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveDeviceRecords(records: Map<String, DevicePreferenceRecord>) {
        runCatching {
            val arr = JSONArray()
            records.values
                .sortedByDescending { it.lastSeenMs }
                .take(MAX_HISTORY_ITEMS)
                .forEach { rec ->
                    val obj = JSONObject()
                    obj.put("address", rec.address)
                    obj.put("customName", rec.customName ?: "")
                    obj.put("isFavorite", rec.isFavorite)
                    obj.put("visualOverride", rec.visualOverride?.name ?: "")
                    obj.put("lastSeenMs", rec.lastSeenMs)
                    obj.put("hardwareName", rec.lastKnownHardwareName)
                    arr.put(obj)
                }
            prefs.edit().putString(KEY_DEVICE_RECORDS, arr.toString()).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "sawt_audio_devices_prefs"
        private const val KEY_AUTO_PLAY_PAUSE = "auto_play_pause"
        private const val KEY_WEAR_DETECTION = "wear_detection"
        private const val KEY_LOW_BAT_ALERTS = "low_battery_alerts"
        private const val KEY_LOW_BAT_THRESHOLD = "low_battery_threshold"
        private const val KEY_CONN_NOTIFS = "connection_notifications"
        private const val KEY_DEVICE_RECORDS = "device_records_json"
        private const val MAX_HISTORY_ITEMS = 25
    }
}
