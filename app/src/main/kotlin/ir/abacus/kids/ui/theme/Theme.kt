package ir.abacus.kids.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * تم UCMAS (نسخه بازطراحی P0): شش تم کامل با پس‌زمینه محیطی، پالت چرتکه و
 * پالت ماسکات. تم فعال از پروفایل کودک خوانده و در تنظیمات انتخاب می‌شود.
 */
val LocalUcmasSpec = staticCompositionLocalOf { DefaultUcmasTheme }

/** شکل‌های سیستم طراحی: انحناهای هماهنگ و نرم برای همه اجزا */
val UcmasShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** دسترسی سریع به توکن‌های تم فعال داخل کامپوزیشن */
object UcmasThemeDefaults {
    val spec: UcmasThemeSpec
        @Composable get() = LocalUcmasSpec.current

    /** گرادیان عمودی پس‌زمینه محیطی تم فعال */
    val backgroundBrush: Brush
        @Composable get() = Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom))

    /** برش تاریخی API (AGE-46): مقیاس متن پروفایل ضرب‌شده در پایه */
    fun scaledSp(baseSp: Int, fontScale: Float): Int =
        (baseSp * fontScale).toInt().coerceAtLeast(baseSp)
}

/**
 * ریشه تم اپ. تم فعال با themeId پروفایل انتخاب می‌شود؛ در نبود پروفایل (آنبوردینگ)
 * تم پیش‌فرض نمایش داده می‌شود.
 */
@Composable
fun UcmasTheme(
    themeSpec: UcmasThemeSpec = DefaultUcmasTheme,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    // نوار وضعیت/ناوبری هم‌رنگ پس‌زمینه تم؛ آیکون‌ها متناسب با روشن/تیره بودن تم
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = themeSpec.bgTop.toArgb()
        window.navigationBarColor = themeSpec.bgBottom.toArgb()
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !themeSpec.isDark
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !themeSpec.isDark
    }
    CompositionLocalProvider(LocalUcmasSpec provides themeSpec) {
        MaterialTheme(
            colorScheme = themeSpec.toColorScheme(),
            typography = ucmasTypography(fontScale),
            shapes = UcmasShapes,
            content = content,
        )
    }
}

// سازگاری API قدیمی: فراخوانی بدون پارامتر (مثل تست‌های Robolectric که تم پیش‌فرض می‌خواهند)
@Composable
fun UcmasTheme(content: @Composable () -> Unit) {
    UcmasTheme(
        themeSpec = DefaultUcmasTheme,
        fontScale = 1.0f,
        content = content,
    )
}
