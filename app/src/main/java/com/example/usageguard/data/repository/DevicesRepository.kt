package com.example.usageguard.data.repository

import android.os.Build
import android.util.Log
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.model.DeviceSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/**
 * كل أسباب فشل الربط — كل سبب ليه رسالة مختلفة في الشاشة
 * عشان المستخدم يعرف يصلح بنفسه بدل «مش لاقي اللابتوب» لكل حاجة.
 */
enum class DeviceLinkError {
    WRONG_CODE,
    UNAUTHORIZED,
    SERVER,
    CONNECTION_REFUSED,
    TIMEOUT,
    HOST_UNREACHABLE,
    CLEARTEXT_BLOCKED,
    MALFORMED,
    NOT_ON_WIFI,
    DIFFERENT_SUBNET,
    UNREACHABLE
}

sealed class PairResult {
    data class Success(
        val token: String,
        val desktopName: String,
        val deviceId: String
    ) : PairResult()

    data class Failure(
        val reason: DeviceLinkError,
        val detail: String? = null,
        val localIp: String? = null,
        val hostIp: String? = null
    ) : PairResult()
}

sealed class SyncResult {
    data class Success(val devices: List<DeviceSummary>) : SyncResult()
    data class Failure(val reason: DeviceLinkError, val detail: String? = null) : SyncResult()
}

/** نتيجة «اختبار الاتصال»: بنضرب GET / وبنشوف السيرفر بيرد ولا لأ */
data class ProbeResult(
    val reachable: Boolean,
    val httpStatus: Int = 0,
    val bodySnippet: String = "",
    val reason: DeviceLinkError? = null,
    val detail: String? = null
)

/**
 * كل الكلام مع اللابتوب على نفس الواي فاي:
 *  POST /pair     كود سداسي → توكن
 *  POST /summary  بنبعت ملخصنا
 *  GET  /summary  بنقرا ملخصات الأجهزة
 * مفيش سيرفر في النص، ومفيش أي بيانات بتخرج برة الشبكة المحلية.
 *
 * كل الاستدعاءات على Dispatchers.IO — مفيش أي طلب على الـmain thread.
 */
class DevicesRepository {

    companion object {
        const val DEFAULT_PORT = 47821
        private const val TAG = "DevicesRepository"
        private const val CONNECT_TIMEOUT_MS = 5000
        private const val READ_TIMEOUT_MS = 6000
        private const val PROBE_CONNECT_TIMEOUT_MS = 3000
        private const val PROBE_READ_TIMEOUT_MS = 3500
        private const val STATUS_UNREACHABLE = -1

        /** اسم الجهاز اللي بيتبعت في الربط */
        fun deviceName(): String {
            val model = Build.MODEL?.trim().orEmpty()
            return if (model.isBlank()) "Android" else model
        }

        /**
         * بيفهم "192.168.1.5" و "192.168.1.5:47821" و "http://192.168.1.5:47821/"
         * وبيرجع (العنوان، البورت) أو null لو المدخل مش عنوان.
         */
        fun normalizeHost(raw: String): Pair<String, Int>? {
            var text = raw.trim()
            if (text.isEmpty()) return null
            text = text.removePrefix("http://").removePrefix("https://")
            text = text.trimEnd('/')
            if (text.isEmpty()) return null

            var port = DEFAULT_PORT
            val colon = text.lastIndexOf(':')
            if (colon > 0) {
                val portText = text.substring(colon + 1)
                val parsed = portText.toIntOrNull()
                if (parsed != null && parsed in 1..65535) {
                    port = parsed
                    text = text.substring(0, colon)
                }
            }
            if (text.isEmpty() || text.contains(' ')) return null
            return text to port
        }

        /** أول تلات أوكتيتات: 192.168.1.7 → 192.168.1 */
        fun subnetOf(ip: String): String? {
            val parts = ip.trim().split('.')
            if (parts.size != 4) return null
            if (parts.any { it.toIntOrNull() == null }) return null
            return parts.take(3).joinToString(".")
        }
    }

    private data class HttpResult(
        val status: Int,
        val body: String,
        val failure: DeviceLinkError? = null,
        val detail: String? = null
    ) {
        val json: JSONObject? get() = try {
            if (body.isBlank()) null else JSONObject(body)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun pair(
        host: String,
        port: Int,
        code: String,
        deviceName: String = DevicesRepository.deviceName(),
        platform: String = "android"
    ): PairResult = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("code", code)
            .put("name", deviceName)
            .put("platform", platform)
        val response = request("http://$host:$port/pair", "POST", null, body.toString())

        if (response.failure != null) {
            return@withContext PairResult.Failure(response.failure, response.detail)
        }
        when (response.status) {
            200 -> {
                val json = response.json
                val token = json?.optString("token").orEmpty()
                if (json?.optBoolean("ok") == true && token.isNotBlank()) {
                    PairResult.Success(
                        token = token,
                        desktopName = json.optString("desktop"),
                        deviceId = json.optString("deviceId")
                    )
                } else {
                    PairResult.Failure(DeviceLinkError.MALFORMED, snippet(response.body, response.status))
                }
            }
            403 -> PairResult.Failure(DeviceLinkError.WRONG_CODE)
            401 -> PairResult.Failure(DeviceLinkError.UNAUTHORIZED)
            else -> PairResult.Failure(
                DeviceLinkError.SERVER,
                "HTTP ${response.status} ${snippet(response.body, response.status)}".trim()
            )
        }
    }

    suspend fun pushSummary(link: DevicesStore.Link, summary: DeviceSummary): Boolean =
        withContext(Dispatchers.IO) {
            val response = request(
                url = "http://${link.host}:${link.port}/summary",
                method = "POST",
                token = link.token,
                body = summary.toJson().toString()
            )
            response.status == 200 && response.failure == null
        }

    suspend fun fetchDevices(link: DevicesStore.Link): SyncResult = withContext(Dispatchers.IO) {
        val response = request(
            url = "http://${link.host}:${link.port}/summary",
            method = "GET",
            token = link.token,
            body = null
        )
        if (response.failure != null) {
            return@withContext SyncResult.Failure(response.failure, response.detail)
        }
        when (response.status) {
            200 -> {
                val devices = DeviceSummary.listFromJson(response.json)
                if (devices.isEmpty()) {
                    SyncResult.Failure(DeviceLinkError.MALFORMED, snippet(response.body, response.status))
                } else {
                    SyncResult.Success(devices)
                }
            }
            401 -> SyncResult.Failure(DeviceLinkError.UNAUTHORIZED)
            else -> SyncResult.Failure(
                DeviceLinkError.SERVER,
                "HTTP ${response.status} ${snippet(response.body, response.status)}".trim()
            )
        }
    }

    /**
     * اختبار الاتصال: GET / وبأي رد HTTP (حتى 404) يبقى السيرفر موجود على الشبكة.
     */
    suspend fun probe(host: String, port: Int): ProbeResult = withContext(Dispatchers.IO) {
        val response = request(
            url = "http://$host:$port/",
            method = "GET",
            token = null,
            body = null,
            connectTimeoutMs = PROBE_CONNECT_TIMEOUT_MS,
            readTimeoutMs = PROBE_READ_TIMEOUT_MS
        )
        if (response.failure != null) {
            ProbeResult(reachable = false, reason = response.failure, detail = response.detail)
        } else {
            ProbeResult(
                reachable = true,
                httpStatus = response.status,
                bodySnippet = snippet(response.body, response.status)
            )
        }
    }

    private fun snippet(body: String, status: Int): String {
        val text = body.replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty()) return ""
        return if (text.length > 80) text.take(80) + "…" else text
    }

    private fun request(
        url: String,
        method: String,
        token: String?,
        body: String?,
        connectTimeoutMs: Int = CONNECT_TIMEOUT_MS,
        readTimeoutMs: Int = READ_TIMEOUT_MS
    ): HttpResult {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/json")
                if (token != null) setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            if (body != null) {
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResult(status, text)
        } catch (e: Exception) {
            val reason = classify(e)
            Log.w(TAG, "request to $url failed: ${e.javaClass.simpleName}: ${e.message}")
            HttpResult(
                status = STATUS_UNREACHABLE,
                body = "",
                failure = reason,
                detail = "${e.javaClass.simpleName}: ${e.message.orEmpty().take(90)}".trim()
            )
        } finally {
            connection?.disconnect()
        }
    }

    /** كل استثناء وليه سبب مفهوم بدل ما كل حاجة تبقى «مش لاقي اللابتوب» */
    private fun classify(e: Exception): DeviceLinkError {
        val message = e.message.orEmpty()
        return when {
            e is SocketTimeoutException -> DeviceLinkError.TIMEOUT
            e is ConnectException -> DeviceLinkError.CONNECTION_REFUSED
            e is UnknownHostException || e is NoRouteToHostException -> DeviceLinkError.HOST_UNREACHABLE
            message.contains("Cleartext", ignoreCase = true) -> DeviceLinkError.CLEARTEXT_BLOCKED
            message.contains("refused", ignoreCase = true) -> DeviceLinkError.CONNECTION_REFUSED
            message.contains("EHOSTUNREACH", ignoreCase = true) ||
                message.contains("ENETUNREACH", ignoreCase = true) ||
                message.contains("No route", ignoreCase = true) -> DeviceLinkError.HOST_UNREACHABLE
            message.contains("timed out", ignoreCase = true) ||
                message.contains("timeout", ignoreCase = true) -> DeviceLinkError.TIMEOUT
            e is IOException -> DeviceLinkError.UNREACHABLE
            else -> DeviceLinkError.UNREACHABLE
        }
    }
}
