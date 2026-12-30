package com.example.usageguard.ui.background

import android.app.Application
import android.net.ConnectivityManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.repository.BackgroundUsageItem
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.repository.BackgroundUsageRepository
import com.example.usageguard.utils.ShieldController
import com.example.usageguard.utils.BillingCycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BackgroundNetwork(val type: Int) {
    MOBILE(ConnectivityManager.TYPE_MOBILE),
    WIFI(ConnectivityManager.TYPE_WIFI)
}

enum class BackgroundRange(val days: Int) {
    TODAY(1),
    WEEK(7),
    MONTH(30)
}

data class BackgroundUsageState(
    val items: List<BackgroundUsageItem> = emptyList(),
    val blockedPackages: Set<String> = emptySet(),
    val network: BackgroundNetwork = BackgroundNetwork.MOBILE,
    val range: BackgroundRange = BackgroundRange.WEEK,
    val isLoading: Boolean = true,
    val hasError: Boolean = false
) {
    val totalBackgroundBytes: Long get() = items.sumOf { it.backgroundBytes }
    /** كل الأرقام غير معروفة؟ نعرض «—» بدل صفر */
    val allUnknown: Boolean get() = items.isNotEmpty() && items.none { it.backgroundKnown }
    val isEmpty: Boolean get() = !isLoading && items.isEmpty()
}

class BackgroundUsageViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BackgroundUsageRepository(application)
    private val blockListStore = BlockListDataStore(application)
    private val _state = MutableStateFlow(BackgroundUsageState())
    val state: StateFlow<BackgroundUsageState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            blockListStore.blockedPackages.collect { blocked ->
                _state.update { it.copy(blockedPackages = blocked) }
            }
        }
    }

    /** حجب/فك حجب تطبيق من نفس الشاشة */
    fun toggleBlock(packageName: String) {
        val blocked = _state.value.blockedPackages.contains(packageName)
        viewModelScope.launch {
            if (blocked) blockListStore.removeFromBlockList(packageName)
            else blockListStore.addToBlockList(packageName)
            // طبّق فورًا على الدرع
            ShieldController.applySmartModeChange(getApplication())
        }
    }

    fun setNetwork(network: BackgroundNetwork) {
        if (network == _state.value.network) return
        _state.update { it.copy(network = network) }
        load()
    }

    fun setRange(range: BackgroundRange) {
        if (range == _state.value.range) return
        _state.update { it.copy(range = range) }
        load()
    }

    fun load() {
        val current = _state.value
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, hasError = false) }
            val end = System.currentTimeMillis()
            val start = end - current.range.days * 24L * 60L * 60L * 1000L
            try {
                val items = repository.load(current.network.type, start, end)
                _state.update { it.copy(items = items, isLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(items = emptyList(), isLoading = false, hasError = true) }
            }
        }
    }
}
