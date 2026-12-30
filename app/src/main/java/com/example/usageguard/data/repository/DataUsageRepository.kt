package com.example.usageguard.data.repository

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.usageguard.ui.apps.AppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.Calendar

class DataUsageRepository(
    private val context: Context
) {

    companion object {
        private const val TAG = "DataUsageRepository"
        private const val CACHE_DURATION_MS = 60_000L // كاش قايمة التطبيقات
        private const val USAGE_CACHE_MS = 20_000L // كاش أرقام الاستهلاك
    }

    /**
     * ممكن يرجع null على أجهزة/OEMs معينة (وكمان في الاختبارات)،
     * فبنتعامل معاه كـ nullable بدل ما التطبيق يقع.
     */
    private val networkStatsManager: NetworkStatsManager? =
        context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager

    private val packageManager = context.packageManager

    // ⭐⭐⭐ Cache للتطبيقات عشان مانطلبهاش كل مرة من PackageManager
    @Volatile
    private var cachedApps: List<ApplicationInfo>? = null
    @Volatile
    private var lastCacheTime: Long = 0

    /**
     * ⭐ جلب التطبيقات مع Cache + Retry
     * ده بيمنع الـ Binder Buffer overflow
     */
    private fun getInstalledAppsSafe(): List<ApplicationInfo> {
        val now = System.currentTimeMillis()

        // ✅ لو الـ cache لسه valid، استخدمه
        cachedApps?.let { cached ->
            if (now - lastCacheTime < CACHE_DURATION_MS) {
                return cached
            }
        }

        // 🔄 Retry 3 مرات مع تأخير
        for (attempt in 1..3) {
            try {
                val apps = packageManager.getInstalledApplications(0)
                cachedApps = apps
                lastCacheTime = now
                Log.d(TAG, "✅ Loaded ${apps.size} apps (attempt $attempt)")
                return apps
            } catch (e: Exception) {
                Log.w(TAG, "⚠️ Attempt $attempt failed: ${e.message}")
                if (attempt < 3) {
                    Thread.sleep(500L * attempt) // 500ms, 1000ms
                }
            }
        }

        // 🆘 لو فشل كل المحاولات، رجّع الكاش القديم لو موجود، أو list فاضية
        Log.e(TAG, "❌ Failed to load apps after 3 attempts. Using cache or empty list.")
        return cachedApps ?: emptyList()
    }

    private data class UsageCacheKey(val startTime: Long, val includeWifi: Boolean)

    @Volatile
    private var usageCache: List<AppItem>? = null

    @Volatile
    private var usageCacheKey: UsageCacheKey? = null

    @Volatile
    private var usageCacheAt: Long = 0L

    private fun startOfToday(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    /** استهلاك النهاردة لكل التطبيقات (موبايل + واي فاي) - ده اللي الـUI بيعرضه */
    @RequiresApi(Build.VERSION_CODES.M)
    fun getAppsDataUsage(): Flow<List<AppItem>> =
        getAppsDataUsage(startOfToday(), includeWifi = true)

    /**
     * استهلاك التطبيقات من startTime لحد دلوقتي.
     * includeWifi = false معناها موبايل بس، وده اللي بيتقارن بباقة النت.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    fun getAppsDataUsage(startTime: Long, includeWifi: Boolean): Flow<List<AppItem>> = flow {
        emit(loadAppsUsage(startTime, includeWifi))
    }.catch { e ->
        Log.e(TAG, "❌ getAppsDataUsage failed: ${e.message}")
        emit(emptyList())
    }.flowOn(Dispatchers.IO)

    @RequiresApi(Build.VERSION_CODES.M)
    private fun loadAppsUsage(startTime: Long, includeWifi: Boolean): List<AppItem> {
        // كاش قصير: الخدمات بتسأل كل كام ثانية، ومفيش داعي نعمل query لكل التطبيقات كل مرة
        val key = UsageCacheKey(startTime, includeWifi)
        val cached = usageCache
        if (cached != null && usageCacheKey == key &&
            System.currentTimeMillis() - usageCacheAt < USAGE_CACHE_MS
        ) {
            return cached
        }

        val endTime = System.currentTimeMillis()
        val pkgUsage = getPerAppUsage(startTime, endTime, includeWifi)
        val installedApps = getInstalledAppsSafe()

        val appsList = installedApps.mapNotNull { appInfo ->
            try {
                val isLaunchable =
                    packageManager.getLaunchIntentForPackage(appInfo.packageName) != null
                if (!isLaunchable) return@mapNotNull null

                val usageBytes = pkgUsage[appInfo.packageName] ?: 0L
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
            } catch (e: Exception) {
                Log.w(TAG, "Skipped app ${appInfo.packageName}: ${e.message}")
                null
            }
        }.sortedByDescending { it.usageBytes }

        usageCache = appsList
        usageCacheKey = key
        usageCacheAt = System.currentTimeMillis()
        return appsList
    }

    @RequiresApi(Build.VERSION_CODES.M)
    fun getPerAppUsage(startTime: Long, endTime: Long): Map<String, Long> =
        getPerAppUsage(startTime, endTime, includeWifi = true)

    @RequiresApi(Build.VERSION_CODES.M)
    fun getPerAppUsage(
        startTime: Long,
        endTime: Long,
        includeWifi: Boolean
    ): Map<String, Long> {
        return try {
            val uidUsageMap = mutableMapOf<Int, Long>()
            readNetworkStats(ConnectivityManager.TYPE_MOBILE, startTime, endTime, uidUsageMap)
            if (includeWifi) {
                readNetworkStats(ConnectivityManager.TYPE_WIFI, startTime, endTime, uidUsageMap)
            }

            val installedApps = getInstalledAppsSafe()
            val pkgUsageMap = mutableMapOf<String, Long>()
            val seenUids = mutableSetOf<Int>()

            installedApps.forEach { appInfo ->
                // تطبيقات بتشترك في نفس الـuid: نحسبها مرة واحدة بدل ما نضاعف الرقم
                if (!seenUids.add(appInfo.uid)) return@forEach

                val usage = uidUsageMap[appInfo.uid] ?: 0L
                if (usage > 0) {
                    pkgUsageMap[appInfo.packageName] = usage
                }
            }
            pkgUsageMap
        } catch (e: Exception) {
            Log.e(TAG, "❌ getPerAppUsage failed: ${e.message}")
            emptyMap()
        }
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun readNetworkStats(
        networkType: Int,
        startTime: Long,
        endTime: Long,
        uidUsageMap: MutableMap<Int, Long>
    ) {
        val stats: NetworkStats? = try {
            networkStatsManager?.querySummary(
                networkType,
                null,
                startTime,
                endTime
            )
        } catch (e: Exception) {
            Log.w(TAG, "querySummary failed for type=$networkType: ${e.message}")
            return
        }

        val networkStats = stats ?: return
        try {
            val bucket = NetworkStats.Bucket()
            while (networkStats.hasNextBucket()) {
                networkStats.getNextBucket(bucket)
                val uid = bucket.uid
                val totalBytes = bucket.rxBytes + bucket.txBytes
                if (uid > 0 && totalBytes > 0) {
                    uidUsageMap[uid] = uidUsageMap.getOrDefault(uid, 0L) + totalBytes
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading buckets: ${e.message}")
        } finally {
            try { networkStats.close() } catch (_: Exception) {}
        }
    }

    @RequiresApi(Build.VERSION_CODES.M)
    fun getTotalUsageBytes(startTime: Long, endTime: Long): Long {
        return getMobileUsageBytes(startTime, endTime) + getWifiUsageBytes(startTime, endTime)
    }

    @RequiresApi(Build.VERSION_CODES.M)
    fun getMobileUsageBytes(startTime: Long, endTime: Long): Long {
        return getNetworkBytes(ConnectivityManager.TYPE_MOBILE, startTime, endTime)
    }

    @RequiresApi(Build.VERSION_CODES.M)
    fun getWifiUsageBytes(startTime: Long, endTime: Long): Long {
        return getNetworkBytes(ConnectivityManager.TYPE_WIFI, startTime, endTime)
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun getNetworkBytes(networkType: Int, startTime: Long, endTime: Long): Long {
        return try {
            val networkStats = networkStatsManager?.querySummary(networkType, null, startTime, endTime) ?: return 0L
            val bucket = NetworkStats.Bucket()
            var total = 0L
            try {
                while (networkStats.hasNextBucket()) {
                    networkStats.getNextBucket(bucket)
                    if (bucket.uid > 0) {
                        total += bucket.rxBytes + bucket.txBytes
                    }
                }
            } finally {
                try { networkStats.close() } catch (_: Exception) {}
            }
            total
        } catch (e: Exception) {
            Log.w(TAG, "getNetworkBytes failed: ${e.message}")
            0L
        }
    }

    private fun isVideoApp(packageName: String): Boolean {
        val pkg = packageName.lowercase()
        return pkg.contains("youtube") || pkg.contains("tiktok") || pkg.contains("musically") ||
                pkg.contains("netflix") || pkg.contains("instagram") || pkg.contains("facebook") ||
                pkg.contains("reels") || pkg.contains("shorts")
    }

    // ═══════════════════════════════════════════════
    // ⚡ قراءة مجمّعة: استعلام واحد لكل نوع شبكة بدل استعلام لكل يوم
    // ═══════════════════════════════════════════════

    /** استهلاك يوم واحد مقسوم موبايل/واي فاي */
    data class DayUsage(val mobileBytes: Long, val wifiBytes: Long) {
        val totalBytes: Long get() = mobileBytes + wifiBytes
    }

    /** استهلاك كل يوم في مدى واحد — استعلامين بس (موبايل + واي فاي) بدل ٢ × عدد الأيام */
    @RequiresApi(Build.VERSION_CODES.M)
    fun getPerDayUsageSplit(startMillis: Long, endMillis: Long, days: Int): List<DayUsage> {
        if (days <= 0) return emptyList()
        val dayMs = 24L * 60L * 60L * 1000L
        val mobile = LongArray(days)
        val wifi = LongArray(days)

        fun addType(networkType: Int, out: LongArray) {
            val networkStats = try {
                networkStatsManager?.queryDetails(networkType, null, startMillis, endMillis)
            } catch (e: Exception) {
                Log.w(TAG, "queryDetails failed for type=$networkType: ${e.message}")
                null
            } ?: return
            val bucket = NetworkStats.Bucket()
            try {
                while (networkStats.hasNextBucket()) {
                    networkStats.getNextBucket(bucket)
                    if (bucket.uid <= 0) continue
                    val idx = ((bucket.startTimeStamp - startMillis) / dayMs).toInt()
                    if (idx in 0 until days) out[idx] += bucket.rxBytes + bucket.txBytes
                }
            } catch (e: Exception) {
                Log.w(TAG, "perDay buckets failed: ${e.message}")
            } finally {
                try { networkStats.close() } catch (_: Exception) {}
            }
        }

        addType(ConnectivityManager.TYPE_MOBILE, mobile)
        addType(ConnectivityManager.TYPE_WIFI, wifi)
        return (0 until days).map { DayUsage(mobile[it], wifi[it]) }
    }

    /** إجمالي كل يوم (موبايل + واي فاي) */
    @RequiresApi(Build.VERSION_CODES.M)
    fun getPerDayUsage(startMillis: Long, endMillis: Long, days: Int): List<Long> =
        getPerDayUsageSplit(startMillis, endMillis, days).map { it.totalBytes }

    /** استهلاك تطبيق واحد مقسوم: موبايل / واي فاي — مرور واحد على التطبيقات */
    data class AppUsageSplit(
        val packageName: String,
        val name: String,
        val mobileBytes: Long,
        val wifiBytes: Long
    ) {
        val totalBytes: Long get() = mobileBytes + wifiBytes
    }

    @RequiresApi(Build.VERSION_CODES.M)
    fun getAppsUsageSplit(startTime: Long, endTime: Long): List<AppUsageSplit> {
        return try {
            val mobileByUid = mutableMapOf<Int, Long>()
            val wifiByUid = mutableMapOf<Int, Long>()
            readNetworkStats(ConnectivityManager.TYPE_MOBILE, startTime, endTime, mobileByUid)
            readNetworkStats(ConnectivityManager.TYPE_WIFI, startTime, endTime, wifiByUid)

            val result = mutableListOf<AppUsageSplit>()
            val seenUids = mutableSetOf<Int>()
            getInstalledAppsSafe().forEach { appInfo ->
                if (!seenUids.add(appInfo.uid)) return@forEach
                val mobile = mobileByUid[appInfo.uid] ?: 0L
                val wifi = wifiByUid[appInfo.uid] ?: 0L
                if (mobile + wifi <= 0L) return@forEach
                result += AppUsageSplit(appInfo.packageName, appLabel(appInfo), mobile, wifi)
            }
            result.sortedByDescending { it.totalBytes }
        } catch (e: Exception) {
            Log.e(TAG, "❌ getAppsUsageSplit failed: ${e.message}")
            emptyList()
        }
    }

    /** اسم التطبيق مع كاش — كل نداء لـPackageManager هو binder call */
    private val labelCache = HashMap<String, String>()

    private fun appLabel(appInfo: ApplicationInfo): String {
        labelCache[appInfo.packageName]?.let { return it }
        val label = try {
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) {
            appInfo.packageName.substringAfterLast('.')
        }
        labelCache[appInfo.packageName] = label
        return label
    }

    /**
     * ⭐ مسح الـ cache (مفيد لو التطبيقات اتغيرت)
     */
    fun clearCache() {
        cachedApps = null
        lastCacheTime = 0
        usageCache = null
        usageCacheKey = null
        usageCacheAt = 0L
        labelCache.clear()
    }

    // ═══════════════════════════════════════════════
    // ★★★ Statistics Functions ★★★
    // ═══════════════════════════════════════════════

    @RequiresApi(Build.VERSION_CODES.M)
    fun getDailyUsage(date: Calendar): Flow<DailyUsageData> = flow {
        val startTime = date.clone() as Calendar
        startTime.set(Calendar.HOUR_OF_DAY, 0)
        startTime.set(Calendar.MINUTE, 0)
        startTime.set(Calendar.SECOND, 0)
        startTime.set(Calendar.MILLISECOND, 0)

        val endTime = startTime.clone() as Calendar
        endTime.add(Calendar.DAY_OF_YEAR, 1)

        val mobileBytes = getMobileUsageBytes(startTime.timeInMillis, endTime.timeInMillis)
        val wifiBytes = getWifiUsageBytes(startTime.timeInMillis, endTime.timeInMillis)

        emit(
            DailyUsageData(
                date = startTime.timeInMillis,
                mobileBytes = mobileBytes,
                wifiBytes = wifiBytes,
                totalBytes = mobileBytes + wifiBytes
            )
        )
    }.flowOn(Dispatchers.IO)

    @RequiresApi(Build.VERSION_CODES.M)
    fun getMonthlyDailyUsage(year: Int, month: Int): Flow<List<DailyUsageData>> = flow {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = Calendar.getInstance()
        val monthStart = calendar.timeInMillis

        // ⚡ استعلامين بس للشهر كله بدل استعلامين لكل يوم
        val perDay = getPerDayUsageSplit(monthStart, monthStart + maxDay * 24L * 60L * 60L * 1000L, maxDay)

        val days = mutableListOf<DailyUsageData>()
        for (day in 1..maxDay) {
            calendar.set(Calendar.DAY_OF_MONTH, day)
            if (calendar.after(today)) break
            val startTime = calendar.timeInMillis
            val dayUsage = perDay.getOrNull(day - 1)
            days.add(
                DailyUsageData(
                    startTime,
                    dayUsage?.mobileBytes ?: 0L,
                    dayUsage?.wifiBytes ?: 0L,
                    dayUsage?.totalBytes ?: 0L
                )
            )
        }
        emit(days)
    }.flowOn(Dispatchers.IO)

    @RequiresApi(Build.VERSION_CODES.M)
    fun getMonthTotalUsage(year: Int, month: Int): Flow<MonthlyUsageData> = flow {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startTime = calendar.timeInMillis
        val endCal = calendar.clone() as Calendar
        endCal.add(Calendar.MONTH, 1)
        val today = Calendar.getInstance()
        val endTime = if (endCal.after(today)) today.timeInMillis else endCal.timeInMillis

        val mobileBytes = getMobileUsageBytes(startTime, endTime)
        val wifiBytes = getWifiUsageBytes(startTime, endTime)

        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val currentDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val activeDays = if (calendar.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
            calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR)) currentDay else daysInMonth

        emit(MonthlyUsageData(year, month, mobileBytes, wifiBytes, mobileBytes + wifiBytes, activeDays))
    }.flowOn(Dispatchers.IO)

    @RequiresApi(Build.VERSION_CODES.M)
    fun getLast3MonthsUsage(): Flow<List<MonthlyUsageData>> = flow {
        val months = mutableListOf<MonthlyUsageData>()
        for (i in 2 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -i) }
            getMonthTotalUsage(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH)).collect { months.add(it) }
        }
        emit(months)
    }.flowOn(Dispatchers.IO)
}

data class DailyUsageData(
    val date: Long,
    val mobileBytes: Long,
    val wifiBytes: Long,
    val totalBytes: Long
)

data class MonthlyUsageData(
    val year: Int,
    val month: Int,
    val mobileBytes: Long,
    val wifiBytes: Long,
    val totalBytes: Long,
    val activeDays: Int
)