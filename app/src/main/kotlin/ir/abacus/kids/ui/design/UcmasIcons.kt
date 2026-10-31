package ir.abacus.kids.ui.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * سیستم آیکون اختصاصی UCMAS (بند ۹ مأموریت P0):
 * یک خانواده واحد با سبک خطی-گرد (stroke 1.9dp، انتهای گرد) و شبکه ۲۴dp.
 * هیچ آیکون تصادفی یا مخلوط از منابع مختلف استفاده نمی‌شود؛ هر جای اپ فقط
 * از همین مجموعه آیکون می‌گیرد. جهت‌ها RTL-سازگارند (فلش بازگشت به سمت راست).
 */
object UcmasIcons {

    private const val SW = 1.9f
    private val Cap = StrokeCap.Round
    private val Join = StrokeJoin.Round

    private fun builder(name: String, block: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit): ImageVector =
        androidx.compose.ui.graphics.vector.ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    // آیکون‌ها با tint سازگارند: رنگ مسیرها توسط پارامتر tint کامپوننت Icon بازنویسی می‌شود.

    // ── ناوبری ──

    /** فلش بازگشت — در RTL به سمت راست اشاره می‌کند */
    val ArrowForward: ImageVector = builder("ArrowForward") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(9f, 5f)
            lineTo(16f, 12f)
            lineTo(9f, 19f)
        }
    }

    /** ضربدر بستن */
    val Close: ImageVector = builder("Close") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(6f, 6f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(6f, 18f)
        }
    }

    /** علامت تیک */
    val Check: ImageVector = builder("Check") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(5f, 12.5f)
            lineTo(10f, 17.5f)
            lineTo(19f, 7f)
        }
    }

    // ── اصلی‌ها ──

    /** ستاره دستاورد */
    val Star: ImageVector = builder("Star") {
        path(
            fill = SolidColor(Color.Black),
            fillAlpha = 1f,
        ) {
            moveTo(12f, 2.6f)
            lineTo(14.9f, 8.5f)
            lineTo(21.4f, 9.4f)
            lineTo(16.7f, 14f)
            lineTo(17.8f, 20.4f)
            lineTo(12f, 17.4f)
            lineTo(6.2f, 20.4f)
            lineTo(7.3f, 14f)
            lineTo(2.6f, 9.4f)
            lineTo(9.1f, 8.5f)
            close()
        }
    }

    /** ستاره خطی (دستاورد قفل‌شده) */
    val StarOutline: ImageVector = builder("StarOutline") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(12f, 3.2f)
            lineTo(14.6f, 8.6f)
            lineTo(20.5f, 9.4f)
            lineTo(16.2f, 13.5f)
            lineTo(17.3f, 19.4f)
            lineTo(12f, 16.5f)
            lineTo(6.7f, 19.4f)
            lineTo(7.8f, 13.5f)
            lineTo(3.5f, 9.4f)
            lineTo(9.4f, 8.6f)
            close()
        }
    }

    /** جام قهرمانی */
    val Trophy: ImageVector = builder("Trophy") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(7f, 4f)
            lineTo(17f, 4f)
            lineTo(17f, 10f)
            curveTo(17f, 12.8f, 14.8f, 15f, 12f, 15f)
            curveTo(9.2f, 15f, 7f, 12.8f, 7f, 10f)
            close()
            moveTo(7f, 6f)
            lineTo(4.5f, 6f)
            curveTo(4.5f, 9f, 5.5f, 10.5f, 7.2f, 10.8f)
            moveTo(17f, 6f)
            lineTo(19.5f, 6f)
            curveTo(19.5f, 9f, 18.5f, 10.5f, 16.8f, 10.8f)
            moveTo(12f, 15f)
            lineTo(12f, 18f)
            moveTo(8.5f, 20f)
            lineTo(15.5f, 20f)
            lineTo(14.8f, 18f)
            lineTo(9.2f, 18f)
            close()
        }
    }

    /** شعله زنجیره روزها */
    val Flame: ImageVector = builder("Flame") {
        path(
            fill = SolidColor(Color.Black),
        ) {
            moveTo(12f, 2.5f)
            curveTo(12.8f, 5.2f, 15f, 6.6f, 16.4f, 8.6f)
            curveTo(17.8f, 10.5f, 18.4f, 12.4f, 17.8f, 14.4f)
            curveTo(16.9f, 17.8f, 14.2f, 19.8f, 12f, 19.8f)
            curveTo(9.8f, 19.8f, 7.1f, 17.8f, 6.2f, 14.4f)
            curveTo(5.6f, 12.4f, 6.2f, 10.5f, 7.6f, 8.6f)
            curveTo(8.4f, 11f, 9.4f, 11.6f, 10.2f, 11.4f)
            curveTo(9.2f, 8.6f, 10.4f, 5.2f, 12f, 2.5f)
            close()
        }
    }

    /** تقویم روزهای فعال */
    val Calendar: ImageVector = builder("Calendar") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(4.5f, 6.5f)
            curveTo(4.5f, 5.4f, 5.4f, 4.5f, 6.5f, 4.5f)
            lineTo(17.5f, 4.5f)
            curveTo(18.6f, 4.5f, 19.5f, 5.4f, 19.5f, 6.5f)
            lineTo(19.5f, 18f)
            curveTo(19.5f, 19.1f, 18.6f, 20f, 17.5f, 20f)
            lineTo(6.5f, 20f)
            curveTo(5.4f, 20f, 4.5f, 19.1f, 4.5f, 18f)
            close()
            moveTo(4.5f, 9.5f)
            lineTo(19.5f, 9.5f)
            moveTo(8.5f, 3f)
            lineTo(8.5f, 6f)
            moveTo(15.5f, 3f)
            lineTo(15.5f, 6f)
        }
    }

    /** نمودار پیشرفت */
    val Chart: ImageVector = builder("Chart") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(4f, 20f)
            lineTo(20f, 20f)
            moveTo(7f, 20f)
            lineTo(7f, 13f)
            lineTo(10f, 13f)
            lineTo(10f, 20f)
            moveTo(13.8f, 20f)
            lineTo(13.8f, 9f)
            lineTo(16.8f, 9f)
            lineTo(16.8f, 20f)
        }
    }

    /** کتاب درس */
    val Book: ImageVector = builder("Book") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(4f, 5.5f)
            curveTo(4f, 4.7f, 4.7f, 4f, 5.5f, 4f)
            lineTo(12f, 4f)
            lineTo(12f, 20f)
            lineTo(5.5f, 20f)
            curveTo(4.7f, 20f, 4f, 19.3f, 4f, 18.5f)
            close()
            moveTo(12f, 4f)
            lineTo(18.5f, 4f)
            curveTo(19.3f, 4f, 20f, 4.7f, 20f, 5.5f)
            lineTo(20f, 18.5f)
            curveTo(20f, 19.3f, 19.3f, 20f, 18.5f, 20f)
            lineTo(12f, 20f)
            moveTo(7.5f, 8f)
            lineTo(9f, 8f)
            moveTo(15f, 8f)
            lineTo(16.5f, 8f)
        }
    }

    // ── عملکردها ──

    /** چرخ‌دنده تنظیمات */
    val Settings: ImageVector = builder("Settings") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            // دایره مرکزی
            moveTo(12f, 9.6f)
            curveTo(13.3f, 9.6f, 14.4f, 10.7f, 14.4f, 12f)
            curveTo(14.4f, 13.3f, 13.3f, 14.4f, 12f, 14.4f)
            curveTo(10.7f, 14.4f, 9.6f, 13.3f, 9.6f, 12f)
            curveTo(9.6f, 10.7f, 10.7f, 9.6f, 12f, 9.6f)
            close()
            // دندانه‌ها
            moveTo(12f, 2.8f)
            lineTo(12f, 5.4f)
            moveTo(12f, 18.6f)
            lineTo(12f, 21.2f)
            moveTo(4.5f, 7.4f)
            lineTo(6.8f, 8.7f)
            moveTo(17.2f, 15.3f)
            lineTo(19.5f, 16.6f)
            moveTo(4.5f, 16.6f)
            lineTo(6.8f, 15.3f)
            moveTo(17.2f, 8.7f)
            lineTo(19.5f, 7.4f)
        }
    }

    /** سپر والدین */
    val Shield: ImageVector = builder("Shield") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(12f, 3f)
            lineTo(19f, 5.8f)
            lineTo(19f, 11.5f)
            curveTo(19f, 16.2f, 16f, 19.4f, 12f, 21f)
            curveTo(8f, 19.4f, 5f, 16.2f, 5f, 11.5f)
            lineTo(5f, 5.8f)
            close()
            moveTo(8.8f, 11.8f)
            lineTo(11f, 14f)
            lineTo(15.3f, 9.5f)
        }
    }

    /** قفل پین */
    val Lock: ImageVector = builder("Lock") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(6.5f, 10.5f)
            curveTo(6.5f, 9.7f, 7.1f, 9f, 8f, 9f)
            lineTo(16f, 9f)
            curveTo(16.9f, 9f, 17.5f, 9.7f, 17.5f, 10.5f)
            lineTo(17.5f, 18f)
            curveTo(17.5f, 18.8f, 16.9f, 19.5f, 16f, 19.5f)
            lineTo(8f, 19.5f)
            curveTo(7.1f, 19.5f, 6.5f, 18.8f, 6.5f, 18f)
            close()
            moveTo(8.5f, 9f)
            lineTo(8.5f, 7f)
            curveTo(8.5f, 5.1f, 10.1f, 3.5f, 12f, 3.5f)
            curveTo(13.9f, 3.5f, 15.5f, 5.1f, 15.5f, 7f)
            lineTo(15.5f, 9f)
            moveTo(12f, 13f)
            lineTo(12f, 15.5f)
        }
    }

    /** دانلود / خروجی */
    val Download: ImageVector = builder("Download") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(12f, 4f)
            lineTo(12f, 14.5f)
            moveTo(7.5f, 10.5f)
            lineTo(12f, 15f)
            lineTo(16.5f, 10.5f)
            moveTo(5f, 19f)
            lineTo(19f, 19f)
        }
    }

    /** سطل حذف */
    val Trash: ImageVector = builder("Trash") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(5f, 7f)
            lineTo(19f, 7f)
            moveTo(9.5f, 7f)
            lineTo(9.5f, 5.2f)
            curveTo(9.5f, 4.5f, 10f, 4f, 10.7f, 4f)
            lineTo(13.3f, 4f)
            curveTo(14f, 4f, 14.5f, 4.5f, 14.5f, 5.2f)
            lineTo(14.5f, 7f)
            moveTo(7f, 7f)
            lineTo(7.8f, 19f)
            curveTo(7.85f, 19.6f, 8.4f, 20f, 9f, 20f)
            lineTo(15f, 20f)
            curveTo(15.6f, 20f, 16.15f, 19.6f, 16.2f, 19f)
            lineTo(17f, 7f)
            moveTo(10.2f, 10.5f)
            lineTo(10.5f, 16.5f)
            moveTo(13.8f, 10.5f)
            lineTo(13.5f, 16.5f)
        }
    }

    /** صدای آموزشی */
    val Sound: ImageVector = builder("Sound") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(4f, 9.5f)
            lineTo(4f, 14.5f)
            lineTo(7.5f, 14.5f)
            lineTo(12f, 18.5f)
            lineTo(12f, 5.5f)
            lineTo(7.5f, 9.5f)
            close()
            moveTo(15.5f, 9f)
            curveTo(16.5f, 10f, 16.5f, 14f, 15.5f, 15f)
            moveTo(18f, 6.5f)
            curveTo(20f, 8.5f, 20f, 15.5f, 18f, 17.5f)
        }
    }

    /** باد / کاهش حرکت */
    val Wind: ImageVector = builder("Wind") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(3f, 8f)
            lineTo(13.5f, 8f)
            curveTo(15.4f, 8f, 16.5f, 7f, 16.5f, 6f)
            moveTo(3f, 12f)
            lineTo(18.5f, 12f)
            curveTo(20f, 12f, 21f, 13f, 21f, 14f)
            moveTo(3f, 16f)
            lineTo(11.5f, 16f)
            curveTo(13.2f, 16f, 14.5f, 17f, 14.5f, 18f)
        }
    }

    /** بزرگ‌نمایی متن */
    val TextSize: ImageVector = builder("TextSize") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(3.5f, 19f)
            lineTo(8.5f, 5f)
            lineTo(13.5f, 19f)
            moveTo(5.4f, 14.5f)
            lineTo(11.6f, 14.5f)
            moveTo(14.5f, 19f)
            lineTo(18f, 9.5f)
            lineTo(21.5f, 19f)
            moveTo(15.7f, 16.2f)
            lineTo(20.3f, 16.2f)
        }
    }

    /** پالت رنگ تم */
    val Palette: ImageVector = builder("Palette") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(12f, 3.5f)
            curveTo(7.3f, 3.5f, 3.5f, 7.1f, 3.5f, 11.6f)
            curveTo(3.5f, 16f, 7f, 19.5f, 11.3f, 19.5f)
            curveTo(12.6f, 19.5f, 13.5f, 18.6f, 13.5f, 17.5f)
            curveTo(13.5f, 16.9f, 13.2f, 16.5f, 12.9f, 16.1f)
            curveTo(12.6f, 15.7f, 12.4f, 15.4f, 12.4f, 14.9f)
            curveTo(12.4f, 14f, 13.1f, 13.3f, 14f, 13.3f)
            lineTo(16.1f, 13.3f)
            curveTo(18.6f, 13.3f, 20.5f, 11.7f, 20.5f, 9.6f)
            curveTo(20.5f, 6.2f, 16.7f, 3.5f, 12f, 3.5f)
            close()
            moveTo(7.5f, 11f)
            lineTo(7.6f, 11f)
            moveTo(10.5f, 7.8f)
            lineTo(10.6f, 7.8f)
            moveTo(14.5f, 7.8f)
            lineTo(14.6f, 7.8f)
        }
    }

    /** برگ طبیعت */
    val Leaf: ImageVector = builder("Leaf") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(19f, 5f)
            curveTo(10f, 5f, 5f, 9f, 5f, 15.5f)
            curveTo(5f, 17f, 5.6f, 18.4f, 6.6f, 19.4f)
            moveTo(19f, 5f)
            curveTo(19f, 13f, 15f, 17f, 8.5f, 17f)
            moveTo(19f, 5f)
            lineTo(19f, 5f)
        }
    }

    /** جرقه شگفتی */
    val Sparkle: ImageVector = builder("Sparkle") {
        path(
            fill = SolidColor(Color.Black),
        ) {
            moveTo(12f, 3f)
            curveTo(12.7f, 7.2f, 14.3f, 8.8f, 18.5f, 9.5f)
            curveTo(14.3f, 10.2f, 12.7f, 11.8f, 12f, 16f)
            curveTo(11.3f, 11.8f, 9.7f, 10.2f, 5.5f, 9.5f)
            curveTo(9.7f, 8.8f, 11.3f, 7.2f, 12f, 3f)
            close()
            moveTo(18.5f, 15.5f)
            curveTo(18.8f, 17.4f, 19.4f, 18f, 21f, 18.3f)
            curveTo(19.4f, 18.6f, 18.8f, 19.2f, 18.5f, 21f)
            curveTo(18.2f, 19.2f, 17.6f, 18.6f, 16f, 18.3f)
            curveTo(17.6f, 18f, 18.2f, 17.4f, 18.5f, 15.5f)
            close()
        }
    }

    /** چرتکه کوچک (نماد درس) */
    val Abacus: ImageVector = builder("Abacus") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = SW,
            strokeLineCap = Cap,
            strokeLineJoin = Join,
        ) {
            moveTo(3.5f, 4.5f)
            lineTo(3.5f, 19.5f)
            moveTo(20.5f, 4.5f)
            lineTo(20.5f, 19.5f)
            moveTo(3.5f, 4.5f)
            lineTo(20.5f, 4.5f)
            moveTo(3.5f, 19.5f)
            lineTo(20.5f, 19.5f)
            moveTo(3.5f, 12f)
            lineTo(20.5f, 12f)
        }
        path(
            fill = SolidColor(Color.Black),
        ) {
            // مهره‌ها به‌صورت بیضی (دو کمان نسبی) — PathBuilder از roundRect مستقیم پشتیبانی نمی‌کند
            fun oval(cx: Float, cy: Float, rx: Float, ry: Float) {
                moveTo(cx - rx, cy)
                arcToRelative(rx, ry, 0f, true, true, 2f * rx, 0f)
                arcToRelative(rx, ry, 0f, true, true, -2f * rx, 0f)
                close()
            }
            oval(7.5f, 8.2f, 1.7f, 2.0f) // مهره بالایی ستون اول
            oval(16.5f, 8.2f, 1.7f, 2.0f) // مهره بالایی ستون دوم
            oval(7.5f, 15.4f, 1.7f, 2.0f) // مهره‌های پایینی
            oval(12.0f, 15.4f, 1.7f, 2.0f)
        }
    }
}
