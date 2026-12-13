package com.dystobear.cryptobear.tools

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class VaultBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            runCatching {
                VaultStateManager.enforceBootRelock(context)
            }
        }
    }
}
