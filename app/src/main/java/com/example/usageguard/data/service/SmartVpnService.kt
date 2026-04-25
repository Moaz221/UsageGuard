package com.example.usageguard.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.usageguard.MainActivity
import com.example.usageguard.data.blockListDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.nio.ByteBuffer

class SmartVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var isRunning = false
    private var blockedAppsCount = 0

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.example.usageguard.UPDATE_BLOCK_LIST") {
                Log.d(TAG, "🔄 Refreshing Block List...")
                restartVpn()
            }
        }
    }

    companion object {
        const val TAG = "SmartVpnService"
        const val ACTION_START = "ACTION_START_VPN"
        const val ACTION_STOP = "ACTION_STOP_VPN"
        const val NOTIFICATION_ID = 1
        const val CHANNEL_ID = "vpn_channel"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val filter = IntentFilter("com.example.usageguard.UPDATE_BLOCK_LIST")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(updateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(updateReceiver, filter)
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(updateReceiver)
        } catch (e: Exception) {}
        stopVpn()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startVpn()
            ACTION_STOP -> stopVpn()
        }
        return START_STICKY
    }

    private fun startVpn() {
        if (isRunning) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val blockedApps = applicationContext.blockListDataStore.data
                    .first()[stringSetPreferencesKey("blocked_packages")] ?: emptySet()
                
                blockedAppsCount = blockedApps.size
                
                val builder = Builder()
                    .setSession("UsageGuard")
                    .addAddress("10.0.0.2", 32)
                    .addDnsServer("8.8.8.8")
                    .setMtu(1500)

                var addedAny = false
                blockedApps.forEach { packageName ->
                    try {
                        builder.addAllowedApplication(packageName)
                        addedAny = true
                    } catch (e: PackageManager.NameNotFoundException) {
                        Log.e(TAG, "App not found: $packageName")
                    }
                }

                if (!addedAny && blockedApps.isNotEmpty()) {
                    Log.w(TAG, "No valid apps to block")
                }

                builder.addRoute("0.0.0.0", 0)

                vpnInterface = builder.establish()

                if (vpnInterface != null) {
                    isRunning = true
                    saveVpnState(true)
                    
                    // تصحيح startForeground لأندرويد 14
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(
                            NOTIFICATION_ID, 
                            createNotification(), 
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE // أو TYPE_SYSTEM_EXEMPTED
                        )
                    } else {
                        startForeground(NOTIFICATION_ID, createNotification())
                    }
                    
                    Thread { handlePackets() }.start()
                    Log.d(TAG, "✅ VPN Started. Blocking $blockedAppsCount apps.")
                }

            } catch (e: Exception) {
                Log.e(TAG, "❌ VPN Establishment Failed: ${e.message}")
                stopVpn()
            }
        }
    }

    private fun restartVpn() {
        try {
            vpnInterface?.close()
            vpnInterface = null
            isRunning = false
        } catch (e: Exception) {}
        startVpn()
    }

    private fun handlePackets() {
        val fd = vpnInterface?.fileDescriptor ?: return
        val input = FileInputStream(fd)
        val buffer = ByteBuffer.allocate(16384)

        while (isRunning) {
            try {
                val length = input.read(buffer.array())
                if (length <= 0) Thread.sleep(100)
                buffer.clear()
            } catch (e: Exception) {
                break
            }
        }
    }

    private fun stopVpn() {
        isRunning = false
        saveVpnState(false)
        try {
            vpnInterface?.close()
            vpnInterface = null
        } catch (e: Exception) {}
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(Service.STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        
        stopSelf()
        Log.d(TAG, "🔴 VPN Stopped")
    }

    private fun saveVpnState(isRunning: Boolean) {
        getSharedPreferences("vpn_state", MODE_PRIVATE)
            .edit()
            .putBoolean("is_running", isRunning)
            .apply()
    }

    private fun createNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "🛡️ UsageGuard Shield Active"
        val content = if (blockedAppsCount > 0) "Blocking $blockedAppsCount apps" else "Monitoring data usage"

        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "UsageGuard VPN", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }
}
