package ir.abacus.kids

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * فاز ۶ بند ۸ — اندازه‌گیری واقعی کارایی مسیر محاسبات چرتکه (مسیر لمس) روی شبیه‌ساز CI.
 *
 * صداقت روش: PRD §۷ هدف «پاسخ ≤ ۱۰۰ میلی‌ثانیه روی دستگاه مرجع» را تعریف می‌کند.
 * این اجرا روی شبیه‌ساز x86_64 در CI است، نه دستگاه مرجع — نتیجه به‌عنوان «اندازه‌گیری
 * شبیه‌ساز» ثبت می‌شود و جانشین اندازه‌گیری روی دستگاه فیزیکی نیست.
 * منطق مسیر لمس (تبدیل عدد↔مهره و تولید گام‌های آموزشی) خالص و بدون I/O است؛
 * این آزمون همان توابعی را می‌سنجد که در هر لمس فراخوانی می‌شوند.
 */
@RunWith(AndroidJUnit4::class)
class AbacusTouchPathPerfTest {

    @Test
    fun abacusTouchPathLatencyIsWithinPrdTarget() {
        val iterations = 2_000
        val samples = LongArray(iterations)

        // گرم‌کردن JIT
        repeat(200) { i ->
            val n = (i * 37L) % 100_000L
            AbacusState.fromNumber(n, rodCount = 5).toNumber()
        }

        var checksum = 0L
        repeat(iterations) { i ->
            val n = (i * 37L + 11L) % 100_000L
            val t0 = System.nanoTime()
            // همان کاری که هر لمس انجام می‌دهد: بازسازی حالت، خواندن عدد، تولید گام‌های آموزشی
            val state = AbacusState.fromNumber(n, rodCount = 5)
            checksum += state.toNumber()
            AbacusEngine.explainOperationSteps(state, 7L, isAddition = true)
            val t1 = System.nanoTime()
            samples[i] = (t1 - t0) / 1_000 // میکروثانیه
        }

        val sorted = samples.sorted()
        val avgUs = samples.average()
        val p50Us = sorted[iterations / 2].toDouble()
        val p95Us = sorted[(iterations * 95) / 100].toDouble()
        val maxUs = sorted.last().toDouble()

        val report = buildString {
            appendLine("UCMAS abacus touch-path measurement (emulator)")
            appendLine("run_context=GitHub Actions ubuntu-latest + AVD api-30 x86_64 (NOT a physical reference device)")
            appendLine("iterations=$iterations (warmup=200)")
            appendLine("workload=AbacusState.fromNumber + toNumber + AbacusEngine.explainOperationSteps(+7 carry case)")
            appendLine("avg_micros=${"%.1f".format(avgUs)}")
            appendLine("p50_micros=${"%.1f".format(p50Us)}")
            appendLine("p95_micros=${"%.1f".format(p95Us)}")
            appendLine("max_micros=${"%.1f".format(maxUs)}")
            appendLine("prd_target_ms=100 (per touch on reference device)")
            appendLine("prd_target_micros=100000")
        }

        // گزارش برای pull در CI
        // حافظه داخلی اپ: قابل pull با run-as در CI (حافظه خارجی روی API 30+ از دید adb بسته است)
        val dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
            "reports",
        )
        dir.mkdirs()
        File(dir, "abacus_touch_path_emulator.txt").writeText(report)
        println(report) // هم در لاگ instrumentation

        // هدف PRD: ۱۰۰ms برای کل مسیر لمس؛ کل این محاسبات باید چند مرتبه کوچک‌تر باشد
        assertTrue(
            "میانگین مسیر محاسبات از هدف PRD فراتر رفت: ${"%.1f".format(avgUs)}µs > 100000µs",
            avgUs < 100_000.0,
        )
        // صحت محاسبات هم در همان مسیر: checksum جمع اعداد بازخوانی‌شده
        var expected = 0L
        repeat(iterations) { i -> expected += (i * 37L + 11L) % 100_000L }
        assertEquals(expected, checksum)
    }
}
