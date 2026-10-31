package ir.abacus.kids.ui.design

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import ir.abacus.kids.ui.theme.DecorationStyle
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlin.math.cos
import kotlin.math.sin

/**
 * لایه تجربه محیطی UCMAS (بند ۵ مأموریت P0):
 * گرادیان عمودی تم + عناصر تزئینی نرم مخصوص هر تم (شکوفه/ابر/ستاره/هندسه/برگ).
 *
 * قواعد: تزئین هرگز روی خوانایی متن سایه نمی‌اندازد (آلفای پایین، حاشیه‌ها)،
 * حرکت آرام و بی‌پایان است و با reduceMotion به‌طور کامل خاموش می‌شود.
 * هزینه رندر: یک Canvas با عناصر وکتوری — بدون بیت‌مپ و بدون لایه سنگین.
 */
@Composable
fun AmbientBackground(
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    Box(modifier = modifier.fillMaxSize()) {
        val transition = rememberInfiniteTransition(label = "ambient")
        // نوسان بسیار آرام عناصر شناور (فقط وقتی کاهش حرکت خاموش است)
        val drift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(16000), RepeatMode.Reverse),
            label = "drift",
        )
        val phase = if (reduceMotion) 0.5f else drift

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom)))
            if (spec.decoration != DecorationStyle.CONTRAST) {
                drawDecorations(spec, phase)
            }
        }
        content()
    }
}

private data class DecorBlob(val x: Float, val y: Float, val radius: Float, val colorIndex: Int)
private data class DecorSmall(val x: Float, val y: Float, val scale: Float, val phase: Float, val colorIndex: Int)
private class DecorLayout(
    val blobs: List<DecorBlob>,
    val smalls: List<DecorSmall>,
    val density: Float,
)

private fun DrawScope.drawDecorations(spec: ir.abacus.kids.ui.theme.UcmasThemeSpec, phase: Float) {
    val layout = rememberStaticLayout(spec.decoration)
    val colors = listOf(spec.decorA, spec.decorB, spec.decorC)

    // لکه‌های نرم بزرگ (همه تم‌ها)
    layout.blobs.forEach { blob ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors[blob.colorIndex].copy(alpha = if (spec.isDark) 0.35f else 0.5f), Color.Transparent),
                center = Offset(size.width * blob.x, size.height * (blob.y + 0.015f * sin((phase + blob.x) * 2f * Math.PI).toFloat())),
                radius = size.minDimension * blob.radius,
            ),
            radius = size.minDimension * blob.radius,
            center = Offset(size.width * blob.x, size.height * (blob.y + 0.015f * sin((phase + blob.x) * 2f * Math.PI).toFloat())),
        )
    }

    // عناصر کوچک مخصوص زبان تزئینی هر تم
    layout.smalls.forEach { s ->
        val cx = size.width * s.x
        val cy = size.height * (s.y + 0.012f * sin((phase + s.phase) * 2f * Math.PI).toFloat())
        val color = colors[s.colorIndex].copy(alpha = if (spec.isDark) 0.55f else 0.6f)
        val base = size.minDimension * 0.018f * s.scale
        when (spec.decoration) {
            DecorationStyle.GARDEN -> drawBlossom(cx, cy, base * 1.6f, color)
            DecorationStyle.SKY -> drawCloud(cx, cy, base * 2.2f, color.copy(alpha = 0.8f))
            DecorationStyle.SPACE -> drawStar4(cx, cy, base * 1.8f, color)
            DecorationStyle.STUDIO -> when ((s.phase * 3).toInt() % 3) {
                0 -> drawRing(cx, cy, base * 1.7f, color)
                1 -> drawTriangle(cx, cy, base * 1.8f, color)
                else -> drawSquare(cx, cy, base * 1.5f, color)
            }
            DecorationStyle.NATURE -> drawLeaf(cx, cy, base * 1.9f, color)
            DecorationStyle.CONTRAST -> Unit // بدون تزئین
        }
    }
}

// جدول چیدمان ثابت برای هر سبک تزئینی (پیش‌محاسبه — بدون تخصیص در هر فریم)
private val decorLayoutCache = mutableMapOf<DecorationStyle, DecorLayout>()
private fun rememberStaticLayout(style: DecorationStyle): DecorLayout =
    decorLayoutCache.getOrPut(style) {
        val rnd = kotlin.random.Random(20251031 + style.ordinal)
        val blobs = List(4) { i ->
            DecorBlob(
                x = 0.14f + 0.24f * i + rnd.nextFloat() * 0.06f,
                y = 0.10f + 0.22f * ((i * 2 + 1) % 4) + rnd.nextFloat() * 0.05f,
                radius = 0.16f + rnd.nextFloat() * 0.13f,
                colorIndex = i % 3,
            )
        }
        val small = List(10) { i ->
            DecorSmall(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                scale = 0.5f + rnd.nextFloat() * 0.8f,
                phase = rnd.nextFloat(),
                colorIndex = (i + 1) % 3,
            )
        }
        DecorLayout(blobs, small, 1f)
    }

// ── عناصر تزئینی وکتوری ──

private fun DrawScope.drawBlossom(cx: Float, cy: Float, r: Float, color: Color) {
    for (i in 0 until 5) {
        val angle = (i * 72f - 90f) * Math.PI.toFloat() / 180f
        drawCircle(
            color = color.copy(alpha = color.alpha * 0.55f),
            radius = r * 0.42f,
            center = Offset(cx + r * 0.62f * cos(angle), cy + r * 0.62f * sin(angle)),
        )
    }
    drawCircle(color = color.copy(alpha = color.alpha * 0.7f), radius = r * 0.3f, center = Offset(cx, cy))
}

private fun DrawScope.drawCloud(cx: Float, cy: Float, r: Float, color: Color) {
    drawCircle(color, r * 0.5f, Offset(cx - r * 0.55f, cy + r * 0.1f))
    drawCircle(color, r * 0.65f, Offset(cx, cy - r * 0.1f))
    drawCircle(color, r * 0.5f, Offset(cx + r * 0.55f, cy + r * 0.1f))
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - r, cy),
        size = Size(r * 2f, r * 0.55f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.3f),
    )
}

private fun DrawScope.drawStar4(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path()
    path.moveTo(cx, cy - r)
    path.quadraticBezierTo(cx, cy, cx + r, cy)
    path.quadraticBezierTo(cx, cy, cx, cy + r)
    path.quadraticBezierTo(cx, cy, cx - r, cy)
    path.quadraticBezierTo(cx, cy, cx, cy - r)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawRing(cx: Float, cy: Float, r: Float, color: Color) {
    drawCircle(color = color, radius = r, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.38f))
}

private fun DrawScope.drawTriangle(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path()
    path.moveTo(cx, cy - r)
    path.lineTo(cx + r * 0.87f, cy + r * 0.5f)
    path.lineTo(cx - r * 0.87f, cy + r * 0.5f)
    path.close()
    drawPath(path, color.copy(alpha = color.alpha * 0.5f))
}

private fun DrawScope.drawSquare(cx: Float, cy: Float, r: Float, color: Color) {
    rotate(18f, pivot = Offset(cx, cy)) {
        drawRoundRect(
            color = color.copy(alpha = color.alpha * 0.5f),
            topLeft = Offset(cx - r * 0.8f, cy - r * 0.8f),
            size = Size(r * 1.6f, r * 1.6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.4f),
        )
    }
}

private fun DrawScope.drawLeaf(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path()
    path.moveTo(cx, cy - r)
    path.quadraticBezierTo(cx + r * 0.9f, cy - r * 0.2f, cx, cy + r)
    path.quadraticBezierTo(cx - r * 0.9f, cy - r * 0.2f, cx, cy - r)
    path.close()
    rotate(24f, pivot = Offset(cx, cy)) {
        drawPath(path, color.copy(alpha = color.alpha * 0.55f))
    }
}

/** پس‌زمینه محیطی ساده برای پیش‌نمایش تم داخل انتخاب‌گر (بدون انیمیشن) */
@Composable
fun ThemePreviewBackground(previewColors: List<Color>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(brush = Brush.verticalGradient(listOf(previewColors[0], previewColors[1])))
        drawCircle(color = previewColors[2].copy(alpha = 0.85f), radius = size.minDimension * 0.12f, center = Offset(size.width * 0.72f, size.height * 0.28f))
        drawCircle(color = previewColors[0].copy(alpha = 0.6f), radius = size.minDimension * 0.2f, center = Offset(size.width * 0.25f, size.height * 0.75f))
    }
}
