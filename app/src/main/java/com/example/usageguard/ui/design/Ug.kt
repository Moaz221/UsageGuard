package com.example.usageguard.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.text.style.TextAlign
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.usageguard.R

/**
 * ═══════════════════════════════════════════════
 *  UsageGuard Design System
 *  دارك + ذهبي واحد. كل الشاشات بتاخد من هنا.
 * ═══════════════════════════════════════════════
 */

object UgColors {
    // خلفيات
    val Bg = Color(0xFF0B0B10)
    val Surface = Color(0xFF12121A)
    val CardSurface = Color(0xFF13131B)
    val CardTop = Color(0x14FFFFFF)      // 8% أبيض فوق الخلفية
    val CardBottom = Color(0x05FFFFFF)   // 2%
    val Line = Color(0xFF23232B)
    val Track = Color(0xFF26262E)

    // الذهبي (الأكسنت الوحيد)
    val Gold = Color(0xFFF5B31B)
    val GoldLight = Color(0xFFFFD469)
    val GoldSoft = Color(0x1FF5B31B)     // 12%
    val GoldGlow = Color(0x59F5B31B)

    // نصوص
    val Text = Color(0xFFF5F5F5)
    val TextDim = Color(0xFF8E8E93)
    val TextMuted = Color(0xFF5F5F6A)

    // حالات (لازم تكون واضحة، مش أكسنت تاني)
    val Green = Color(0xFF3FCF6B)
    val Amber = Color(0xFFF59E0B)
    val Red = Color(0xFFEF4444)
    val OnStatus = Color(0xFF0B0B10)
}

object UgRadius {
    val card = 18.dp
    val inner = 14.dp
    val chip = 8.dp
    val pill = 999.dp
}

object UgSpace {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val screen = 16.dp
    val card = 14.dp
}

/** خط Cairo من res/font — التطبيق عربي فالأول */
val CairoFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold)
)

object UgType {
    val display = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp, color = UgColors.GoldLight)
    val title = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, color = UgColors.Text)
    val section = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp, color = UgColors.Text)
    val body = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 19.sp, color = UgColors.Text)
    val bodyStrong = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, lineHeight = 19.sp, color = UgColors.Text)
    val label = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, lineHeight = 15.sp, color = UgColors.TextDim)
    val caption = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Normal, fontSize = 9.5.sp, lineHeight = 13.sp, color = UgColors.TextMuted)
    val number = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp, color = UgColors.Text)
}

// ── الكارت: نفس الحواف والمسافات في كل التطبيق ──
@Composable
fun UgCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(UgSpace.card),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(UgRadius.card))
            .background(Brush.verticalGradient(listOf(UgColors.CardTop, UgColors.CardBottom)))
            .background(UgColors.Bg)
            .border(1.dp, UgColors.Line, RoundedCornerShape(UgRadius.card))
            .padding(padding),
        content = content
    )
}

/** كارت جوّه كارت (للأرقام الصغيرة) */
@Composable
fun UgInnerCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(UgRadius.inner))
            .background(UgColors.Track.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        content = content
    )
}

@Composable
fun UgSectionTitle(text: String, trailing: String? = null, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text, style = UgType.section)
        if (trailing != null) Text(trailing, style = UgType.label)
    }
}

@Composable
fun UgChip(
    text: String,
    color: Color = UgColors.Gold,
    textColor: Color = UgColors.OnStatus,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(UgRadius.chip))
            .background(color)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(text, style = UgType.caption.copy(color = textColor, fontWeight = FontWeight.Bold))
    }
}

@Composable
fun UgSoftChip(text: String, modifier: Modifier = Modifier, color: Color = UgColors.Gold) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(UgRadius.pill))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(UgRadius.pill))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, style = UgType.label.copy(color = color, fontWeight = FontWeight.Bold))
    }
}

/**
 * اللودينج الموحّد للتطبيق: أنيميشن + نص على خلفية الشاشة مباشرة.
 * مفيش كارت ولا حدود ولا ظل حواليه، والمسافة بينهم 8dp بس.
 */
@Composable
fun UgLoading(
    message: String,
    modifier: Modifier = Modifier,
    animationSize: Dp = 110.dp
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.loading))
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LottieAnimation(
            composition = composition,
            iterations = LottieConstants.IterateForever,
            modifier = Modifier.size(animationSize)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = UgType.body,
            color = UgColors.Text,
            textAlign = TextAlign.Center
        )
    }
}

/** نفس اللودينج بس متمركز في نص المساحة المتاحة */
@Composable
fun UgLoadingCentered(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        UgLoading(message = message)
    }
}

@Composable
fun UgBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = UgColors.Gold,
    height: Dp = 6.dp,
    glow: Boolean = true
) {
    val p = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(UgColors.Track)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(p)
                .height(height)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        if (glow) listOf(color.copy(alpha = 0.75f), color) else listOf(color, color)
                    )
                )
        )
    }
}

/** الدايرة الصغيرة بتاعة النسبة */
@Composable
fun UgRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    stroke: Dp = 9.dp,
    label: String? = null
) {
    val p = progress.coerceIn(0f, 1f)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val sw = stroke.toPx()
            val inset = sw / 2f
            drawArc(
                color = UgColors.Track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(this.size.width - sw, this.size.height - sw),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(UgColors.GoldLight, UgColors.Gold, UgColors.GoldLight)
                ),
                startAngle = -90f,
                sweepAngle = 360f * p,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(this.size.width - sw, this.size.height - sw),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
        }
        Text(
            text = label ?: "${(p * 100).toInt()}%",
            style = UgType.number.copy(fontSize = 17.sp, color = UgColors.GoldLight)
        )
    }
}

@Composable
fun UgStat(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = UgColors.Text) {
    UgInnerCard(modifier = modifier) {
        Text(label, style = UgType.caption)
        Spacer(Modifier.height(3.dp))
        Text(value, style = UgType.number.copy(color = valueColor))
    }
}

@Composable
fun UgDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(UgColors.Line))
}

/** سطر إشعار/تنبيه: تاج + سبب واضح */
@Composable
fun UgAlertRow(
    tag: String,
    tagColor: Color = UgColors.Gold,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UgChip(tag, color = tagColor)
        Row(modifier = Modifier.weight(1f), content = content)
    }
}

/** زرارين: أساسي ذهبي + ثانوي شفاف */
@Composable
fun UgActionRow(
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UgButton(
            text = primaryLabel,
            onClick = onPrimary,
            modifier = Modifier.weight(1f)
        )
        UgButton(
            text = secondaryLabel,
            onClick = onSecondary,
            primary = false,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun UgButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(UgRadius.inner)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .then(
                if (primary) Modifier.background(
                    Brush.verticalGradient(listOf(UgColors.GoldLight, UgColors.Gold))
                ) else Modifier
                    .background(UgColors.Track.copy(alpha = 0.7f))
                    .border(1.dp, UgColors.Line, shape)
            )
            .clickableNoRipple(enabled, onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = UgType.bodyStrong.copy(
                color = if (primary) UgColors.OnStatus else UgColors.Text
            )
        )
    }
}

@Composable
private fun Modifier.clickableNoRipple(enabled: Boolean, onClick: () -> Unit): Modifier {
    return if (!enabled) this else this.then(
        Modifier.androidxClickable(onClick)
    )
}

@Composable
private fun Modifier.androidxClickable(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

/** عنوان شاشة: عنوان + سطر تحت */
@Composable
fun UgScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = UgType.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = UgType.label)
            }
        }
        trailing?.invoke()
    }
}

/** نقطة ملوّنة صغيرة (legend) */
@Composable
fun UgDot(color: Color, size: Dp = 7.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(color))
}

/** فراغ رأسي موحّد بين الكروت */
@Composable
fun UgGap(height: Dp = UgSpace.m) {
    Spacer(Modifier.height(height))
}

/** صف: اسم تطبيق + شريط + رقم */
@Composable
fun UgAppUsageRow(
    name: String,
    valueText: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    badge: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (badge != null) badge()
        icon?.invoke()
        Text(name, style = UgType.body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.width(74.dp))
        UgBar(fraction, modifier = Modifier.weight(1f), height = 5.dp)
        Text(valueText, style = UgType.label.copy(color = UgColors.TextDim), modifier = Modifier.width(58.dp))
    }
}
