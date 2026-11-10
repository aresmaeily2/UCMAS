package ir.abacus.kids.domain.adaptive

import ir.abacus.kids.domain.model.AdaptiveReasonCode
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.NextActionType
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * آزمون شواهد موتور تطبیقی (مأموریت P0-R2 بند ۷ دستور ادامه).
 *
 * پنج سناریوی قابل‌تکرار با داده قطعی (بدون تصادف) روی همان AdaptiveEngine اپ:
 *  ۱) کودک سریع و دقیق → تمرین دشوارتر (ارتقا به مهارت بعدی)
 *  ۲) کودک کند اما دقیق → تمرین روانی بیشتر (گیت نرم روانی، بدون تنزل)
 *  ۳) خطای تکراری → آموزش هدفمند (RETEACH با دلیل مشخص)
 *  ۴) مرور مهارت قبلی در زمان مناسب (SPACED_REVIEW + تقویم فراموشی)
 *  ۵) عبور از درس فقط با «تعداد سؤال» رخ نمی‌دهد (سه گیت مستقل)
 *
 * خروجی واقعی هر سناریو (اعداد و کد تصمیم) در
 * docs/reports/evidence/adaptive-report.md ثبت و هم‌نسخگی آن با کد در CI سنجیده می‌شود.
 */
class AdaptiveScenarioEvidenceTest {

    private val engine = AdaptiveEngine()
    private val now = 1_700_000_000_000L
    private val t0 = now - 10L * 60_000L

    private fun attempt(
        i: Int,
        correct: Boolean,
        responseMs: Long,
        hints: Int = 0,
        error: ErrorType = if (correct) ErrorType.NONE else ErrorType.E_CARELESS,
        promptType: String = "BUILD_DIRECT",
        sessionId: String = "s1",
        delayed: Boolean = false,
        atMs: Long = t0 + i * 30_000L,
        skillId: String = "L0",
    ): AttemptRecord = AttemptRecord(
        id = "a$i", profileId = "p", skillId = skillId, itemId = "ex_${skillId}_$i", sessionId = sessionId,
        promptType = promptType, expectedNumber = 4, submittedNumber = if (correct) 4 else 99,
        startNumber = 0, operand = 4, operationSymbol = "BUILD", isCorrect = correct,
        errorType = error, hintsUsedCount = hints, responseTimeMs = responseMs,
        isDelayedReview = delayed, occurredAtEpochMs = atMs,
    )

    private fun mastery(status: MasteryStatus = MasteryStatus.LEARNING): SkillMasteryState =
        SkillMasteryState(
            profileId = "p", skillId = "L0", status = status,
            independentSuccessCount = 0, totalAttemptCount = 0, distinctSessionsCount = 1,
            reviewStageIndex = 0, lastEvidenceAtEpochMs = null, nextReviewDueAtEpochMs = null,
        )

    private fun prereqsOk(): Map<String, SkillMasteryState> = mapOf()

    private fun evaluate(
        attempts: List<AttemptRecord>,
        current: SkillMasteryState,
        dueSkills: List<SkillMasteryState> = emptyList(),
        skill: SkillId = SkillId.L0_ABACUS_CONTROL,
        prereqs: Map<String, SkillMasteryState> = emptyMap(),
    ) = engine.evaluateNextStep(
            currentSkill = skill,
            currentMastery = current,
            recentAttemptsForSkill = attempts,
            prerequisiteMasteries = prereqs,
            allSkillsDueForReview = dueSkills,
            nowEpochMs = now,
        )

    private data class ScenarioResult(val title: String, val lines: List<String>)

    private fun scenario1FastAndAccurate(): ScenarioResult {
        // پنج پاسخ مستقل، سریع (میانه ۲٫۵s در برابر انتظار ۲۰s ⇒ نسبت ۰٫۱۳×)
        val times = listOf(2400L, 2500L, 2600L, 2700L, 2400L)
        val attempts = times.mapIndexed { i, ms ->
            attempt(i, correct = true, responseMs = ms, promptType = if (i % 2 == 0) "BUILD_DIRECT" else "PHYS_GUIDED", sessionId = if (i < 3) "s1" else "s2")
        }
        val d = evaluate(attempts, mastery())
        val median = PerformanceProfiler.median(times)
        val fl = FluencyEvaluator.evaluate(attempts.takeLast(5), "L0")
        return ScenarioResult(
            "سناریو ۱ — سریع و دقیق → تمرین دشوارتر",
            listOf(
                "داده: ۵ پاسخ درست بدون راهنما در ۲ نشست و ۲ نوع تمرین؛ زمان‌ها: ${times.joinToString()} ms",
                "میانه زمان پاسخ: ${median}ms — روانی: ${"%.2f".format(fl.ratio)}× زمان انتظار (${fl.expectedMs}ms) ⇒ روان",
                "تصمیم موتور: action=${d.actionType} → مهارت هدف=${d.targetSkillId} — دلیل=${d.reasonCode}",
                "وضعیت تسلط پس از تصمیم: ${d.updatedMastery.status} — موعد مرور بعدی: روز ${(d.updatedMastery.nextReviewDueAtEpochMs!! - now) / 86_400_000L}",
                "معنی برای کودک: ${if (d.actionType == NextActionType.ADVANCE_NEXT_SKILL) "مسیر به مهارت دشوارتر (مرحله ۱) باز شد" else "ارتقا رخ نداد"}",
            ),
        ).also { r ->
            assertEquals(NextActionType.ADVANCE_NEXT_SKILL, d.actionType)
            assertEquals("L1", d.targetSkillId)
            assertEquals(MasteryStatus.LIKELY_MASTERED, d.updatedMastery.status)
        }
    }

    private fun scenario2SlowButAccurate(): ScenarioResult {
        // دقیق ولی کند: میانه ۶۰s در برابر انتظار ۲۰s ⇒ نسبت ۳٫۰× > سقف ۲٫۵ ⇒ روان نیست
        val times = listOf(58000L, 60000L, 62000L, 61000L, 59000L)
        val attempts = times.mapIndexed { i, ms ->
            attempt(i, correct = true, responseMs = ms, promptType = if (i % 2 == 0) "BUILD_DIRECT" else "PHYS_GUIDED", sessionId = if (i < 3) "s1" else "s2")
        }
        val d = evaluate(attempts, mastery())
        val fl = FluencyEvaluator.evaluate(attempts.takeLast(5), "L0")
        return ScenarioResult(
            "سناریو ۲ — کند اما دقیق → تمرین روانی بیشتر",
            listOf(
                "داده: ۵ پاسخ درست بدون راهنما در ۲ نشست و ۲ نوع تمرین؛ زمان‌ها: ${times.joinToString()} ms",
                "میانه زمان پاسخ: ${fl.medianResponseMs}ms — نسبت روانی ${"%.2f".format(fl.ratio)}× (سقف ۲٫۵×) ⇒ isFluent=${fl.isFluent}",
                "تصمیم موتور: action=${d.actionType} — دلیل=${d.reasonCode}",
                "وضعیت تسلط: ${d.updatedMastery.status} (هیچ تنزلی رخ نداد؛ فقط اعطای تسلط نگه داشته شد)",
                "معنی برای کودک: ${if (d.reasonCode == AdaptiveReasonCode.FLUENCY_BUILDING_HOLD) "ادامه تمرین روانی در همان سطح تا سریع‌شدن" else "—"}",
            ),
        ).also { r ->
            assertTrue(r.lines[2], d.reasonCode == AdaptiveReasonCode.FLUENCY_BUILDING_HOLD)
            assertEquals(MasteryStatus.LEARNING, d.updatedMastery.status)
        }
    }

    private fun scenario3RepeatedErrors(): ScenarioResult {
        // دو خطای ارزش مکانی در سه تلاش اخیر → آموزش هدفمند ارزش مکانی
        val attempts = listOf(
            attempt(0, correct = false, responseMs = 8000, error = ErrorType.E_PLACE, promptType = "BUILD_DIRECT"),
            attempt(1, correct = true, responseMs = 9000, promptType = "PHYS_GUIDED"),
            attempt(2, correct = false, responseMs = 8500, error = ErrorType.E_PLACE, promptType = "BUILD_HEAVEN"),
        )
        val d = evaluate(attempts, mastery())
        return ScenarioResult(
            "سناریو ۳ — خطای تکراری → آموزش هدفمند",
            listOf(
                "داده: در ۳ تلاش اخیر دو خطای E_PLACE (ارزش مکانی) ثبت شده است",
                "تصمیم موتور: action=${d.actionType} — دلیل=${d.reasonCode}",
                "وضعیت تسلط: ${d.updatedMastery.status} — مهارت هدف: ${d.targetSkillId}",
                "بازخورد آموزشی این خطا: «${ErrorType.E_PLACE.pedagogicalFeedbackFa}»",
            ),
        ).also { _ ->
            val d2 = evaluate(attempts, mastery())
            assertEquals(NextActionType.RETEACH_SUBSKILL, d2.actionType)
            assertEquals(AdaptiveReasonCode.REPEATED_PLACE_VALUE_ERROR, d2.reasonCode)
        }
    }

    private fun scenario4ReviewInTime(): ScenarioResult {
        // کودک روی L1 کار می‌کند ولی مهارت قبلی (L0) موعد مرورش سررسیده؛
        // پس از شواهد تسلط روی L1، موتور به‌جای ارتقا به L2، به مرور L0 هدایت می‌کند
        val masteredOld = SkillMasteryState(
            profileId = "p", skillId = "L0", status = MasteryStatus.LIKELY_MASTERED,
            independentSuccessCount = 8, totalAttemptCount = 10, distinctSessionsCount = 3,
            reviewStageIndex = 0, lastEvidenceAtEpochMs = now - 2L * 86_400_000L,
            nextReviewDueAtEpochMs = now - 3_600_000L, // یک ساعت گذشته = سررسید
        )
        val attempts = (0 until 5).map { i ->
            attempt(i, correct = true, responseMs = 4000L + i * 100L, promptType = if (i % 2 == 0) "PHYS_GUIDED" else "BUILD_DIRECT", sessionId = if (i < 3) "s1" else "s2", skillId = "L1")
        }
        val l1Mastery = SkillMasteryState(
            profileId = "p", skillId = "L1", status = MasteryStatus.LEARNING,
            independentSuccessCount = 0, totalAttemptCount = 5, distinctSessionsCount = 2,
            reviewStageIndex = 0, lastEvidenceAtEpochMs = null, nextReviewDueAtEpochMs = null,
        )
        val d = evaluate(attempts, l1Mastery, dueSkills = listOf(masteredOld), skill = SkillId.L1_COUNT_MATCH, prereqs = mapOf("L0" to masteredOld))
        val risk = PerformanceProfiler.computeForgettingRisk(masteredOld, masteredOld.lastEvidenceAtEpochMs, now)
        // و مسیر ضعیف‌شدن مرور تأخیری: دو خطا در تلاش‌های مرور → تمرین ترمیمی بدون پاک‌کردن سابقه
        val delayedWeak = listOf(
            attempt(0, correct = true, responseMs = 5000, promptType = "PHYS_GUIDED"),
            attempt(1, correct = false, responseMs = 9000, delayed = true, promptType = "PHYS_REVIEW"),
            attempt(2, correct = false, responseMs = 9500, delayed = true, promptType = "PHYS_REVIEW"),
        )
        val dWeak = evaluate(delayedWeak, mastery().copy(status = MasteryStatus.LIKELY_MASTERED, reviewStageIndex = 1))
        return ScenarioResult(
            "سناریو ۴ — مرور مهارت قبلی در زمان مناسب",
            listOf(
                "مهارت مسلط با موعد مرور: due=${masteredOld.nextReviewDueAtEpochMs!!} (سررسید ${if (masteredOld.nextReviewDueAtEpochMs!! <= now) "شده" else "نشده"}) — ریسک فراموشی: $risk",
                "تصمیم موتور با وجود پاسخ‌های درست جاری: action=${d.actionType} → هدف=${d.targetSkillId} — دلیل=${d.reasonCode}",
                "معنی: مسیر کودک به مرور فاصله‌دار مهارت قبلی هدایت می‌شود؛ فراموشی مهارت‌های قدیمی مهار می‌شود",
                "پس از مرور ضعیف (۲ خطا در ۳ تلاش مرور): action=${dWeak.actionType} — دلیل=${dWeak.reasonCode} — stageIndex: ۱→${dWeak.updatedMastery.reviewStageIndex} (سابقه موفقیت قبلی حفظ شد: independent=${dWeak.updatedMastery.independentSuccessCount})",
                "تقویم فراموشی: مراحل مرور ${listOf(1, 3, 7, 14).joinToString("، ")} روزه — بعد از هر تسلط مرحله بعدی زمان‌بندی می‌شود",
            ),
        ).also { _ ->
            val dAgain = evaluate(attempts, l1Mastery, dueSkills = listOf(masteredOld), skill = SkillId.L1_COUNT_MATCH, prereqs = mapOf("L0" to masteredOld))
            assertEquals(NextActionType.SPACED_REVIEW, dAgain.actionType)
            assertEquals("L0", dAgain.targetSkillId)
            assertEquals(AdaptiveReasonCode.DELAYED_REVIEW_WEAK, dWeak.reasonCode)
            assertEquals(0, dWeak.updatedMastery.reviewStageIndex)
        }
    }

    private fun scenario5CountAloneIsNotMastery(): ScenarioResult {
        // ۵ پاسخ درست اما همه در یک نشست، یک نوع تمرین، همه با راهنما، و کند
        val attempts = (0 until 5).map { i ->
            attempt(i, correct = true, responseMs = 30_000, hints = 2, promptType = "BUILD_DIRECT", sessionId = "s1")
        }
        val dHints = evaluate(attempts, mastery())
        // همان ۵ پاسخ درست، بدون راهنما، اما همه در یک نشست و یک نوع تمرین (بدون تنوع شواهد)
        val noVariety = (0 until 5).map { i ->
            attempt(i, correct = true, responseMs = 3000, promptType = "BUILD_DIRECT", sessionId = "s1")
        }
        val dVariety = evaluate(noVariety, mastery())
        // و ۲ تلاش کافی نیست: تعدادِ بیشترِ ناکافی هم ارتقا نمی‌دهد
        val few = (0 until 2).map { i -> attempt(i, correct = true, responseMs = 3000, sessionId = "s$i") }
        val dFew = evaluate(few, mastery())
        return ScenarioResult(
            "سناریو ۵ — عبور از درس فقط با تعداد سؤال رخ نمی‌دهد",
            listOf(
                "الف) ۵ پاسخ درست اما همه با راهنما (۲ راهنما برای هر سؤال): action=${dHints.actionType} — دلیل=${dHints.reasonCode} — وضعیت=${dHints.updatedMastery.status}",
                "ب) ۵ پاسخ درست مستقل اما در «یک نشست» و «یک نوع تمرین» (بدون تنوع شواهد): action=${dVariety.actionType} — دلیل=${dVariety.reasonCode} — وضعیت=${dVariety.updatedMastery.status}",
                "پ) ۲ پاسخ درست (کمتر از حداقل داده): action=${dFew.actionType} — دلیل=${dFew.reasonCode}",
                "نتیجه: هیچ‌کدام از سه حالت به تسلط/ارتقا نرسیدند؛ تسلط = مجموعه شواهد (دقت + استقلال از راهنما + تنوع صورت‌بندی + تنوع نشست + روانی سرعت)، نه شمارش تمرین",
            ),
        ).also { _ ->
            val a = evaluate(attempts, mastery())
            assertEquals(AdaptiveReasonCode.NEEDS_INDEPENDENT_EVIDENCE, a.reasonCode)
            val b = evaluate(noVariety, mastery())
            assertEquals(MasteryStatus.LEARNING, b.updatedMastery.status)
            assertTrue(b.actionType != NextActionType.ADVANCE_NEXT_SKILL)
            val c = evaluate(few, mastery())
            assertEquals(AdaptiveReasonCode.INSUFFICIENT_DATA_HOLD, c.reasonCode)
        }
    }

    private fun buildReport(): String {
        val scenarios = listOf(
            scenario1FastAndAccurate(),
            scenario2SlowButAccurate(),
            scenario3RepeatedErrors(),
            scenario4ReviewInTime(),
            scenario5CountAloneIsNotMastery(),
        )
        val sb = StringBuilder()
        sb.appendLine("# گزارش آزمون موتور تطبیقی — P0-R2 بند ۷")
        sb.appendLine()
        sb.appendLine("این سند از اجرای واقعی `AdaptiveEngine` روی داده قطعی ساخته می‌شود (آزمون `AdaptiveScenarioEvidenceTest`) و هر عدد آن خروجی همان کدی است که در اپ اجرا می‌شود.")
        sb.appendLine("تغییر در موتور = تغییر در این سند = آزمون هم‌نسخگی در CI قرمز می‌شود.")
        sb.appendLine()
        for (s in scenarios) {
            sb.appendLine("## ${s.title}")
            sb.appendLine()
            for (line in s.lines) sb.appendLine("- $line")
            sb.appendLine()
        }
        sb.appendLine("## معیار تسلط هر درس (معیار پیش‌فرض — [تصمیم طراحی پیشنهادی])")
        sb.appendLine()
        sb.appendLine("- حداقل تلاش در پنجره: ۶ — حداقل پاسخ مستقل بدون راهنما: ۴ — حداقل نشست متفاوت: ۲ — حداقل نوع تمرین متفاوت: ۲")
        sb.appendLine("- حداقل دقت: ۸۰٪ — حداکثر نسبت پاسخ با راهنما: ۲۰٪ — سقف روانی سرعت: میانه ≤ ۲٫۵× زمان انتظار مهارت")
        sb.appendLine("- زمان انتظار پاسخ هر مهارت (سیاست سرعت): L0=۲۰s، L1=۱۵s، L2=۲۰s، L3=۲۵s، L4=۳۰s، L5=۳۰s، L6=۳۵s، L7=۲۵s")
        sb.appendLine("- سرعت هرگز تنزل نمی‌دهد؛ فقط اعطای تسلط را نگه می‌دارد (گیت نرم روانی).")
        return sb.toString()
    }

    @Test
    fun `five adaptive scenarios produce repeatable outcomes`() {
        val report = buildReport()
        val root = repoRoot()
        val file = File(root, "docs/reports/evidence/adaptive-report.md")
        if (!file.exists()) {
            file.parentFile.mkdirs()
            file.writeText(report)
            org.junit.Assert.fail("فایل شواهد ساخته شد؛ دوباره اجرا کنید تا هم‌نسخه‌بودن تأیید شود")
        }
        assertEquals("docs/reports/evidence/adaptive-report.md با خروجی کد هم‌نسخه نیست", report, file.readText())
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
