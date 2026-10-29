package ir.abacus.kids.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// پالت گرم و کم‌تحریک مناسب کودکان (AND-02):
// کنتراست بالا، بدون اتکا به رنگ به‌تنهایی، پشتوانه متن و شکل.
private val WarmBackground = Color(0xFFFDF6EC)
private val WarmSurface = Color(0xFFFFFBF4)
private val PrimaryAmber = Color(0xFFB45309)
private val SecondaryGreen = Color(0xFF047857)
private val ErrorRed = Color(0xFFB91C1C)
private val InkText = Color(0xFF1F2937)

private val UcmasLightColors = lightColorScheme(
    primary = PrimaryAmber,
    onPrimary = Color.White,
    secondary = SecondaryGreen,
    onSecondary = Color.White,
    error = ErrorRed,
    onError = Color.White,
    background = WarmBackground,
    onBackground = InkText,
    surface = WarmSurface,
    onSurface = InkText,
    surfaceVariant = Color(0xFFF3E8D8),
    onSurfaceVariant = Color(0xFF57534E),
)

// تایپوگرافی پایه؛ مقیاس واقعی متن با fontScale پروفایل کودک ضرب می‌شود.
private val UcmasTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 38.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 27.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
)

/**
 * تم فارسی و راست‌چین اپ. محتوای چرتکه خودش Rtl را در سطح کامپوننت اعمال می‌کند.
 */
@Composable
fun UcmasTheme(content: @Composable () -> Unit) {
    // در MVP تم روشن ثابت است؛ تم تیره خارج از محدوده نسخه اول است.
    MaterialTheme(
        colorScheme = UcmasLightColors,
        typography = UcmasTypography,
        content = content,
    )
}

/** بزرگ‌نمایی متن بر اساس تنظیم پروفایل (AGE-46 بزرگ‌تر می‌بیند) */
fun scaledSp(baseSp: Int, fontScale: Float): Int = (baseSp * fontScale).toInt().coerceAtLeast(baseSp)
