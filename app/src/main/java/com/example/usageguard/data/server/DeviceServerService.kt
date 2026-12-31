package com.example.usageguard.data.server

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.usageguard.R
import com.example.usageguard.data.DevicesStore

/**
 * خدمة أمامية بتشغّل سيرفر الأجهزة والاكتشاف.
 * شغالة طول ما «استقبال الاتصال» مفعّل، وبتقف لما المستخدم يطفيه.
 */
class DeviceServerService : Service() {

    companion object {
        const val ACTION_START = "com.example.usageguard.device_server.START"
        const val ACTION_STOP = "com.example.usageguard.device_server.STOP"
        private const val TAG = "DeviceServerService"
        private const val CHANNEL_ID = "device_server"
        private const val NOTIFICATION_ID = 4712

        fun start(context: Context) {
            val intent = Intent(context, DeviceServerService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, DeviceServerService::class.java).setAction(ACTION_STOP)
            )
        }
    }

    private var httpServer: DeviceHttpServer? = null
    private var discovery: UdpDiscoveryResponder? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private val server by lazy { DeviceServer(applicationContext) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopEverything()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> startEverything()
        }
        return START_STICKY
    }

    private fun startEverything() {
        startForeground(NOTIFICATION_ID, buildNotification())

        if (httpServer?.isRunning != true) {
            val server = DeviceHttpServer(DeviceHttpServer.DEFAULT_PORT, server)
            if (server.start()) {
                httpServer = server
            } else {
                Log.e(TAG, "HTTP server could not bind ${DeviceHttpServer.DEFAULT_PORT}")
            }
        }

        if (discovery?.isRunning != true) {
            val responder = UdpDiscoveryResponder(
                port = UdpDiscoveryResponder.DEFAULT_PORT,
                replyProvider = { server.discoveryReply() }
            )
            if (responder.start()) {
                discovery = responder
            } else {
                Log.e(TAG, "UDP discovery could not bind ${UdpDiscoveryResponder.DEFAULT_PORT}")
            }
        }

        registerNetworkWatcher()
    }

    /**
     * لو شبكة التليفون اتغيرت (واي فاي جديد/كابل)، بنرد فورًا على آخر جهاز سأل
     * بالعنوان الجديد بدل ما نستنى دورة تانية.
     */
    private fun registerNetworkWatcher() {
        if (networkCallback != null) return
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                Log.d(TAG, "network available — re-announcing")
                discovery?.reannounce()
            }

            override fun onLost(network: Network) {
                Log.d(TAG, "network lost")
            }
        }
        networkCallback = callback
        runCatching { manager.registerDefaultNetworkCallback(callback) }
    }

    private fun stopEverything() {
        httpServer?.stop()
        httpServer = null
        discovery?.stop()
        discovery = null
        networkCallback?.let { callback ->
            val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching { manager?.unregisterNetworkCallback(callback) }
        }
        networkCallback = null
    }

    override fun onDestroy() {
        stopEverything()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (manager?.getNotificationChannel(CHANNEL_ID) == null) {
                manager?.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        getString(R.string.devices_server_channel),
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
            }
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.devices_server_notif_title))
            .setContentText(getString(R.string.devices_server_notif_text))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
