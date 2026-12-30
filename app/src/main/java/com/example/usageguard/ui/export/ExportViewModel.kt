package com.example.usageguard.ui.export

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.CategoriesDataStore
import com.example.usageguard.data.model.AppUsageEntry
import com.example.usageguard.data.model.DailyEntry
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.utils.CategoryClassifier
import com.example.usageguard.utils.PdfReportGenerator
import com.example.usageguard.utils.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

enum class ExportPeriod(val label: String, val days: Int, val labelRes: Int) {
    LAST_7_DAYS("آخر ٧ أيام", 7, com.example.usageguard.R.string.export_period_7),
    LAST_30_DAYS("آخر ٣٠ يوم", 30, com.example.usageguard.R.string.export_period_30),
    LAST_90_DAYS("آخر ٩٠ يوم", 90, com.example.usageguard.R.string.export_period_90),
    THIS_MONTH("الشهر الحالي", -1, com.example.usageguard.R.string.export_period_this_month),
    LAST_MONTH("الشهر الماضي", -2, com.example.usageguard.R.string.export_period_last_month)
}

enum class ReportPage {
    COVER, SUMMARY, DAILY_TRENDS, TOP_APPS, CATEGORIES, INSIGHTS
}

data class ExportUiState(
    val isLoading: Boolean = false,
    val selectedPeriod: ExportPeriod = ExportPeriod.LAST_30_DAYS,
    val lastGeneratedFile: File? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val includeCover: Boolean = true,
    val includeSummary: Boolean = true,
    val includeDailyTrends: Boolean = true,
    val includeTopApps: Boolean = true,
    val includeCategories: Boolean = true,
    val includeInsights: Boolean = true
)

class ExportViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val repository = DataUsageRepository(context)
    private val settingsStore = SettingsDataStore(context)
    private val categoriesStore = CategoriesDataStore(context)
    private val pdfGenerator = PdfReportGenerator(context)

    private val _uiState = MutableStateFlow(ExportUiState())
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    fun selectPeriod(period: ExportPeriod) {
        _uiState.value = _uiState.value.copy(selectedPeriod = period)
    }

    fun togglePage(page: ReportPage) {
        val current = _uiState.value
        _uiState.value = when (page) {
            ReportPage.COVER -> current.copy(includeCover = !current.includeCover)
            ReportPage.SUMMARY -> current.copy(includeSummary = !current.includeSummary)
            ReportPage.DAILY_TRENDS -> current.copy(includeDailyTrends = !current.includeDailyTrends)
            ReportPage.TOP_APPS -> current.copy(includeTopApps = !current.includeTopApps)
            ReportPage.CATEGORIES -> current.copy(includeCategories = !current.includeCategories)
            ReportPage.INSIGHTS -> current.copy(includeInsights = !current.includeInsights)
        }
    }

    fun generatePdf() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                successMessage = null
            )

            try {
                // ⭐ توليد الـPDF (رسم 6 صفحات + قراءة الإحصائيات) تقيل جداً على الـmain thread
                val file = withContext(Dispatchers.IO) {
                    val data = buildReportData()

                    val options = PdfReportGenerator.ReportOptions(
                        includeCover = _uiState.value.includeCover,
                        includeSummary = _uiState.value.includeSummary,
                        includeDailyTrends = _uiState.value.includeDailyTrends,
                        includeTopApps = _uiState.value.includeTopApps,
                        includeCategories = _uiState.value.includeCategories,
                        includeInsights = _uiState.value.includeInsights
                    )

                    pdfGenerator.generateReport(data, options)
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    lastGeneratedFile = file,
                    successMessage = "✅ Report generated: ${file.name}"
                )
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "❌ ${e.message ?: "Unknown error"}"
                )
            }
        }
    }

    fun shareLastFile() {
        val file = _uiState.value.lastGeneratedFile ?: return
        ShareHelper.shareFile(context, file, "application/pdf")
    }

    fun openLastFile() {
        val file = _uiState.value.lastGeneratedFile ?: return
        ShareHelper.openFile(context, file, "application/pdf")
    }

    /** تفريغ التصدير: يمسح الملف المولّد من الجهاز ويرجّع الشاشة لحالتها الأولى */
    fun clearExport() {
        val file = _uiState.value.lastGeneratedFile
        try {
            if (file != null && file.exists()) file.delete()
        } catch (_: Exception) { }
        _uiState.value = _uiState.value.copy(
            lastGeneratedFile = null,
            successMessage = null,
            errorMessage = null
        )
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null,
            successMessage = null
        )
    }

    // ═══════════════════════════════════════════════
    // 🛠️ Build Report Data (مع safety checks)
    // ═══════════════════════════════════════════════
    private suspend fun buildReportData(): UsageReportData {
        val period = _uiState.value.selectedPeriod
        val (startTime, endTime) = calculatePeriodRange(period)

        // ✅ احسب limit الفترة بناءً على نوع الـ limit (يومي/أسبوعي/شهري)
        val baseLimitGB: Double = try {
            settingsStore.dataLimitGB.first().toString().toDoubleOrNull() ?: 0.0
        } catch (e: Exception) {
            0.0
        }

        val limitPeriod: String = try {
            settingsStore.limitPeriod.first().toString()
        } catch (e: Exception) {
            "DAILY"
        }

        // عدد أيام الفترة المختارة
        val periodDays = ((endTime - startTime) / (1000L * 60 * 60 * 24)).toInt().coerceAtLeast(1)

        // احسب الـ limit الفعلي للفترة
        val limitGB: Double = if (baseLimitGB > 0) {
            when (limitPeriod.uppercase()) {
                "DAILY" -> baseLimitGB * periodDays              // 2 GB يومي × 90 يوم = 180 GB
                "WEEKLY" -> (baseLimitGB / 7.0) * periodDays     // 14 GB أسبوعي ÷ 7 × أيام
                "MONTHLY" -> (baseLimitGB / 30.0) * periodDays   // 60 GB شهري ÷ 30 × أيام
                else -> baseLimitGB * periodDays                  // افتراضي يومي
            }
        } else {
            0.0
        }

        // ✅ Safe: ضمان إن القيم مش null
        val totalBytes: Long = try {
            repository.getTotalUsageBytes(startTime, endTime)
        } catch (e: Exception) {
            0L
        }

        val mobileBytes: Long = try {
            repository.getMobileUsageBytes(startTime, endTime)
        } catch (e: Exception) {
            0L
        }

        val wifiBytes: Long = try {
            repository.getWifiUsageBytes(startTime, endTime)
        } catch (e: Exception) {
            0L
        }

        // Daily breakdown
        val dailyUsage = try {
            buildDailyUsage(startTime, endTime)
        } catch (e: Exception) {
            emptyList()
        }

        // Top apps
        val topApps = try {
            buildTopApps(startTime, endTime, totalBytes)
        } catch (e: Exception) {
            emptyList()
        }

        // Categories
        val categoryBreakdown = try {
            buildCategoryBreakdown(topApps)
        } catch (e: Exception) {
            emptyMap()
        }

        return UsageReportData(
            periodStart = startTime,
            periodEnd = endTime,
            totalUsageGB = bytesToGB(totalBytes),
            mobileUsageGB = bytesToGB(mobileBytes),
            wifiUsageGB = bytesToGB(wifiBytes),
            limitGB = limitGB,
            dailyUsage = dailyUsage,
            topApps = topApps,
            categoryBreakdown = categoryBreakdown
        )
    }

    private fun calculatePeriodRange(period: ExportPeriod): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val endTime = cal.timeInMillis

        val startTime = when (period) {
            ExportPeriod.LAST_7_DAYS,
            ExportPeriod.LAST_30_DAYS,
            ExportPeriod.LAST_90_DAYS -> {
                cal.add(Calendar.DAY_OF_YEAR, -period.days)
                cal.timeInMillis
            }
            ExportPeriod.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.timeInMillis
            }
            ExportPeriod.LAST_MONTH -> {
                cal.add(Calendar.MONTH, -1)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.timeInMillis
            }
        }

        return startTime to endTime
    }

    private suspend fun buildDailyUsage(startTime: Long, endTime: Long): List<DailyEntry> {
        val days = mutableListOf<DailyEntry>()
        val cal = Calendar.getInstance().apply { timeInMillis = startTime }

        while (cal.timeInMillis < endTime) {
            val dayStart = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val dayEnd = cal.timeInMillis.coerceAtMost(endTime)

            val total = try { repository.getTotalUsageBytes(dayStart, dayEnd) } catch (e: Exception) { 0L }
            val mobile = try { repository.getMobileUsageBytes(dayStart, dayEnd) } catch (e: Exception) { 0L }
            val wifi = try { repository.getWifiUsageBytes(dayStart, dayEnd) } catch (e: Exception) { 0L }

            days.add(
                DailyEntry(
                    date = dayStart,
                    totalGB = bytesToGB(total),
                    mobileGB = bytesToGB(mobile),
                    wifiGB = bytesToGB(wifi)
                )
            )
        }

        return days
    }

    private suspend fun buildTopApps(
        startTime: Long,
        endTime: Long,
        totalBytes: Long
    ): List<AppUsageEntry> {
        val pm = context.packageManager
        val appsUsage = try {
            repository.getPerAppUsage(startTime, endTime)
        } catch (e: Exception) {
            emptyMap()
        }

        val categories = try {
            categoriesStore.allCategories.first()
        } catch (e: Exception) {
            emptyMap()
        }

        return appsUsage
            .toList()
            .sortedByDescending { it.second }
            .take(20)
            .mapNotNull { (pkg, bytes) ->
                try {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    val name = pm.getApplicationLabel(appInfo).toString()
                    val gb = bytesToGB(bytes)
                    val percent: Double = if (totalBytes > 0L) {
                        (bytes.toDouble() / totalBytes.toDouble()) * 100.0
                    } else {
                        0.0
                    }

                    AppUsageEntry(
                        name = name,
                        packageName = pkg,
                        usageGB = gb,
                        percentage = percent,
                        category = categories[pkg]?.displayName ?: CategoryClassifier.classify(pkg).displayName
                    )
                } catch (e: Exception) {
                    null
                }
            }
    }

    private fun buildCategoryBreakdown(apps: List<AppUsageEntry>): Map<String, Double> {
        return apps.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.usageGB } }
    }

    private fun bytesToGB(bytes: Long): Double {
        if (bytes <= 0L) return 0.0
        return bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    }
}
