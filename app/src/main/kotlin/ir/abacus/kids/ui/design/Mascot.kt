package ir.abacus.kids.ui.design

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlin.math.cos
import kotlin.math.sin

/**
 * «مهره» — شخصیت برند UCMAS (بند ۳ مأموریت P0).
 *
 * یک مهره گرد چرتکه با جوانه‌ای کوچک روی سر (استعاره رشد یادگیری) که با رنگ
 * تم هماهنگ می‌شود و در اندازه‌های مختلف (۲۴dp تا ۱۶۰dp) کیفیت خود را حفظ
 * می‌کند؛ چون کاملاً وکتوری و داخل Compose رسم می‌شود (بدون تصویر بیت‌مپ).
 *
 * حالت‌های احساسی: خوشحال، جشن، فکور، تشویق، «اشکالی ندارد».
 * ماسکات هرگز مانع تمرکز کودک نمی‌شود؛ فقط در لحظه‌های راهنمایی/تشویق ظاهر می‌شود.
 */
enum class MascotMood { HAPPY, CELEBRATE, THINKING, CHEER, GENTLE }

@Composable
fun MohrehMascot(
    modifier: Modifier = Modifier,
    mood: MascotMood = MascotMood.HAPPY,
    size: Dp = 96.dp,
    bodyColor: Color? = null,
    gentleFloat: Boolean = false,
) {
    val spec = LocalUcmasSpec.current
    val body = bodyColor ?: spec.mascotBody
    val bodyDark = if (bodyColor != null) bodyColor.copy(alpha = 0.82f) else spec.mascotBodyDark
    val blush = spec.mascotBlush
    val sprout = spec.mascotSprout

    val transition = rememberInfiniteTransition(label = "mascotFloat")
    val floatAngle by transition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "floatAngle",
    )
    val wobble = if (gentleFloat) floatAngle else 0f

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val cx = w / 2f
            val cy = w / 2f
            rotate(wobble, pivot = Offset(cx, cy)) {
                drawMohreh(
                    mood = mood,
                    body = body,
                    bodyDark = bodyDark,
                    blush = blush,
                    sprout = sprout,
                    cx = cx,
                    cy = cy,
                    r = w * 0.36f,
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMohreh(
    mood: MascotMood,
    body: Color,
    bodyDark: Color,
    blush: Color,
    sprout: Color,
    cx: Float,
    cy: Float,
    r: Float,
) {
    // ── جوانه روی سر (استعاره رشد) ──
    val sproutBaseY = cy - r * 1.02f
    drawLine(
        color = sprout,
        start = Offset(cx, sproutBaseY),
        end = Offset(cx, sproutBaseY - r * 0.28f),
        strokeWidth = r * 0.12f,
        cap = StrokeCap.Round,
    )
    drawOvalSproutLeaf(cx - r * 0.16f, sproutBaseY - r * 0.30f, r * 0.24f, sprout, tiltLeft = true)
    drawOvalSproutLeaf(cx + r * 0.16f, sproutBaseY - r * 0.34f, r * 0.24f, sprout, tiltLeft = false)

    // ── بدن مهره: گرادیان عمودی + لبه تیره‌تر پایین (حس حجم) ──
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(body.copy(alpha = 0.98f), bodyDark),
            startY = cy - r,
            endY = cy + r,
        ),
        radius = r,
        center = Offset(cx, cy),
    )
    // هایلایت نرم بالا-چپ (نور محیطی)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.38f), Color.Transparent),
            center = Offset(cx - r * 0.35f, cy - r * 0.45f),
            radius = r * 0.9f,
        ),
        radius = r * 0.9f,
        center = Offset(cx - r * 0.35f, cy - r * 0.45f),
    )

    // ── چشم‌ها ──
    val eyeY = cy - r * 0.08f
    val eyeDx = r * 0.42f
    when (mood) {
        MascotMood.CELEBRATE -> {
            // چشم‌های خندان بسته (^ ^)
            drawHappyClosedEye(cx - eyeDx, eyeY, r * 0.22f, Color(0xFF33261F))
            drawHappyClosedEye(cx + eyeDx, eyeY, r * 0.22f, Color(0xFF33261F))
        }
        MascotMood.THINKING -> {
            drawOpenEye(cx - eyeDx, eyeY - r * 0.06f, r, Color(0xFF33261F), lookUp = true)
            drawOpenEye(cx + eyeDx, eyeY - r * 0.06f, r, Color(0xFF33261F), lookUp = true)
        }
        else -> {
            drawOpenEye(cx - eyeDx, eyeY, r, Color(0xFF33261F), lookUp = false)
            drawOpenEye(cx + eyeDx, eyeY, r, Color(0xFF33261F), lookUp = false)
        }
    }

    // ── لپ‌ها ──
    drawCircle(color = blush.copy(alpha = 0.85f), radius = r * 0.16f, center = Offset(cx - eyeDx - r * 0.18f, cy + r * 0.22f))
    drawCircle(color = blush.copy(alpha = 0.85f), radius = r * 0.16f, center = Offset(cx + eyeDx + r * 0.18f, cy + r * 0.22f))

    // ── دهان ──
    val mouthY = cy + r * 0.34f
    val ink = Color(0xFF33261F)
    val mouthStroke = Stroke(width = r * 0.09f, cap = StrokeCap.Round)
    when (mood) {
        MascotMood.CELEBRATE -> {
            // دهان باز شاد
            drawArc(
                color = ink,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - r * 0.24f, mouthY - r * 0.12f),
                size = androidx.compose.ui.geometry.Size(r * 0.48f, r * 0.34f),
            )
        }
        MascotMood.THINKING -> {
            // دهان کوچک کنار (فکور)
            drawArc(
                color = ink,
                startAngle = 130f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.10f, mouthY - r * 0.08f),
                size = androidx.compose.ui.geometry.Size(r * 0.28f, r * 0.22f),
                style = mouthStroke,
            )
        }
        MascotMood.GENTLE -> {
            // لبخند آرام کوچک
            drawArc(
                color = ink,
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.18f, mouthY - r * 0.14f),
                size = androidx.compose.ui.geometry.Size(r * 0.36f, r * 0.26f),
                style = mouthStroke,
            )
        }
        else -> {
            // لبخند استاندارد
            drawArc(
                color = ink,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.22f, mouthY - r * 0.16f),
                size = androidx.compose.ui.geometry.Size(r * 0.44f, r * 0.32f),
                style = mouthStroke,
            )
        }
    }

    // ── اجزای خاص حالت جشن: جرقه‌های دور سر ──
    if (mood == MascotMood.CELEBRATE) {
        val sparkColor = Color(0xFFFFD66B)
        for (i in 0 until 5) {
            val angle = (-160 + i * 40) * Math.PI / 180.0
            val sx = cx + (r * 1.45) * cos(angle).toFloat()
            val sy = cy + (r * 1.45) * sin(angle).toFloat() * 0.9f
            drawSpark(sx.toFloat(), sy.toFloat(), r * 0.11f, sparkColor)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOpenEye(
    ex: Float,
    ey: Float,
    r: Float,
    ink: Color,
    lookUp: Boolean,
) {
    // سفیدی چشم + مردمک درشت + نقطه نور
    drawCircle(color = Color.White, radius = r * 0.20f, center = Offset(ex, ey))
    drawCircle(
        color = ink,
        radius = r * 0.125f,
        center = Offset(ex, if (lookUp) ey - r * 0.05f else ey + r * 0.01f),
    )
    drawCircle(
        color = Color.White,
        radius = r * 0.045f,
        center = Offset(ex + r * 0.05f, (if (lookUp) ey - r * 0.05f else ey + r * 0.01f) - r * 0.05f),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHappyClosedEye(
    ex: Float,
    ey: Float,
    halfWidth: Float,
    ink: Color,
) {
    drawArc(
        color = ink,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(ex - halfWidth, ey - halfWidth * 0.7f),
        size = androidx.compose.ui.geometry.Size(halfWidth * 2f, halfWidth * 1.4f),
        style = Stroke(width = halfWidth * 0.35f, cap = StrokeCap.Round),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOvalSproutLeaf(
    lx: Float,
    ly: Float,
    radius: Float,
    color: Color,
    tiltLeft: Boolean,
) {
    rotate(if (tiltLeft) -35f else 35f, pivot = Offset(lx, ly)) {
        drawOval(
            color = color,
            topLeft = Offset(lx - radius * 0.55f, ly - radius),
            size = androidx.compose.ui.geometry.Size(radius * 1.1f, radius * 2f),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpark(
    sx: Float,
    sy: Float,
    radius: Float,
    color: Color,
) {
    // ستاره چهارپر کوچک
    val stroke = Stroke(width = radius * 0.42f, cap = StrokeCap.Round)
    drawLine(color, Offset(sx - radius, sy), Offset(sx + radius, sy), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(sx, sy - radius), Offset(sx, sy + radius), stroke.width, StrokeCap.Round)
    drawLine(color.copy(alpha = 0.7f), Offset(sx - radius * 0.6f, sy - radius * 0.6f), Offset(sx + radius * 0.6f, sy + radius * 0.6f), stroke.width * 0.6f, StrokeCap.Round)
    drawLine(color.copy(alpha = 0.7f), Offset(sx - radius * 0.6f, sy + radius * 0.6f), Offset(sx + radius * 0.6f, sy - radius * 0.6f), stroke.width * 0.6f, StrokeCap.Round)
}
