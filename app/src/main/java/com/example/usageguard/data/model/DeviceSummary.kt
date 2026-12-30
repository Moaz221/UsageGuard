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
    val estimated: Boolean = false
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
    }

    /** بصمة المحتوى: بنستخدمها عشان مانبعتش نفس الملخص مرتين */
    fun contentSignature(): String = "${id}|$day|$totalSeconds|$netBytes|" +
        apps.joinToString(",") { "${it.name}:${it.seconds}:${it.bytes}:${it.estimated}" }

    companion object {

        fun fromJson(json: JSONObject): DeviceSummary? {
            val id = json.optString("id").ifBlank {
                val name = json.optString("name")
                if (name.isBlank()) "" else "$name|${json.optString("platform", "android")}"
            }
            if (id.isBlank()) return null
            val apps = mutableListOf<DeviceAppUsage>()
            val appsArray = json.optJSONArray("apps")
            if (appsArray != null) {
                for (i in 0 until appsArray.length()) {
                    val app = appsArray.optJSONObject(i) ?: continue
                    val name = app.optString("name")
                    if (name.isBlank()) continue
                    apps.add(
                        DeviceAppUsage(
                            name = name,
                            seconds = app.optLong("seconds"),
                            bytes = app.optLong("bytes"),
                            estimated = app.optBoolean("estimated", false)
                        )
                    )
                }
            }
            return DeviceSummary(
                id = id,
                name = json.optString("name").ifBlank { id.substringBefore("|") },
                platform = json.optString("platform", "android").ifBlank { "android" },
                day = json.optString("day"),
                totalSeconds = json.optLong("totalSeconds"),
                netBytes = json.optLong("netBytes"),
                apps = apps,
                estimated = json.optBoolean("estimated", false)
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
