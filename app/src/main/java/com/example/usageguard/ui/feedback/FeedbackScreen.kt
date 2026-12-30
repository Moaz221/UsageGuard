package com.example.usageguard.ui.feedback

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.usageguard.R
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import com.example.usageguard.ui.design.UgType
import com.example.usageguard.ui.theme.AppColors

enum class FeedbackKind { PROBLEM, SUGGESTION, RATING }

/**
 * فيدباك/اقتراح. الزرار بيبعت فعلًا: بيفتح تطبيق الإيميل بـACTION_SENDTO
 * والموضوع والنص متعبّيين. لو مفيش تطبيق إيميل بيبان تحذير + زر نسخ النص.
 */
@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var kind by remember { mutableStateOf(FeedbackKind.PROBLEM) }
    var rating by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(FeedbackStatus.IDLE) }

    fun buildBody(): String {
        val kindLabel = when (kind) {
            FeedbackKind.PROBLEM -> "مشكلة"
            FeedbackKind.SUGGESTION -> "اقتراح"
            FeedbackKind.RATING -> "تقييم"
        }
        return buildString {
            appendLine("النوع: $kindLabel")
            if (kind == FeedbackKind.RATING) appendLine("التقييم: $rating / 5")
            appendLine("الوصف:")
            appendLine(message.trim())
            if (contactEmail.isNotBlank()) appendLine("للتواصل: ${contactEmail.trim()}")
            appendLine()
            appendLine("---")
            appendLine("ENDURE FLOW ${appVersion(context)}")
            appendLine("Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}")
        }
    }

    fun canSendEmail(): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        return intent.resolveActivity(context.packageManager) != null
    }

    fun send() {
        if (message.isBlank() && kind != FeedbackKind.RATING) return
        if (!canSendEmail()) {
            status = FeedbackStatus.NO_EMAIL_APP
            return
        }
        val subject = when (kind) {
            FeedbackKind.PROBLEM -> "ENDURE FLOW — مشكلة"
            FeedbackKind.SUGGESTION -> "ENDURE FLOW — اقتراح"
            FeedbackKind.RATING -> "ENDURE FLOW — تقييم $rating/5"
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${FeedbackConfig.EMAIL}")).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, buildBody())
        }
        try {
            context.startActivity(intent)
            status = FeedbackStatus.SENT
        } catch (e: ActivityNotFoundException) {
            status = FeedbackStatus.NO_EMAIL_APP
        } catch (e: Exception) {
            status = FeedbackStatus.NO_EMAIL_APP
        }
    }

    fun copy() {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("feedback", buildBody()))
            status = FeedbackStatus.COPIED
        } catch (e: Exception) {
            status = FeedbackStatus.IDLE
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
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
            Column {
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
            // ── النوع ──
            Text(
                text = stringResource(R.string.feedback_kind_label),
                style = UgType.label.copy(color = UgColors.Gold)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KindChip(
                    text = stringResource(R.string.feedback_kind_problem),
                    selected = kind == FeedbackKind.PROBLEM,
                    onClick = { kind = FeedbackKind.PROBLEM }
                )
                KindChip(
                    text = stringResource(R.string.feedback_kind_suggestion),
                    selected = kind == FeedbackKind.SUGGESTION,
                    onClick = { kind = FeedbackKind.SUGGESTION }
                )
                KindChip(
                    text = stringResource(R.string.feedback_kind_rating),
                    selected = kind == FeedbackKind.RATING,
                    onClick = { kind = FeedbackKind.RATING }
                )
            }

            if (kind == FeedbackKind.RATING) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.feedback_rating_label),
                    style = UgType.label.copy(color = UgColors.Gold)
                )
                Spacer(Modifier.height(6.dp))
                Row {
                    (1..5).forEach { star ->
                        Icon(
                            imageVector = if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = if (star <= rating) UgColors.Gold else UgColors.TextDim,
                            modifier = Modifier
                                .size(30.dp)
                                .clickable { rating = star }
                                .padding(2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.feedback_message_label),
                style = UgType.label.copy(color = UgColors.Gold)
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                modifier = Modifier.fillMaxWidth().height(140.dp),
                placeholder = { Text(stringResource(R.string.feedback_message_hint), color = UgColors.TextDim) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = AppColors.CardBackground,
                    unfocusedContainerColor = AppColors.CardBackground,
                    focusedTextColor = AppColors.TextWhite,
                    unfocusedTextColor = AppColors.TextWhite,
                    focusedIndicatorColor = UgColors.Gold,
                    unfocusedIndicatorColor = UgColors.Line,
                    cursorColor = UgColors.Gold
                )
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.feedback_email_label),
                style = UgType.label.copy(color = UgColors.Gold)
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = contactEmail,
                onValueChange = { contactEmail = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                placeholder = { Text(stringResource(R.string.feedback_email_hint), color = UgColors.TextDim) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = AppColors.CardBackground,
                    unfocusedContainerColor = AppColors.CardBackground,
                    focusedTextColor = AppColors.TextWhite,
                    unfocusedTextColor = AppColors.TextWhite,
                    focusedIndicatorColor = UgColors.Gold,
                    unfocusedIndicatorColor = UgColors.Line,
                    cursorColor = UgColors.Gold
                )
            )

            Spacer(Modifier.height(20.dp))
            val sendEnabled = kind == FeedbackKind.RATING || message.isNotBlank()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(UgRadius.inner))
                    .background(if (sendEnabled) UgColors.Gold else UgColors.Line)
                    .clickable(enabled = sendEnabled) { send() }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.feedback_send),
                    color = if (sendEnabled) UgColors.OnStatus else UgColors.TextDim,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(UgRadius.inner))
                    .background(AppColors.CardBackground)
                    .clickable { copy() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.feedback_copy),
                    color = UgColors.Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (status != FeedbackStatus.IDLE) {
                Spacer(Modifier.height(12.dp))
                val text = when (status) {
                    FeedbackStatus.NO_EMAIL_APP -> stringResource(R.string.feedback_no_email_app)
                    FeedbackStatus.SENT -> stringResource(R.string.feedback_opened)
                    FeedbackStatus.COPIED -> stringResource(R.string.feedback_copied)
                    else -> ""
                }
                Text(
                    text = text,
                    color = if (status == FeedbackStatus.COPIED) UgColors.Green else UgColors.Gold,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

private enum class FeedbackStatus { IDLE, SENT, NO_EMAIL_APP, COPIED }

private object FeedbackConfig {
    /** إيميل ميزو (المالك) — الفيدباك بيتبعت عليه من تطبيق الإيميل بتاع المستخدم */
    const val EMAIL = "moazragab652@gmail.com"
}

@Composable
private fun KindChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(UgRadius.pill))
            .background(if (selected) UgColors.Gold.copy(alpha = 0.18f) else AppColors.CardBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            color = if (selected) UgColors.Gold else UgColors.TextDim,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun appVersion(context: Context): String = try {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    info.versionName ?: "?"
} catch (e: Exception) {
    "?"
}
