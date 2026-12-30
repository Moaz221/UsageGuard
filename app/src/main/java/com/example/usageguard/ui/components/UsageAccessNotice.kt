package com.example.usageguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.usageguard.R
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import com.example.usageguard.ui.design.UgType

/**
 * ⭐ رسالة موحّدة: من غير صلاحية الاستخدام مفيش أرقام حقيقية —
 * بنقولها للمستخدم بدل ما نوريه أصفار مضللة.
 */
@Composable
fun UsageAccessNotice(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(UgColors.Surface, RoundedCornerShape(UgRadius.card))
            .clickable(onClick = onOpenSettings)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = UgColors.Gold,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.permission_required_title), style = UgType.bodyStrong)
            Spacer(Modifier.height(3.dp))
            Text(stringResource(R.string.usage_access_needed_desc), style = UgType.caption)
        }
        Text(
            text = stringResource(R.string.btn_open_settings),
            style = UgType.label.copy(color = UgColors.Gold)
        )
    }
}
