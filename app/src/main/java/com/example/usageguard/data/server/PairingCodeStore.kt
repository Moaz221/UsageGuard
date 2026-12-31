package com.example.usageguard.data.server

import android.content.Context
import java.util.Random

/**
 * كود الربط السداسي بيتولد على التليفون، صالح ١٠ دقايق، ولمرة واحدة.
 * بيتغير تلقائيًا لما ينتهي أو بعد نجاح أي ربط.
 */
class PairingCodeStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("device_pairing_code", Context.MODE_PRIVATE)

    private val random = Random(System.nanoTime() xor System.identityHashCode(this).toLong())

    data class Pairing(val code: String, val expiresAt: Long) {
        fun secondsLeft(now: Long = System.currentTimeMillis()): Long =
            ((expiresAt - now) / 1000L).coerceAtLeast(0L)
    }

    enum class VerifyResult { OK, WRONG, EXPIRED }

    companion object {
        const val VALIDITY_MS = 10 * 60 * 1000L
        private const val KEY_CODE = "code"
        private const val KEY_EXPIRES = "expires_at"
    }

    /** الكود الحالي، وبيتولد واحد جديد لو مفيش أو انتهى */
    fun current(now: Long = System.currentTimeMillis()): Pairing {
        val code = prefs.getString(KEY_CODE, null)
        val expiresAt = prefs.getLong(KEY_EXPIRES, 0L)
        if (code.isNullOrBlank() || expiresAt <= now) {
            return regenerate(now)
        }
        return Pairing(code, expiresAt)
    }

    fun regenerate(now: Long = System.currentTimeMillis()): Pairing {
        val code = String.format("%06d", random.nextInt(1_000_000))
        val expiresAt = now + VALIDITY_MS
        prefs.edit().putString(KEY_CODE, code).putLong(KEY_EXPIRES, expiresAt).commit()
        return Pairing(code, expiresAt)
    }

    /** بيتأكد من الكود وبيحرقه لو صح — من غير ما يولد كود جديد قبل المقارنة */
    fun verify(input: String, now: Long = System.currentTimeMillis()): VerifyResult {
        val code = prefs.getString(KEY_CODE, null)
        val expiresAt = prefs.getLong(KEY_EXPIRES, 0L)
        if (code.isNullOrBlank()) return VerifyResult.EXPIRED
        if (expiresAt <= now) return VerifyResult.EXPIRED
        if (input.trim() != code) return VerifyResult.WRONG
        // الكود بيتحرق بعد أول نجاح
        regenerate(now)
        return VerifyResult.OK
    }
}
