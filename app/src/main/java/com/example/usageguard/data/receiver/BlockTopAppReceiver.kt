package com.example.usageguard.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.usageguard.utils.QuickBlock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * بيستقبل action "احجب أعلى تطبيق" من الإشعار.
 */
class BlockTopAppReceiver : BroadcastReceiver() {

    companion object {
        const val TAG = "BlockTopAppReceiver"
        const val ACTION_BLOCK_TOP_APP = "com.example.usageguard.ACTION_BLOCK_TOP_APP"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent?.action != ACTION_BLOCK_TOP_APP) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val blocked = QuickBlock.blockTopApp(context.applicationContext)
                Log.d(TAG, "Blocked top app: ${blocked?.name}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to block top app: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
