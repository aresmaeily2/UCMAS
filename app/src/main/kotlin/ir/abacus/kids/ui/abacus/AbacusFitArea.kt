package ir.abacus.kids.ui.abacus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlin.math.abs

/**
 * AbacusFitArea v2 — P0-R2-fix7 (ریشه‌یابی run #157) + v2 (ریشه‌یابی run #161).
 *
 * v1 (SubcomposeLayout با حلقهٔ چنداندازه‌گیری) دو نقص ساختاری داشت:
 * ۱) run #157: سازوکار قدیمی (onSizeChanged روی محتوای clamp‌شده) کور بود —
 *    ارتفاع گزارش‌شده هرگز از فضای والد بیشتر نمی‌شد، حلقه فعال نمی‌شد و
 *    هدف‌های لمسی مهره با ارتفاع صفر فرومی‌پاشید (b01، ۴۸۰×۸۰۰).
 * ۲) run #161: استفادهٔ دوباره از یک slot در «همان» پاس اندازه‌گیری ممنوع است
 *    (IllegalArgumentException: Key was already used) — ۵ آزمون به همان خطا خوردند.
 *
 * v2: اندازه‌گیریِ «ذاتیِ بی‌محدودیت» با wrapContentSize(unbounded = true) —
 * محتوا همیشه با ارتفاع طبیعی خودش اندازه‌گیری می‌شود (هیچ‌وقت clamp نمی‌شود)،
 * پس نسبت فضای موجود به ارتفاع طبیعی، مقیاس درست را در ۱-۲ گام همگرا می‌کند.
 * قانون به‌روزرسانی «فقط کوچک‌کننده» است: h(scale) نافزاینده در scale ⇒ نسبت خام
 * (availH/h) حول نقطهٔ ثابت نوسان می‌کند؛ min(s, want) دنباله را یکنوا و همگرا
 * می‌کند (گارد [maxFitSteps] و آستانهٔ ۲٪). رشد مجدد فقط با تغییر constraints رخ
 * می‌دهد که کلید remember وضعیت را صفر می‌کند.
 *
 * v3 (P1-BLOCK-01): «همگرایی کف‌آگاه» — با لایه لمس ۴۸dp مهره‌ها، محتوا از یک
 * ارتفاع حداقلیِ ناشی از کف‌های لمس کوچک‌تر نمی‌شود. وقتی دو اندازه‌گیری پیاپی
 * ارتفاع یکسان بدهند (کف فعال شده)، کاهش متوقف می‌شود تا مقیاس بی‌دلیل زیر
 * نقطهٔ بی‌اثر نرود (خوانایی فونت‌ها حفظ می‌ماند). سرریز باقی‌مانده محدود و
 * مستند است (docs/quality/ABACUS-TOUCH-TARGET-AUDIT.md §۶).
 *
 * تضمین‌ها:
 * • فقط «یک» نمونهٔ چرتکه در درخت semantics وجود دارد (قرارداد آزمون‌ها و TalkBack).
 * • فریم اول پیش از نخستین اندازه‌گیری نامرئی است (alpha=0) تا سرریز لحظه‌ای دیده نشود.
 * • اگر کف‌های حداقلی (فونت/لمس) اجازهٔ نزول ندهند، آخرین مقیاس ممکن به‌کار می‌رود
 *   و سرریز باقی‌مانده محدود و مستند است (docs/quality/P0R2-FIX7-RUN157.md §۶).
 * • قرارداد semantics («مقدار فعلی چرتکه…» و مهره‌ها) دست‌نخورده می‌ماند.
 *
 * [content] با مقیاسِ حل‌شده فراخوانی می‌شود؛ مقیاس ۱f یعنی اندازهٔ کامل.
 */
@Composable
fun AbacusFitArea(
    modifier: Modifier = Modifier,
    minScale: Float = 0.15f,
    // سقف مقیاس — در compact اسکرول‌پذیر، ناحیه ارتفاع بی‌کران دارد؛ بدون سقف، scale روی ۱
    // می‌ماند و چرتکه عریض‌تر از صفحه می‌شود (تطبیق A-4 در ۴۸۰×۸۰۰)
    maxScale: Float = 1f,
    maxFitSteps: Int = 6,
    content: @Composable (scale: Float) -> Unit,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        // فضای عمودی موجود — یک‌بار به پیکسل تبدیل می‌شود تا داخل lambda اندازه‌گیری
        // به receiver scope نیاز نباشد (درس کامپایل run #165) و یکاها یکسان بمانند
        val availHpx = if (maxHeight != Dp.Infinity) {
            with(LocalDensity.current) { maxHeight.roundToPx() }
        } else {
            Int.MAX_VALUE
        }
        // کلید constraints: با هر تغییر اندازهٔ صفحه، همگرایی از نو و تمیز شروع می‌شود
        var scale by remember(maxWidth, maxHeight) { mutableFloatStateOf(1f) }
        var steps by remember(maxWidth, maxHeight) { mutableIntStateOf(0) }
        var measuredOnce by remember(maxWidth, maxHeight) { mutableStateOf(false) }
        var lastMeasuredH by remember(maxWidth, maxHeight) { mutableIntStateOf(Int.MIN_VALUE) }

        Box(
            modifier = Modifier
                .wrapContentSize(unbounded = true, align = Alignment.Center)
                .graphicsLayer { alpha = if (measuredOnce) 1f else 0f },
        ) {
            Box(
                modifier = Modifier.onSizeChanged { size ->
                    if (size.height > 0 && availHpx > 0) {
                        measuredOnce = true
                        // کف لمس فعال شده (ارتفاع محتوا با scale دیگر تغییر نمی‌کند) ⇒ توقف
                        if (size.height == lastMeasuredH) return@onSizeChanged
                        val want = (availHpx.toFloat() / size.height).coerceIn(minScale, maxScale)
                        // فقط کوچک‌کننده — استدلال یکنوایی در KDoc بالا
                        if (want < scale && abs(want - scale) > 0.02f && steps < maxFitSteps) {
                            scale = want
                            steps++
                        }
                        lastMeasuredH = size.height
                    }
                },
            ) {
                content(scale)
            }
        }
    }
}
