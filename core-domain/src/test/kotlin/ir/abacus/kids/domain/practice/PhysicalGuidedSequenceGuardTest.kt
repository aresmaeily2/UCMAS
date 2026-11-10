package ir.abacus.kids.domain.practice

import ir.abacus.kids.domain.adaptive.ReviewInterleaver
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * گارد دنباله قطعی تمرین هدایت‌شده L0 (P0-R2 بند ۴ دستور ادامه).
 *
 * انتخاب سؤال در تمرین فیزیکی کاملاً قطعی است:
 *   rng = Random(skillId.hashCode()*31 + index*1013 + mode.ordinal)
 * و در پروفایل تازه هیچ مهارتی موعد مرور ندارد (بازتأیید در همین آزمون)،
 * پس سؤال‌های اول تمرین هدایت‌شده L0 همیشه همین‌هاست.
 *
 * آزمون instrumentation سفر کامل تمرین فیزیکی (P0R2InstrumentedTest) روی همین
 * دنباله سوار است: صورت سؤال روی صفحه با همین پرامپت‌ها مقایسه و پاسخ از
 * همین کلید تایپ می‌شود. اگر بانک/موتور عوض شود، همین آزمون در JVM قرمز
 * می‌شود و گارد می‌دهد که شواهد دستگاه با کد ناهم‌نسخه نشود.
 */
class PhysicalGuidedSequenceGuardTest {

    private data class Pinned(val index: Int, val id: String, val expected: Long, val prompt: String)

    /** خروجی واقعی موتور — با اجرای مستقیم PhysicalPracticeEngine تولید و مهر شده است
     *  (بازتولید مهر پس از بازطراحی بانک P1-2 — متریک‌ها در docs/education/EXERCISE-DIVERSITY-AUDIT.md) */
    private val pinned = listOf(
        Pinned(0, "bank_L0_BM_030", 0L, "چرتکه روی ۹ است؛ همه مهره‌ها را جمع کن تا صفر شود."),
        Pinned(1, "bank_L0_BM_043", 8L, "از ۲ شروع کن؛ ۷ اضافه و بعد ۱ کم کن."),
        Pinned(2, "bank_L0_BM_039", 1L, "از ۲ شروع کن؛ ۵ اضافه و بعد ۶ کم کن."),
        Pinned(3, "bank_L0_DO_046", 0L, "چرتکه روی ۶ است؛ همهٔ مهره‌ها را خاموش کن: ۶ − ۶ = ؟"),
        Pinned(4, "bank_L0_BM_030", 0L, "چرتکه روی ۹ است؛ همه مهره‌ها را جمع کن تا صفر شود."),
    )

    private fun liveSequence(): List<PracticeQuestion> {
        val masteries = emptyList<SkillMasteryState>()
        return (0..4).map { index ->
            val due = ReviewInterleaver.pickReviewSkill(index, masteries, System.currentTimeMillis())
            PhysicalPracticeEngine.nextQuestion(
                config = PracticeSessionConfig(PracticeMode.GUIDED, "L0", 10, null),
                questionIndexInSession = index,
                reviewSkillId = due?.skillId,
            )
        }
    }

    @Test
    fun `guided L0 sequence is deterministic and matches pinned evidence`() {
        // ۱) در پروفایل تازه هیچ مروری شتابان وجود ندارد (پایه قطعیت دنباله)
        val interleaveCheck = ReviewInterleaver.pickReviewSkill(
            4,
            listOf(
                SkillMasteryState("p", "L0", ir.abacus.kids.domain.model.MasteryStatus.LEARNING, 3, 6, 2, 0, null, null),
            ),
            System.currentTimeMillis(),
        )
        assertEquals("پروفایل تازه نباید مرور سررسیدشده داشته باشد", null, interleaveCheck)

        // ۲) دنباله زنده == دنباله مهرشده
        val live = liveSequence()
        for (p in pinned) {
            val q = live[p.index]
            assertEquals("شناسه سؤال شماره ${p.index} تغییر کرده", p.id, q.id)
            assertEquals("کلید پاسخ سؤال ${p.id} تغییر کرده", p.expected, q.expectedNumber)
            assertEquals("صورت سؤال ${p.id} تغییر کرده", p.prompt, q.promptFa)
            assertEquals("سؤال ${p.id} نباید مرور فاصله‌دار باشد", false, q.isReviewInterleave)
        }
    }

    @Test
    fun `pinned answers pass engine checking`() {
        for (p in pinned) {
            val q = liveSequence()[p.index]
            val check = PhysicalPracticeEngine.checkTypedAnswer(q, p.expected)
            assertTrue("پاسخ مهرشده ${p.expected} برای ${p.id} باید درست باشد", check.isCorrect)
            val wrong = PhysicalPracticeEngine.checkTypedAnswer(q, p.expected + 7)
            assertTrue("پاسخ غلط عمدی برای ${p.id} باید نادرست تشخیص داده شود", !wrong.isCorrect)
        }
    }

    @Test
    fun `committed sequence evidence matches generated content`() {
        val live = liveSequence()
        val sb = StringBuilder()
        sb.appendLine("# دنباله قطعی تمرین هدایت‌شده L0 (۵ سؤال اول)")
        sb.appendLine()
        sb.appendLine("انتخاب سؤال: `Random(skillId.hashCode()*31 + index*1013 + mode.ordinal)` روی بانک L0 با فیلتر شیوه GUIDED (BM/DO).")
        sb.appendLine("در پروفایل تازه مرور سررسیدشده وجود ندارد (تأیید در آزمون) ⇒ دنباله کاملاً قطعی است.")
        sb.appendLine("آزمون دستگاه (instrumentation) سفر کامل تمرین فیزیکی را روی همین دنباله اجرا می‌کند.")
        sb.appendLine()
        for ((i, q) in live.withIndex()) {
            sb.appendLine("## سؤال ${i + 1} (اندیس جلسه $i)")
            sb.appendLine()
            sb.appendLine("- شناسه: `${q.id}` — نوع: ${q.format.code} — دشواری: ${q.difficulty}")
            sb.appendLine("- صورت سؤال: «${q.promptFa}»")
            sb.appendLine("- شروع=${q.startNumber} عملیات=${q.operationSymbol} عملوند=${q.operand} ⇒ پاسخ درست: **${q.expectedNumber}**")
            sb.appendLine("- منبع: ${q.sourceLabel}")
            sb.appendLine()
        }
        val root = repoRoot()
        val file = File(root, "docs/reports/evidence/physical-guided-l0-sequence.md")
        if (!file.exists()) {
            file.parentFile.mkdirs()
            file.writeText(sb.toString())
            org.junit.Assert.fail("فایل شواهد ساخته شد؛ دوباره اجرا کنید تا هم‌نسخه‌بودن تأیید شود")
        }
        assertEquals("docs/reports/evidence/physical-guided-l0-sequence.md با خروجی کد هم‌نسخه نیست", sb.toString(), file.readText())
    }

    private fun repoRoot(): File {
        var dir = File(System.getProperty("user.dir"))
        repeat(6) {
            if (File(dir, "core-domain").isDirectory && File(dir, "docs").isDirectory) return dir
            dir = dir.parentFile ?: return@repeat
        }
        error("ریشه مخزن پیدا نشد از user.dir=${System.getProperty("user.dir")}")
    }
}
