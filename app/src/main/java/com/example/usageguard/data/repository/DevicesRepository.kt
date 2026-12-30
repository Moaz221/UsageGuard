package com.example.usageguard.data.repository

import android.os.Build
import android.util.Log
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.model.DeviceSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** أخطاء الربط والمزامنة — الشاشة هي اللي بتحولها لكلام عربي */
enum class DeviceLinkError { WRONG_CODE, UNREACHABLE, UNAUTHORIZED, SERVER }

sealed class PairResult {
    data class Success(
        val token: String,
        val desktopName: String,
        val deviceId: String
    ) : PairResult()

    data class Failure(val reason: DeviceLinkError) : PairResult()
}

sealed class SyncResult {
    data class Success(val devices: List<DeviceSummary>) : SyncResult()
    data class Failure(val reason: DeviceLinkError) : SyncResult()
}

/**
 * كل الكلام مع اللابتوب على نفس الواي فاي:
 *  POST /pair     كود سداسي → توكن
 *  POST /summary  بنبعت ملخصنا
 *  GET  /summary  بنقرا ملخص اللابتوب
 * مفيش سيرفر في النص، ومفيش أي بيانات بتخرج برة الشبكة المحلية.
 */
class DevicesRepository {

    companion object {
        const val DEFAULT_PORT = 47821
        private const val STATUS_UNREACHABLE = -1
        private const val TAG = "DevicesRepository"
        private const val CONNECT_TIMEOUT_MS = 4000
        private const val READ_TIMEOUT_MS = 6000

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
    }

    private data class HttpResult(val status: Int, val body: String) {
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
                    PairResult.Failure(DeviceLinkError.SERVER)
                }
            }
            403 -> PairResult.Failure(DeviceLinkError.WRONG_CODE)
            401 -> PairResult.Failure(DeviceLinkError.UNAUTHORIZED)
            STATUS_UNREACHABLE -> PairResult.Failure(DeviceLinkError.UNREACHABLE)
            else -> PairResult.Failure(DeviceLinkError.SERVER)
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
            response.status == 200
        }

    suspend fun fetchDevices(link: DevicesStore.Link): SyncResult = withContext(Dispatchers.IO) {
        val response = request(
            url = "http://${link.host}:${link.port}/summary",
            method = "GET",
            token = link.token,
            body = null
        )
        when (response.status) {
            200 -> {
                val devices = DeviceSummary.listFromJson(response.json)
                if (devices.isEmpty()) SyncResult.Failure(DeviceLinkError.SERVER)
                else SyncResult.Success(devices)
            }
            401 -> SyncResult.Failure(DeviceLinkError.UNAUTHORIZED)
            STATUS_UNREACHABLE -> SyncResult.Failure(DeviceLinkError.UNREACHABLE)
            else -> SyncResult.Failure(DeviceLinkError.SERVER)
        }
    }

    private fun request(
        url: String,
        method: String,
        token: String?,
        body: String?
    ): HttpResult {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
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
            // اللابتوب مش موجود / الشبكة قافلة / العنوان غلط
            Log.w(TAG, "request to $url failed: ${e.javaClass.simpleName}")
            HttpResult(STATUS_UNREACHABLE, "")
        } finally {
            connection?.disconnect()
        }
    }
}
