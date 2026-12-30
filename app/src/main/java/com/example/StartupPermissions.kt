package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Centralizes Sawt's Play-compliant runtime permissions across Android API levels:
 * - Audio / Storage library access (`READ_MEDIA_AUDIO` on API 33+, `READ_EXTERNAL_STORAGE` on API <= 32)
 * - Playback & update notifications (`POST_NOTIFICATIONS` on API 33+)
 * - Nearby Bluetooth / AirPods device intelligence (`BLUETOOTH_CONNECT` & `BLUETOOTH_SCAN` on API 31+)
 */
internal object StartupPermissions {
    fun audioPermission(sdkInt: Int = Build.VERSION.SDK_INT): String =
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun allPermissions(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
        buildList {
            add(audioPermission(sdkInt))
            if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (sdkInt >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
            }
        }

    fun hasAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED

    fun missingPermissions(context: Context): List<String> =
        allPermissions().filter { perm ->
            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
        }
}
