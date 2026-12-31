package com.example.usageguard.ui.devices

import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary

/**
 * حالة تاب الأجهزة في وضع السيرفر: التليفون بيستقبل، واللابتوب هو اللي بيتصل.
 */
data class DevicesState(
    val serverEnabled: Boolean = false,
    val serverRunning: Boolean = false,
    val serverError: String? = null,
    val code: String = "",
    val codeSecondsLeft: Long = 0L,
    val phoneAddress: String? = null,
    val localIp: String? = null,
    val usbTetherIp: String? = null,
    val isOnWifi: Boolean = true,
    val thisPhone: DeviceSummary? = null,
    val remoteDevices: List<DeviceSummary> = emptyList(),
    val lastSyncMillis: Long = 0L,
    val hasUsageAccess: Boolean = true
) {

    /**
     * الأجهزة اللي بتتعرض: الأجهزة التانية بس (جهازي بيظهر في كل الشاشات التانية)،
     * ومن غير أي تكرار لنفس الـid.
     */
    val devices: List<DeviceSummary>
        get() {
            val ownId = thisPhone?.id
            val seen = LinkedHashSet<String>()
            return remoteDevices.filter { device ->
                val isOwnDevice = !ownId.isNullOrBlank() && device.id == ownId
                !isOwnDevice && seen.add(device.id)
            }
        }

    /** جهاز مربوط لسه مابعتش أي بيانات (وقت أو نت) */
    fun hasNoData(device: DeviceSummary): Boolean =
        device.totalSeconds <= 0L && device.netBytes <= 0L && device.apps.isEmpty()

    /** هل فيه جهاز واحد على الأقل بيبعت نت لكل تطبيق؟ */
    val hasPerAppNetwork: Boolean
        get() = devices.any { it.networkPerApp }

    /** «أكتر حجات بتستهلك نت» على الأجهزة المربوطة بس */
    val topNetApps: List<DeviceAppUsage>
        get() {
            val totals = LinkedHashMap<String, Long>()
            val estimated = HashSet<String>()
            devices.filter { it.networkPerApp }.forEach { device ->
                device.apps.forEach { app ->
                    if (app.bytes > 0L) {
                        totals[app.name] = (totals[app.name] ?: 0L) + app.bytes
                        if (app.estimated || device.estimated) estimated.add(app.name)
                    }
                }
            }
            return totals.entries
                .sortedByDescending { it.value }
                .take(5)
                .map { DeviceAppUsage(name = it.key, bytes = it.value, estimated = it.key in estimated) }
        }
}
