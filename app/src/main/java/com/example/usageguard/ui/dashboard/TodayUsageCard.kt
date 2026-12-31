package com.example.usageguard.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.R
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.ui.design.UgBar
import com.example.usageguard.ui.design.UgCard
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgDivider
import com.example.usageguard.ui.design.UgSectionTitle
import com.example.usageguard.ui.design.UgType
import com.example.usageguard.ui.devices.DurationValue
import com.example.usageguard.ui.devices.formatBytes

/**
 * «استهلاك النهاردة»: كل تطبيق واخد قد إيه نت ووقت، النهاردة، على طول من غير دوس.
 * الأرقام من نفس مصادر شاشة الإحصائيات (NetworkStats + UsageEvents).
 */
@Composable
fun TodayUsageCard(
    summary: DeviceSummary?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val apps = summary?.apps.orEmpty().take(5)

    UgCard(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    ) {
        UgSectionTitle(
            text = stringResource(R.string.dash_today_title),
            trailing = if (summary != null) formatBytes(summary.netBytes) else null
        )

        if (summary != null) {
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.dash_today_screen), style = UgType.caption)
                DurationValue(summary.totalSeconds, UgType.caption.copy(color = UgColors.Text))
            }
        }

        Spacer(Modifier.height(8.dp))

        if (apps.isEmpty()) {
            Text(stringResource(R.string.dash_today_empty), style = UgType.caption)
            return@UgCard
        }

        UgDivider()
        Spacer(Modifier.height(6.dp))

        val maxBytes = apps.maxOf { it.bytes }.coerceAtLeast(1L)
        apps.forEachIndexed { index, app ->
            TodayAppRow(
                app = app,
                maxBytes = maxBytes,
                showDivider = index < apps.lastIndex
            )
        }
    }
}

@Composable
private fun TodayAppRow(app: DeviceAppUsage, maxBytes: Long, showDivider: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = app.name,
                style = UgType.body.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(104.dp)
            )
            UgBar(
                progress = (app.bytes.toFloat() / maxBytes.toFloat()).coerceIn(0f, 1f),
                modifier = Modifier.weight(1f),
                height = 5.dp
            )
            Column(modifier = Modifier.width(86.dp)) {
                Text(
                    text = formatBytes(app.bytes),
                    style = UgType.label.copy(color = UgColors.Text, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                DurationValue(app.seconds, UgType.caption.copy(fontSize = 10.sp))
            }
        }
        if (showDivider) UgDivider()
    }
}
