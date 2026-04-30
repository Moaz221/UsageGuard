package com.example.usageguard.utils

object DataSizeFormatter {

    fun format(gb: Double): String {
        return when {
            gb <= 0 -> "0 MB"
            gb < 0.001 -> "${(gb * 1024 * 1024).toInt()} KB"
            gb < 1.0 -> "${(gb * 1024).toInt()} MB"
            gb < 10.0 -> "%.2f GB".format(gb)
            else -> "%.1f GB".format(gb)
        }
    }

    fun formatValue(gb: Double): String {
        return when {
            gb <= 0 -> "0"
            gb < 0.001 -> "${(gb * 1024 * 1024).toInt()}"
            gb < 1.0 -> "${(gb * 1024).toInt()}"
            gb < 10.0 -> "%.2f".format(gb)
            else -> "%.1f".format(gb)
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
