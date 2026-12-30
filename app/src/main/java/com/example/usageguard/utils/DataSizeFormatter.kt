package com.example.usageguard.utils

object DataSizeFormatter {

    private val US = java.util.Locale.US

    fun format(gb: Double): String {
        return when {
            gb <= 0 -> "0 MB"
            gb < 0.001 -> "${(gb * 1024 * 1024).toInt()} KB"
            gb < 1.0 -> "${(gb * 1024).toInt()} MB"
            gb < 10.0 -> String.format(US, "%.2f GB", gb)
            else -> String.format(US, "%.1f GB", gb)
        }
    }

    fun formatValue(gb: Double): String {
        return when {
            gb <= 0 -> "0"
            gb < 0.001 -> "${(gb * 1024 * 1024).toInt()}"
            gb < 1.0 -> "${(gb * 1024).toInt()}"
            gb < 10.0 -> String.format(US, "%.2f", gb)
            else -> String.format(US, "%.1f", gb)
        }
    }

    fun formatUnit(gb: Double): String {
        return when {
            gb <= 0 -> "MB"
            gb < 0.001 -> "KB"
            gb < 1.0 -> "MB"
            else -> "GB"
        }
    }
}
