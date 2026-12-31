package com.example.usageguard.ui.statistics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.repository.DataUsageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class StatisticsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = DataUsageRepository(application.applicationContext)

    private val _state = MutableStateFlow(StatisticsState())
    val state: StateFlow<StatisticsState> = _state.asStateFlow()

    /**
     * أسماء الشهور بلغة التطبيق — ١٢ اسم بالظبط.
     *
     * قبل كده كانت `DateFormatSymbols(...).months.drop(1)`: على أندرويد، مصفوفة الشهور
     * للغة التطبيق (ar) مش مضمون إن فيها العنصر الفاضي في الأول، فلو رجّعت ١٢ عنصر
     * الـdrop(1) بيسيب ١١، و`monthNames[11]` (ديسمبر) بيرمي ArrayIndexOutOfBoundsException
     * — وده كان بيحصل كل مرة الشاشة تتفتح في ديسمبر. دلوقتي بنبني ١٢ اسم بالـSimpleDateFormat
     * مباشرة، ومفيش أي اعتماد على شكل المصفوفة.
     */
    private val monthNames: Array<String> by lazy {
        val locale = java.util.Locale.getDefault()
        val fmt = SimpleDateFormat("LLLL", locale)
        Array(12) { m ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.MONTH, m)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            fmt.format(cal.time)
        }
    }

    init {
        val today = Calendar.getInstance()
        val year = today.get(Calendar.YEAR)
        val month = today.get(Calendar.MONTH)

        _state.update {
            it.copy(
                selectedYear = year,
                selectedMonth = month,
                selectedMonthName = "${monthNames.getOrElse(month) { "" }} ${String.format(java.util.Locale.US, "%d", year)}"
            )
        }

        loadMonthData(year, month)
        loadLast3Months()
    }

    // ════════════════════════════════════
    // Navigation بين الشهور
    // ════════════════════════════════════

    fun goToPreviousMonth() {
        val current = _state.value
        // أول الشهر الأول: يوم ٣١ في الشهر الحالي كان بيخلي المقارنة غلط،
        // فالسهم كان بيقف بعد خطوة واحدة (أو مايعملش حاجة خالص) في آخر الشهر
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, current.selectedYear)
            set(Calendar.MONTH, current.selectedMonth)
            add(Calendar.MONTH, -1)
        }

        // لا نرجع أكتر من 3 شهور — بنقارن بالشهر نفسه مش باليوم
        val oldest = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -2)
        }
        if (cal.before(oldest)) return

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)

        _state.update {
            it.copy(
                selectedYear = year,
                selectedMonth = month,
                selectedMonthName = "${monthNames.getOrElse(month) { "" }} ${String.format(java.util.Locale.US, "%d", year)}"
            )
        }
        loadMonthData(year, month)
    }

    fun goToNextMonth() {
        val current = _state.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, current.selectedYear)
            set(Calendar.MONTH, current.selectedMonth)
            add(Calendar.MONTH, 1)
        }

        // لا نتعدى الشهر الحالي
        val today = Calendar.getInstance()
        if (cal.get(Calendar.YEAR) > today.get(Calendar.YEAR) ||
            (cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                    cal.get(Calendar.MONTH) > today.get(Calendar.MONTH))
        ) return

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)

        _state.update {
            it.copy(
                selectedYear = year,
                selectedMonth = month,
                selectedMonthName = "${monthNames.getOrElse(month) { "" }} ${String.format(java.util.Locale.US, "%d", year)}"
            )
        }
        loadMonthData(year, month)
    }

    // ════════════════════════════════════
    // Load Data
    // ════════════════════════════════════

    private fun loadMonthData(year: Int, month: Int) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            try {
                // بيانات يوم بيوم
                repository.getMonthlyDailyUsage(year, month).collect { dailyList ->
                    val totalBytes = dailyList.sumOf { it.totalBytes }
                    val mobileBytes = dailyList.sumOf { it.mobileBytes }
                    val wifiBytes = dailyList.sumOf { it.wifiBytes }

                    // أعلى 3 أيام
                    val topDays = dailyList
                        .sortedByDescending { it.totalBytes }
                        .take(3)

                    _state.update {
                        it.copy(
                            dailyUsageList = dailyList,
                            monthTotalBytes = totalBytes,
                            monthMobileBytes = mobileBytes,
                            monthWifiBytes = wifiBytes,
                            topUsageDays = topDays,
                            isLoading = false
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun loadLast3Months() {
        viewModelScope.launch {
            try {
                repository.getLast3MonthsUsage().collect { months ->
                    // حساب نسبة التغيير
                    val changePercent = if (months.size >= 2) {
                        val current = months.last().totalBytes
                        val previous = months[months.size - 2].totalBytes
                        if (previous > 0) {
                            ((current - previous).toDouble() / previous.toDouble()) * 100.0
                        } else 0.0
                    } else 0.0

                    _state.update {
                        it.copy(
                            last3Months = months,
                            changePercentage = kotlin.math.abs(changePercent),
                            isIncrease = changePercent >= 0
                        )
                    }
                }
            } catch (_: Exception) { }
        }
    }

    // ════════════════════════════════════
    // Helpers
    // ════════════════════════════════════

    fun formatBytes(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        val mb = bytes / (1024.0 * 1024.0)
        val kb = bytes / 1024.0
        // تحت ميجا بنعرض كيلو، وتحت جيجا بنعرض ميجا — عشان 250KB ماتطلعش 0 MB
        val text = when {
            bytes <= 0L -> "0 KB"
            gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.0f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
        return "\u202A$text\u202C"
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("d MMM", Locale.forLanguageTag("ar-EG-u-nu-latn"))
        return sdf.format(timestamp)
    }

    fun getMonthShortName(month: Int): String {
        return monthNames.getOrElse(month) { "" }.take(3)
    }
}