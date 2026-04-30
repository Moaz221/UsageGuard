package com.example.usageguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.usageguard.data.model.AppCategory
import com.example.usageguard.utils.CategoryClassifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.categoriesDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "app_categories")

class CategoriesDataStore(private val context: Context) {

    /**
     * key: category_{packageName} -> value: AppCategory.name
     */
    private fun getCategoryKey(packageName: String) =
        stringPreferencesKey("category_$packageName")

    /**
     * جلب category لتطبيق معين (مع fallback للـ classifier التلقائي)
     */
    fun getCategory(packageName: String): Flow<AppCategory> {
        return context.categoriesDataStore.data.map { prefs ->
            val savedCategory = prefs[getCategoryKey(packageName)]
            if (savedCategory != null) {
                AppCategory.fromName(savedCategory)
            } else {
                CategoryClassifier.classify(packageName)
            }
        }
    }

    /**
     * كل الـ categories المحفوظة يدوياً
     */
    val allCategories: Flow<Map<String, AppCategory>>
        get() = context.categoriesDataStore.data.map { prefs ->
            prefs.asMap()
                .filter { it.key.name.startsWith("category_") }
                .mapKeys { it.key.name.removePrefix("category_") }
                .mapValues { AppCategory.fromName(it.value as String) }
        }

    /**
     * تغيير category تطبيق يدوياً
     */
    suspend fun setCategory(packageName: String, category: AppCategory) {
        context.categoriesDataStore.edit { prefs ->
            prefs[getCategoryKey(packageName)] = category.name
        }
    }

    /**
     * إعادة تعيين category للـ auto-detection
     */
    suspend fun resetCategory(packageName: String) {
        context.categoriesDataStore.edit { prefs ->
            prefs.remove(getCategoryKey(packageName))
        }
    }

    /**
     * Helper sync (بدون Flow) لاستخدامه في الـ Services
     */
    suspend fun getCategorySync(packageName: String): AppCategory {
        return try {
            getCategory(packageName).first()
        } catch (e: Exception) {
            CategoryClassifier.classify(packageName)
        }
    }
}
