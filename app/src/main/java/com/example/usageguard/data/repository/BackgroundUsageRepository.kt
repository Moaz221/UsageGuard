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
    val foregroundBytes: Long,
    /** false = النظام مارجّعش تقسيم foreground/background للتطبيق ده */
    val backgroundKnown: Boolean = true
) {
    val totalBytes: Long get() = backgroundBytes + foregroundBytes

    /** نسبة الخلفية من إجمالي استهلاك التطبيق (0 لو مفيش استهلاك) */
    val backgroundShare: Float
        get() = if (totalBytes <= 0L) 0f else (backgroundBytes.toFloat() / totalBytes)
}

/** الحساب الخالص (من غير أندرويد) عشان يتختبر */
object BackgroundUsageMath {

    /**
     * حالات الـbucket من النظام نفسه:
     * STATE_ALL = -1، STATE_DEFAULT = 1 (الخلفية)، STATE_FOREGROUND = 2.
     * قبل كده كانوا معكوسين (1/2 بالعكس)، وqueryDetails بيرجّع STATE_ALL،
     * فكل الاستهلاك كان بيتحسب foreground والخلفية تطلع صفر دايمًا.
     */
    val STATE_FOREGROUND = NetworkStats.Bucket.STATE_FOREGROUND   // 2
    val STATE_BACKGROUND = NetworkStats.Bucket.STATE_DEFAULT      // 1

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
        /** سقف عدد التطبيقات اللي بنقسّمها — كل تقسيم استعلامين، فمش هنلف على كل UID */
        private const val MAX_UIDS_TO_SPLIT = 60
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
        // ١) مين أصلاً بيستهلك: إجمالي لكل UID (queryDetails واحد)
        val totals = readTotals(networkType, startMillis, endMillis)
        if (totals.isEmpty()) return@withContext emptyList()

        // ٢) تقسيم foreground/background لكل UID من الاستعلام المخصص
        val rows = totals.entries
            .sortedByDescending { it.value }
            .take(MAX_UIDS_TO_SPLIT)
            .mapNotNull { (uid, total) ->
                val packageName = packageForUid(uid) ?: return@mapNotNull null
                val foreground = readState(networkType, uid, BackgroundUsageMath.STATE_FOREGROUND, startMillis, endMillis)
                val background = readState(networkType, uid, BackgroundUsageMath.STATE_BACKGROUND, startMillis, endMillis)
                val known = foreground != null || background != null
                BackgroundUsageItem(
                    uid = uid,
                    packageName = packageName,
                    appName = appName(packageName),
                    backgroundBytes = background ?: 0L,
                    foregroundBytes = foreground ?: (total - (background ?: 0L)).coerceAtLeast(0L),
                    backgroundKnown = known
                )
            }
        BackgroundUsageMath.sortByBackground(rows)
    }

    /** إجمالي الاستهلاك لكل UID في المدى (rx+tx) */
    @RequiresApi(Build.VERSION_CODES.M)
    private fun readTotals(networkType: Int, startMillis: Long, endMillis: Long): Map<Int, Long> {
        val manager = networkStatsManager ?: return emptyMap()
        val totals = HashMap<Int, Long>()
        try {
            manager.queryDetails(networkType, null, startMillis, endMillis)?.use { stats ->
                val bucket = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(bucket)
                    if (bucket.uid <= 0) continue
                    val bytes = bucket.rxBytes + bucket.txBytes
                    if (bytes <= 0L) continue
                    totals[bucket.uid] = (totals[bucket.uid] ?: 0L) + bytes
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "queryDetails failed for type=$networkType: ${e.message}")
        }
        return totals
    }

    /** استهلاك UID واحد في حالة معيّنة (foreground أو background) */
    @RequiresApi(Build.VERSION_CODES.M)
    private fun readState(
        networkType: Int,
        uid: Int,
        state: Int,
        startMillis: Long,
        endMillis: Long
    ): Long? {
        val manager = networkStatsManager ?: return null
        return try {
            manager.queryDetailsForUidTagState(
                networkType,
                null,
                startMillis,
                endMillis,
                uid,
                NetworkStats.Bucket.TAG_NONE,
                state
            )?.use { stats ->
                var bytes = 0L
                val bucket = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(bucket)
                    bytes += bucket.rxBytes + bucket.txBytes
                }
                bytes
            }
        } catch (e: Exception) {
            Log.w(TAG, "queryDetailsForUidTagState failed uid=$uid state=$state: ${e.message}")
            null
        }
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
