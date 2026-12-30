package com.example.usageguard.utils

/**
 * أرقام لاتينية جوه النصوص العربية (مش ٨٥% و٨.٥)
 */
object DigitFormat {
    fun latin(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(
                when (ch) {
                    in '\u0660'..'\u0669' -> ('0' + (ch - '\u0660'))
                    in '\u06F0'..'\u06F9' -> ('0' + (ch - '\u06F0'))
                    else -> ch
                }
            )
        }
        return sb.toString()
    }
}
