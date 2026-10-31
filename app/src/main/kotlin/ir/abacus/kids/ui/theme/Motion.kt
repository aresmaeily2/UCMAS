package ir.abacus.kids.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween

/**
 * توکن‌های حرکت UCMAS (بند ۱۱ مأموریت P0):
 * زمان‌بندی دقیق، منحنی‌های نرم و حالت «کاهش حرکت» برای حساسیت کودکان.
 * هیچ انیمیشن تزئینی بی‌هدفی با این توکن‌ها ساخته نمی‌شود.
 */
object UcmasMotion {
    /** منحنی استاندارد ورود عناصر: شتاب‌گیری نرم، ترمز نرم */
    val EasingStandard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** منحنی خروج سریع */
    val EasingExit: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** منحنی فنری ظریف برای بازخورد لمس */
    val EasingPlayful: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

    /** خطی — فقط برای چرخه‌های محیطی بی‌پایان */
    val EasingAmbient: Easing = LinearEasing

    // مدت‌ها (میلی‌ثانیه)
    const val DurationInstant = 90        // بازخورد لمس فوری
    const val DurationQuick = 180         // فشرده‌شدن دکمه
    const val DurationEnter = 260         // ورود کارت‌ها
    const val DurationTransition = 320    // گذر صفحه‌ها
    const val DurationCelebrate = 900     // جشن موفقیت
    const val DurationAmbientLoop = 16000 // چرخه آرام پس‌زمینه

    /** spec استاندارد برای تغییرهای حالت */
    fun <T> standard() = tween<T>(DurationEnter, easing = EasingStandard)
    fun <T> quick() = tween<T>(DurationQuick, easing = EasingPlayful)
    fun <T> instant() = tween<T>(DurationInstant, easing = EasingStandard)

    /**
     * انتخاب tween یا snap بر اساس تنظیم کاهش حرکت کودک.
     * الگوی رسمی اپ: هر انیمیشن باید از این تابع عبور کند تا تنظیم واقعاً اثر کند.
     */
    fun <T> adaptive(reduceMotion: Boolean, durationMillis: Int = DurationEnter): androidx.compose.animation.core.FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis, easing = EasingStandard)
}
