package com.example.usageguard.data.repository

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * استهلاك الخلفية لكل تطبيق — من أرقام النظام نفسها.
 *
 * بنستخدم queryDetails مرة واحدة للفترة كلها (bucket لكل UID لكل حالة) ونجمّعها،
 * بدل ما نلف على كل UID واحدة واحدة (ده اللي كان بيخلي الشاشات تعلّق).
 */
data class BackgroundUsageItem(
    val uid: Int,
    val packageName: String,
    val appName: String,
    val backgroundBytes: Long,
    val foregroundBytes: Long
) {
    val totalBytes: Long get() = backgroundBytes + foregroundBytes

    /** نسبة الخلفية من إجمالي استهلاك التطبيق (0 لو مفيش استهلاك) */
    val backgroundShare: Float
        get() = if (totalBytes <= 0L) 0f else (backgroundBytes.toFloat() / totalBytes)
}

/** الحساب الخالص (من غير أندرويد) عشان يتختبر */
object BackgroundUsageMath {

    /** حالة الـbucket زي ما النظام بيرجّعها (NetworkStats.Bucket.STATE_*) */
    const val STATE_FOREGROUND = 1   // SET_FOREGROUND
    const val STATE_BACKGROUND = 2   // SET_BACKGROUND

    data class RawBucket(val uid: Int, val state: Int, val bytes: Long)

    /** uid → (foreground, background) */
    fun aggregate(buckets: List<RawBucket>): Map<Int, Pair<Long, Long>> {
        val out = HashMap<Int, LongArray>()
        buckets.forEach { bucket ->
            if (bucket.uid <= 0 || bucket.bytes <= 0L) return@forEach
            val slot = out.getOrPut(bucket.uid) { longArrayOf(0L, 0L) }
            when (bucket.state) {
                STATE_BACKGROUND -> slot[1] += bucket.bytes
                else -> slot[0] += bucket.bytes
            }
        }
        return out.mapValues { (_, v) -> v[0] to v[1] }
    }

    /** ترتيب تنازلي حسب استهلاك الخلفية، واللي مالهوش خلفية يخرج */
    fun sortByBackground(rows: List<BackgroundUsageItem>): List<BackgroundUsageItem> =
        rows.filter { it.totalBytes > 0L }
            .sortedWith(
                compareByDescending<BackgroundUsageItem> { it.backgroundBytes }
                    .thenByDescending { it.totalBytes }
            )
}

class BackgroundUsageRepository(private val context: Context) {

    companion object {
        private const val TAG = "BackgroundUsageRepo"
    }

    private val networkStatsManager: NetworkStatsManager? =
        context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager

    private val packageManager: PackageManager get() = context.packageManager

    /**
     * @param networkType ConnectivityManager.TYPE_MOBILE أو TYPE_WIFI
     * @param startMillis بداية المدى
     * @param endMillis نهاية المدى
     */
    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun load(
        networkType: Int,
        startMillis: Long,
        endMillis: Long
    ): List<BackgroundUsageItem> = withContext(Dispatchers.IO) {
        val buckets = readBuckets(networkType, startMillis, endMillis)
        val aggregated = BackgroundUsageMath.aggregate(buckets)

        val rows = aggregated.mapNotNull { (uid, values) ->
            val (foreground, background) = values
            val packageName = packageForUid(uid) ?: return@mapNotNull null
            BackgroundUsageItem(
                uid = uid,
                packageName = packageName,
                appName = appName(packageName),
                backgroundBytes = background,
                foregroundBytes = foreground
            )
        }
        BackgroundUsageMath.sortByBackground(rows)
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun readBuckets(networkType: Int, startMillis: Long, endMillis: Long): List<BackgroundUsageMath.RawBucket> {
        val manager = networkStatsManager ?: return emptyList()
        val buckets = ArrayList<BackgroundUsageMath.RawBucket>()
        try {
            // استعلام واحد للفترة كلها: كل bucket فيه uid + state
            manager.queryDetails(networkType, null, startMillis, endMillis)?.use { stats ->
                val bucket = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(bucket)
                    buckets += BackgroundUsageMath.RawBucket(
                        uid = bucket.uid,
                        state = bucket.state,
                        bytes = bucket.rxBytes + bucket.txBytes
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "queryDetails failed for type=$networkType: ${e.message}")
        }
        return buckets
    }

    private fun packageForUid(uid: Int): String? = try {
        packageManager.getPackagesForUid(uid)?.firstOrNull()
    } catch (e: Exception) {
        Log.w(TAG, "getPackagesForUid($uid) failed: ${e.message}")
        null
    }

    private fun appName(packageName: String): String = try {
        packageManager.getApplicationLabel(
            packageManager.getApplicationInfo(packageName, 0)
        ).toString()
    } catch (e: Exception) {
        packageName
    }
}
