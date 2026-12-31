package com.example.usageguard.ui.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.R
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.data.repository.DeviceLinkError
import com.example.usageguard.data.repository.DevicesRepository
import com.example.usageguard.data.repository.ProbeResult
import com.example.usageguard.ui.design.UgBar
import com.example.usageguard.ui.design.UgButton
import com.example.usageguard.ui.design.UgCard
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgGap
import com.example.usageguard.ui.design.UgInnerCard
import com.example.usageguard.ui.design.UgRadius
import com.example.usageguard.ui.design.UgScreenHeader
import com.example.usageguard.ui.design.UgSectionTitle
import com.example.usageguard.ui.design.UgSoftChip
import com.example.usageguard.ui.design.UgSpace
import com.example.usageguard.ui.design.UgType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * تاب «الأجهزة»: الجهاز ده + أي جهاز تاني مربوط باللابتوب، كل واحد بكارت
 * فيه وقته ونته وأعلى تطبيقاته وآخر تحديث، وتحته «أكتر حجات بتستهلك نت».
 */
@Composable
fun DevicesScreen(
    viewModel: DevicesViewModel,
    previewState: DevicesState? = null,
    onOpenUsageAccess: () -> Unit = {}
) {
    val live by viewModel.state.collectAsState()
    val state = previewState ?: live

    DevicesContent(
        state = state,
        onHostChange = viewModel::setHost,
        onCodeChange = viewModel::setCode,
        onPair = viewModel::pair,
        onTestConnection = viewModel::testConnection,
        onFindOnUsb = viewModel::findOnUsb,
        onSync = viewModel::sync,
        onUnpair = viewModel::unpair,
        onOpenUsageAccess = onOpenUsageAccess
    )
}

@Composable
fun DevicesContent(
    state: DevicesState,
    onHostChange: (String) -> Unit = {},
    onCodeChange: (String) -> Unit = {},
    onPair: () -> Unit = {},
    onTestConnection: () -> Unit = {},
    onFindOnUsb: () -> Unit = {},
    onSync: () -> Unit = {},
    onUnpair: () -> Unit = {},
    onOpenUsageAccess: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = UgSpace.screen)
    ) {
        Spacer(Modifier.height(10.dp))

        UgScreenHeader(
            title = stringResource(R.string.devices_title),
            subtitle = stringResource(R.string.devices_subtitle),
            trailing = {
                if (state.link != null) SyncButton(isSyncing = state.isSyncing, onClick = onSync)
            }
        )

        UgGap(12.dp)

        if (!state.hasUsageAccess) {
            UsageAccessRow(onClick = onOpenUsageAccess)
            UgGap(10.dp)
        }

        if (state.link == null) {
            PairCard(
                hostInput = state.hostInput,
                codeInput = state.codeInput,
                isPairing = state.isPairing,
                isProbing = state.isProbing,
                error = state.pairError,
                errorDetail = state.pairErrorDetail,
                errorLocalIp = state.pairErrorLocalIp,
                errorHostIp = state.pairErrorHostIp,
                probe = state.probe,
                localIp = state.localIp,
                isOnWifi = state.isOnWifi,
                usbTetherIp = state.usbTetherIp,
                isScanningUsb = state.isScanningUsb,
                usbScanDone = state.usbScanDone,
                usbScanTotal = state.usbScanTotal,
                usbFoundHosts = state.usbFoundHosts,
                usbScanFinished = state.usbScanFinished,
                onHostChange = onHostChange,
                onCodeChange = onCodeChange,
                onPair = onPair,
                onTestConnection = onTestConnection,
                onFindOnUsb = onFindOnUsb
            )
        } else {
            if (state.devices.isEmpty()) {
                UgCard {
                    Text(stringResource(R.string.devices_only_others_title), style = UgType.bodyStrong)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.devices_only_others_empty), style = UgType.caption)
                }
                UgGap(10.dp)
            } else {
                state.devices.forEach { device ->
                    DeviceCard(
                        device = device,
                        lastSyncMillis = state.lastSyncMillis,
                        hasNoData = state.hasNoData(device)
                    )
                    UgGap(10.dp)
                }
            }

            TopNetCard(apps = state.topNetApps)
            UgGap(10.dp)

            LinkFooter(
                desktopName = state.link.desktopName,
                lastSyncMillis = state.lastSyncMillis,
                syncError = state.syncError,
                onSync = onSync,
                onUnpair = onUnpair
            )
        }

        Spacer(Modifier.height(120.dp))
    }
}

// ───────────────────────── الربط ─────────────────────────

@Composable
private fun PairCard(
    hostInput: String,
    codeInput: String,
    isPairing: Boolean,
    isProbing: Boolean,
    error: DeviceLinkError?,
    errorDetail: String?,
    errorLocalIp: String?,
    errorHostIp: String?,
    probe: ProbeResult?,
    localIp: String?,
    isOnWifi: Boolean,
    usbTetherIp: String?,
    isScanningUsb: Boolean,
    usbScanDone: Int,
    usbScanTotal: Int,
    usbFoundHosts: List<String>,
    usbScanFinished: Boolean,
    onHostChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onPair: () -> Unit,
    onTestConnection: () -> Unit,
    onFindOnUsb: () -> Unit
) {
    UgCard {
        UgSectionTitle(stringResource(R.string.devices_pair_title))
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.devices_pair_hint), style = UgType.label)
        Spacer(Modifier.height(12.dp))

        // ── الربط بالكابل: التطبيق بيلاقي عنوان اللابتوب لوحده ──
        Text(stringResource(R.string.devices_usb_title), style = UgType.bodyStrong)
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (usbTetherIp != null) {
                stringResource(R.string.devices_usb_connected, ltr(usbTetherIp))
            } else {
                stringResource(R.string.devices_usb_not_connected)
            },
            style = UgType.caption.copy(
                color = if (usbTetherIp != null) UgColors.Green else UgColors.TextMuted
            )
        )
        Spacer(Modifier.height(6.dp))
        UgButton(
            text = if (isScanningUsb) {
                stringResource(R.string.devices_usb_scanning, usbScanDone, usbScanTotal)
            } else {
                stringResource(R.string.devices_usb_find)
            },
            onClick = onFindOnUsb,
            primary = false,
            enabled = !isScanningUsb,
            modifier = Modifier.fillMaxWidth()
        )

        if (usbFoundHosts.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.devices_usb_found, usbFoundHosts.size),
                style = UgType.caption.copy(color = UgColors.Green)
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                usbFoundHosts.take(4).forEach { address ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(UgRadius.chip))
                            .background(UgColors.GoldSoft)
                            .border(1.dp, UgColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(UgRadius.chip))
                            .clickable { onHostChange(address) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = ltr(address),
                            style = UgType.label.copy(color = UgColors.Gold, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        } else if (usbScanFinished && !isScanningUsb) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.devices_usb_none),
                style = UgType.caption.copy(color = UgColors.Amber)
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.devices_usb_advanced), style = UgType.caption)

        Spacer(Modifier.height(12.dp))

        // عنوان اللابتوب لاتيني (أرقام ونقط) فبنعرضه LTR جوه واجهة عربية
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = hostInput,
                onValueChange = onHostChange,
                label = { Text(stringResource(R.string.devices_host_label), style = UgType.label) },
                placeholder = { Text(stringResource(R.string.devices_host_placeholder), style = UgType.label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next
                ),
                textStyle = UgType.body.copy(color = UgColors.Text),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(UgRadius.inner),
                colors = fieldColors()
            )
        }

        // عنوان التليفون + مقارنة لحظية بشبكة اللابتوب: أسرع طريقة يكشف بيها مشكلة الشبكة
        Spacer(Modifier.height(4.dp))
        val hostIp = DevicesRepository.normalizeHost(hostInput)?.first
        val hostSubnet = hostIp?.let { DevicesRepository.subnetOf(it) }
        // التليفون ممكن يكون على شبكتين: الواي فاي وشبكة الكابل — بنقارن بأقرب واحدة
        val localSubnets = listOfNotNull(localIp, usbTetherIp).mapNotNull { DevicesRepository.subnetOf(it) }
        val sameSubnet = hostSubnet != null && localSubnets.contains(hostSubnet)
        val differentSubnet = hostSubnet != null && localSubnets.isNotEmpty() && !sameSubnet
        Text(
            text = when {
                !isOnWifi -> stringResource(R.string.devices_phone_not_on_wifi)
                differentSubnet -> stringResource(
                    R.string.devices_error_different_subnet,
                    ltr(localIp ?: "?"),
                    ltr(hostIp ?: "?")
                )
                localIp == null -> stringResource(R.string.devices_phone_on_wifi)
                else -> stringResource(R.string.devices_phone_on, ltr(localIp))
            },
            style = UgType.caption.copy(
                color = when {
                    !isOnWifi || differentSubnet -> UgColors.Amber
                    sameSubnet -> UgColors.Green
                    else -> UgColors.TextMuted
                }
            )
        )
        if (sameSubnet) {
            Text(
                text = stringResource(R.string.devices_same_network),
                style = UgType.caption.copy(color = UgColors.TextMuted)
            )
        }

        Spacer(Modifier.height(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = codeInput,
                onValueChange = onCodeChange,
                label = { Text(stringResource(R.string.devices_code_label), style = UgType.label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                textStyle = UgType.body.copy(color = UgColors.Text),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(UgRadius.inner),
                colors = fieldColors()
            )
        }

        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = linkErrorText(error, errorLocalIp, errorHostIp),
                style = UgType.label.copy(color = UgColors.Red, fontWeight = FontWeight.Bold)
            )
            if (!errorDetail.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.devices_error_detail, ltr(errorDetail)),
                    style = UgType.caption
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UgButton(
                text = if (isPairing) stringResource(R.string.devices_pairing)
                else stringResource(R.string.devices_pair_button),
                onClick = onPair,
                enabled = !isPairing,
                modifier = Modifier.weight(1f)
            )
            UgButton(
                text = if (isProbing) stringResource(R.string.devices_probe_running)
                else stringResource(R.string.devices_probe_button),
                onClick = onTestConnection,
                primary = false,
                enabled = !isProbing,
                modifier = Modifier.weight(1f)
            )
        }

        // لو اختبار الاتصال فشل بنفس سبب فشل الربط، مش بنكرر نفس السطر الأحمر
        val repeatOfPairError = error != null && probe != null && !probe.reachable && probe.reason == error
        if (probe != null && !repeatOfPairError) {
            Spacer(Modifier.height(8.dp))
            if (probe.reachable) {
                Text(
                    text = stringResource(R.string.devices_probe_ok, ltr("${probe.httpStatus}")),
                    style = UgType.label.copy(color = UgColors.Green, fontWeight = FontWeight.Bold)
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.devices_probe_fail,
                        linkErrorText(probe.reason ?: DeviceLinkError.UNREACHABLE, null, hostInput)
                    ),
                    style = UgType.label.copy(color = UgColors.Red, fontWeight = FontWeight.Bold)
                )
                if (!probe.detail.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.devices_error_detail, ltr(probe.detail)),
                        style = UgType.caption
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.devices_local_only), style = UgType.caption)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = UgColors.Gold,
    unfocusedBorderColor = UgColors.Line,
    focusedTextColor = UgColors.Text,
    unfocusedTextColor = UgColors.Text,
    focusedLabelColor = UgColors.Gold,
    unfocusedLabelColor = UgColors.TextDim,
    cursorColor = UgColors.Gold,
    focusedPlaceholderColor = UgColors.TextMuted,
    unfocusedPlaceholderColor = UgColors.TextMuted
)

// ───────────────────────── كارت الجهاز ─────────────────────────

@Composable
private fun DeviceCard(
    device: DeviceSummary,
    lastSyncMillis: Long,
    hasNoData: Boolean
) {
    UgCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(UgColors.GoldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (device.isDesktop) Icons.Filled.Laptop else Icons.Filled.Smartphone,
                    contentDescription = null,
                    tint = UgColors.Gold,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = device.name,
                        style = UgType.bodyStrong,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (device.estimated) {
                        Spacer(Modifier.width(6.dp))
                        UgSoftChip(
                            text = stringResource(R.string.devices_estimated),
                            color = UgColors.Amber
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(text = lastUpdateText(lastSyncMillis), style = UgType.caption)
            }
        }

        Spacer(Modifier.height(10.dp))

        if (hasNoData) {
            // جهاز مربوط لسه مابعتش أرقام: بنقولها صريحة بدل أصفار واثقة
            Text(
                text = stringResource(R.string.devices_waiting_data),
                style = UgType.label.copy(color = UgColors.Amber, fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(2.dp))
            Text(stringResource(R.string.devices_waiting_data_hint), style = UgType.caption)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricBox(
                    label = stringResource(R.string.devices_time_label),
                    modifier = Modifier.weight(1f)
                ) {
                    DurationValue(device.totalSeconds)
                }
                MetricBox(
                    label = stringResource(R.string.devices_net_label),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = formatBytes(device.netBytes),
                        style = UgType.number.copy(fontSize = 14.sp, color = UgColors.GoldLight)
                    )
                }
            }
        }

        if (device.apps.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val maxBytes = device.apps.maxOf { it.bytes }.coerceAtLeast(1L)
            device.apps.take(3).forEach { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = app.name,
                        style = UgType.body,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(96.dp)
                    )
                    UgBar(
                        progress = (app.bytes.toFloat() / maxBytes.toFloat()).coerceIn(0f, 1f),
                        modifier = Modifier.weight(1f),
                        height = 5.dp
                    )
                    ValueColumn(bytes = app.bytes, estimated = app.estimated)
                }
            }
        }
    }
}

/** عمود الرقم: عرضه ثابت في كل الصفوف، و«تقديري» تحت الرقم مش جنبه */
@Composable
private fun ValueColumn(bytes: Long, estimated: Boolean) {
    Column(modifier = Modifier.width(84.dp)) {
        Text(text = formatBytes(bytes), style = UgType.label, maxLines = 1)
        if (estimated) {
            Text(
                text = stringResource(R.string.devices_estimated),
                style = UgType.caption.copy(
                    color = UgColors.Amber,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    modifier: Modifier = Modifier,
    value: @Composable () -> Unit
) {
    UgInnerCard(modifier = modifier) {
        Text(label, style = UgType.caption)
        Spacer(Modifier.height(3.dp))
        value()
    }
}

/**
 * المدة كأجزاء منفصلة (رقم + وحدة) في Row واحد.
 * لو حطيناها نص واحد، الـbidi بيرتب «2 س 2 د» غلط جوه سياق عربي،
 * والـRow هو اللي بيرتب الأجزاء من اليمين للشمال زي أي سطر عربي.
 */
@Composable
internal fun DurationValue(
    seconds: Long,
    style: TextStyle = UgType.number.copy(fontSize = 14.sp, color = UgColors.GoldLight)
) {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val parts: List<Pair<Long, String>> = when {
        hours > 0L && minutes > 0L -> listOf(hours to unitHour(), minutes to unitMinute())
        hours > 0L -> listOf(hours to unitHour())
        minutes > 0L -> listOf(minutes to unitMinute())
        else -> listOf(seconds to unitSecond())
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        parts.forEach { (number, unit) ->
            Row {
                Text("$number", style = style)
                Spacer(Modifier.width(2.dp))
                Text(unit, style = style)
            }
        }
    }
}

@Composable
private fun unitHour(): String = stringResource(R.string.devices_unit_hour)

@Composable
private fun unitMinute(): String = stringResource(R.string.devices_unit_minute)

@Composable
private fun unitSecond(): String = stringResource(R.string.devices_unit_second)

// ───────────────────────── أكتر حجات بتستهلك نت ─────────────────────────

@Composable
private fun TopNetCard(apps: List<DeviceAppUsage>) {
    UgCard {
        UgSectionTitle(stringResource(R.string.devices_top_net))
        Spacer(Modifier.height(8.dp))
        if (apps.isEmpty()) {
            Text(stringResource(R.string.devices_top_net_empty), style = UgType.caption)
        } else {
            val max = apps.maxOf { it.bytes }.coerceAtLeast(1L)
            apps.forEach { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = app.name,
                        style = UgType.body.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(96.dp)
                    )
                    UgBar(
                        progress = (app.bytes.toFloat() / max.toFloat()).coerceIn(0f, 1f),
                        modifier = Modifier.weight(1f),
                        height = 5.dp
                    )
                    ValueColumn(bytes = app.bytes, estimated = app.estimated)
                }
            }
        }
    }
}

// ───────────────────────── تحت الكروت ─────────────────────────

@Composable
private fun LinkFooter(
    desktopName: String,
    lastSyncMillis: Long,
    syncError: DeviceLinkError?,
    onSync: () -> Unit,
    onUnpair: () -> Unit
) {
    UgCard {
        Text(
            text = stringResource(
                R.string.devices_linked_to,
                desktopName.ifBlank { stringResource(R.string.devices_desktop_fallback) }
            ),
            style = UgType.label
        )
        Spacer(Modifier.height(2.dp))
        Text(text = lastUpdateText(lastSyncMillis), style = UgType.caption)

        if (syncError != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = linkErrorText(syncError, null, null),
                style = UgType.caption.copy(color = UgColors.Red)
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UgButton(
                text = stringResource(R.string.devices_sync_now),
                onClick = onSync,
                modifier = Modifier.weight(1f)
            )
            UgButton(
                text = stringResource(R.string.devices_unpair),
                onClick = onUnpair,
                primary = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SyncButton(isSyncing: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(UgColors.GoldSoft)
            .border(1.dp, UgColors.Gold.copy(alpha = 0.35f), CircleShape)
            .clickable(enabled = !isSyncing, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSyncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                color = UgColors.Gold,
                strokeWidth = 1.6.dp
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.devices_sync_now),
                tint = UgColors.Gold,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun UsageAccessRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(UgRadius.card))
            .background(UgColors.Surface)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.devices_usage_access_missing),
            style = UgType.label,
            modifier = Modifier.weight(1f)
        )
    }
}

// ───────────────────────── تنسيق الأرقام ─────────────────────────

@Composable
private fun linkErrorText(
    error: DeviceLinkError,
    localIp: String? = null,
    hostIp: String? = null
): String = when (error) {
    DeviceLinkError.WRONG_CODE -> stringResource(R.string.devices_error_wrong_code)
    DeviceLinkError.UNAUTHORIZED -> stringResource(R.string.devices_error_unauthorized)
    DeviceLinkError.SERVER -> stringResource(R.string.devices_error_server)
    DeviceLinkError.CONNECTION_REFUSED -> stringResource(R.string.devices_error_refused)
    DeviceLinkError.TIMEOUT -> stringResource(R.string.devices_error_timeout)
    DeviceLinkError.HOST_UNREACHABLE -> stringResource(R.string.devices_error_host)
    DeviceLinkError.CLEARTEXT_BLOCKED -> stringResource(R.string.devices_error_cleartext)
    DeviceLinkError.MALFORMED -> stringResource(R.string.devices_error_malformed)
    DeviceLinkError.NOT_ON_WIFI -> stringResource(R.string.devices_error_not_on_wifi)
    DeviceLinkError.DIFFERENT_SUBNET -> stringResource(
        R.string.devices_error_different_subnet,
        ltr(localIp ?: "?"),
        ltr(hostIp ?: "?")
    )
    DeviceLinkError.UNREACHABLE -> stringResource(R.string.devices_error_unreachable)
}

@Composable
private fun lastUpdateText(millis: Long): String {
    if (millis <= 0L) return stringResource(R.string.devices_never)
    val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))
    return stringResource(R.string.devices_last_update, ltr(time))
}

/** أرقام لاتينية معزولة عشان اتجاه النص العربي مايقلبهاش */
private fun ltr(value: String): String = "\u202A$value\u202C"

/** بايت → «845 MB» / «1.2 GB» */
internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return ltr("0 MB")
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> ltr(String.format(Locale.US, "%.1f GB", gb))
        mb >= 1.0 -> ltr("${mb.toInt()} MB")
        else -> ltr("${kb.toInt()} KB")
    }
}
