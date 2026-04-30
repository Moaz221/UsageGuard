package com.example.usageguard.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow

class NetworkMonitor(private val context: Context) {

    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnMobileData = MutableStateFlow(false)
    val isOnMobileData: Flow<Boolean> = _isOnMobileData.asStateFlow()

    init {
        startMonitoring()
    }

    private fun startMonitoring() {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val isMobile = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                val isWifi = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)

                _isOnMobileData.value = isMobile && !isWifi
            }

            override fun onLost(network: Network) {
                val activeNetwork = connectivityManager.activeNetwork
                val activeCaps = connectivityManager.getNetworkCapabilities(activeNetwork)

                val isStillMobile = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true &&
                        activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI).not()

                _isOnMobileData.value = isStillMobile ?: false
            }

            override fun onAvailable(network: Network) {
                val caps = connectivityManager.getNetworkCapabilities(network)
                val isMobile = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true &&
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI).not()

                if (isMobile) _isOnMobileData.value = true
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        try {
            connectivityManager.registerNetworkCallback(request, callback)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        _isOnMobileData.value = checkCurrentNetworkStatus()
    }

    private fun checkCurrentNetworkStatus(): Boolean {
        return try {
            val activeNetwork = connectivityManager.activeNetwork ?: return false
            val activeCaps = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false

            activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
                    !activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } catch (e: Exception) {
            false
        }
    }
}