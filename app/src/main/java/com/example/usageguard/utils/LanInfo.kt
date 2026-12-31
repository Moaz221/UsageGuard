package com.example.usageguard.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.Inet4Address
import java.net.NetworkInterface

/** حالة الشبكة المحلية: واي فاي؟ وإيه عنوان التليفون؟ (عشان نقارن باللابتوب) */
object LanInfo {

    fun isOnWifi(context: Context): Boolean = try {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = manager?.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    } catch (e: Exception) {
        false
    }

    /** أول عنوان IPv4 للتليفون على الشبكة المحلية */
    fun localIpv4(): String? = try {
        NetworkInterface.getNetworkInterfaces()
            ?.toList()
            ?.filter { it.isUp && !it.isLoopback }
            ?.flatMap { it.inetAddresses.toList() }
            ?.filterIsInstance<Inet4Address>()
            ?.firstOrNull { !it.isLoopbackAddress && !it.hostAddress.isNullOrBlank() }
            ?.hostAddress
    } catch (e: Exception) {
        null
    }
}
