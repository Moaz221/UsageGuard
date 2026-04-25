package com.example.usageguard.data.repository

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import androidx.annotation.RequiresApi
import com.example.usageguard.ui.apps.AppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.Calendar

class DataUsageRepository(
    private val context: Context
) {

    private val networkStatsManager =
        context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager

    private val packageManager = context.packageManager

    @RequiresApi(Build.VERSION_CODES.M)
    fun getAppsDataUsage(): Flow<List<AppItem>> = flow {
        val uidUsageMap = mutableMapOf<Int, Long>()

        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val startTime = calendar.timeInMillis

        readNetworkStats(
            networkType = ConnectivityManager.TYPE_MOBILE,
            startTime = startTime,
            endTime = endTime,
            uidUsageMap = uidUsageMap
        )

        readNetworkStats(
            networkType = ConnectivityManager.TYPE_WIFI,
            startTime = startTime,
            endTime = endTime,
            uidUsageMap = uidUsageMap
        )

        val installedApps =
            packageManager.getInstalledApplications(PackageManager.GET_META_DATA)

        val appsList = installedApps.mapNotNull { appInfo ->

            val isLaunchable =
                packageManager.getLaunchIntentForPackage(appInfo.packageName) != null

            if (!isLaunchable) return@mapNotNull null

            val usageBytes = uidUsageMap[appInfo.uid] ?: 0L

            if (usageBytes <= 0L) return@mapNotNull null

            val appName = packageManager.getApplicationLabel(appInfo).toString()

            AppItem(
                name = appName,
                packageName = appInfo.packageName,
                usageBytes = usageBytes,
                lastUsed = "Today",
                isVideoApp = isVideoApp(appInfo.packageName),
                isBlocked = false
            )

        }.sortedByDescending { it.usageBytes }

        emit(appsList)

    }.flowOn(Dispatchers.IO)

    @RequiresApi(Build.VERSION_CODES.M)
    private fun readNetworkStats(
        networkType: Int,
        startTime: Long,
        endTime: Long,
        uidUsageMap: MutableMap<Int, Long>
    ) {
        val stats: NetworkStats = try {
            networkStatsManager.querySummary(
                networkType,
                null,
                startTime,
                endTime
            )
        } catch (e: Exception) {
            return
        }

        val bucket = NetworkStats.Bucket()

        while (stats.hasNextBucket()) {
            stats.getNextBucket(bucket)

            val uid = bucket.uid
            val totalBytes = bucket.rxBytes + bucket.txBytes

            if (uid > 0 && totalBytes > 0) {
                uidUsageMap[uid] = uidUsageMap.getOrDefault(uid, 0L) + totalBytes
            }
        }

        stats.close()
    }

    private fun isVideoApp(packageName: String): Boolean {
        val pkg = packageName.lowercase()

        return pkg.contains("youtube") ||
                pkg.contains("tiktok") ||
                pkg.contains("musically") ||
                pkg.contains("netflix") ||
                pkg.contains("instagram") ||
                pkg.contains("facebook") ||
                pkg.contains("reels") ||
                pkg.contains("shorts")
    }
}