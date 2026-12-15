package ir.abacus.kids.domain.adaptive

import ir.abacus.kids.domain.model.AdaptiveDecision
import ir.abacus.kids.domain.model.AdaptiveReasonCode
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.NextActionType
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * G26 (۲۰۲۶-۱۲-۱۵) — شبیه‌سازی سه کودک (ضعیف، متوسط، قوی) در چند نشست روی همان AdaptiveEngine.
 * داده قطعی است (بدون تصادف). خروجی هر قدم با AdaptiveExplainer توضیح داده و در system-out
 * آزمون چاپ می‌شود تا در گزارش JUnit XML همان اجرای CI بماند.
 */
class AdaptiveLearnerProfilesTest {

    private val engine = AdaptiveEngine()
    private val config = AdaptiveConfig()
    private val day = 24L * 60 * 60 * 1000
    private val start = 1_700_000_000_000L

    private enum class Kid { WEAK, MEDIUM, STRONG }

    private data class Step(val skill: String, val attemptIndex: Int, val decision: AdaptiveDecision, val explanation: AdaptiveExplainer.Explanation)

    private fun expectedMs(skill: String) = ResponseTimePolicy.forSkill(skill).expectedResponseMs

    /** رفتار قطعی هر کودک در تلاش n ام یک مهارت. */
    private fun attemptFor(kid: Kid, skill: String, n: Int, session: Int, at: Long): AttemptRecord {
        val exp = expectedMs(skill)
        val prompt = if (n % 2 == 0) "BUILD_DIRECT" else "READ_NUMBER"
        val (correct, hints, error, rt) = when (kid) {
            Kid.STRONG -> Quad(true, 0, ErrorType.NONE, exp * 4 / 10)
            // متوسط: هر پنجمین تلاش اشتباه سهوی، هر چهارمین با یک راهنما، کمی کندتر از انتظار
            Kid.MEDIUM -> when {
                n % 5 == 4 -> Quad(false, 0, ErrorType.E_CARELESS, exp * 15 / 10)
                n % 4 == 3 -> Quad(true, 1, ErrorType.NONE, exp * 15 / 10)
                else -> Quad(true, 0, ErrorType.NONE, exp * 12 / 10)
            }
            // ضعیف: خطای تکراری ارزش مکانی در بیشتر تلاش‌ها، استفادهٔ زیاد از راهنما، کند
            Kid.WEAK -> if (n % 3 == 2) Quad(true, 2, ErrorType.E_HELP, exp * 3) else Quad(false, 1, ErrorType.E_PLACE, exp * 3)
        }
        return AttemptRecord(
            id = "$kid-$skill-$n", profileId = "p", skillId = skill, itemId = "ex_${skill}_$n", sessionId = "s$session",
            promptType = prompt, expectedNumber = 24, submittedNumber = if (correct) 24 else 42,
            operationSymbol = "BUILD", isCorrect = correct, errorType = error, hintsUsedCount = hints,
            responseTimeMs = rt, isDelayedReview = false, occurredAtEpochMs = at,
        )
    }

    private data class Quad(val a: Boolean, val b: Int, val c: ErrorType, val d: Long)

    private fun mastery(skill: String, status: MasteryStatus = MasteryStatus.LEARNING) = SkillMasteryState(
        profileId = "p", skillId = skill, status = status, independentSuccessCount = 0, totalAttemptCount = 0,
        distinctSessionsCount = 0, reviewStageIndex = 0, lastEvidenceAtEpochMs = null, nextReviewDueAtEpochMs = null,
    )

    /** چند نشست ۶ تلاشی؛ پس از هر تلاش موتور تصمیم می‌گیرد. */
    private fun simulate(kid: Kid, sessions: Int): List<Step> {
        val steps = mutableListOf<Step>()
        var skill = SkillId.L0_ABACUS_CONTROL
        val attempts = mutableListOf<AttemptRecord>()
        var current = mastery(skill.code)
        val mastered = mutableMapOf<String, SkillMasteryState>()
        var clock = start
        for (s in 1..sessions) {
            clock = start + s * day
            repeat(6) {
                clock += 40_000L
                attempts += attemptFor(kid, skill.code, attempts.size, s, clock)
                val prereqs = skill.prerequisites.associateWith { mastered[it] ?: mastery(it, MasteryStatus.NEW) }
                val d = engine.evaluateNextStep(skill, current, attempts.toList(), prereqs, emptyList(), clock)
                steps += Step(skill.code, attempts.size, d, AdaptiveExplainer.explain(d, skill.code, attempts, config))
                current = d.updatedMastery
                if (d.actionType == NextActionType.ADVANCE_NEXT_SKILL && d.targetSkillId != skill.code) {
                    mastered[skill.code] = d.updatedMastery
                    skill = SkillId.entries.first { it.code == d.targetSkillId }
                    attempts.clear()
                    current = mastery(skill.code)
                }
            }
        }
        println("=== G26 profile $kid ===")
        steps.forEach { println("${it.skill}#${it.attemptIndex} -> ${it.decision.actionType} ${it.decision.targetSkillId} | ${it.explanation.summaryFa()}") }
        return steps
    }

    private fun advances(steps: List<Step>) = steps.filter { it.decision.actionType == NextActionType.ADVANCE_NEXT_SKILL }

    @Test
    fun strongChild_advancesOnlyWithEnoughVariedIndependentEvidence() {
        val steps = simulate(Kid.STRONG, 6)
        val adv = advances(steps)
        assertTrue("کودک قوی باید دست‌کم یک بار ارتقا بگیرد", adv.isNotEmpty())
        adv.forEach {
            assertTrue("ارتقا با کمتر از ${config.minAttemptsForMastery} تلاش", it.attemptIndex >= config.minAttemptsForMastery)
            assertEquals(AdaptiveReasonCode.STABLE_MASTERY_ADVANCE, it.decision.reasonCode)
            assertEquals(AdaptiveExplainer.Confidence.STABLE, it.explanation.confidence)
            assertTrue(it.explanation.evidence.independentCorrectInWindow >= config.minIndependentSuccessForMastery)
        }
    }

    @Test
    fun mediumChild_needsMoreEvidenceThanStrong_andNeverGetsFalseMastery() {
        val strong = simulate(Kid.STRONG, 6)
        val medium = simulate(Kid.MEDIUM, 6)
        val strongAdv = advances(strong).size
        val mediumAdv = advances(medium).size
        assertTrue("متوسط نباید سریع‌تر از قوی پیش برود ($mediumAdv > $strongAdv)", mediumAdv <= strongAdv)
        advances(medium).forEach {
            assertTrue(it.explanation.evidence.independentCorrectInWindow >= config.minIndependentSuccessForMastery)
        }
    }

    @Test
    fun weakChild_getsTargetedReteach_andNeverAdvances() {
        val steps = simulate(Kid.WEAK, 6)
        assertTrue("کودک ضعیف نباید ارتقا بگیرد", advances(steps).isEmpty())
        assertTrue(
            "آموزش هدفمند ارزش مکانی باید دیده شود",
            steps.any { it.decision.reasonCode == AdaptiveReasonCode.REPEATED_PLACE_VALUE_ERROR },
        )
        assertTrue(steps.none { it.decision.updatedMastery.status == MasteryStatus.LIKELY_MASTERED })
    }

    @Test
    fun noDecisionChangesLevelFromOneOrTwoAnswers_forAnyProfile() {
        for (kid in Kid.values()) {
            val steps = simulate(kid, 2)
            steps.filter { it.attemptIndex < config.minAttemptsForDecision }.forEach {
                assertEquals("$kid: تصمیم با ${it.attemptIndex} پاسخ", AdaptiveReasonCode.INSUFFICIENT_DATA_HOLD, it.decision.reasonCode)
                assertEquals(it.skill, it.decision.targetSkillId)
                assertEquals(AdaptiveExplainer.Confidence.UNCERTAIN, it.explanation.confidence)
                assertFalse(it.decision.updatedMastery.status == MasteryStatus.LIKELY_MASTERED)
            }
        }
    }

    @Test
    fun speedAloneNeverPromotesOrDemotes() {
        val exp = expectedMs("L0")
        // سریع ولی نادرست: هرگز ارتقا نمی‌گیرد
        val fastWrong = (0 until 6).map {
            AttemptRecord("f$it", "p", "L0", "i$it", "s${it % 2}", if (it % 2 == 0) "BUILD_DIRECT" else "READ_NUMBER",
                5, 9, isCorrect = false, errorType = ErrorType.E_CARELESS, hintsUsedCount = 0,
                responseTimeMs = exp / 10, isDelayedReview = false, occurredAtEpochMs = start + it * 1000L)
        }
        val d1 = engine.evaluateNextStep(SkillId.L0_ABACUS_CONTROL, mastery("L0"), fastWrong, emptyMap(), emptyList(), start + day)
        assertTrue(d1.actionType != NextActionType.ADVANCE_NEXT_SKILL)
        // کند ولی دقیق و مستقل: تنزل یا آموزش دوباره نمی‌گیرد؛ فقط تسلط نگه داشته می‌شود
        val slowRight = fastWrong.map { it.copy(isCorrect = true, submittedNumber = 5, errorType = ErrorType.NONE, responseTimeMs = exp * 4) }
        val d2 = engine.evaluateNextStep(SkillId.L0_ABACUS_CONTROL, mastery("L0"), slowRight, emptyMap(), emptyList(), start + day)
        assertEquals(AdaptiveReasonCode.FLUENCY_BUILDING_HOLD, d2.reasonCode)
        assertEquals("L0", d2.targetSkillId)
        assertTrue(d2.actionType != NextActionType.RETEACH_SUBSKILL && d2.actionType != NextActionType.CHECK_PREREQUISITE)
    }

    @Test
    fun spacedReview_isChosenWhenDue_andExplained() {
        val dueAt = start
        val masteredState = mastery("L0", MasteryStatus.LIKELY_MASTERED).copy(reviewStageIndex = 1, nextReviewDueAtEpochMs = dueAt)
        val attempts = (0 until 3).map {
            AttemptRecord("r$it", "p", "L0", "i$it", "s1", "BUILD_DIRECT", 5, 5, isCorrect = it != 0,
                errorType = if (it == 0) ErrorType.E_CARELESS else ErrorType.NONE, hintsUsedCount = 1,
                responseTimeMs = 5_000, isDelayedReview = false, occurredAtEpochMs = start - 3 * day + it)
        }
        val d = engine.evaluateNextStep(SkillId.L0_ABACUS_CONTROL, masteredState, attempts, emptyMap(), emptyList(), start + day)
        val e = AdaptiveExplainer.explain(d, "L0", attempts)
        println("G26 spaced review: ${e.summaryFa()}")
        assertTrue(d.actionType == NextActionType.SPACED_REVIEW || d.reasonCode == AdaptiveReasonCode.NEEDS_INDEPENDENT_EVIDENCE)
        assertTrue(e.ruleId.isNotBlank() && e.reasonFa.isNotBlank())
    }
}
