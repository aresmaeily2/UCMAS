package ir.abacus.kids.ui.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * توکن‌های بُعدی UCMAS (بند ۱٫۵ مأموریت P0-VISUAL-TRANSFORMATION) — تک‌منبع حقیقت
 * فاصله، شعاع، ارتفاع سایه و اندازه هدف لمس در کل اپ.
 *
 * قاعده: هیچ صفحه/مؤلفه جدیدی اجازه ندارد مقدار بُعدی هاردکد کند؛ مقدارها از همین
 * شیء خوانده می‌شوند. مقادیر از خوشه‌های واقعی کد موجود استخراج و به گروه‌های
 * معنایی تجمیع شده‌اند تا یکپارچگی بصری بالا برود (بازطراحی، نه بازنویسی رفتار).
 */
object UcmasDimens {

    // ─────────────── فاصله‌ها (Spacing scale) ───────────────
    val space2xs: Dp = 4.dp
    val spaceXs: Dp = 6.dp
    val spaceSm: Dp = 8.dp
    val spaceMd: Dp = 12.dp
    val spaceLg: Dp = 16.dp
    val spaceXl: Dp = 20.dp
    val space2xl: Dp = 24.dp
    val space3xl: Dp = 32.dp

    // فاصله افقی استاندارد محتوای صفحه‌ها
    val screenPaddingH: Dp = 20.dp

    // ─────────────── شعاع انحنا (Radius scale) ───────────────
    val radiusXs: Dp = 8.dp      // چیپ کوچک، نشان
    val radiusSm: Dp = 12.dp     // آیکون‌باکس، چیپ مقدار
    val radiusMd: Dp = 16.dp     // فیلد ورودی، بنر
    val radiusLg: Dp = 20.dp     // دکمه اصلی، حباب سؤال
    val radiusXl: Dp = 22.dp     // کارت استاندارد، قاب چرتکه
    val radius2xl: Dp = 26.dp    // گره مسیر، سطح برجسته
    val radiusHero: Dp = 32.dp   // صفحه‌های قهرمان (جشن، خلاصه)

    // ─────────────── سایه (Elevation scale) ───────────────
    val elevationSm: Dp = 2.dp   // کارت آرام
    val elevationMd: Dp = 3.dp   // کارت استاندارد، سطح سؤال
    val elevationLg: Dp = 6.dp   // ایستگاه فعال مسیر
    val elevationXl: Dp = 10.dp  // لایه‌های رو (توقف، جشن)

    // ─────────────── هدف لمس (Touch target) ───────────────
    /** کف غیرقابل مذاکره هدف لمس کنترل‌های اصلی (WCAG 2.2 / ماتریس A-1) */
    val touchTargetMin: Dp = 48.dp
    /** اندازه آیکون استاندارد داخل هدف لمس */
    val iconSizeMd: Dp = 22.dp
    val iconSizeLg: Dp = 26.dp

    // ─────────────── اندازه‌های ثابت شناخته‌شده ───────────────
    /** ارتفاع دکمه اصلی محصول */
    val buttonHeightLg: Dp = 58.dp
    val buttonHeightMd: Dp = 52.dp
    /** ارتفاع نوار پیشرفت استاندارد */
    val progressHeight: Dp = 10.dp
}
