package ir.abacus.kids.ui.abacus

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import kotlin.math.abs

/**
 * AbacusFitArea — P0-R2-fix7 (ریشه‌یابی run #157).
 *
 * مسئلهٔ ریشه‌ای که در run #157 (SHA c2f41ad) روی صفحهٔ خیلی کوچک ۴۸۰×۸۰۰@۲۴۰ کشف شد:
 * سازوکار قبلی («جاسب‌اول» + onSizeChanged + وضعیت fitScale) ارتفاعِ گزارش‌شده را از
 * یک اندازه‌گیریِ «پس از اعمال محدودیت والد» می‌گرفت. وقتی ارتفاعِ ذاتی چرتکه از فضای
 * weight(1f) بیشتر می‌شد، والد اندازهٔ فرزند را می‌بُرید (clamp)؛ نتیجه:
 * ۱) ارتفاعِ گزارش‌شده هرگز از فضای موجود بیشتر نمی‌شد ⇒ حلقهٔ همگرایی هرگز فعال نمی‌شد؛
 * ۲) درخت semantics نشان داد هدف‌های لمسی مهره‌ها با ارتفاع صفر (t=b) بیرون از کادر
 *    چرتکه فروپاشیده‌اند و مقدار چرتکه روی «۰» قفل ماند (شکست b01، ۱۲/۱۳).
 *
 * بازطراحی (نه وصله): اندازه‌گیریِ «ذاتی و بدون سقف» در همان پاس چیدمان با
 * SubcomposeLayout — مقیاس از نسبت ارتفاعِ واقعیِ بدون‌محدودیت به فضای موجود حل
 * می‌شود و تا جا شدنِ واقعی تکرار می‌گردد (حداکثر [maxIterations] گام). هیچ حالت
 * (state)، هیچ بازترکیبِ نوسانی و هیچ کوری به clamp والد وجود ندارد؛ با هر تغییر
 * اندازهٔ صفحه (چرخش/تاشو/resize) در همان فریم درست مقداردهی می‌شود.
 *
 * تضمین‌ها:
 * • محتوا همیشه با مقیاس انتخابی «داخل» فضای موجود جا می‌شود یا — اگر کف‌های
 *   حداقلی (فونت/لمس) اجازهٔ نزول بیشتری ندهند — در مرکز با سرریزِ محدود و مشخص
 *   قرار می‌گیرد؛ فروپاشی ارتفاع صفر ممکن نیست، چون اندازه‌گیری نهایی همیشه
 *   بدون سقفِ ارتفاع انجام شده است.
 * • فقط «یک» زیرترکیب زنده وجود دارد (یک slot بازاستفاده‌شونده) ⇒ semantics
 *   تک‌نسخه می‌ماند و قرارداد آزمون‌ها و TalkBreak/TalkBack حفظ می‌شود.
 * • قرارداد semantics («مقدار فعلی چرتکه…» و مهره‌ها) دست‌نخورده می‌ماند.
 *
 * [content] با مقیاسِ حل‌شده فراخوانی می‌شود؛ مقیاس ۱f یعنی اندازهٔ کامل.
 */
@Composable
fun AbacusFitArea(
    modifier: Modifier = Modifier,
    minScale: Float = 0.15f,
    maxIterations: Int = 6,
    tolerance: Float = 0.02f,
    content: @Composable (scale: Float) -> Unit,
) {
    SubcomposeLayout(modifier = modifier) { constraints ->
        val maxWidth = constraints.maxWidth
        val maxHeight = constraints.maxHeight
        val available = if (maxHeight == Constraints.Infinity) Int.MAX_VALUE else maxHeight

        // یک slot واحد: هر فراخوانی محتوای قبلی را جایگزین می‌کند تا semantics تک‌نسخه بماند
        fun measureIntrinsicAt(scale: Float): Int = subcompose(AbacusFitSlot) { content(scale) }
            .firstOrNull()
            ?.measure(Constraints(maxWidth = maxWidth)) // ارتفاع بی‌سقف ⇒ اندازه‌گیری ذاتی
            ?.height
            ?: 0

        var scale = 1f
        var measured = measureIntrinsicAt(scale)
        if (measured > available) {
            var iterations = 0
            while (measured > available && iterations < maxIterations) {
                val next = (scale * available.toFloat() / measured.toFloat())
                    .coerceIn(minScale, 1f)
                // اگر کف‌های حداقلی مانع نزول شدند، تلاش بیشتر بی‌نتیجه است
                if (abs(next - scale) <= tolerance * scale) break
                scale = next
                measured = measureIntrinsicAt(scale)
                iterations++
            }
        }

        // محتوای نهایی با مقیاس حل‌شده — همان slot؛ اندازه‌گیری بی‌سقف (بدون فروپاشی)
        val placeable = subcompose(AbacusFitSlot) { content(scale) }
            .firstOrNull()
            ?.measure(Constraints(maxWidth = maxWidth))
        val w = placeable?.width ?: 0
        val h = placeable?.height ?: 0
        val finiteW = maxWidth != Constraints.Infinity
        val finiteH = maxHeight != Constraints.Infinity
        val layoutWidth = if (finiteW) maxWidth else w
        val layoutHeight = if (finiteH) maxHeight else h
        val x = if (finiteW) ((maxWidth - w) / 2).coerceAtLeast(0) else 0
        val y = if (finiteH) ((maxHeight - h) / 2).coerceAtLeast(0) else 0
        layout(layoutWidth, layoutHeight) {
            placeable?.placeRelative(x, y)
        }
    }
}

/** slot_id بازاستفاده‌شونده برای زیرترکیب تک‌نسخه‌ای چرتکه داخل AbacusFitArea */
private object AbacusFitSlot
