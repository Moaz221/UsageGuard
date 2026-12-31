package com.example.usageguard.data

import android.content.Context
import com.example.usageguard.data.model.DeviceSummary
import org.json.JSONArray
import org.json.JSONObject

/**
 * ربط الأجهزة محفوظ محليًا: عنوان اللابتوب + التوكن + رقم الجهاز،
 * وآخر ملخصات وصلت من الأجهزة التانية عشان الشاشة تفضل مليانة من غير نت.
 * مفيش أي حاجة بتطلع من الجهازين — مفيش سيرفر سحابي.
 */
class DevicesStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("devices_link", Context.MODE_PRIVATE)

    data class Link(
        val host: String,
        val port: Int,
        val token: String,
        val deviceId: String,
        val desktopName: String
    )

    fun link(): Link? {
        val host = prefs.getString(KEY_HOST, null)?.takeIf { it.isNotBlank() } ?: return null
        val token = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() } ?: return null
        return Link(
            host = host,
            port = prefs.getInt(KEY_PORT, 47821),
            token = token,
            deviceId = prefs.getString(KEY_DEVICE_ID, "").orEmpty(),
            desktopName = prefs.getString(KEY_DESKTOP, "").orEmpty()
        )
    }

    fun saveLink(link: Link) {
        prefs.edit()
            .putString(KEY_HOST, link.host)
            .putInt(KEY_PORT, link.port)
            .putString(KEY_TOKEN, link.token)
            .putString(KEY_DEVICE_ID, link.deviceId)
            .putString(KEY_DESKTOP, link.desktopName)
            .apply()
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_HOST)
            .remove(KEY_PORT)
            .remove(KEY_TOKEN)
            .remove(KEY_DEVICE_ID)
            .remove(KEY_DESKTOP)
            .remove(KEY_LAST_PUSH)
            .remove(KEY_REMOTE)
            .apply()
    }

    fun lastPushedSignature(): String? = prefs.getString(KEY_LAST_PUSH, null)

    fun setLastPushedSignature(signature: String?) {
        prefs.edit().apply {
            if (signature == null) remove(KEY_LAST_PUSH) else putString(KEY_LAST_PUSH, signature)
        }.apply()
    }

    fun remoteDevices(): List<DeviceSummary> {
        val raw = prefs.getString(KEY_REMOTE, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let { DeviceSummary.fromJson(it) }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveRemoteDevices(devices: List<DeviceSummary>) {
        val array = JSONArray()
        devices.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_REMOTE, array.toString()).apply()
    }

    // ── وضع السيرفر: التليفون بيستقبل، واللابتوب هو اللي بيتصل ──

    fun serverEnabled(): Boolean = prefs.getBoolean(KEY_SERVER_ENABLED, false)

    fun setServerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SERVER_ENABLED, enabled).apply()
    }

    /** توكن لكل جهاز اتربط بينا: id الجهاز → التوكن */
    fun tokens(): Map<String, String> {
        val raw = prefs.getString(KEY_TOKENS, null) ?: return emptyMap()
        return try {
            val json = JSONObject(raw)
            json.keys().asSequence().associateWith { json.optString(it) }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun addToken(deviceId: String, token: String) {
        val json = JSONObject()
        tokens().forEach { (id, value) -> json.put(id, value) }
        json.put(deviceId, token)
        prefs.edit().putString(KEY_TOKENS, json.toString()).commit()
    }

    fun isTokenValid(token: String?): Boolean {
        if (token.isNullOrBlank()) return false
        return tokens().values.any { it == token }
    }

    fun deviceIdForToken(token: String?): String? =
        tokens().entries.firstOrNull { it.value == token }?.key

    /** ملخصات الأجهزة اللي بعتت لنا (id → ملخص) */
    fun postedDevices(): List<DeviceSummary> {
        val raw = prefs.getString(KEY_POSTED, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let { DeviceSummary.fromJson(it) }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun savePostedDevice(summary: DeviceSummary) {
        val current = postedDevices().filter { it.id != summary.id }
        val array = JSONArray()
        (current + summary).forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_POSTED, array.toString()).commit()
    }

    /** فصل كل الأجهزة المربوطة (من غير ما نطفي السيرفر) */
    fun clearServerPairings() {
        prefs.edit()
            .remove(KEY_TOKENS)
            .remove(KEY_POSTED)
            .remove(KEY_LAST_SYNC)
            .apply()
    }

    fun lastSyncMillis(): Long = prefs.getLong(KEY_LAST_SYNC, 0L)

    fun setLastSync(millis: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC, millis).apply()
    }

    private companion object {
        const val KEY_HOST = "host"
        const val KEY_PORT = "port"
        const val KEY_TOKEN = "token"
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_DESKTOP = "desktop_name"
        const val KEY_LAST_PUSH = "last_push"
        const val KEY_REMOTE = "remote"
        const val KEY_LAST_SYNC = "last_sync"
        const val KEY_SERVER_ENABLED = "server_enabled"
        const val KEY_TOKENS = "server_tokens"
        const val KEY_POSTED = "posted_devices"
    }
}
