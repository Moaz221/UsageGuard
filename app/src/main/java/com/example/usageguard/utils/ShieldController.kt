package com.example.usageguard.utils

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.util.Log
import com.example.usageguard.data.service.SmartVpnService

/**
 * نقطة واحدة لتشغيل/تحديث الدرع (الـtunnel المحلي).
 * قبل كده كل شاشة كانت بتبعت broadcast مختلف، والوضع الذكي كان بيتفعّل في الإعدادات
 * من غير ما الـtunnel يعيد بناء نفسه، فكان بيبان "مش شغال خالص".
 */
object ShieldController {

    private const val TAG = "ShieldController"
    private const val VPN_STATE_PREFS = "vpn_state"
    private const val VPN_RUNNING_KEY = "is_running"

    fun isShieldRunning(context: Context): Boolean =
        context.getSharedPreferences(VPN_STATE_PREFS, Context.MODE_PRIVATE)
            .getBoolean(VPN_RUNNING_KEY, false)

    /** موافقة الـVPN من النظام موجودة؟ (لو لأ، لازم المستخدم يوافق الأول) */
    fun hasVpnConsent(context: Context): Boolean = try {
        VpnService.prepare(context) == null
    } catch (e: Exception) {
        Log.e(TAG, "prepare() failed: ${e.message}")
        false
    }

    /**
     * لما المستخدم يغيّر الوضع الذكي:
     * - الدرع شغال → نطلب إعادة بناء فورية بالقواعد الجديدة.
     * - الدرع مقفول والوضع الذكي اتفعّل → نشغّله (لو الموافقة موجودة).
     */
    fun applySmartModeChange(context: Context, smartModeEnabled: Boolean? = null) {
        val running = isShieldRunning(context)
        if (running) {
            context.sendBroadcast(Intent(SmartVpnService.UPDATE_BLOCK_LIST_ACTION))
            Log.d(TAG, "🔄 Shield running → rebuilding with new rules")
            return
        }

        if (smartModeEnabled == true && hasVpnConsent(context)) {
            try {
                context.startService(
                    Intent(context, SmartVpnService::class.java).apply {
                        action = SmartVpnService.ACTION_START
                    }
                )
                Log.d(TAG, "▶️ Smart Mode on and shield off → starting shield")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start shield: ${e.message}")
            }
        }
    }

    /** تشغيل الدرع من أي شاشة (بعد التأكد من الموافقة) */
    fun start(context: Context) {
        try {
            context.startService(
                Intent(context, SmartVpnService::class.java).apply {
                    action = SmartVpnService.ACTION_START
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start shield: ${e.message}")
        }
    }

    fun stop(context: Context) {
        try {
            context.startService(
                Intent(context, SmartVpnService::class.java).apply {
                    action = SmartVpnService.ACTION_STOP
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop shield: ${e.message}")
        }
    }
}
