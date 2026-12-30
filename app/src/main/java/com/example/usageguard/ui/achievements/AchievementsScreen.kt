package com.example.usageguard.ui.achievements

import com.example.usageguard.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.data.model.AchievementId
import com.example.usageguard.data.model.WeeklyChallenge
import com.example.usageguard.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun AchievementsScreen(
    onBack: () -> Unit,
    viewModel: AchievementsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var showChallengeDialog by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val hasUsageAccess = com.example.usageguard.utils.PermissionUtils.hasUsageAccessPermission(context)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = AppColors.AccentGold
                    )
                }
                Column(modifier = Modifier.padding(start = 4.dp)) {
                    Text(
                        stringResource(R.string.ach_screen_title),
                        color = AppColors.TextWhite,
                        fontSize = 22.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.ach_screen_subtitle),
                        color = AppColors.TextGray,
                        fontSize = 12.sp
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // ─── Stats Header ───
                item {
                    StatsHeaderCard(
                        totalPoints = state.totalPoints,
                        unlockedCount = state.unlockedCount,
                        totalCount = AchievementId.entries.size,
                        daysTracked = state.daysTracked,
                        daysVpn = state.daysVpnActive
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (!hasUsageAccess) {
                    item(key = "usage-access") {
                        com.example.usageguard.ui.components.UsageAccessNotice(
                            onOpenSettings = {
                                com.example.usageguard.utils.PermissionUtils.openUsageAccessSettings(context)
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // ─── Weekly Challenge ───
                item {
                    val challenge = state.currentChallenge
                    if (challenge != null) {
                        ChallengeCard(challenge = challenge)
                    } else {
                        StartChallengeCard(onClick = { showChallengeDialog = true })
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // ─── Section: Unlocked ───
                val unlocked = state.achievements.filter { it.isUnlocked }
                if (unlocked.isNotEmpty()) {
                    item {
                        SectionHeader(stringResource(R.string.ach_unlocked_section, String.format(java.util.Locale.US, "%d", unlocked.size)))
                        Spacer(modifier = Modifier.height(10.dp))
                        AchievementsGrid(achievements = unlocked)
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                // ─── Section: Locked ───
                val locked = state.achievements.filter { !it.isUnlocked }
                if (locked.isNotEmpty()) {
                    item {
                        SectionHeader(stringResource(R.string.ach_locked_section, String.format(java.util.Locale.US, "%d", locked.size)))
                        Spacer(modifier = Modifier.height(10.dp))
                        AchievementsGrid(achievements = locked)
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }

        // ─── Newly Unlocked Animation ───
        AnimatedVisibility(
            visible = state.newlyUnlocked.isNotEmpty(),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            state.newlyUnlocked.firstOrNull()?.let { achievement ->
                NewlyUnlockedDialog(
                    achievement = achievement,
                    onDismiss = { viewModel.dismissNewlyUnlocked() }
                )
            }
        }
    }

    if (showChallengeDialog) {
        StartChallengeDialog(
            onDismiss = { showChallengeDialog = false },
            onStart = { targetGB ->
                viewModel.startNewChallenge(targetGB)
                showChallengeDialog = false
            }
        )
    }
}

// ─────────────────────────────────────────────
@Composable
private fun StatsHeaderCard(
    totalPoints: Int,
    unlockedCount: Int,
    totalCount: Int,
    daysTracked: Int,
    daysVpn: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            AppColors.CardBackground,
                            AppColors.AccentDark.copy(alpha = 0.35f)
                        )
                    ),
                    shape = RoundedCornerShape(UgRadius.card)
                )
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$totalPoints",
                        color = AppColors.AccentGold,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = stringResource(R.string.ach_points),
                        color = AppColors.TextGray,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatColumn(
                        value = "$unlockedCount/$totalCount",
                        label = stringResource(R.string.ach_unlocked)
                    )
                    StatColumn(
                        value = "$daysTracked",
                        label = stringResource(R.string.ach_days_tracked)
                    )
                    StatColumn(
                        value = "$daysVpn",
                        label = stringResource(R.string.ach_vpn_days)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = AppColors.AccentGold,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = AppColors.TextGray,
            fontSize = 11.sp
        )
    }
}

// ─────────────────────────────────────────────
@Composable
private fun ChallengeCard(challenge: WeeklyChallenge) {
    val progress = challenge.progressPercent()
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1000),
        label = "challenge_progress"
    )
    
    val isOnTrack = challenge.currentUsageGB <= challenge.targetGB
    val barColor = if (isOnTrack) AppColors.Green else AppColors.Red

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(
                            text = stringResource(R.string.ach_challenge_label),
                            color = AppColors.AccentGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = challenge.title,
                            color = AppColors.TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .background(
                            barColor.copy(alpha = 0.15f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.ach_days_left,
                            java.lang.String.format(java.util.Locale.US, "%d", challenge.daysRemaining())
                        ),
                        color = barColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = String.format(java.util.Locale.US, "%.1f / %.1f GB",
                        challenge.currentUsageGB,
                        challenge.targetGB
                    ),
                    color = AppColors.TextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = barColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = barColor,
                trackColor = AppColors.TrackGray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        AppColors.AccentGold.copy(alpha = 0.10f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = challenge.rewardEmoji, fontSize = 16.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ach_reward, challenge.rewardTitle),
                    color = AppColors.AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
@Composable
private fun StartChallengeCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = AppColors.AccentGold.copy(alpha = 0.10f)
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        AppColors.AccentGold.copy(alpha = 0.20f),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = AppColors.AccentGold,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ach_start_weekly),
                    color = AppColors.TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.ach_start_weekly_desc),
                    color = AppColors.TextGray,
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .background(AppColors.AccentGold, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.ach_start),
                    color = AppColors.Background,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = AppColors.AccentGold,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp)
    )
}

// ─────────────────────────────────────────────
@Composable
private fun AchievementsGrid(achievements: List<AchievementDisplay>) {
    val rows = achievements.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { achievement ->
                    AchievementCard(
                        achievement = achievement,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
@Composable
private fun AchievementCard(
    achievement: AchievementDisplay,
    modifier: Modifier = Modifier
) {
    val tier = achievement.id.tier
    
    Card(
        // ⭐ ارتفاع ثابت: كل الكروت في الصف على نفس الخط، مفيش كارت أطول من التاني
        modifier = modifier.fillMaxWidth().height(212.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (achievement.isUnlocked)
                tier.color.copy(alpha = 0.12f)
            else
                AppColors.CardBackground
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        if (achievement.isUnlocked) tier.color.copy(alpha = 0.20f)
                        else AppColors.TrackGray,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (achievement.isUnlocked) {
                    androidx.compose.material3.Icon(
                        imageVector = achievementIcon(achievement.id),
                        contentDescription = null,
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = AppColors.TextGray,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // شارة المستوى
            Box(
                modifier = Modifier
                    .background(
                        tier.color.copy(alpha = if (achievement.isUnlocked) 0.20f else 0.10f),
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = tierName(tier).uppercase(),
                    color = if (achievement.isUnlocked) tier.color else AppColors.TextGray,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // اللقب: سطرين بالكتير، محاذاة في النص
            Text(
                text = achievementTitle(achievement.id),
                color = if (achievement.isUnlocked) AppColors.TextWhite else AppColors.TextGray,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // الوصف: سطرين بالكتير
            Text(
                text = achievementDescription(achievement.id),
                color = AppColors.TextGray,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )

            // ⭐ السطر السفلي موجود في كل كارت (تاريخ الفتح أو «مقفول»)
            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = if (achievement.isUnlocked && achievement.unlockedAt != null)
                    stringResource(R.string.ach_unlocked_at, formatDate(achievement.unlockedAt))
                else
                    stringResource(R.string.ach_locked_label),
                color = if (achievement.isUnlocked) tier.color else AppColors.TextGray.copy(alpha = 0.7f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ─────────────────────────────────────────────
@Composable
private fun NewlyUnlockedDialog(
    achievement: AchievementId,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardBackground,
        title = null,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🎉",
                    fontSize = 50.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "إنجاز جديد اتفتح!",
                    color = AppColors.AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(
                            achievement.tier.color.copy(alpha = 0.20f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = achievementIcon(achievement),
                        contentDescription = null,
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = achievement.displayName,
                    color = AppColors.TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = achievement.tier.displayName,
                    color = achievement.tier.color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = achievement.description,
                    color = AppColors.TextGray,
                    fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .background(
                            AppColors.AccentGold.copy(alpha = 0.15f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.ach_points_plus),
                        color = AppColors.AccentGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(UgRadius.inner),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.AccentGold,
                    contentColor = AppColors.Background
                )
            ) {
                Text(
                    text = stringResource(R.string.ach_awesome),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

// ─────────────────────────────────────────────
@Composable
private fun StartChallengeDialog(
    onDismiss: () -> Unit,
    onStart: (Double) -> Unit
) {
    var selectedTarget by remember { mutableStateOf(5.0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardBackground,
        title = {
            Text(
                "ابدأ تحدي الأسبوع",
                color = AppColors.TextWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    "اختار هدفك للأسبوع ده (جيجا):",
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                listOf(3.0, 5.0, 7.0, 10.0, 15.0).forEach { target ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (target == selectedTarget)
                                    AppColors.AccentGold.copy(alpha = 0.15f)
                                else Color.Transparent
                            )
                            .clickable { selectedTarget = target }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(
                                    if (target == selectedTarget) AppColors.AccentGold
                                    else Color.Transparent,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (target == selectedTarget) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(AppColors.Background, CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .background(
                                            AppColors.TrackGray,
                                            CircleShape
                                        )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.ach_week_target, String.format(java.util.Locale.US, "%.0f", target)),
                            color = AppColors.TextWhite,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(selectedTarget) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.AccentGold,
                    contentColor = AppColors.Background
                )
            ) {
                Text(stringResource(R.string.ach_start_challenge), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = AppColors.TextGray)
            }
        }
    )
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
