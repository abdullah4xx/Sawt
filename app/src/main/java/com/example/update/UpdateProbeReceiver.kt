package com.example.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Runs the update check immediately - for testing only, ported from Tend.
 *
 * The real worker runs every six hours, and no emulator test can wait that long. This asks for the
 * same worker with the same work: same download, same signature check, same notification. Only the
 * timing changes, not the work.
 */
class UpdateProbeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        UpdateWorker.runNow(context)
    }
}
