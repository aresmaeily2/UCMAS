package ir.abacus.kids.domain.exercises

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست نگهبان تنوع بانک تمرین (مأموریت ۴۲ منشور — «کیفیت تمرین مهم‌تر از تعداد»؛
 * بک‌لاگ P1-2 در docs/BACKLOG-45.md).
 *
 * این تست «وضعیت فعلی» را قفل می‌کند تا هر تغییر آیندهٔ ژنراتور نتواند تنوع را
 * بی‌سروصدا تخریب کند؛ آستانه‌ها بر اساس ممیزی واقعی ۲۰۲۶-۱۱-۰۷ (اجرای قطعی با
 * seedهای ثبت‌شده) تعیین شده‌اند:
 *   تکرار سراسری ۳۳٫۲٪ (شامل تکرار بین‌درسی — L4/L5 اسپک یکسان دارند)،
 *   بدترین درس L3 با ۴۵٪، سپس L1 با ۴۳٪.
 * آستانهٔ هدف کیفی (حذف تقریباً کامل تکرار الگو) یک بک‌لاگ مستقل است (P1-2 در
 * docs/BACKLOG-45.md) و با گسترش الگوهای پرامپت در چرخهٔ بعدی سخت‌گیرانه‌تر می‌شود.
 */
class ExerciseBankDiversityTest {

    private val bank: Map<String, List<GeneratedExercise>> = ExerciseBankGenerator.fullBank()

    @Test
    fun `overall duplicate prompt ratio stays within locked guardrail`() {
        val all = bank.values.flatten()
        val unique = all.map { it.promptFa }.toSet().size
        val dupPercent = (all.size - unique) * 100.0 / all.size
        assertTrue(
            "تکرار سراسری پرامپت‌ها از آستانهٔ نگهبان گذشت: ${String.format("%.1f", dupPercent)}% (آستانه ۳۵٪؛ ممیزی ۲۰۲۶-۱۱-۰۷: ۳۳٫۲٪)",
            dupPercent <= 35.0,
        )
    }

    @Test
    fun `no single lesson exceeds per-lesson duplicate guardrail`() {
        for ((skill, list) in bank) {
            val unique = list.map { it.promptFa }.toSet().size
            val dupPercent = (list.size - unique) * 100.0 / list.size
            assertTrue(
                "تکرار درون‌درسی $skill از آستانه گذشت: ${String.format("%.1f", dupPercent)}% (آستانه ۵۰٪)",
                dupPercent <= 50.0,
            )
        }
    }

    @Test
    fun `every format uses at least two distinct prompt patterns per skill`() {
        for ((skill, list) in bank) {
            for (format in list.map { it.format }.toSet()) {
                val sub = list.filter { it.format == format }
                val distinct = sub.map { it.promptFa }.toSet().size
                assertTrue(
                    "قالب ${format.code} در $skill فقط $distinct الگوی پرامپت متمایز برای ${sub.size} تمرین دارد (حداقل ۲ لازم است)",
                    distinct >= 2,
                )
            }
        }
    }

    @Test
    fun `difficulty ladder spans more than one level in every skill`() {
        for ((skill, list) in bank) {
            val levels = list.map { it.difficulty }.toSet()
            assertTrue(
                "نردبان سختی $skill تک‌سطحی است: $levels (حداقل ۲ سطح لازم)",
                levels.size >= 2,
            )
        }
    }
}
