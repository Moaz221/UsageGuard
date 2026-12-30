package com.example.usageguard.ui.tour

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.R
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import com.example.usageguard.ui.design.UgType
import kotlin.math.abs

/**
 * ═══════════════════════════════════════════════
 *  الجولة التعريفية (coach marks)
 *  كل شاشة ليها تلميحاتها، وبتتعرض مرة واحدة بس (prefs لكل شاشة).
 *  بتتقفل بزرار «تم» أو بالسحب.
 * ═══════════════════════════════════════════════
 */

/** خطوة واحدة: عنوان + شرح + مكان العنصر على الشاشة (نِسَب من 0 لـ1) */
data class TourStep(
    val titleRes: Int,
    val descRes: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

object TourScreen {
    const val DASHBOARD = "dashboard"
    const val STATISTICS = "statistics"
    const val APPS = "apps"
    const val SETTINGS = "settings"
    const val HISTORY = "history"

    val all = listOf(DASHBOARD, STATISTICS, APPS, SETTINGS, HISTORY)
}

/** علامة المشاهدة لكل شاشة على حدة */
class TourPrefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("tour_prefs", Context.MODE_PRIVATE)

    fun seen(screen: String): Boolean = sp.getBoolean("seen_$screen", false)

    fun markSeen(screen: String) {
        sp.edit().putBoolean("seen_$screen", true).apply()
    }

    /** «اعرض التلميحات تاني»: نشيل علامة المشاهدة من كل الشاشات */
    fun resetAll() {
        sp.edit().clear().apply()
    }
}

/**
 * ضيفها جوه الشاشة: بتظهر أول مرة بس، وبتتحفظ بعد ما تتقفل.
 */
@Composable
fun ScreenTour(
    screen: String,
    steps: List<TourStep>,
    forceShow: Boolean = false,
    startStep: Int = 0,
    anchors: Map<Int, Rect> = emptyMap(),
    onStepChange: (Int) -> Unit = {}
) {
    if (steps.isEmpty()) return
    val context = LocalContext.current
    val prefs = remember(context) { TourPrefs(context) }
    var visible by remember(screen) { mutableStateOf(forceShow || !prefs.seen(screen)) }

    if (!visible) return

    CoachTourOverlay(
        steps = steps,
        startStep = startStep,
        anchors = anchors,
        onStepChange = onStepChange,
        onDismiss = {
            prefs.markSeen(screen)
            visible = false
        }
    )
}

/** موضع العنصر الحقيقي على الشاشة (بالبكسل) — أدق من النِسَب */
fun Modifier.tourAnchor(index: Int, onAnchor: (Int, Rect) -> Unit): Modifier =
    this.onGloballyPositioned { coords ->
        val bounds = coords.boundsInWindow()
        onAnchor(index, bounds)
    }

@Composable
fun CoachTourOverlay(
    steps: List<TourStep>,
    onDismiss: () -> Unit,
    startStep: Int = 0,
    anchors: Map<Int, Rect> = emptyMap(),
    onStepChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    var index by remember(startStep) { mutableIntStateOf(startStep.coerceIn(0, steps.lastIndex)) }
    LaunchedEffect(index) { onStepChange(index) }

    val step = steps[index]
    val isLast = index == steps.lastIndex
    val density = LocalDensity.current

    var dragAccum by remember { mutableFloatStateOf(0f) }
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOrigin = it.boundsInWindow().topLeft }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { dragAccum = 0f },
                    onDragCancel = { dragAccum = 0f }
                ) { _, drag ->
                    dragAccum += abs(drag.x) + abs(drag.y)
                    if (dragAccum > 120f) {
                        dragAccum = 0f
                        onDismiss()
                    }
                }
            }
    ) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val pad = with(density) { 12.dp.toPx() }
        val radius = with(density) { 18.dp.toPx() }

        // لو العنصر اتقاس فعليًا نستخدم مكانه الحقيقي، وإلا النِسَب
        val measured = anchors[index]
        val rawL = measured?.let { it.left - overlayOrigin.x } ?: (step.left * w)
        val rawT = measured?.let { it.top - overlayOrigin.y } ?: (step.top * h)
        val rawR = measured?.let { it.right - overlayOrigin.x } ?: (step.right * w)
        val rawB = measured?.let { it.bottom - overlayOrigin.y } ?: (step.bottom * h)

        // الإطار بيفضل جوه الشاشة دايمًا (مش بيتقطع عند الحافة أو الـinsets)
        val inset = with(density) { 4.dp.toPx() }
        val maxX = w - inset
        val maxY = h - inset
        val l = (rawL - pad).coerceIn(inset, maxX)
        val t = (rawT - pad).coerceIn(inset, maxY)
        val r = (rawR + pad).coerceIn(inset, maxX)
        val b = (rawB + pad).coerceIn(inset, maxY)

        Canvas(Modifier.fillMaxSize()) {
            val scrim = Color(0xE00B0B10)
            // برّه العنصر بس — عشان العنصر نفسه يفضل واضح
            drawRect(scrim, size = Size(size.width, t.coerceAtLeast(0f)))
            drawRect(
                scrim,
                topLeft = Offset(0f, b),
                size = Size(size.width, (size.height - b).coerceAtLeast(0f))
            )
            drawRect(
                scrim,
                topLeft = Offset(0f, t),
                size = Size(l.coerceAtLeast(0f), (b - t).coerceAtLeast(0f))
            )
            drawRect(
                scrim,
                topLeft = Offset(r, t),
                size = Size((size.width - r).coerceAtLeast(0f), (b - t).coerceAtLeast(0f))
            )
            // إطار ذهبي حوالين العنصر
            drawRoundRect(
                color = UgColors.Gold,
                topLeft = Offset(l, t),
                size = Size((r - l).coerceAtLeast(0f), (b - t).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = with(density) { 2.dp.toPx() })
            )
        }

        // ── كارت الشرح ──
        val cardWidthPx = w - with(density) { 40.dp.toPx() }
        // الكارت تحت العنصر لو فيه مساحة، وإلا فوقه
        val cardHeightEstimate = with(density) { 172.dp.toPx() }
        val gap = with(density) { 14.dp.toPx() }
        // الكارت بيروح للناحية الفاضية: تحت لو العنصر فوق، فوق لو العنصر تحت
        val targetCenter = (t + b) / 2f
        val cardY = if (targetCenter < h / 2f) {
            (h - cardHeightEstimate - with(density) { 96.dp.toPx() }).coerceAtLeast(with(density) { 12.dp.toPx() })
        } else {
            with(density) { 96.dp.toPx() }
        }

        Column(
            modifier = Modifier
                .width(with(density) { cardWidthPx.toDp() })
                .offset { IntOffset(with(density) { 20.dp.toPx() }.toInt(), cardY.toInt()) }
                .background(Color(0xFF16161F), RoundedCornerShape(18.dp))
                .border(1.dp, UgColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "\u202A${index + 1}/${steps.size}\u202C",
                    style = UgType.label.copy(color = UgColors.Gold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    steps.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .width(if (i == index) 14.dp else 5.dp)
                                .height(4.dp)
                                .background(
                                    if (i == index) UgColors.Gold else UgColors.Track,
                                    RoundedCornerShape(2.dp)
                                )
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(step.titleRes), style = UgType.bodyStrong.copy(fontSize = 14.sp))
            Spacer(Modifier.height(5.dp))
            Text(stringResource(step.descRes), style = UgType.caption.copy(lineHeight = 17.sp))
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.tour_swipe_hint),
                    style = UgType.caption.copy(color = UgColors.TextMuted, fontSize = 10.sp),
                    modifier = Modifier.width(0.dp).weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                // زر «التالي» أو «تم»
                Box(
                    modifier = Modifier
                        .background(UgColors.Gold, RoundedCornerShape(UgRadius.pill))
                        .pointerInput(index) {
                            detectTapGesturesCompat {
                                if (isLast) onDismiss() else index += 1
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(if (isLast) R.string.tour_done else R.string.tour_next),
                        style = UgType.label.copy(color = UgColors.Bg, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

/** tap بسيط على زرار «التالي/تم» */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectTapGesturesCompat(
    onTap: () -> Unit
) {
    detectTapGestures(onTap = { onTap() })
}
