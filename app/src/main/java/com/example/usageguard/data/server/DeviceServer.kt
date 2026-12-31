package com.example.usageguard.data.server

import android.content.Context
import android.util.Log
import com.example.usageguard.data.DeviceSummaryBuilder
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.data.repository.DevicesRepository
import com.example.usageguard.utils.LanInfo
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import java.util.Random
import java.util.concurrent.atomic.AtomicLong

/**
 * التليفون هو السيرفر: بيستقبل اتصال اللابتوب (outbound من اللابتوب،
 * فمفيش قاعدة فايروول ولا استثناء أنتي فيرس)، وبيجاوب على طلب الاكتشاف
 * اللي اللابتوب بيبعته على UDP 47822 بردّ unicast على نفس الاتصال.
 */
class DeviceServer(private val context: Context) : DeviceHttpServer.Handler {

    companion object {
        const val PROTOCOL_VERSION = 2
        const val APP_ID = "endure-flow"
        private const val TAG = "DeviceServer"
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_MS = 60_000L
        private const val OWN_SUMMARY_CACHE_MS = 20_000L
    }

    private val store = DevicesStore(context)
    private val codeStore = PairingCodeStore(context)
    private val random = Random(System.nanoTime() xor System.identityHashCode(this).toLong())

    private val failedAttempts = AtomicLong(0)
    private val lockedUntil = AtomicLong(0)

    @Volatile
    private var cachedOwn: DeviceSummary? = null
    @Volatile
    private var cachedOwnAt: Long = 0L

    // ─────────────── المسارات ───────────────

    override fun ping(): DeviceHttpServer.Response = DeviceHttpServer.Response(
        200,
        JSONObject()
            .put("ok", true)
            .put("app", APP_ID)
            .put("protocol", PROTOCOL_VERSION)
            .put("device", DevicesRepository.deviceName())
            .put("port", DeviceHttpServer.DEFAULT_PORT)
            .put("ip", LanInfo.localIpv4().orEmpty())
            .toString()
    )

    override fun pair(body: String): DeviceHttpServer.Response {
        val now = System.currentTimeMillis()

        if (now < lockedUntil.get()) {
            return error(429, "too many attempts")
        }

        val json = try {
            JSONObject(body)
        } catch (e: Exception) {
            return error(400, "bad-json")
        }
        val code = json.opt("code")?.toString()?.trim().orEmpty()
        if (code.isBlank()) return error(400, "bad-json")

        return when (codeStore.verify(code, now)) {
            PairingCodeStore.VerifyResult.OK -> {
                failedAttempts.set(0)
                val deviceName = json.optString("name").ifBlank { "اللابتوب" }
                val platform = json.optString("platform").ifBlank { "windows" }
                val deviceId = json.optString("id").ifBlank { "$deviceName|$platform" }
                val token = newToken()
                store.addToken(deviceId, token)
                DeviceHttpServer.Response(
                    200,
                    JSONObject()
                        .put("ok", true)
                        .put("token", token)
                        .put("deviceId", "$deviceId")
                        .put("phone", DevicesRepository.deviceName())
                        .put("protocol", PROTOCOL_VERSION)
                        .toString()
                )
            }

            PairingCodeStore.VerifyResult.EXPIRED -> error(410, "code expired")

            PairingCodeStore.VerifyResult.WRONG -> {
                val attempts = failedAttempts.incrementAndGet()
                if (attempts >= MAX_FAILED_ATTEMPTS) {
                    lockedUntil.set(now + LOCKOUT_MS)
                    failedAttempts.set(0)
                    error(429, "too many attempts")
                } else {
                    error(403, "wrong code")
                }
            }
        }
    }

    override fun summary(token: String?, body: String): DeviceHttpServer.Response {
        if (!store.isTokenValid(token)) return error(401, "auth")

        val summary = try {
            DeviceSummary.fromJson(JSONObject(body))
        } catch (e: Exception) {
            null
        } ?: return error(400, "bad-json")

        store.savePostedDevice(summary)
        store.setLastSync(System.currentTimeMillis())
        Log.d(TAG, "summary from ${summary.name}: ${summary.totalSeconds}s / ${summary.netBytes}B")
        return DeviceHttpServer.Response(200, """{"ok":true}""")
    }

    /** GET /summary: ملخص التليفون الأول وبعده كل جهاز بعت لنا */
    override fun devices(token: String?): DeviceHttpServer.Response {
        if (!store.isTokenValid(token)) return error(401, "auth")

        val own = ownSummary()
        val others = store.postedDevices().filter { it.id != own.id }
        val array = org.json.JSONArray()
        array.put(own.toJson())
        others.forEach { array.put(it.toJson()) }

        return DeviceHttpServer.Response(
            200,
            JSONObject()
                .put("ok", true)
                .put("protocol", PROTOCOL_VERSION)
                .put("devices", array)
                .toString()
        )
    }

    // ─────────────── اكتشاف: رد على طلب اللابتوب ───────────────

    /** رد الاكتشاف: نفس المحتوى اللي في /ping */
    fun discoveryReply(): String = ping().body

    fun ownSummary(): DeviceSummary {
        val now = System.currentTimeMillis()
        val cached = cachedOwn
        if (cached != null && now - cachedOwnAt < OWN_SUMMARY_CACHE_MS) return cached
        val fresh = try {
            runBlocking { DeviceSummaryBuilder(context).build() }
        } catch (e: Exception) {
            Log.w(TAG, "own summary failed: ${e.message}")
            cached ?: DeviceSummary(
                id = "${DevicesRepository.deviceName()}|android",
                name = DevicesRepository.deviceName(),
                platform = "android",
                day = "",
                totalSeconds = 0,
                netBytes = 0
            )
        }
        cachedOwn = fresh
        cachedOwnAt = now
        return fresh
    }

    private fun newToken(): String {
        val bytes = ByteArray(24)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun error(status: Int, message: String) = DeviceHttpServer.Response(
        status,
        JSONObject().put("ok", false).put("error", message).toString()
    )
}
