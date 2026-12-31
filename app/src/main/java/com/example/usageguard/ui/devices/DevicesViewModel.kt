package com.example.usageguard.ui.devices

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.DeviceSummaryBuilder
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.repository.DeviceLinkError
import com.example.usageguard.data.repository.DevicesRepository
import com.example.usageguard.data.repository.PairResult
import com.example.usageguard.data.repository.ProbeResult
import com.example.usageguard.data.repository.SyncResult
import com.example.usageguard.data.repository.UsbLinkFinder
import com.example.usageguard.data.service.DeviceSyncWorker
import com.example.usageguard.utils.LanInfo
import com.example.usageguard.utils.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DevicesViewModel(application: Application) : AndroidViewModel(application) {

    private val store = DevicesStore(application)
    private val repository = DevicesRepository()
    private val builder = DeviceSummaryBuilder(application)

    private val _state = MutableStateFlow(
        DevicesState(
            link = store.link(),
            remoteDevices = store.remoteDevices(),
            lastSyncMillis = store.lastSyncMillis(),
            hasUsageAccess = PermissionUtils.hasUsageAccessPermission(application)
        )
    )
    val state: StateFlow<DevicesState> = _state.asStateFlow()

    init {
        refreshNetworkInfo()
        buildLocalSummary()
        if (store.link() != null) sync()
    }

    /** عنوان التليفون على الواي فاي — بيتعرض جنب العنوان عشان المقارنة تبقى سهلة */
    fun refreshNetworkInfo() {
        val app = getApplication<Application>()
        _state.update {
            it.copy(
                isOnWifi = LanInfo.isOnWifi(app),
                localIp = LanInfo.localIpv4(),
                usbTetherIp = UsbLinkFinder.tetherAddress()
            )
        }
    }

    /** الربط بالكابل: بنقرا عنوان التليفون على USB وبندور على اللابتوب في الشبكة */
    fun findOnUsb() {
        if (_state.value.isScanningUsb) return
        val tetherIp = UsbLinkFinder.tetherAddress()
        if (tetherIp == null) {
            _state.update {
                it.copy(
                    usbTetherIp = null,
                    usbFoundHosts = emptyList(),
                    usbScanFinished = true,
                    isScanningUsb = false
                )
            }
            return
        }
        val prefix = UsbLinkFinder.subnetPrefix(tetherIp) ?: return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    usbTetherIp = tetherIp,
                    isScanningUsb = true,
                    usbFoundHosts = emptyList(),
                    usbScanDone = 0,
                    usbScanTotal = 254,
                    usbScanFinished = false
                )
            }
            val found = UsbLinkFinder.scan(prefix, DevicesRepository.DEFAULT_PORT) { done, total ->
                _state.update { it.copy(usbScanDone = done, usbScanTotal = total) }
            }
            _state.update {
                it.copy(
                    isScanningUsb = false,
                    usbFoundHosts = found.sorted(),
                    usbScanFinished = true
                )
            }
        }
    }

    /** «اختبار الاتصال»: GET / وبأي رد يبقى السيرفر موجود */
    fun testConnection() {
        val current = _state.value
        if (current.isProbing) return
        val target = DevicesRepository.normalizeHost(current.hostInput)
        if (target == null) {
            _state.update {
                it.copy(probe = ProbeResult(reachable = false, reason = DeviceLinkError.HOST_UNREACHABLE))
            }
            return
        }
        viewModelScope.launch {
            refreshNetworkInfo()
            _state.update { it.copy(isProbing = true, probe = null) }
            val result = repository.probe(target.first, target.second)
            val enriched = if (result.reachable) result else ProbeResult(
                reachable = false,
                reason = diagnose(result.reason, target.first),
                detail = result.detail
            )
            _state.update { it.copy(isProbing = false, probe = enriched) }
        }
    }

    /**
     * لو الشبكة هي المشكلة بنقولها بالاسم:
     * مش على واي فاي، أو التليفون واللابتوب على شبكتين مختلفتين.
     */
    private fun diagnose(reason: DeviceLinkError?, host: String): DeviceLinkError {
        val app = getApplication<Application>()
        val networkReasons = setOf(
            DeviceLinkError.UNREACHABLE,
            DeviceLinkError.TIMEOUT,
            DeviceLinkError.CONNECTION_REFUSED,
            DeviceLinkError.HOST_UNREACHABLE
        )
        if (reason != null && reason !in networkReasons) return reason
        if (!LanInfo.isOnWifi(app)) return DeviceLinkError.NOT_ON_WIFI
        val local = LanInfo.localIpv4()
        val localSubnet = local?.let { DevicesRepository.subnetOf(it) }
        val hostSubnet = DevicesRepository.subnetOf(host)
        if (localSubnet != null && hostSubnet != null && localSubnet != hostSubnet) {
            return DeviceLinkError.DIFFERENT_SUBNET
        }
        return reason ?: DeviceLinkError.UNREACHABLE
    }

    fun setHost(value: String) {
        _state.update { it.copy(hostInput = value, pairError = null, pairErrorDetail = null, probe = null) }
    }

    fun setCode(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        _state.update { it.copy(codeInput = digits, pairError = null, pairErrorDetail = null) }
    }

    /** ربط جهاز جديد بالكود السداسي */
    fun pair() {
        val current = _state.value
        if (current.isPairing) return
        val target = DevicesRepository.normalizeHost(current.hostInput)
        if (target == null) {
            _state.update { it.copy(pairError = DeviceLinkError.UNREACHABLE) }
            return
        }
        if (current.codeInput.length != 6) {
            _state.update { it.copy(pairError = DeviceLinkError.WRONG_CODE) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isPairing = true, pairError = null) }
            val deviceName = DevicesRepository.deviceName()
            when (val result = repository.pair(target.first, target.second, current.codeInput, deviceName)) {
                is PairResult.Success -> {
                    val link = DevicesStore.Link(
                        host = target.first,
                        port = target.second,
                        token = result.token,
                        deviceId = result.deviceId.ifBlank { "$deviceName|android" },
                        desktopName = result.desktopName
                    )
                    store.saveLink(link)
                    store.setLastPushedSignature(null)
                    _state.update {
                        it.copy(
                            link = link,
                            isPairing = false,
                            hostInput = "",
                            codeInput = "",
                            pairError = null
                        )
                    }
                    DeviceSyncWorker.ensureScheduled(getApplication())
                    sync()
                }
                is PairResult.Failure -> {
                    val reason = diagnose(result.reason, target.first)
                    val local = LanInfo.localIpv4()
                    _state.update {
                        it.copy(
                            isPairing = false,
                            pairError = reason,
                            pairErrorDetail = result.detail,
                            pairErrorLocalIp = local,
                            pairErrorHostIp = target.first,
                            isOnWifi = LanInfo.isOnWifi(getApplication()),
                            localIp = local
                        )
                    }
                }
            }
        }
    }

    /** مزامنة فورية: بنبعت ملخصنا وبنقرا اللي عند اللابتوب */
    fun sync() {
        val link = _state.value.link ?: return
        if (_state.value.isSyncing) return
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true, syncError = null) }
            val local = builder.build()
            if (repository.pushSummary(link, local)) {
                store.setLastPushedSignature(local.contentSignature())
            }
            when (val result = repository.fetchDevices(link)) {
                is SyncResult.Success -> {
                    val now = System.currentTimeMillis()
                    store.saveRemoteDevices(result.devices)
                    store.setLastSync(now)
                    _state.update {
                        it.copy(
                            thisPhone = local,
                            remoteDevices = result.devices,
                            lastSyncMillis = now,
                            isSyncing = false,
                            syncError = null
                        )
                    }
                }
                is SyncResult.Failure -> {
                    val reason = diagnose(result.reason, link.host)
                    _state.update {
                        it.copy(
                            thisPhone = local,
                            isSyncing = false,
                            syncError = reason,
                            syncErrorDetail = result.detail
                        )
                    }
                }
            }
        }
    }

    fun unpair() {
        store.clear()
        DeviceSyncWorker.cancel(getApplication())
        _state.update {
            DevicesState(
                thisPhone = it.thisPhone,
                hasUsageAccess = it.hasUsageAccess
            )
        }
    }

    private fun buildLocalSummary() {
        viewModelScope.launch {
            val local = builder.build()
            _state.update { it.copy(thisPhone = local) }
        }
    }
}
