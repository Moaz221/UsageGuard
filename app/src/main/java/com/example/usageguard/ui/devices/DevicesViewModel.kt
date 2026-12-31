package com.example.usageguard.ui.devices

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.DeviceSummaryBuilder
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.server.DeviceHttpServer
import com.example.usageguard.data.server.DeviceServerService
import com.example.usageguard.data.server.PairingCodeStore
import com.example.usageguard.data.server.UdpDiscoveryResponder
import com.example.usageguard.data.repository.UsbLinkFinder
import com.example.usageguard.utils.LanInfo
import com.example.usageguard.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * تاب الأجهزة في وضع السيرفر: التليفون بيولّد الكود ويعرض عنوانه،
 * واللابتوب هو اللي بيتصل. كل التحديث هنا محلي — مفيش اتصال خارجي.
 */
class DevicesViewModel(application: Application) : AndroidViewModel(application) {

    private val store = DevicesStore(application)
    private val codeStore = PairingCodeStore(application)
    private val builder = DeviceSummaryBuilder(application)

    private val _state = MutableStateFlow(
        DevicesState(
            serverEnabled = store.serverEnabled(),
            serverRunning = store.serverEnabled(),
            remoteDevices = store.postedDevices(),
            lastSyncMillis = store.lastSyncMillis(),
            hasUsageAccess = PermissionUtils.hasUsageAccessPermission(application)
        )
    )
    val state: StateFlow<DevicesState> = _state.asStateFlow()

    init {
        refresh()
        if (store.serverEnabled()) DeviceServerService.start(getApplication())
        tickCode()
    }

    /**
     * بيقرا حالة الشبكة والكود والأجهزة اللي بعتت.
     * القراءة دي بتلف على إنترفيسات الشبكة وبتبحث عن كابل USB، فبتمشي على IO
     * مش على خيط الواجهة — أي شغل تقيل هنا بيجمّد كل الزراير في الشاشة.
     */
    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) { doRefresh() }
    }

    private fun doRefresh() {
        val app = getApplication<Application>()
        val pairing = codeStore.current()
        val ip = LanInfo.localIpv4()
        val usb = UsbLinkFinder.tetherAddress()
        val port = DeviceHttpServer.DEFAULT_PORT
        _state.update {
            it.copy(
                serverEnabled = store.serverEnabled(),
                serverRunning = store.serverEnabled(),
                code = pairing.code,
                codeSecondsLeft = pairing.secondsLeft(),
                phoneAddress = (usb ?: ip)?.let { address -> "$address:$port" },
                localIp = ip,
                usbTetherIp = usb,
                isOnWifi = LanInfo.isOnWifi(app),
                remoteDevices = store.postedDevices(),
                lastSyncMillis = store.lastSyncMillis(),
                hasUsageAccess = PermissionUtils.hasUsageAccessPermission(app)
            )
        }
        buildLocalSummary()
    }

    /** الكود بيتجدد لوحده لما ينتهي، والعداد بيتحرك كل ثانية */
    private fun tickCode() {
        viewModelScope.launch {
            while (true) {
                val pairing = codeStore.current()
                _state.update {
                    it.copy(
                        code = pairing.code,
                        codeSecondsLeft = pairing.secondsLeft(),
                        serverRunning = store.serverEnabled(),
                        remoteDevices = store.postedDevices(),
                        lastSyncMillis = store.lastSyncMillis()
                    )
                }
                delay(1000L)
            }
        }
    }

    fun setServerEnabled(enabled: Boolean) {
        store.setServerEnabled(enabled)
        val app = getApplication<Application>()
        if (enabled) {
            DeviceServerService.start(app)
            codeStore.regenerate()
        } else {
            DeviceServerService.stop(app)
        }
        refresh()
    }

    /** كود جديد بطلب المستخدم */
    fun newCode() {
        codeStore.regenerate()
        refresh()
    }

    /** تحديث فوري لقايمة الأجهزة من التخزين */
    fun syncNow() {
        refresh()
    }

    fun unpairAll() {
        val app = getApplication<Application>()
        store.clearServerPairings()
        refresh()
        if (store.serverEnabled()) DeviceServerService.start(app)
    }

    private fun buildLocalSummary() {
        viewModelScope.launch {
            val local = runCatching { builder.build() }.getOrNull()
            if (local != null) _state.update { it.copy(thisPhone = local) }
        }
    }
}
