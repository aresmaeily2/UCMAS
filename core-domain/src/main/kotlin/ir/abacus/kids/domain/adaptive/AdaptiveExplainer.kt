package ir.abacus.kids.domain.adaptive

import ir.abacus.kids.domain.model.AdaptiveDecision
import ir.abacus.kids.domain.model.AdaptiveReasonCode
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType

/**
 * G26 — توضیح‌پذیری انتخاب سؤال بعدی (۲۰۲۶-۱۲-۱۵).
 *
 * برای هر تصمیم [AdaptiveEngine] می‌گوید کدام قاعده اعمال شد، با چه شواهدی، و اطمینان موتور
 * به وضعیت کودک چقدر است. هیچ عددی ساخته نمی‌شود: همهٔ شواهد از همان تلاش‌هایی شمرده می‌شود
 * که به موتور داده شده است. داده‌ی ناکافی همیشه «نامشخص» گزارش می‌شود، نه تسلط.
 */
object AdaptiveExplainer {

    enum class Confidence(val labelFa: String) {
        UNCERTAIN("نامشخص — دادهٔ کافی نیست"),
        DEVELOPING("در حال شکل‌گیری"),
        STABLE("پایدار"),
    }

    data class Evidence(
        val attemptsInSkill: Int,
        val windowSize: Int,
        val independentCorrectInWindow: Int,
        val hintedInLastThree: Int,
        val distinctPromptTypesInWindow: Int,
        val distinctSessions: Int,
        val dominantErrorInLastThree: ErrorType?,
        val medianResponseMs: Long,
        val expectedResponseMs: Long,
    )

    data class Explanation(
        val ruleId: String,
        val reasonCode: AdaptiveReasonCode,
        val reasonFa: String,
        val confidence: Confidence,
        val evidence: Evidence,
        val targetSkillId: String,
    ) {
        /** متن یک‌خطی برای والد/بازبین؛ نام یا شناسهٔ کودک در آن نیست. */
        fun summaryFa(): String =
            "$ruleId — ${reasonCode.name}: $reasonFa (اطمینان: ${confidence.labelFa}؛ " +
                "تلاش‌ها: ${evidence.attemptsInSkill}، مستقلِ درست در پنجره: ${evidence.independentCorrectInWindow}/${evidence.windowSize}، " +
                "صورت‌بندی‌های متفاوت: ${evidence.distinctPromptTypesInWindow}، نشست‌ها: ${evidence.distinctSessions})"
    }

    /** نگاشت کد دلیل به قاعدهٔ موتور (همان شماره‌گذاری توضیحات AdaptiveEngine). */
    fun ruleFor(code: AdaptiveReasonCode): String = when (code) {
        AdaptiveReasonCode.PREREQUISITE_UNCERTAIN -> "R1"
        AdaptiveReasonCode.REPEATED_PLACE_VALUE_ERROR,
        AdaptiveReasonCode.REPEATED_COMPLEMENT_ERROR,
        AdaptiveReasonCode.REPEATED_REPRESENTATION_ERROR -> "R2"
        AdaptiveReasonCode.NEEDS_INDEPENDENT_EVIDENCE -> "R3"
        AdaptiveReasonCode.STABLE_MASTERY_ADVANCE -> "R4"
        AdaptiveReasonCode.DELAYED_REVIEW_WEAK -> "R5"
        AdaptiveReasonCode.INSUFFICIENT_DATA_HOLD -> "R6/R7"
        AdaptiveReasonCode.FLUENCY_BUILDING_HOLD -> "R8"
        AdaptiveReasonCode.REVIEW_DUE -> "R9"
    }

    fun explain(
        decision: AdaptiveDecision,
        skillCode: String,
        attemptsForSkill: List<AttemptRecord>,
        config: AdaptiveConfig = AdaptiveConfig(),
    ): Explanation {
        val sorted = attemptsForSkill.sortedBy { it.occurredAtEpochMs }
        val window = sorted.takeLast(config.minAttemptsForMastery)
        val lastThree = sorted.takeLast(3)
        val dominant = lastThree.filter { it.errorType != ErrorType.NONE }
            .groupingBy { it.errorType }.eachCount()
            .filter { it.value >= config.repeatedErrorThreshold }
            .maxByOrNull { it.value }?.key
        val fluency = FluencyEvaluator.evaluate(window, skillCode)
        val evidence = Evidence(
            attemptsInSkill = sorted.size,
            windowSize = window.size,
            independentCorrectInWindow = window.count { it.isCorrect && it.hintsUsedCount == 0 && it.errorType == ErrorType.NONE },
            hintedInLastThree = lastThree.count { it.hintsUsedCount > 0 },
            distinctPromptTypesInWindow = window.map { it.promptType }.distinct().size,
            distinctSessions = sorted.map { it.sessionId }.distinct().size,
            dominantErrorInLastThree = dominant,
            medianResponseMs = fluency.medianResponseMs,
            expectedResponseMs = fluency.expectedMs,
        )
        val confidence = when {
            sorted.size < config.minAttemptsForDecision -> Confidence.UNCERTAIN
            decision.reasonCode == AdaptiveReasonCode.STABLE_MASTERY_ADVANCE -> Confidence.STABLE
            else -> Confidence.DEVELOPING
        }
        return Explanation(
            ruleId = ruleFor(decision.reasonCode),
            reasonCode = decision.reasonCode,
            reasonFa = decision.reasonCode.explanationFa,
            confidence = confidence,
            evidence = evidence,
            targetSkillId = decision.targetSkillId,
        )
    }
}
