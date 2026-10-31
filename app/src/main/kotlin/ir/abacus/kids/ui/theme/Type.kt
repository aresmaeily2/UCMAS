package ir.abacus.kids.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R

/**
 * تایپوگرافی اختصاصی UCMAS (بند ۶ مأموریت P0):
 * - بدنه و رابط فارسی: Vazirmatn (مجوز OFL — پروژه rastikerdar/vazirmatn)؛
 *   خوانایی بالای فارسی در اندازه‌های کوچک و بزرگ، ارقام فارسی باکیفیت.
 * - تیترها و عددهای نمایشی: Lalezar (مجوز OFL — پروژه BornaIz/Lalezar)؛
 *   وزن نمایشی پرشور و کودک‌پسند برای «قهرمان شدن عدد».
 * دو خانواده فونت، نه بیشتر؛ ترکیب متن فارسی و لاتین در همین دو خانواده یکدست می‌ماند.
 */
val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

val Lalezar = FontFamily(
    Font(R.font.lalezar, FontWeight.Normal),
)

/**
 * مقیاس تایپوگرافی UCMAS. مقیاس واقعی متن با fontScale پروفایل کودک در خودِ
 * این تابع bake می‌شود تا هیچ صفحه‌ای نیازی به ضرب دستی اندازه‌ها نداشته باشد.
 */
fun ucmasTypography(fontScale: Float): Typography {
    fun s(base: Int) = (base * fontScale).sp
    return Typography(
        // تیترهای نمایشی صفحه‌ها — Lalezar
        displayLarge = TextStyle(fontFamily = Lalezar, fontWeight = FontWeight.Normal, fontSize = s(46), lineHeight = s(58)),
        displayMedium = TextStyle(fontFamily = Lalezar, fontWeight = FontWeight.Normal, fontSize = s(38), lineHeight = s(48)),
        displaySmall = TextStyle(fontFamily = Lalezar, fontWeight = FontWeight.Normal, fontSize = s(32), lineHeight = s(42)),
        headlineLarge = TextStyle(fontFamily = Lalezar, fontWeight = FontWeight.Normal, fontSize = s(30), lineHeight = s(40)),
        headlineMedium = TextStyle(fontFamily = Lalezar, fontWeight = FontWeight.Normal, fontSize = s(26), lineHeight = s(36)),
        headlineSmall = TextStyle(fontFamily = Lalezar, fontWeight = FontWeight.Normal, fontSize = s(22), lineHeight = s(30)),
        // عنوان‌ها — Vazirmatn ضخیم
        titleLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = s(20), lineHeight = s(30)),
        titleMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = s(17), lineHeight = s(26)),
        titleSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = s(15), lineHeight = s(22)),
        // بدنه — Vazirmatn با فاصله خط راحت
        bodyLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = s(16), lineHeight = s(27)),
        bodyMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = s(14), lineHeight = s(23)),
        bodySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = s(12), lineHeight = s(19)),
        // برچسب و دکمه
        labelLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = s(15), lineHeight = s(22)),
        labelMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = s(13), lineHeight = s(18)),
        labelSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = s(11), lineHeight = s(16)),
    )
}
