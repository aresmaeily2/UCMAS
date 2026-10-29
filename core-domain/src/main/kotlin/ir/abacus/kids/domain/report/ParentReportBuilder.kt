package ir.abacus.kids.domain.report

import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState

/**
 * مدل گزارش والد: اعداد به‌عنوان درصد صحیح محاسبه می‌شوند و کمبود داده
 * به جای عدد ساختگی، صادقانه اعلام می‌شود (PARENT-01 / PRIV-01).
 */
data class ParentProgressReportUiModel(
    val childNickname: String,
    val hasSufficientData: Boolean,
    val insufficientDataNoteFa: String?,
    val activePracticeDaysLast7Days: Int,
    val overallAccuracyPercent: Int,
    val independentSolveRatePercent: Int,
    val skillsLikelyMastered: List<String>,
    val skillsInProgress: List<String>,
    val skillsDueForReview: List<String>,
    val topRecurringErrorExplanationFa: String?,
    val recommendedNextStepFa: String,
)

object ParentReportBuilder {

    private const val MIN_ATTEMPTS_FOR_ANALYSIS = 5

    fun buildReport(
        childNickname: String,
        attempts: List<AttemptRecord>,
        masteries: List<SkillMasteryState>,
        nowEpochMs: Long,
    ): ParentProgressReportUiModel {
        val sevenDaysAgo = nowEpochMs - 7L * 24L * 60L * 60L * 1000L
        val activeDays = attempts
            .filter { it.occurredAtEpochMs >= sevenDaysAgo }
            .map { it.occurredAtEpochMs / (24L * 60L * 60L * 1000L) }
            .distinct()
            .size

        if (attempts.size < MIN_ATTEMPTS_FOR_ANALYSIS) {
            return ParentProgressReportUiModel(
                childNickname = childNickname,
                hasSufficientData = false,
                insufficientDataNoteFa = "هنوز تعداد تمرین‌های ثبت‌شده (${attempts.size} تمرین) برای تحلیل دقیق روند دقت و الگوهای خطا کافی نیست. پس از تکمیل حداقل یک جلسه کامل، شاخص‌ها به‌روز می‌شوند.",
                activePracticeDaysLast7Days = activeDays,
                overallAccuracyPercent = 0,
                independentSolveRatePercent = 0,
                skillsLikelyMastered = emptyList(),
                skillsInProgress = SkillId.entries.take(1).map { it.titleFa },
                skillsDueForReview = emptyList(),
                topRecurringErrorExplanationFa = null,
                recommendedNextStepFa = "پیشنهاد گام بعدی: تکمیل درس اول (آشنایی و کنترل مهره‌های چرتکه) در یک جلسه کوتاه ۸ دقیقه‌ای.",
            )
        }

        val correctCount = attempts.count { it.isCorrect }
        val independentCount = attempts.count { it.isCorrect && it.hintsUsedCount == 0 }
        val accuracy = ((correctCount * 100.0) / attempts.size).toInt()
        val independence = ((independentCount * 100.0) / attempts.size).toInt()

        val skillTitleMap = SkillId.entries.associate { it.code to it.titleFa }
        val mastered = masteries.filter { it.status == MasteryStatus.LIKELY_MASTERED }
            .mapNotNull { skillTitleMap[it.skillId] }
        val inProgress = masteries.filter { it.status == MasteryStatus.LEARNING }
            .mapNotNull { skillTitleMap[it.skillId] }
        val dueReviews = masteries.filter {
            it.status == MasteryStatus.REVIEW_DUE ||
                (it.nextReviewDueAtEpochMs != null && it.nextReviewDueAtEpochMs <= nowEpochMs)
        }.mapNotNull { skillTitleMap[it.skillId] }

        // تحلیل خطای پرتکرار (حداقل ۳ بار تکرار)
        val topError = attempts
            .filter { !it.isCorrect && it.errorType != ErrorType.NONE && it.errorType != ErrorType.E_CARELESS }
            .groupingBy { it.errorType }
            .eachCount()
            .filter { it.value >= 3 }
            .maxByOrNull { it.value }
            ?.key

        val nextStep = when {
            dueReviews.isNotEmpty() ->
                "پیشنهاد گام بعدی: انجام یک مرور ۵ دقیقه‌ای برای مهارت «${dueReviews.first()}» جهت تثبیت در حافظه."
            topError != null ->
                "پیشنهاد گام بعدی: تمرین هدایت‌شده کوتاه برای رفع «${topError.descriptionFa}»."
            inProgress.isNotEmpty() ->
                "پیشنهاد گام بعدی: ادامه تمرین مستقل در مهارت «${inProgress.first()}»."
            else ->
                "پیشنهاد گام بعدی: شروع درس جدید در مسیر پایه چرتکه."
        }

        return ParentProgressReportUiModel(
            childNickname = childNickname,
            hasSufficientData = true,
            insufficientDataNoteFa = null,
            activePracticeDaysLast7Days = activeDays,
            overallAccuracyPercent = accuracy,
            independentSolveRatePercent = independence,
            skillsLikelyMastered = mastered,
            skillsInProgress = inProgress,
            skillsDueForReview = dueReviews,
            topRecurringErrorExplanationFa = topError?.descriptionFa,
            recommendedNextStepFa = nextStep,
        )
    }
}
