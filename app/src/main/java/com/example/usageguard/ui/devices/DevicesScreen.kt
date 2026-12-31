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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.R
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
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
 * تاب «الأجهزة»: التليفون هو السيرفر. بيعرض الكود السداسي وعنوانه على الشبكة،
 * واللابتوب هو اللي بيتصل بيه (اتصال خارج من اللابتوب، فمفيش فايروول ولا استثناء).
 * والأجهزة المربوطة بتظهر بكروتها.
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
        onToggleServer = viewModel::setServerEnabled,
        onNewCode = viewModel::newCode,
        onSync = viewModel::syncNow,
        onUnpairAll = viewModel::unpairAll,
        onOpenUsageAccess = onOpenUsageAccess
    )
}

@Composable
fun DevicesContent(
    state: DevicesState,
    onToggleServer: (Boolean) -> Unit = {},
    onNewCode: () -> Unit = {},
    onSync: () -> Unit = {},
    onUnpairAll: () -> Unit = {},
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
            trailing = { SyncButton(isSyncing = false, onClick = onSync) }
        )

        UgGap(12.dp)

        if (!state.hasUsageAccess) {
            UsageAccessRow(onClick = onOpenUsageAccess)
            UgGap(10.dp)
        }

        ServerCard(
            state = state,
            onToggle = onToggleServer,
            onNewCode = onNewCode
        )

        UgGap()

        if (state.devices.isEmpty()) {
            UgCard {
                Text(stringResource(R.string.devices_only_others_title), style = UgType.bodyStrong)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.devices_only_others_empty), style = UgType.caption)
            }
        } else {
            state.devices.forEach { device ->
                DeviceCard(
                    device = device,
                    lastSyncMillis = state.lastSyncMillis,
                    hasNoData = state.hasNoData(device)
                )
                UgGap(10.dp)
            }

            // الكارت ده كله عن نت التطبيقات: لو مفيش جهاز بيبعته، مش بنعرضه خالص
            if (state.hasPerAppNetwork) {
                TopNetCard(apps = state.topNetApps)
                UgGap(10.dp)
            }
            PairedFooter(
                count = state.devices.size,
                lastSyncMillis = state.lastSyncMillis,
                onSync = onSync,
                onUnpairAll = onUnpairAll
            )
        }

        Spacer(Modifier.height(120.dp))
    }
}

// ───────────────────────── كارت السيرفر ─────────────────────────

@Composable
private fun ServerCard(
    state: DevicesState,
    onToggle: (Boolean) -> Unit,
    onNewCode: () -> Unit
) {
    UgCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.devices_pair_title),
                style = UgType.section,
                modifier = Modifier.weight(1f)
            )
            UgSoftChip(
                text = if (state.serverEnabled) stringResource(R.string.devices_server_on)
                else stringResource(R.string.devices_server_off),
                color = if (state.serverEnabled) UgColors.Green else UgColors.TextDim
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.devices_pair_hint), style = UgType.label)

        Spacer(Modifier.height(12.dp))

        // الكود الكبير: هو اللي بيتكتب في اللابتوب
        Text(
            text = ltr(state.code.chunked(3).joinToString(" ")),
            style = UgType.display.copy(fontSize = 38.sp, lineHeight = 44.sp),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(
                R.string.devices_code_countdown,
                ltr(String.format(Locale.US, "%d:%02d", state.codeSecondsLeft / 60, state.codeSecondsLeft % 60))
            ),
            style = UgType.caption,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))
        Text(
            text = state.phoneAddress?.let { stringResource(R.string.devices_phone_address, ltr(it)) }
                ?: stringResource(R.string.devices_phone_address_unknown),
            style = UgType.label.copy(
                color = if (state.phoneAddress != null) UgColors.Text else UgColors.Amber
            )
        )

        if (!state.isOnWifi && state.usbTetherIp == null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.devices_phone_not_on_wifi),
                style = UgType.caption.copy(color = UgColors.Amber)
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UgButton(
                text = if (state.serverEnabled) stringResource(R.string.devices_server_stop)
                else stringResource(R.string.devices_server_start),
                onClick = { onToggle(!state.serverEnabled) },
                primary = !state.serverEnabled,
                modifier = Modifier.weight(1f)
            )
            UgButton(
                text = stringResource(R.string.devices_new_code),
                onClick = onNewCode,
                primary = false,
                modifier = Modifier.weight(1f)
            )
        }

        if (state.serverError != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = state.serverError,
                style = UgType.caption.copy(color = UgColors.Red, fontWeight = FontWeight.Bold)
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.devices_manual_hint), style = UgType.caption)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.devices_local_only), style = UgType.caption)
    }
}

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

            if (device.apps.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                if (device.networkPerApp) {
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
                } else {
                    // الجهاز مابيبعتش نت لكل تطبيق (ويندوز): بنعرض وقت كل تطبيق،
                    // ومن غير أي رقم شبكة — لا صفر ولا بار فاضي.
                    val timed = device.apps.filter { it.seconds > 0L }
                    if (timed.isNotEmpty()) {
                        val maxSeconds = timed.maxOf { it.seconds }.coerceAtLeast(1L)
                        timed.sortedByDescending { it.seconds }.take(3).forEach { app ->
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
                                    progress = (app.seconds.toFloat() / maxSeconds.toFloat()).coerceIn(0f, 1f),
                                    modifier = Modifier.weight(1f),
                                    height = 5.dp
                                )
                                Box(modifier = Modifier.width(84.dp)) {
                                    DurationValue(app.seconds, style = UgType.label)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.devices_no_per_app_net), style = UgType.caption)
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
                style = UgType.caption.copy(color = UgColors.Amber, fontWeight = FontWeight.Bold),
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
 * لو حطيناها نص واحد، الـbidi بيرتبها غلط جوه سياق عربي،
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
private fun PairedFooter(
    count: Int,
    lastSyncMillis: Long,
    onSync: () -> Unit,
    onUnpairAll: () -> Unit
) {
    UgCard {
        Text(stringResource(R.string.devices_paired_count, count), style = UgType.label)
        Spacer(Modifier.height(2.dp))
        Text(text = lastUpdateText(lastSyncMillis), style = UgType.caption)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UgButton(
                text = stringResource(R.string.devices_sync_now),
                onClick = onSync,
                modifier = Modifier.weight(1f)
            )
            UgButton(
                text = stringResource(R.string.devices_unpair),
                onClick = onUnpairAll,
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
