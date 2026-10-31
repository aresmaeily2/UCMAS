package ir.abacus.kids.domain.adaptive

import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.AdaptiveDecision
import ir.abacus.kids.domain.model.AdaptiveReasonCode
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.NextActionType
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState
import kotlin.math.abs

/**
 * تشخیص‌دهنده قطعی نوع خطای کودک بر اساس وضعیت هدف، وضعیت ثبت‌شده و عملیات.
 */
object ErrorClassifier {

    fun classifyAttempt(
        expectedNumber: Long,
        submittedState: AbacusState,
        startNumber: Long = 0L,
        operand: Long = 0L,
        operationSymbol: String = "BUILD",
        requiresComplement: Boolean = false,
        hintsUsedCount: Int = 0,
    ): ErrorType {
        val submittedNumber = submittedState.toNumber()

        if (submittedNumber == expectedNumber) {
            return if (hintsUsedCount >= 2) ErrorType.E_HELP else ErrorType.NONE
        }

        // ۱. بررسی اشتباه در انتخاب عملگر (مثلاً تفریق به جای جمع یا برعکس)
        if (operationSymbol == "+" && operand > 0 && startNumber - operand == submittedNumber) {
            return ErrorType.E_OP
        }
        if (operationSymbol == "-" && operand > 0 && startNumber + operand == submittedNumber) {
            return ErrorType.E_OP
        }

        // ۲. بررسی خطای ارزش مکانی (جابه‌جایی ارقام ستون‌ها یا شیفت ده‌برابری)
        if (expectedNumber > 0 && (submittedNumber == expectedNumber * 10L || submittedNumber * 10L == expectedNumber)) {
            return ErrorType.E_PLACE
        }
        if (expectedNumber in 10..99 && submittedNumber in 10..99) {
            val expTens = expectedNumber / 10
            val expOnes = expectedNumber % 10
            val subTens = submittedNumber / 10
            val subOnes = submittedNumber % 10
            if (expTens == subOnes && expOnes == subTens && expTens != expOnes) {
                return ErrorType.E_PLACE
            }
        }

        // ۳. بررسی خطا در تبدیل مکمل ۵ یا ۱۰ (مثلاً فراموش کردن کم‌کردن مکمل پس از فعال کردن مهره ۵ یا ۱۰)
        if (requiresComplement) {
            val diff = abs(expectedNumber - submittedNumber)
            if (diff == 5L || diff == 10L || diff == operand) {
                return ErrorType.E_TRANS
            }
        }

        // ۴. بررسی خطای نمایش مهره بهشتی (اختلاف دقیقاً ۵ در یکی از ستون‌ها در حالت ساخت عدد)
        val expectedState = AbacusState.fromNumber(expectedNumber, submittedState.rodCount)
        for (i in 0 until submittedState.rodCount) {
            val expRod = expectedState.rods[i]
            val subRod = submittedState.rods[i]
            if (expRod.activeEarthCount == subRod.activeEarthCount && expRod.heavenActive != subRod.heavenActive) {
                return ErrorType.E_REP
            }
        }

        // ۵. بررسی خطای شمارش یک‌واحدی در یک ستون
        if (abs(expectedNumber - submittedNumber) == 1L) {
            return ErrorType.E_COUNT
        }

        return ErrorType.E_CARELESS
    }
}

/**
 * پیکربندی موتور تطبیقی (قابل کالیبراسیون پس از پایلوت).
 */
data class AdaptiveConfig(
    val minAttemptsForDecision: Int = 3,
    val minAttemptsForMastery: Int = 5,
    val minIndependentSuccessForMastery: Int = 4,
    val minDistinctSessionsOrFormats: Int = 2,
    val repeatedErrorThreshold: Int = 2,
    val reviewIntervalsDays: List<Int> = listOf(1, 3, 7, 14),
)

/**
 * موتور تطبیقی مبتنی بر قواعد شفاف.
 * تضمین می‌کند هیچ ارتقا یا تنزلی صرفاً با یک پاسخ یا بر اساس سرعت پاسخ رخ نمی‌دهد.
 */
class AdaptiveEngine(
    private val config: AdaptiveConfig = AdaptiveConfig(),
) {
    companion object {
        private const val DAY_MS = 24L * 60L * 60L * 1000L
    }

    fun evaluateNextStep(
        currentSkill: SkillId,
        currentMastery: SkillMasteryState,
        recentAttemptsForSkill: List<AttemptRecord>,
        prerequisiteMasteries: Map<String, SkillMasteryState>,
        allSkillsDueForReview: List<SkillMasteryState>,
        nowEpochMs: Long,
    ): AdaptiveDecision {

        // قاعده ۱: بررسی پیش‌نیازهای نامطمئن
        for (prereqCode in currentSkill.prerequisites) {
            val prereqState = prerequisiteMasteries[prereqCode]
            if (prereqState == null || prereqState.status == MasteryStatus.NEW) {
                return AdaptiveDecision(
                    targetSkillId = prereqCode,
                    actionType = NextActionType.CHECK_PREREQUISITE,
                    reasonCode = AdaptiveReasonCode.PREREQUISITE_UNCERTAIN,
                    updatedMastery = currentMastery,
                )
            }
        }

        val sortedAttempts = recentAttemptsForSkill.sortedBy { it.occurredAtEpochMs }
        val latestWindow = sortedAttempts.takeLast(config.minAttemptsForMastery)
        val updatedMasteryBase = computeUpdatedMasteryMetrics(currentMastery, sortedAttempts, nowEpochMs)

        // قاعده ۶ و ۷: داده ناکافی (کمتر از ۳ تلاش) -> ممنوعیت ارتقا یا تنزل با یک یا دو پاسخ
        if (sortedAttempts.size < config.minAttemptsForDecision) {
            return AdaptiveDecision(
                targetSkillId = currentSkill.code,
                actionType = NextActionType.GUIDED_PRACTICE,
                reasonCode = AdaptiveReasonCode.INSUFFICIENT_DATA_HOLD,
                updatedMastery = updatedMasteryBase.copy(status = MasteryStatus.LEARNING),
            )
        }

        // قاعده ۵: اگر تلاش‌های اخیرِ مرور تأخیری ضعیف بوده (حداقل ۲ خطا در ۳ تلاش اخیر مرور)
        val recentDelayed = sortedAttempts.takeLast(3).filter { it.isDelayedReview }
        if (recentDelayed.size >= 2 && recentDelayed.count { !it.isCorrect } >= 2) {
            // بدون پاک‌کردن independentSuccessCount قبلی، مهارت به تمرین کوتاه بازمی‌گردد
            val retainedMastery = updatedMasteryBase.copy(
                status = MasteryStatus.LEARNING,
                reviewStageIndex = maxOf(0, currentMastery.reviewStageIndex - 1),
                nextReviewDueAtEpochMs = nowEpochMs + config.reviewIntervalsDays.first() * DAY_MS,
            )
            return AdaptiveDecision(
                targetSkillId = currentSkill.code,
                actionType = NextActionType.GUIDED_PRACTICE,
                reasonCode = AdaptiveReasonCode.DELAYED_REVIEW_WEAK,
                updatedMastery = retainedMastery,
            )
        }

        // قاعده ۲: بررسی تکرار یک نوع خطای مشخص در ۳ تلاش اخیر
        val lastThree = sortedAttempts.takeLast(3)
        val placeErrors = lastThree.count { it.errorType == ErrorType.E_PLACE }
        if (placeErrors >= config.repeatedErrorThreshold) {
            return AdaptiveDecision(
                targetSkillId = currentSkill.code,
                actionType = NextActionType.RETEACH_SUBSKILL,
                reasonCode = AdaptiveReasonCode.REPEATED_PLACE_VALUE_ERROR,
                updatedMastery = updatedMasteryBase.copy(status = MasteryStatus.LEARNING),
            )
        }

        val transErrors = lastThree.count { it.errorType == ErrorType.E_TRANS }
        if (transErrors >= config.repeatedErrorThreshold) {
            return AdaptiveDecision(
                targetSkillId = currentSkill.code,
                actionType = NextActionType.RETEACH_SUBSKILL,
                reasonCode = AdaptiveReasonCode.REPEATED_COMPLEMENT_ERROR,
                updatedMastery = updatedMasteryBase.copy(status = MasteryStatus.LEARNING),
            )
        }

        val repOrCountErrors = lastThree.count { it.errorType == ErrorType.E_REP || it.errorType == ErrorType.E_COUNT }
        if (repOrCountErrors >= config.repeatedErrorThreshold) {
            return AdaptiveDecision(
                targetSkillId = currentSkill.code,
                actionType = NextActionType.RETEACH_SUBSKILL,
                reasonCode = AdaptiveReasonCode.REPEATED_REPRESENTATION_ERROR,
                updatedMastery = updatedMasteryBase.copy(status = MasteryStatus.LEARNING),
            )
        }

        // قاعده ۳: پاسخ‌ها درست هستند اما با وابستگی زیاد به راهنما
        val correctWithHeavyHints = lastThree.count {
            (it.isCorrect && it.hintsUsedCount > 0) || it.errorType == ErrorType.E_HELP
        }
        if (correctWithHeavyHints >= 2) {
            return AdaptiveDecision(
                targetSkillId = currentSkill.code,
                actionType = NextActionType.INDEPENDENT_PRACTICE,
                reasonCode = AdaptiveReasonCode.NEEDS_INDEPENDENT_EVIDENCE,
                updatedMastery = updatedMasteryBase.copy(status = MasteryStatus.LEARNING),
            )
        }

        // قاعده ۴: بررسی تسلط پایدار (حداقل ۵ تلاش، حداقل ۴ پاسخ کاملاً مستقل بدون راهنما، در حداقل ۲ صورت‌بندی یا نشست متفاوت)
        val independentRecentInWindow = latestWindow.count { it.isCorrect && it.hintsUsedCount == 0 && it.errorType == ErrorType.NONE }
        val distinctPromptTypes = latestWindow.map { it.promptType }.distinct().size
        val distinctSessions = sortedAttempts.map { it.sessionId }.distinct().size
        val hasVarietyEvidence = (distinctPromptTypes >= config.minDistinctSessionsOrFormats) ||
            (distinctSessions >= config.minDistinctSessionsOrFormats)

        // قاعده ۸ (P0-R2 بخش E): گیت نرم روانی سرعت — میانه زمان پاسخ پنجره نسبت به
        // زمان انتظار مهارت. سرعت هرگز تنزل نمی‌دهد؛ فقط اعطای تسلط را نگه می‌دارد
        // تا عبور خودکار با دقتِ بدون روانی رخ ندهد (اتمام تمرین ≠ تسلط).
        val fluency = FluencyEvaluator.evaluate(latestWindow, currentSkill.code)

        if (latestWindow.size >= config.minAttemptsForMastery &&
            independentRecentInWindow >= config.minIndependentSuccessForMastery &&
            hasVarietyEvidence
        ) {
            if (!fluency.isFluent) {
                return AdaptiveDecision(
                    targetSkillId = currentSkill.code,
                    actionType = NextActionType.INDEPENDENT_PRACTICE,
                    reasonCode = AdaptiveReasonCode.FLUENCY_BUILDING_HOLD,
                    updatedMastery = updatedMasteryBase.copy(status = MasteryStatus.LEARNING),
                )
            }
            val nextStage = (currentMastery.reviewStageIndex + 1).coerceAtMost(config.reviewIntervalsDays.lastIndex)
            val intervalDays = config.reviewIntervalsDays[currentMastery.reviewStageIndex.coerceIn(config.reviewIntervalsDays.indices)]
            val masteredState = updatedMasteryBase.copy(
                status = MasteryStatus.LIKELY_MASTERED,
                reviewStageIndex = nextStage,
                nextReviewDueAtEpochMs = nowEpochMs + intervalDays * DAY_MS,
            )

            // بررسی اینکه آیا مهارت دیگری موعد مرورش رسیده است
            val dueSkill = allSkillsDueForReview.firstOrNull {
                it.skillId != currentSkill.code && (it.nextReviewDueAtEpochMs ?: Long.MAX_VALUE) <= nowEpochMs
            }
            if (dueSkill != null) {
                return AdaptiveDecision(
                    targetSkillId = dueSkill.skillId,
                    actionType = NextActionType.SPACED_REVIEW,
                    reasonCode = AdaptiveReasonCode.REVIEW_DUE,
                    updatedMastery = masteredState,
                )
            }

            val nextSkillCode = nextSkillInSequence(currentSkill)
            val allowMental = nextSkillCode == SkillId.L7_MENTAL_INTRO.code
            return AdaptiveDecision(
                targetSkillId = nextSkillCode,
                actionType = NextActionType.ADVANCE_NEXT_SKILL,
                reasonCode = AdaptiveReasonCode.STABLE_MASTERY_ADVANCE,
                updatedMastery = masteredState,
                allowMentalMode = allowMental,
            )
        }

        // بررسی مرور سررسیدشده برای همین مهارت
        if (currentMastery.nextReviewDueAtEpochMs != null &&
            (currentMastery.nextReviewDueAtEpochMs ?: Long.MAX_VALUE) <= nowEpochMs
        ) {
            return AdaptiveDecision(
                targetSkillId = currentSkill.code,
                actionType = NextActionType.SPACED_REVIEW,
                reasonCode = AdaptiveReasonCode.REVIEW_DUE,
                updatedMastery = updatedMasteryBase.copy(status = MasteryStatus.REVIEW_DUE),
            )
        }

        // حالت پیش‌فرض محافظه‌کارانه: ادامه تمرین مستقل در سطح فعلی
        return AdaptiveDecision(
            targetSkillId = currentSkill.code,
            actionType = NextActionType.INDEPENDENT_PRACTICE,
            reasonCode = AdaptiveReasonCode.INSUFFICIENT_DATA_HOLD,
            updatedMastery = updatedMasteryBase.copy(status = MasteryStatus.LEARNING),
        )
    }

    private fun computeUpdatedMasteryMetrics(
        previous: SkillMasteryState,
        attempts: List<AttemptRecord>,
        nowEpochMs: Long,
    ): SkillMasteryState {
        val newlyCalculatedIndependent = attempts.count { it.isCorrect && it.hintsUsedCount == 0 }
        // حفظ سابقه موفقیت قبلی حتی اگر فقط پنجره اخیر پاس داده شده باشد
        val preservedIndependent = maxOf(previous.independentSuccessCount, newlyCalculatedIndependent)
        val preservedTotal = maxOf(previous.totalAttemptCount, attempts.size)
        val distinctSessions = maxOf(previous.distinctSessionsCount, attempts.map { it.sessionId }.distinct().size)

        return previous.copy(
            independentSuccessCount = preservedIndependent,
            totalAttemptCount = preservedTotal,
            distinctSessionsCount = distinctSessions,
            lastEvidenceAtEpochMs = attempts.maxOfOrNull { it.occurredAtEpochMs } ?: nowEpochMs,
        )
    }

    private fun nextSkillInSequence(current: SkillId): String {
        val entries = SkillId.entries
        val idx = entries.indexOf(current)
        return if (idx in 0 until entries.lastIndex) entries[idx + 1].code else current.code
    }
}
