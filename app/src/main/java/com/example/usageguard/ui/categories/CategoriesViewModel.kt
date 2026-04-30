package com.example.usageguard.ui.categories

import android.app.Application
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.CategoriesDataStore
import com.example.usageguard.data.model.AppCategory
import com.example.usageguard.data.repository.DataUsageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CategorizedApp(
    val name: String,
    val packageName: String,
    val category: AppCategory,
    val usageBytes: Long = 0L
)

data class CategoryGroup(
    val category: AppCategory,
    val apps: List<CategorizedApp>,
    val totalUsageBytes: Long
) {
    val totalUsageGB: Double get() = totalUsageBytes / (1024.0 * 1024.0 * 1024.0)
    val totalUsageMB: Double get() = totalUsageBytes / (1024.0 * 1024.0)
}

data class CategoriesState(
    val categoryGroups: List<CategoryGroup> = emptyList(),
    val isLoading: Boolean = true,
    val expandedCategory: AppCategory? = null,
    val totalUsageBytes: Long = 0L
)

class CategoriesViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val categoriesStore = CategoriesDataStore(context)
    private val usageRepository = DataUsageRepository(context)

    private val _state = MutableStateFlow(CategoriesState())
    val state: StateFlow<CategoriesState> = _state.asStateFlow()

    init {
        loadCategories()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            try {
                val pm = context.packageManager
                val appsWithUsage = try {
                    usageRepository.getAppsDataUsage().first()
                } catch (e: Exception) {
                    emptyList()
                }

                val categorizedApps = withContext(Dispatchers.IO) {
                    val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                        .filter { pm.getLaunchIntentForPackage(it.packageName) != null }

                    installedApps.map { appInfo ->
                        val usage = appsWithUsage.find { it.packageName == appInfo.packageName }
                        val category = categoriesStore.getCategory(appInfo.packageName).first()

                        CategorizedApp(
                            name = pm.getApplicationLabel(appInfo).toString(),
                            packageName = appInfo.packageName,
                            category = category,
                            usageBytes = usage?.usageBytes ?: 0L
                        )
                    }
                }

                // Group by category
                val groups = categorizedApps
                    .groupBy { it.category }
                    .map { (category, apps) ->
                        CategoryGroup(
                            category = category,
                            apps = apps.sortedByDescending { it.usageBytes },
                            totalUsageBytes = apps.sumOf { it.usageBytes }
                        )
                    }
                    .sortedByDescending { it.totalUsageBytes }

                val totalBytes = categorizedApps.sumOf { it.usageBytes }

                _state.update {
                    it.copy(
                        categoryGroups = groups,
                        totalUsageBytes = totalBytes,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun toggleExpanded(category: AppCategory) {
        _state.update {
            it.copy(
                expandedCategory = if (it.expandedCategory == category) null else category
            )
        }
    }

    fun changeAppCategory(packageName: String, newCategory: AppCategory) {
        viewModelScope.launch {
            categoriesStore.setCategory(packageName, newCategory)
            loadCategories() // Reload
        }
    }
}
