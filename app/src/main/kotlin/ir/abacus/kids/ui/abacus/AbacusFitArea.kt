package ir.abacus.kids.ui.abacus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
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
 * همگرایی قطعی است: h(scale) نافزاینده در scale است ⇒ دنبالهٔ scale نزولی و
 * همگرا؛ گارد [maxFitSteps] و آستانهٔ ۲٪ جلوی هر نوسان را می‌گیرد. با تغییر
 * اندازهٔ صفحه (چرخش/تاشو/resize) وضعیت با کلید constraints صفر می‌شود.
 *
 * تضمین‌ها:
 * • فقط «یک» نمونهٔ چرتکه در درخت semantics وجود دارد (قرارداد آزمون‌ها و TalkBack).
 * • فریم اول پیش از نخستین اندازه‌گیری نامرئی است (alpha=0) تا سرریز لحظه‌ای دیده نشود.
 * • اگر کف‌های حداقلی (فونت/لمس) اجازهٔ نزول ندهند، آخرین مقیاس ممکن به‌کار می‌رود
 *   و سرریز باقی‌مانده محدود و مستند است (docs/P0R2-FIX7-RUN157.md §۶).
 * • قرارداد semantics («مقدار فعلی چرتکه…» و مهره‌ها) دست‌نخورده می‌ماند.
 *
 * [content] با مقیاسِ حل‌شده فراخوانی می‌شود؛ مقیاس ۱f یعنی اندازهٔ کامل.
 */
@Composable
fun AbacusFitArea(
    modifier: Modifier = Modifier,
    minScale: Float = 0.15f,
    maxFitSteps: Int = 6,
    content: @Composable (scale: Float) -> Unit,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        // کلید constraints: با هر تغییر اندازهٔ صفحه، همگرایی از نو و تمیز شروع می‌شود
        var scale by remember(maxWidth, maxHeight) { mutableStateOf(1f) }
        var steps by remember(maxWidth, maxHeight) { mutableStateOf(0) }
        var measuredOnce by remember(maxWidth, maxHeight) { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .wrapContentSize(unbounded = true, align = Alignment.Center)
                .graphicsLayer { alpha = if (measuredOnce) 1f else 0f },
        ) {
            Box(
                modifier = Modifier.onSizeChanged { size ->
                    if (size.height > 0 && maxHeight > 0) {
                        measuredOnce = true
                        val want = (maxHeight.toFloat() / size.height).coerceIn(minScale, 1f)
                        // فقط کوچک‌کننده: h(scale) نافزاینده در scale است، پس نسبت خام
                        // (availH/h) حول نقطهٔ ثابت نوسان می‌کند (بازهٔ کف‌ها)؛ min(s, want)
                        // دنباله را یکنوا و همگرا می‌کند. رشد مجدد فقط با تغییر constraints
                        // رخ می‌دهد که کلید remember وضعیت را صفر می‌کند.
                        if (want < scale && abs(want - scale) > 0.02f && steps < maxFitSteps) {
                            scale = want
                            steps++
                        }
                    }
                },
            ) {
                content(scale)
            }
        }
    }
}
