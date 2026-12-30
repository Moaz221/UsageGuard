package com.example.usageguard.ui.feedback

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.R
import com.example.usageguard.ui.design.UgCard
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import com.example.usageguard.ui.design.UgType
import com.example.usageguard.ui.theme.AppColors

/**
 * لينك فورم الفيدباك — مكان واحد بس لتغييره.
 * ⚠️ PLACEHOLDER لحد ما ييجي لينك Google Form الحقيقي.
 */
object FeedbackConfig {
    const val FORM_URL = "https://forms.gle/REPLACE_WITH_REAL_FORM"
}

private enum class FeedbackStatus { IDLE, OPENED, NO_BROWSER }

/**
 * فيدباك / اقتراح: الزرار بيفتح فورم جوجل في المتصفح.
 * لو مفيش متصفح على الجهاز، بنقولها بصراحة بدل زرار ميت.
 */
@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(FeedbackStatus.IDLE) }

    fun openForm() {
        status = try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(FeedbackConfig.FORM_URL))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            FeedbackStatus.OPENED
        } catch (e: Exception) {
            FeedbackStatus.NO_BROWSER
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        // ── الهيدر ──
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = AppColors.AccentGold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.feedback_title),
                    color = AppColors.TextWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.feedback_subtitle),
                    color = AppColors.TextGray,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            UgCard {
                Text(
                    text = stringResource(R.string.feedback_form_title),
                    style = UgType.bodyStrong,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.feedback_form_desc),
                    style = UgType.body,
                    color = UgColors.TextDim
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = null,
                        tint = UgColors.Gold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.feedback_form_opens_browser),
                        style = UgType.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── زرار الفورم ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(UgRadius.inner))
                    .background(UgColors.Gold)
                    .clickable { openForm() }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = UgColors.OnStatus,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.feedback_open_form),
                        color = UgColors.OnStatus,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when (status) {
                FeedbackStatus.NO_BROWSER -> {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.feedback_no_browser),
                        color = UgColors.Red,
                        fontSize = 12.sp
                    )
                }
                FeedbackStatus.OPENED -> {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.feedback_form_opened),
                        color = UgColors.Gold,
                        fontSize = 12.sp
                    )
                }
                FeedbackStatus.IDLE -> Unit
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
