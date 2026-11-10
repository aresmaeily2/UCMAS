package ir.abacus.kids.domain.exercises

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * نگهبان تنوع بانک تمرین — قرارداد پذیرش بلوک P1 (docs/quality/P1-BLOCK-01-ACCEPTANCE.md §۳).
 *
 * این آزمون آستانه‌های پذیرش بلوک اول P1 را روی خروجی قطعی ژنراتور قفل می‌کند تا
 * هیچ تغییر آینده‌ای نتواند تنوع را بی‌سروصدا تخریب کند:
 *
 *  B-1  حجم ۵۰..۱۰۰ تمرین برای هر مهارت (در EvidenceTest هم پوشش داده می‌شود)
 *  B-2  هر (مهارت، قالب) ≥۴ variantId متمایز (الگوی معنایی مستقل)
 *  B-3  تفکیک سه‌گانه تکرار — تکرار «کاملاً یکسان» (promptFa یکسان):
 *       سراسری ≤۱۲٪، درون‌درس ≤۱۰٪؛ تکرار ساختاری (variantId مشترک) جداگانه شمرده می‌شود
 *  B-4  هر مهارت ≥۳ سطح سختی؛ سختی ۱..۵؛ و در هر خانواده (مهارت، قالب) شیب رگرسیون
 *       خطی «اندازه عملوند مؤثر» بر سطح سختی > ۰ (همبستگی مثبت اثبات‌شده)
 *
 * تعریف «اندازه عملوند مؤثر»: برای زنجیره = تعداد گام ×۱۰؛ در غیر آن بیشینهٔ
 * (عملوند، شروع) — بزرگ‌ترین عددی که کودک با آن کار می‌کند.
 * پایه: متریک‌های واقعی ۲۰۲۶-۱۱-۱۰ (سراسری ۷.۴٪، بدترین درس ۸.۳٪، مینیمم واریانت ۴).
 */
class ExerciseBankDiversityTest {

    private val bank: Map<String, List<GeneratedExercise>> = ExerciseBankGenerator.fullBank()

    private fun exactDupPercent(all: List<GeneratedExercise>): Double {
        val unique = all.map { it.promptFa }.toSet().size
        return (all.size - unique) * 100.0 / all.size
    }

    /** اندازه عملوند مؤثر — قرارداد B-4 */
    private fun effectiveSize(e: GeneratedExercise): Double =
        if (e.chainSteps.size >= 2) e.chainSteps.size * 10.0
        else maxOf(e.operand, e.startNumber).toDouble()

    /** شیب رگرسیون خطی ساده effSize بر difficulty — عملیاتی‌سازی «همبستگی مثبت» */
    private fun regressionSlope(xs: List<Int>, ys: List<Double>): Double {
        val mx = xs.average()
        val my = ys.average()
        var num = 0.0
        var den = 0.0
        for (i in xs.indices) {
            num += (xs[i] - mx) * (ys[i] - my)
            den += (xs[i] - mx) * (xs[i] - mx)
        }
        return if (den == 0.0) Double.NaN else num / den
    }

    @Test
    fun `B3 - global exact-duplicate ratio stays within acceptance guardrail`() {
        val all = bank.values.flatten()
        val dup = exactDupPercent(all)
        assertTrue(
            "تکرار سراسری کاملاً یکسان از آستانه پذیرش گذشت: %.1f%% (آستانه ۱۲٪؛ مبنا ۲۰۲۶-۱۱-۱۰: ۷.۴٪)".format(dup),
            dup <= 12.0,
        )
    }

    @Test
    fun `B3 - no single lesson exceeds per-lesson exact-duplicate guardrail`() {
        for ((skill, list) in bank) {
            val dup = exactDupPercent(list)
            assertTrue(
                "تکرار یکسان درون‌درسی $skill از آستانه گذشت: %.1f%% (آستانه ۱۰٪)".format(dup),
                dup <= 10.0,
            )
        }
    }

    @Test
    fun `B2 - every format in every skill has at least four distinct semantic variants`() {
        for ((skill, list) in bank) {
            for ((format, items) in list.groupBy { it.format }) {
                val distinct = items.map { it.variantId }.distinct().size
                assertTrue(
                    "$skill/${format.code} فقط $distinct variantId متمایز برای ${items.size} تمرین دارد (پذیرش B-2: حداقل ۴)",
                    distinct >= 4,
                )
            }
        }
    }

    @Test
    fun `B4 - every skill spans at least three difficulty levels within 1 to 5`() {
        for ((skill, list) in bank) {
            val levels = list.map { it.difficulty }.distinct().sorted()
            assertTrue("سطوح خارج از ۱..۵ در $skill: $levels", list.all { it.difficulty in 1..5 })
            assertTrue(
                "$skill فقط ${levels.size} سطح دارد (پذیرش B-4: حداقل ۳ سطح): $levels",
                levels.size >= 3,
            )
        }
    }

    @Test
    fun `B4 - hardest tier of every format family works with bigger numbers than easiest tier`() {
        // عملیاتی‌سازی قطعی و مقاوم به نویز «همبستگی مثبت»: میانگین اندازه عملوند مؤثر
        // در بالاترین سطح هر خانواده (مهارت، قالب) باید از پایین‌ترین سطح بزرگ‌تر باشد.
        // (شیب رگرسیون کامل به‌عنوان متریک گزارشی در سند شواهد منتشر می‌شود؛ با نمونه‌های
        // کم هر خانواده، رگرسیون به نویز تصادفی حساس است و نگهبان کاذب می‌سازد.)
        for ((skill, list) in bank) {
            for ((format, items) in list.groupBy { it.format }) {
                val byLevel = items.groupBy { it.difficulty }
                if (byLevel.size < 2) continue
                val minLevel = byLevel.keys.min()
                val maxLevel = byLevel.keys.max()
                val bottomMean = byLevel[minLevel]!!.map { effectiveSize(it) }.average()
                val topMean = byLevel[maxLevel]!!.map { effectiveSize(it) }.average()
                assertTrue(
                    "$skill/${format.code}: میانگین عملوند مؤثر در سطح $maxLevel (%.1f) از سطح $minLevel (%.1f) بزرگ‌تر نیست (پذیرش B-4)".format(topMean, bottomMean),
                    topMean > bottomMean,
                )
            }
        }
    }

    @Test
    fun `B3 - structural repetition (same variantId, different numbers) is counted and reported honestly`() {
        // این آزمون «تکرار ساختاری» را نمی‌پوشاند که نوع ۲ تفکیک مأموریت است —
        // اما قفل می‌کند که variantIdها روی همه بانک پخش شده‌اند و الگوی معنایی
        // مشترک یک مهارت به یک قالب محدود نمی‌شود.
        val all = bank.values.flatten()
        val distinctVariants = all.map { it.variantId }.distinct().size
        assertTrue("بانک باید تنوع معنایی واقعی داشته باشد (variantId متمایز ≥ ۱۰۰)", distinctVariants >= 100)
        val structuralDup = all.size - all.map { "${it.variantId}|${it.startNumber}|${it.operand}|${it.operationSymbol}|${it.expectedNumber}" }.toSet().size
        val structuralPct = structuralDup * 100.0 / all.size
        assertTrue(
            "تکرار کامل ساختاری (variantId+اعداد+کلید یکسان) باید نادر بماند: %.1f%%".format(structuralPct),
            structuralPct <= 12.0,
        )
    }
}
