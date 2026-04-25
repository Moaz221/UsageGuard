package com.example.usageguard.ui.apps

// تم حذف تعريف AppItem من هنا لأنه موجود بالفعل في ملف AppItem.kt
// لمنع خطأ Redeclaration ولتوحيد أسماء المتغيرات (usageBytes)

data class AppsUiState(
    val apps: List<AppItem> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val errorMessage: String? = null
)
