package com.example.usageguard.ui.devices

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.DeviceSummaryBuilder
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.repository.DeviceLinkError
import com.example.usageguard.data.repository.DevicesRepository
import com.example.usageguard.data.repository.PairResult
import com.example.usageguard.data.repository.SyncResult
import com.example.usageguard.data.service.DeviceSyncWorker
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
        buildLocalSummary()
        if (store.link() != null) sync()
    }

    fun setHost(value: String) {
        _state.update { it.copy(hostInput = value, pairError = null) }
    }

    fun setCode(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        _state.update { it.copy(codeInput = digits, pairError = null) }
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
                is PairResult.Failure -> _state.update {
                    it.copy(isPairing = false, pairError = result.reason)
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
                is SyncResult.Failure -> _state.update {
                    it.copy(thisPhone = local, isSyncing = false, syncError = result.reason)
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
