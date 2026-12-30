package com.example.usageguard.data

import android.content.Context
import android.content.pm.PackageManager
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.repository.DevicesRepository
import com.example.usageguard.data.repository.ScreenTimeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * بيبني ملخص الجهاز ده لليوم الحالي: وقته، نته، وأعلى تطبيقاته.
 * نفس الأرقام اللي شاشة الإحصائيات والتطبيقات بتعرضها، من نفس المصادر.
 */
class DeviceSummaryBuilder(context: Context) {

    private val appContext = context.applicationContext
    private val dataUsage = DataUsageRepository(appContext)
    private val screenTime = ScreenTimeRepository(appContext)
    private val packageManager = appContext.packageManager

    suspend fun build(topApps: Int = 5): DeviceSummary = withContext(Dispatchers.IO) {
        val start = startOfToday()
        val now = System.currentTimeMillis()

        val bytesByPackage = runCatching { dataUsage.getPerAppUsage(start, now) }
            .getOrDefault(emptyMap())
        val secondsByPackage = runCatching { screenTime.perAppSeconds(start, now) }
            .getOrDefault(emptyMap())

        val merged = (bytesByPackage.keys + secondsByPackage.keys).mapNotNull { packageName ->
            val bytes = bytesByPackage[packageName] ?: 0L
            val seconds = secondsByPackage[packageName] ?: 0L
            if (bytes <= 0L && seconds <= 0L) null
            else DeviceAppUsage(name = appName(packageName), seconds = seconds, bytes = bytes)
        }

        val deviceName = DevicesRepository.deviceName()
        DeviceSummary(
            id = "$deviceName|android",
            name = deviceName,
            platform = "android",
            day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now),
            totalSeconds = secondsByPackage.values.sum(),
            netBytes = bytesByPackage.values.sum(),
            apps = merged.sortedByDescending { it.bytes }.take(topApps)
        )
    }

    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun appName(packageName: String): String = try {
        val info = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(info).toString().ifBlank { packageName }
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }
}
