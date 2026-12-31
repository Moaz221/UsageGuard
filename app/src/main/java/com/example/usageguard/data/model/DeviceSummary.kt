package com.example.usageguard.data.model

import org.json.JSONArray
import org.json.JSONObject

/** تطبيق واحد جوه ملخص جهاز: وقته بالثواني ونتّه بالبايت */
data class DeviceAppUsage(
    val name: String,
    val seconds: Long = 0L,
    val bytes: Long = 0L,
    val estimated: Boolean = false
)

/**
 * ملخص جهاز يوم واحد — نفس الشكل اللي اللابتوب بيستقبله ويبعته:
 * {"id":"Pixel 8|android","name":"Pixel 8","platform":"android","day":"2026-12-31",
 *  "totalSeconds":7320,"netBytes":845000000,
 *  "apps":[{"name":"Instagram","seconds":3120,"bytes":410000000}]}
 *
 * [estimated] بيتحط لو الجهاز قال إن أرقامه تقديرية، وبتفضل متعلّمة «تقديري» في الواجهة.
 */
data class DeviceSummary(
    val id: String,
    val name: String,
    val platform: String,
    val day: String,
    val totalSeconds: Long,
    val netBytes: Long,
    val apps: List<DeviceAppUsage> = emptyList(),
    val estimated: Boolean = false,
    /**
     * هل الجهاز ده بيبعت نت لكل تطبيق؟ ويندوز مابيديهاش من غير ETW بمستوى أدمن،
     * فالديسكتوب بيبعت "networkPerApp": false. لو الحقل مش موجود بنفترض true
     * عشان أي نسخة ديسكتوب قديمة تفضل شغالة.
     */
    val networkPerApp: Boolean = true
) {

    val isDesktop: Boolean get() = platform != "android"

    fun toJson(): JSONObject {
        val appsArray = JSONArray()
        apps.forEach { app ->
            appsArray.put(
                JSONObject()
                    .put("name", app.name)
                    .put("seconds", app.seconds)
                    .put("bytes", app.bytes)
                    .put("estimated", app.estimated)
            )
        }
        return JSONObject()
            .put("id", id)
            .put("name", name)
            .put("platform", platform)
            .put("day", day)
            .put("totalSeconds", totalSeconds)
            .put("netBytes", netBytes)
            .put("apps", appsArray)
            .put("estimated", estimated)
            .put("networkPerApp", networkPerApp)
    }

    /** بصمة المحتوى: بنستخدمها عشان مانبعتش نفس الملخص مرتين */
    fun contentSignature(): String = "${id}|$day|$totalSeconds|$netBytes|" +
        apps.joinToString(",") { "${it.name}:${it.seconds}:${it.bytes}:${it.estimated}" } +
        "|perApp:$networkPerApp"

    companion object {

        /** بيقرا أول مفتاح موجود من البدائل — الديسكتوب ممكن يسمي الحقول بشكل مختلف */
        private fun JSONObject.firstLong(vararg keys: String): Long {
            keys.forEach { key -> if (has(key) && !isNull(key)) return optLong(key) }
            return 0L
        }

        private fun JSONObject.firstString(vararg keys: String): String {
            keys.forEach { key ->
                val value = optString(key)
                if (value.isNotBlank()) return value
            }
            return ""
        }

        fun fromJson(json: JSONObject): DeviceSummary? {
            val platform = json.firstString("platform", "os", "type").ifBlank { "android" }
            val id = json.optString("id").ifBlank {
                val name = json.firstString("name", "deviceName", "device")
                if (name.isBlank()) "" else "$name|$platform"
            }
            if (id.isBlank()) return null
            val apps = mutableListOf<DeviceAppUsage>()
            val appsArray = json.optJSONArray("apps")
            if (appsArray != null) {
                for (i in 0 until appsArray.length()) {
                    val app = appsArray.optJSONObject(i) ?: continue
                    val name = app.firstString("name", "appName", "label")
                    if (name.isBlank()) continue
                    apps.add(
                        DeviceAppUsage(
                            name = name,
                            seconds = app.firstLong("seconds", "timeSeconds", "duration", "time"),
                            bytes = app.firstLong("bytes", "netBytes", "totalBytes", "networkBytes"),
                            estimated = app.optBoolean("estimated", false)
                        )
                    )
                }
            }
            return DeviceSummary(
                id = id,
                name = json.firstString("name", "deviceName", "device").ifBlank { id.substringBefore("|") },
                platform = platform,
                day = json.firstString("day", "date"),
                totalSeconds = json.firstLong("totalSeconds", "total_seconds", "seconds", "timeSeconds"),
                netBytes = json.firstLong("netBytes", "net_bytes", "bytes", "networkBytes"),
                apps = apps,
                estimated = json.optBoolean("estimated", false),
                // الحقل الغايب معناه النسخة القديمة اللي كانت بتبعت نت لكل تطبيق
                networkPerApp = if (json.has("networkPerApp")) json.optBoolean("networkPerApp", true) else true
            )
        }

        /**
         * اللابتوب بيرجّع ملخصه هو في شكل جهاز واحد، ولو رجّع أكتر من جهاز
         * ({"devices":[...]}) بنقراها كلها — من غير ما نفترض سيرفر سحابي.
         */
        fun listFromJson(json: JSONObject?): List<DeviceSummary> {
            if (json == null) return emptyList()
            val array = json.optJSONArray("devices")
            if (array != null) {
                val list = mutableListOf<DeviceSummary>()
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.let { fromJson(it) }?.let { list.add(it) }
                }
                return list
            }
            return listOfNotNull(fromJson(json))
        }
    }
}
