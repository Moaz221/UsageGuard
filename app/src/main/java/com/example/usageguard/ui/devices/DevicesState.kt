package com.example.usageguard.ui.devices

import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.data.repository.DeviceLinkError
import com.example.usageguard.data.repository.ProbeResult

data class DevicesState(
    val link: DevicesStore.Link? = null,
    val thisPhone: DeviceSummary? = null,
    val remoteDevices: List<DeviceSummary> = emptyList(),
    val hostInput: String = "",
    val codeInput: String = "",
    val isPairing: Boolean = false,
    val isSyncing: Boolean = false,
    val pairError: DeviceLinkError? = null,
    val pairErrorDetail: String? = null,
    val pairErrorLocalIp: String? = null,
    val pairErrorHostIp: String? = null,
    val syncError: DeviceLinkError? = null,
    val syncErrorDetail: String? = null,
    val lastSyncMillis: Long = 0L,
    val hasUsageAccess: Boolean = true,
    val isProbing: Boolean = false,
    val probe: ProbeResult? = null,
    val localIp: String? = null,
    val isOnWifi: Boolean = true,
    val usbTetherIp: String? = null,
    val isScanningUsb: Boolean = false,
    val usbScanDone: Int = 0,
    val usbScanTotal: Int = 0,
    val usbFoundHosts: List<String> = emptyList(),
    val usbScanFinished: Boolean = false
) {

    /**
     * الأجهزة اللي بتتعرض: الأجهزة التانية بس.
     * - جهازي مستبعد (كل الشاشات التانية بتعرضه)
     * - وأي تكرار لنفس الـid بيتشال (اللابتوب بيرجّع كارت التليفون نفسه ضمن قايمته)
     */
    val devices: List<DeviceSummary>
        get() {
            val ownId = thisPhone?.id ?: link?.deviceId
            val seen = LinkedHashSet<String>()
            return remoteDevices.filter { device ->
                val isOwnDevice = !ownId.isNullOrBlank() && device.id == ownId
                !isOwnDevice && seen.add(device.id)
            }
        }

    /** جهاز مربوط لسه مابعتش أي بيانات (وقت أو نت) */
    fun hasNoData(device: DeviceSummary): Boolean =
        device.totalSeconds <= 0L && device.netBytes <= 0L && device.apps.isEmpty()

    /** «أكتر حجات بتستهلك نت»: مجموع النت لكل تطبيق على كل الأجهزة */
    val topNetApps: List<DeviceAppUsage>
        get() {
            val totals = LinkedHashMap<String, Long>()
            val estimated = HashSet<String>()
            devices.forEach { device ->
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
                .map {
                    DeviceAppUsage(
                        name = it.key,
                        bytes = it.value,
                        estimated = it.key in estimated
                    )
                }
        }
}
