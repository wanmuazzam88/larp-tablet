package com.larp.tablet.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.larp.tablet.data.HabitIcon
import com.larp.tablet.ui.theme.LarpColors
import kotlin.math.roundToInt

private val LuxuryEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Mechanical vertical rolling odometer number (rolls up when increasing, down when decreasing).
 */
@Composable
fun OdometerNumber(
    value: Int,
    suffix: String = "",
    fontSize: TextUnit = 24.sp,
    color: Color = LarpColors.GoldLight,
    modifier: Modifier = Modifier
) {
    var previous by remember { mutableIntStateOf(value) }
    val increasing = value >= previous
    LaunchedEffect(value) { previous = value }

    val digits = value.toString()
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        digits.forEachIndexed { idx, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    val dir = if (increasing) 1 else -1
                    (slideInVertically(tween(420, easing = LuxuryEase)) { dir * it } + fadeIn(tween(240))) togetherWith
                        (slideOutVertically(tween(420, easing = LuxuryEase)) { -dir * it } + fadeOut(tween(220)))
                },
                label = "odo_digit_$idx"
            ) { digit ->
                Text(
                    text = digit.toString(),
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = fontSize,
                        color = color,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
        if (suffix.isNotEmpty()) {
            Text(
                text = suffix,
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = fontSize,
                    color = color
                )
            )
        }
    }
}

/**
 * Custom minimal monochrome vector icons + filled-gold rising sun animation for SUNRISE.
 */
@Composable
fun HabitVectorIcon(
    icon: HabitIcon,
    checkedToday: Boolean,
    togglePulse: Int,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    if (icon == HabitIcon.SUNRISE) {
        RisingSunIcon(checked = checkedToday, size = size, modifier = modifier)
        return
    }

    val scaleAnim = remember { Animatable(1f) }
    val rotAnim = remember { Animatable(0f) }

    LaunchedEffect(togglePulse) {
        if (togglePulse > 0) {
            if (checkedToday) {
                scaleAnim.animateTo(1.28f, tween(150, easing = LuxuryEase))
                rotAnim.animateTo(-8f, tween(100))
                rotAnim.animateTo(5f, tween(110))
                scaleAnim.animateTo(1f, tween(200, easing = LuxuryEase))
                rotAnim.animateTo(0f, tween(140))
            } else {
                scaleAnim.animateTo(0.84f, tween(120))
                scaleAnim.animateTo(1f, tween(160))
            }
        }
    }

    val tint = if (checkedToday) LarpColors.GoldLight else LarpColors.Ash

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                rotationZ = rotAnim.value
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (icon) {
            HabitIcon.WORKOUT -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.40f), Offset(w * 0.16f, h * 0.60f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.30f), Offset(w * 0.28f, h * 0.70f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.30f), Offset(w * 0.72f, h * 0.70f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.84f, h * 0.40f), Offset(w * 0.84f, h * 0.60f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.50f), Offset(w * 0.72f, h * 0.50f), stroke.width, StrokeCap.Round)
            }
            HabitIcon.STUDY -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.15f, h * 0.22f),
                    size = Size(w * 0.70f, h * 0.50f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.34f, h * 0.84f), Offset(w * 0.66f, h * 0.84f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.50f, h * 0.84f), stroke.width, StrokeCap.Round)
            }
            HabitIcon.PLAN -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.28f), Offset(w * 0.82f, h * 0.28f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.64f, h * 0.50f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.72f), Offset(w * 0.50f, h * 0.72f), stroke.width, StrokeCap.Round)
            }
            HabitIcon.RUNNING -> {
                // Minimal running shoe silhouette
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.72f)
                    lineTo(w * 0.84f, h * 0.72f)
                    quadraticTo(w * 0.92f, h * 0.68f, w * 0.88f, h * 0.60f)
                    quadraticTo(w * 0.80f, h * 0.52f, w * 0.62f, h * 0.48f)
                    lineTo(w * 0.46f, h * 0.32f)
                    quadraticTo(w * 0.36f, h * 0.42f, w * 0.20f, h * 0.36f)
                    lineTo(w * 0.14f, h * 0.52f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(w * 0.13f, h * 0.63f), Offset(w * 0.88f, h * 0.63f), stroke.width * 0.8f, StrokeCap.Round)
            }
            HabitIcon.SLEEP -> {
                val p = Path().apply {
                    moveTo(w * 0.66f, h * 0.22f)
                    cubicTo(w * 0.44f, h * 0.24f, w * 0.30f, h * 0.44f, w * 0.34f, h * 0.64f)
                    cubicTo(w * 0.38f, h * 0.80f, w * 0.58f, h * 0.88f, w * 0.76f, h * 0.76f)
                    cubicTo(w * 0.58f, h * 0.76f, w * 0.48f, h * 0.62f, w * 0.50f, h * 0.44f)
                    cubicTo(w * 0.52f, h * 0.34f, w * 0.58f, h * 0.26f, w * 0.66f, h * 0.22f)
                }
                drawPath(p, tint, style = stroke)
            }
            HabitIcon.CODE -> {
                val left = Path().apply {
                    moveTo(w * 0.36f, h * 0.30f)
                    lineTo(w * 0.16f, h * 0.50f)
                    lineTo(w * 0.36f, h * 0.70f)
                }
                val right = Path().apply {
                    moveTo(w * 0.64f, h * 0.30f)
                    lineTo(w * 0.84f, h * 0.50f)
                    lineTo(w * 0.64f, h * 0.70f)
                }
                drawPath(left, tint, style = stroke)
                drawPath(right, tint, style = stroke)
                drawLine(tint, Offset(w * 0.54f, h * 0.26f), Offset(w * 0.46f, h * 0.74f), stroke.width, StrokeCap.Round)
            }
            HabitIcon.BOOK -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.16f),
                    size = Size(w * 0.60f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.36f, h * 0.16f), Offset(w * 0.36f, h * 0.84f), stroke.width, StrokeCap.Round)
            }
            HabitIcon.WATER -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    cubicTo(w * 0.24f, h * 0.48f, w * 0.24f, h * 0.82f, w * 0.50f, h * 0.84f)
                    cubicTo(w * 0.76f, h * 0.82f, w * 0.76f, h * 0.48f, w * 0.50f, h * 0.16f)
                }
                drawPath(p, tint, style = stroke)
            }
            HabitIcon.BUDGET -> {
                drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.5f, h * 0.70f), stroke.width, StrokeCap.Round)
            }
            HabitIcon.SOLAT -> {
                // Minimal crescent moon
                val p = Path().apply {
                    moveTo(w * 0.68f, h * 0.22f)
                    cubicTo(w * 0.44f, h * 0.24f, w * 0.28f, h * 0.44f, w * 0.32f, h * 0.66f)
                    cubicTo(w * 0.36f, h * 0.82f, w * 0.58f, h * 0.88f, w * 0.76f, h * 0.76f)
                    cubicTo(w * 0.58f, h * 0.76f, w * 0.48f, h * 0.62f, w * 0.50f, h * 0.44f)
                    cubicTo(w * 0.52f, h * 0.34f, w * 0.58f, h * 0.26f, w * 0.68f, h * 0.22f)
                }
                drawPath(p, tint, style = stroke)
            }
            HabitIcon.QURAN -> {
                // Open book / Mushaf
                val leftPage = Path().apply {
                    moveTo(w * 0.16f, h * 0.26f)
                    quadraticTo(w * 0.34f, h * 0.20f, w * 0.50f, h * 0.32f)
                    lineTo(w * 0.50f, h * 0.80f)
                    quadraticTo(w * 0.34f, h * 0.70f, w * 0.16f, h * 0.76f)
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(w * 0.84f, h * 0.26f)
                    quadraticTo(w * 0.66f, h * 0.20f, w * 0.50f, h * 0.32f)
                    lineTo(w * 0.50f, h * 0.80f)
                    quadraticTo(w * 0.66f, h * 0.70f, w * 0.84f, h * 0.76f)
                    close()
                }
                drawPath(leftPage, tint, style = stroke)
                drawPath(rightPage, tint, style = stroke)
            }
            HabitIcon.ZIKIR -> {
                // Minimal tasbih bead ring
                val r = w * 0.30f
                for (i in 0 until 8) {
                    val angle = (i * 45.0) * Math.PI / 180.0
                    val cx = (w * 0.5f + r * kotlin.math.cos(angle)).toFloat()
                    val cy = (h * 0.5f + r * kotlin.math.sin(angle)).toFloat()
                    drawCircle(tint, radius = if (i == 6) w * 0.065f else w * 0.045f, center = Offset(cx, cy))
                }
            }
            HabitIcon.SUNNAH -> {
                // 8-point geometric star (Rub el Hizb)
                val sq1 = Path().apply {
                    moveTo(w * 0.28f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.72f)
                    lineTo(w * 0.28f, h * 0.72f)
                    close()
                }
                val sq2 = Path().apply {
                    moveTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.82f)
                    lineTo(w * 0.18f, h * 0.50f)
                    close()
                }
                drawPath(sq1, tint, style = stroke)
                drawPath(sq2, tint, style = stroke)
            }
            HabitIcon.SUNRISE -> Unit
        }
    }
}

/**
 * Bespoke rising filled-gold sun animation for 06:00 Rise:
 * fills with brushed gold first, then rises above the horizon with blooming rays.
 */
@Composable
private fun RisingSunIcon(
    checked: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val fillAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = LuxuryEase),
        label = "sun_fill"
    )
    val riseProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 680, delayMillis = if (checked) 120 else 0, easing = LuxuryEase),
        label = "sun_rise"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val horizonY = h * 0.76f
        val strokeW = w * 0.085f

        clipRect(left = 0f, top = 0f, right = w, bottom = horizonY) {
            val sunY = h * (0.76f - 0.25f * riseProgress)
            val sunRadius = w * 0.175f

            if (fillAlpha > 0.02f) {
                drawCircle(
                    color = LarpColors.GoldLight.copy(alpha = fillAlpha),
                    radius = sunRadius,
                    center = Offset(w * 0.5f, sunY)
                )
            }
            drawCircle(
                color = if (checked) LarpColors.GoldPale else LarpColors.Ash,
                radius = sunRadius,
                center = Offset(w * 0.5f, sunY),
                style = Stroke(width = strokeW)
            )

            // Blooming gold rays
            if (riseProgress > 0.35f) {
                val rayAlpha = ((riseProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)
                val rayColor = LarpColors.GoldPale.copy(alpha = rayAlpha)
                drawLine(rayColor, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.21f), strokeW, StrokeCap.Round)
                drawLine(rayColor, Offset(w * 0.22f, h * 0.24f), Offset(w * 0.30f, h * 0.32f), strokeW, StrokeCap.Round)
                drawLine(rayColor, Offset(w * 0.78f, h * 0.24f), Offset(w * 0.70f, h * 0.32f), strokeW, StrokeCap.Round)
                drawLine(rayColor, Offset(w * 0.14f, h * 0.51f), Offset(w * 0.23f, h * 0.51f), strokeW, StrokeCap.Round)
                drawLine(rayColor, Offset(w * 0.77f, h * 0.51f), Offset(w * 0.86f, h * 0.51f), strokeW, StrokeCap.Round)
            }
        }

        // Horizon line
        drawLine(
            color = if (checked) LarpColors.Gold else LarpColors.AshDim,
            start = Offset(w * 0.12f, horizonY),
            end = Offset(w * 0.88f, horizonY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Custom dark-luxury hairline slider (1..10) for Mood & Drive.
 */
@Composable
fun LuxuryHairlineSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val fraction = ((value - 1) / 9f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange((1 + (ratio * 9f).roundToInt()).coerceIn(1, 10))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange((1 + (ratio * 9f).roundToInt()).coerceIn(1, 10))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val cy = size.height / 2f
            val pad = 7.dp.toPx()
            val trackW = (size.width - pad * 2).coerceAtLeast(1f)
            val thumbX = pad + trackW * fraction

            drawLine(
                color = Color(0x1AFFFFFF),
                start = Offset(pad, cy),
                end = Offset(size.width - pad, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = accentColor,
                start = Offset(pad, cy),
                end = Offset(thumbX, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.25f),
                radius = 10.dp.toPx(),
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = LarpColors.ObsidianBottom,
                radius = 6.5.dp.toPx(),
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = accentColor,
                radius = 6.5.dp.toPx(),
                center = Offset(thumbX, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}
