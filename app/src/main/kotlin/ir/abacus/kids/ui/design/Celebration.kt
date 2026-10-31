package ir.abacus.kids.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlin.math.cos
import kotlin.math.sin

/**
 * جشن موفقیت UCMAS (بند ۸ مأموریت P0): بارش ستاره‌های رنگی تم برای لحظه پاسخ درست.
 * مهارگرهای طراحی: کوتاه (۹۰۰ms)، آرام، بدون صدای اضافه و بدون چرخه تکرار؛
 * با تنظیم «کاهش حرکت» کودک به‌طور کامل خاموش می‌شود — نه تحریک افراطی، نه طراحی اعتیادآور.
 */
@Composable
fun CelebrationOverlay(
    trigger: Int,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    if (reduceMotion || trigger == 0) return

    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 900, easing = LinearEasing))
    }

    val particles = remember(trigger) {
        val rnd = kotlin.random.Random(trigger * 7919 + 13)
        List(16) { i ->
            Particle(
                angleDeg = -150f + i * 12f + rnd.nextFloat() * 6f,
                speed = 0.55f + rnd.nextFloat() * 0.45f,
                size = 0.6f + rnd.nextFloat() * 0.8f,
                spin = (rnd.nextFloat() - 0.5f) * 540f,
                colorIndex = i % 3,
                shapeIndex = i % 2,
            )
        }
    }
    val colors = listOf(spec.primary, spec.secondary, spec.tertiary)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value
            if (p <= 0f || p >= 1f) return@Canvas
            val origin = Offset(size.width / 2f, size.height * 0.32f)
            particles.forEach { particle ->
                val angle = particle.angleDeg * Math.PI.toFloat() / 180f
                val distance = size.minDimension * 0.34f * particle.speed * p
                val x = origin.x + distance * cos(angle)
                // جاذبه نرم برای حس بارش طبیعی
                val gravity = size.minDimension * 0.22f * p * p
                val y = origin.y + distance * sin(angle) + gravity
                drawParticle(
                    x = x,
                    y = y,
                    radius = (size.minDimension * 0.012f) * particle.size * (1f - p * 0.5f),
                    rotation = particle.spin * p,
                    color = colors[particle.colorIndex].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                    star = particle.shapeIndex == 0,
                )
            }
        }
    }
}

private data class Particle(
    val angleDeg: Float,
    val speed: Float,
    val size: Float,
    val spin: Float,
    val colorIndex: Int,
    val shapeIndex: Int,
)

private fun DrawScope.drawParticle(x: Float, y: Float, radius: Float, rotation: Float, color: Color, star: Boolean) {
    if (color.alpha <= 0.02f) return
    rotate(rotation, pivot = Offset(x, y)) {
        if (star) {
            val path = androidx.compose.ui.graphics.Path()
            path.moveTo(x, y - radius * 1.6f)
            path.quadraticBezierTo(x, y, x + radius * 1.6f, y)
            path.quadraticBezierTo(x, y, x, y + radius * 1.6f)
            path.quadraticBezierTo(x, y, x - radius * 1.6f, y)
            path.quadraticBezierTo(x, y, x, y - radius * 1.6f)
            path.close()
            drawPath(path, color)
        } else {
            drawCircle(color, radius, Offset(x, y))
        }
    }
}
