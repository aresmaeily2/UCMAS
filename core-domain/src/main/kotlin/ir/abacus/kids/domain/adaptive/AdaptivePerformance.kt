package ir.abacus.kids.domain.adaptive

import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState

/**
 * لایه ارزیابی عملکرد تطبیقی v2 (مأموریت P0-R2 بخش E).
 *
 * شش سنجه الزامی مأموریت:
 * ۱) دقت  ۲) سرعت  ۳) تعداد تلاش  ۴) خطاهای پرتکرار  ۵) پایداری یادگیری  ۶) فراموشی مهارت‌های قبلی
 *
 * اصول غیرقابل‌گذشت:
 * - سرعت هرگز تنزل (demote) ایجاد نمی‌کند؛ فقط «اعطای تسلط» را نگه می‌دارد (گیت نرم).
 * - پایان تعداد تمرین به‌تنهایی هرگز موجب عبور خودکار نمی‌شود؛ عبور فقط با شواهد
 *   دقت+استقلال+تنوع+روانی+پایداری انجام می‌شود (قواعد AdaptiveEngine + [MasteryCriteria]).
 * - همه محاسبات از تلاش‌های واقعی Room است؛ هیچ داده ساختگی وجود ندارد.
 */

/** سیاست زمان انتظار پاسخ برای هر مهارت (میلی‌ثانیه) — قابل کالیبراسیون پس از پایلوت. */
enum class ResponseTimePolicy(val skillCode: String, val expectedResponseMs: Long) {
    L0("L0", 20_000L),
    L1("L1", 15_000L),
    L2("L2", 20_000L),
    L3("L3", 25_000L),
    L4("L4", 30_000L),
    L5("L5", 30_000L),
    L6("L6", 35_000L),
    L7("L7", 25_000L),
    ;

    companion object {
        fun forSkill(skillCode: String): ResponseTimePolicy =
            entries.firstOrNull { it.skillCode == skillCode } ?: L4
    }
}

/**
 * معیار تسلط هر مهارت (بند E مأموریت: تسلط = مجموعه شواهد، نه شمار تمرین).
 * [تصمیم طراحی پیشنهادی] آستانه‌ها پیش از پایلوت بر پایه دانش یادگیری تنظیم شده‌اند.
 */
data class MasteryCriteria(
    val minAttempts: Int,
    val minIndependentSuccess: Int,
    val minDistinctSessions: Int,
    val minDistinctFormats: Int,
    val minAccuracyPercent: Int,
    val maxHintsRatioPercent: Int,   // حداکثر نسبت پاسخ‌های با راهنما در پنجره
    val fluencyRatioCeil: Float,     // میانه زمان پاسخ / زمان انتظار
) {
    companion object {
        /** معیار پیش‌فرض همه مهارت‌ها — [تصمیم طراحی پیشنهادی] */
        val DEFAULT = MasteryCriteria(
            minAttempts = 6,
            minIndependentSuccess = 4,
            minDistinctSessions = 2,
            minDistinctFormats = 2,
            minAccuracyPercent = 80,
            maxHintsRatioPercent = 20,
            fluencyRatioCeil = 2.5f,
        )
    }
}

/** وضعیت یک سنجه نسبت به معیار */
data class CriteriaCheck(val labelFa: String, val actualFa: String, val passed: Boolean)

/** گزارش شفاف «چرا هنوز مسلط نشده/چرا مسلط شد» — برای والد و پایش آموزشی */
data class MasteryEvaluation(
    val skillId: String,
    val allPassed: Boolean,
    val checks: List<CriteriaCheck>,
)

/** پروفایل عملکرد کودک روی یک مهارت — همه سنجه‌های شش‌گانه مأموریت */
data class PerformanceProfile(
    val skillId: String,
    val totalAttempts: Int,
    val correctAttempts: Int,
    val accuracyPercent: Int,
    val medianResponseMs: Long,
    val p75ResponseMs: Long,
    val slowAttemptRatioPercent: Int,   // نسبت تلاش‌های بالاتر از ۲× زمان انتظار
    val distinctSessions: Int,
    val distinctFormats: Int,
    val hintsUsedAttempts: Int,
    val topErrors: List<Pair<ErrorType, Int>>,   // خطاهای پرتکرار مرتب‌شده
    val errorFixTrendPercent: Int,               // بهبود: اگر تلاش‌های اخیر خطای کمتری دارند مثبت
    val daysSinceLastEvidence: Int?,
    val forgettingRisk: ForgettingRisk,
    val learningStability: StabilityLevel,
)

/** ریسک فراموشی بر پایه فاصله از آخرین شواهد و فاصله مرور برنامه‌ریزی‌شده */
enum class ForgettingRisk(val labelFa: String) {
    NONE("نشانهای از فراموشی دیده نمی‌شود"),
    LOW("ریسک فراموشی کم"),
    MEDIUM("یادگیری نیاز به تثبیت دوره‌ای دارد"),
    HIGH("فاصله زیاد از آخرین تمرین؛ مرور فوری لازم است"),
}

/** پایداری یادگیری: دقت در چند نشست یا فقط یک نشست خوب */
enum class StabilityLevel(val labelFa: String) {
    UNSTABLE("عملکرد هنوز در یک نشست محدود است"),
    BUILDING("روند خوب است اما تثبیت کامل نشده"),
    STABLE("دقت در چند نشست متفاوت حفظ شده"),
}

object PerformanceProfiler {

    private const val DAY_MS = 24L * 60 * 60 * 1000

    /** میانه با درون‌یابی خطی برای تعداد زوج (روی داده کودک کافی و قابل‌فهم است) */
    fun median(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid]
        else (sorted[mid - 1] + sorted[mid]) / 2L
    }

    fun percentile75(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        val sorted = values.sorted()
        val idx = ((sorted.size - 1) * 3) / 4
        return sorted[idx]
    }

    fun build(
        skillId: String,
        attempts: List<AttemptRecord>,
        nowEpochMs: Long,
        mastery: SkillMasteryState?,
        criteria: MasteryCriteria = MasteryCriteria.DEFAULT,
    ): PerformanceProfile {
        val sorted = attempts.sortedBy { it.occurredAtEpochMs }
        val total = sorted.size
        val correct = sorted.count { it.isCorrect }
        val times = sorted.map { it.responseTimeMs }.filter { it > 0 }
        val expected = ResponseTimePolicy.forSkill(skillId).expectedResponseMs
        val slow = sorted.count { it.responseTimeMs > 2 * expected }
        val last = sorted.lastOrNull()?.occurredAtEpochMs

        val firstHalf = sorted.take(total / 2)
        val secondHalf = sorted.drop(total / 2)
        val errFirst = firstHalf.count { !it.isCorrect }
        val errSecond = secondHalf.count { !it.isCorrect }
        // بهبود خطا: تفاضل نرخ خطا؛ مثبت یعنی خطاها کمتر شده‌اند
        val errRateFirst = if (firstHalf.isEmpty()) 0f else errFirst.toFloat() / firstHalf.size
        val errRateSecond = if (secondHalf.isEmpty()) 0f else errSecond.toFloat() / secondHalf.size
        val trend = ((errRateFirst - errRateSecond) * 100).toInt()

        val sessions = sorted.map { it.sessionId }.distinct()
        val distinctFormats = sorted.map { it.promptType }.distinct().size
        val hintsAttempts = sorted.count { it.hintsUsedCount > 0 }

        val byError = sorted.groupBy { it.errorType }
            .filterKeys { it != ErrorType.NONE }
            .mapValues { it.value.size }
            .entries.sortedByDescending { it.value }
            .map { it.key to it.value }

        return PerformanceProfile(
            skillId = skillId,
            totalAttempts = total,
            correctAttempts = correct,
            accuracyPercent = if (total == 0) 0 else (correct * 100) / total,
            medianResponseMs = median(times),
            p75ResponseMs = percentile75(times),
            slowAttemptRatioPercent = if (total == 0) 0 else (slow * 100) / total,
            distinctSessions = sessions.size,
            distinctFormats = distinctFormats,
            hintsUsedAttempts = hintsAttempts,
            topErrors = byError,
            errorFixTrendPercent = trend,
            daysSinceLastEvidence = last?.let { ((nowEpochMs - it) / DAY_MS).toInt() },
            forgettingRisk = computeForgettingRisk(mastery, last, nowEpochMs),
            learningStability = computeStability(sorted, sessions, criteria),
        )
    }

    /** فراموشی مهارت‌های قبلی: بر پایه موعد مرور فاصله‌دار و فاصله از آخرین شواهد */
    fun computeForgettingRisk(mastery: SkillMasteryState?, lastEvidenceAt: Long?, nowEpochMs: Long): ForgettingRisk {
        if (mastery == null || lastEvidenceAt == null) return ForgettingRisk.NONE
        if (mastery.status == MasteryStatus.LIKELY_MASTERED) {
            val due = mastery.nextReviewDueAtEpochMs
            if (due != null && nowEpochMs > due) {
                val overdueDays = ((nowEpochMs - due) / DAY_MS).toInt()
                return when {
                    overdueDays >= 7 -> ForgettingRisk.HIGH
                    overdueDays >= 2 -> ForgettingRisk.MEDIUM
                    else -> ForgettingRisk.LOW
                }
            }
            return ForgettingRisk.LOW
        }
        val idleDays = ((nowEpochMs - lastEvidenceAt) / DAY_MS).toInt()
        return when {
            idleDays >= 10 -> ForgettingRisk.HIGH
            idleDays >= 4 -> ForgettingRisk.MEDIUM
            else -> ForgettingRisk.LOW
        }
    }

    private fun computeStability(
        attempts: List<AttemptRecord>,
        sessions: List<String>,
        criteria: MasteryCriteria,
    ): StabilityLevel {
        if (attempts.isEmpty()) return StabilityLevel.UNSTABLE
        if (sessions.size >= criteria.minDistinctSessions) {
            // دقت هر نشست باید از آستانه ۵۰٪ بالاتر باشد تا «پایدار» حساب شود
            val perSessionAccuracy = attempts.groupBy { it.sessionId }
                .mapValues { (_, v) -> v.count { it.isCorrect }.toFloat() / v.size }
            val weakSessions = perSessionAccuracy.count { it.value < 0.5f }
            if (weakSessions == 0) return StabilityLevel.STABLE
            return StabilityLevel.BUILDING
        }
        return StabilityLevel.UNSTABLE
    }

    /** ارزیابی شفاف معیار تسلط روی پنجره اخیر تلاش‌ها */
    fun evaluateMastery(
        skillId: String,
        windowAttempts: List<AttemptRecord>,
        allAttempts: List<AttemptRecord>,
        criteria: MasteryCriteria = MasteryCriteria.DEFAULT,
        expectedResponseMs: Long = ResponseTimePolicy.forSkill(skillId).expectedResponseMs,
    ): MasteryEvaluation {
        val window = windowAttempts.sortedBy { it.occurredAtEpochMs }.takeLast(criteria.minAttempts)
        val total = window.size
        val correct = window.count { it.isCorrect && it.errorType == ErrorType.NONE }
        val independent = window.count { it.isCorrect && it.hintsUsedCount == 0 && it.errorType == ErrorType.NONE }
        val accuracy = if (total == 0) 0 else (correct * 100) / total.coerceAtLeast(1)
        val hintsRatio = if (total == 0) 0 else (window.count { it.hintsUsedCount > 0 } * 100) / total
        val sessions = allAttempts.map { it.sessionId }.distinct().size
        val formats = window.map { it.promptType }.distinct().size
        val medianMs = median(window.map { it.responseTimeMs }.filter { it > 0 })
        val fluencyRatio = if (expectedResponseMs > 0) medianMs.toFloat() / expectedResponseMs else 0f

        val checks = listOf(
            CriteriaCheck(
                "تعداد تلاش کافی (حداقل ${criteria.minAttempts})",
                "${fa(total)} تلاش در پنجره",
                total >= criteria.minAttempts,
            ),
            CriteriaCheck(
                "دقت پایدار (حداقل ${criteria.minAccuracyPercent}٪)",
                "${fa(accuracy)}٪",
                accuracy >= criteria.minAccuracyPercent,
            ),
            CriteriaCheck(
                "پاسخ مستقل بدون راهنما (حداقل ${criteria.minIndependentSuccess})",
                "${fa(independent)} پاسخ",
                independent >= criteria.minIndependentSuccess,
            ),
            CriteriaCheck(
                "تنوع صورت‌بندی (حداقل ${criteria.minDistinctFormats} نوع تمرین)",
                "${fa(formats)} نوع",
                formats >= criteria.minDistinctFormats,
            ),
            CriteriaCheck(
                "پایداری بین نشست‌ها (حداقل ${criteria.minDistinctSessions} نشست)",
                "${fa(sessions)} نشست (کل)",
                sessions >= criteria.minDistinctSessions,
            ),
            CriteriaCheck(
                "وابستگی کم به راهنما (حداکثر ${criteria.maxHintsRatioPercent}٪)",
                "${fa(hintsRatio)}٪",
                hintsRatio <= criteria.maxHintsRatioPercent,
            ),
            CriteriaCheck(
                "روانی سرعت (میانه ≤ ${criteria.fluencyRatioCeil}× زمان انتظار)",
                "میانه ${fa(medianMs)}ms (${if (fluencyRatio > 0) "%.1f".format(fluencyRatio) else "—"}×)",
                medianMs == 0L || fluencyRatio <= criteria.fluencyRatioCeil,
            ),
        )
        return MasteryEvaluation(skillId, checks.all { it.passed }, checks)
    }

    private fun fa(n: Int): String {
        val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return n.toString().map { if (it in '0'..'9') digits[it - '0'] else it }.joinToString("")
    }

    private fun fa(n: Long): String = fa(n.toString().toIntOrNull() ?: 0)

    /** خلاصه الگوی خطا برای بازخورد آموزشی و گزارش والد */
    fun errorPatternSummary(attempts: List<AttemptRecord>): String {
        val profile = build(
            skillId = attempts.firstOrNull()?.skillId ?: "",
            attempts = attempts,
            nowEpochMs = attempts.maxOfOrNull { it.occurredAtEpochMs } ?: 0L,
            mastery = null,
        )
        if (profile.topErrors.isEmpty()) return "الگوی خطای مشخصی ثبت نشده است."
        val (top, count) = profile.topErrors.first()
        return "پرتکرارترین خطا: ${top.descriptionFa} (${count} بار). ${top.pedagogicalFeedbackFa}"
    }
}

/**
 * ارزیاب روانی سرعت (گیت نرم تسلط):
 * میانه زمان پاسخ پنجره اخیر نسبت به زمان انتظار مهارت سنجیده می‌شود.
 * نتیجه هرگز تنزل نمی‌دهد؛ فقط «اعطای تسلط» را نگه می‌دارد (قاعده ۸ موتور تطبیقی).
 */
object FluencyEvaluator {
    data class Result(val isFluent: Boolean, val medianResponseMs: Long, val expectedMs: Long, val ratio: Float)

    fun evaluate(windowAttempts: List<AttemptRecord>, skillCode: String): Result {
        val expected = ResponseTimePolicy.forSkill(skillCode).expectedResponseMs
        val times = windowAttempts.map { it.responseTimeMs }.filter { it > 0 }
        if (times.isEmpty()) return Result(isFluent = true, medianResponseMs = 0L, expectedMs = expected, ratio = 0f)
        val median = PerformanceProfiler.median(times)
        val ratio = median.toFloat() / expected
        val ceil = MasteryCriteria.DEFAULT.fluencyRatioCeil
        return Result(isFluent = ratio <= ceil, medianResponseMs = median, expectedMs = expected, ratio = ratio)
    }
}

/**
 * کمک‌یار درهم‌تنیدگی مرور (interleaving): هر چند سؤال یک‌بار، سؤال از مهارتی
 * که موعد مرورش رسیده ارائه می‌شود تا فراموشی مهارت‌های قبلی مهار شود (بند E).
 */
object ReviewInterleaver {
    const val INTERLEAVE_PERIOD = 5 // هر پنجمین سؤال، کاندیدای مرور

    /**
     * اگر [questionIndexInSession] روی نقطه درهم‌تنیدگی باشد و مهارتی موعد مرور داشته باشد،
     * آن مهارت برمی‌گردد؛ در غیر این صورت null (یعنی سؤال از مهارت جاری).
     * اولویت با بیشترین تأخیر (قدیمی‌ترین موعد).
     */
    fun pickReviewSkill(
        questionIndexInSession: Int,
        masteries: List<SkillMasteryState>,
        nowEpochMs: Long,
    ): SkillMasteryState? {
        if (questionIndexInSession % INTERLEAVE_PERIOD != INTERLEAVE_PERIOD - 1) return null
        return masteries
            .filter { it.nextReviewDueAtEpochMs != null && it.nextReviewDueAtEpochMs <= nowEpochMs }
            .filter { it.status == MasteryStatus.LIKELY_MASTERED || it.status == MasteryStatus.REVIEW_DUE }
            .minByOrNull { it.nextReviewDueAtEpochMs ?: Long.MAX_VALUE }
    }
}
