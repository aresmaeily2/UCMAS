package ir.abacus.kids.domain.progress

import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState
import kotlinx.serialization.Serializable

/**
 * خلاصه پیشرفت واقعی کودک برای صفحه خانه و دستاوردها.
 *
 * صداقت داده (اصل پروژه): همه اعداد از تلاش‌های واقعی Room محاسبه می‌شوند؛
 * هیچ مقدار ساختگی یا پیش‌فرض خوش‌بینانه‌ای تولید نمی‌شود. کودک تازه‌کار،
 * به‌طور صادقانه «هنوز داده کافی نیست» می‌بیند، نه آمار دروغین.
 */
@Serializable
data class ProgressSummary(
    val totalAttempts: Int,
    val correctAttempts: Int,
    val accuracyPercent: Int,
    val totalSessions: Int,
    val activeDaysLast7: Int,
    val currentStreakDays: Int,
    val masteredSkillCount: Int,
    val learningSkillCount: Int,
    val earnedBadges: List<BadgeId>,
)

/**
 * نشان‌های واقعی و قابل‌کسب — هر نشان فقط از داده واقعی تلاش‌ها مشتق می‌شود.
 * هیچ نشان «هدیه‌ای» یا تحریف‌شده برای خوشحال‌کردن کودک وجود ندارد.
 */
@Serializable
enum class BadgeId(val titleFa: String, val descriptionFa: String) {
    FIRST_SESSION("اولین قدم", "اولین جلسه تمرینت را کامل کردی"),
    FIRST_MASTERY("اولین شکوفه", "اولین مهارتت را یاد گرفتی"),
    TEN_CORRECT("ده ستاره", "ده پاسخ درست ثبت کردی"),
    FIFTY_CORRECT("پنجاه ستاره", "پنجاه پاسخ درست ثبت کردی"),
    STREAK_3("سه روز پیاپی", "سه روز پشت‌سرهم تمرین کردی"),
    STREAK_7("هفته کامل", "یک هفته پشت‌سرهم تمرین کردی"),
    SESSION_PERFECT("جلسه بی‌نقص", "یک جلسه با پاسخ‌های همه درست تمام کردی"),
    HUNDRED_ATTEMPTS("صد تمرین", "صد تمرین انجام دادی"),
}

/**
 * سازنده خلاصه پیشرفت از داده خام واقعی (core-domain، بدون وابستگی اندروید — قابل تست JVM).
 */
object ProgressSummaryBuilder {

    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun build(
        attempts: List<AttemptRecord>,
        masteries: List<SkillMasteryState>,
        nowEpochMs: Long,
    ): ProgressSummary {
        if (attempts.isEmpty()) {
            return ProgressSummary(
                totalAttempts = 0,
                correctAttempts = 0,
                accuracyPercent = 0,
                totalSessions = 0,
                activeDaysLast7 = 0,
                currentStreakDays = 0,
                masteredSkillCount = 0,
                learningSkillCount = 0,
                earnedBadges = emptyList(),
            )
        }

        val correct = attempts.count { it.isCorrect }
        val sessions = attempts.map { it.sessionId }.distinct().size
        val accuracy = ((correct.toDouble() / attempts.size) * 100).toInt().coerceIn(0, 100)

        // روزهای فعال ۷ روز گذشته (بر پایه شروع روز epoch-UTC؛ برای نمایش روزانه MVP کافی است)
        val dayStart = nowEpochMs - (nowEpochMs % DAY_MS)
        val activeDayStarts = attempts
            .map { it.occurredAtEpochMs - (it.occurredAtEpochMs % DAY_MS) }
            .toSet()
        val activeDaysLast7 = activeDayStarts
            .count { it >= dayStart - 6 * DAY_MS }

        // زنجیره روزهای پیاپی: از امروز؛ اگر امروز تمرین نشده از دیروز آغاز می‌شود
        var streak = 0
        var cursor = if (activeDayStarts.contains(dayStart)) dayStart else dayStart - DAY_MS
        while (activeDayStarts.contains(cursor)) {
            streak++
            cursor -= DAY_MS
        }

        val mastered = masteries.count { it.status == MasteryStatus.LIKELY_MASTERED }
        val learning = masteries.count { it.status == MasteryStatus.LEARNING }

        val badges = buildBadges(attempts, mastered, streak, nowEpochMs)

        return ProgressSummary(
            totalAttempts = attempts.size,
            correctAttempts = correct,
            accuracyPercent = accuracy,
            totalSessions = sessions,
            activeDaysLast7 = activeDaysLast7,
            currentStreakDays = streak,
            masteredSkillCount = mastered,
            learningSkillCount = learning,
            earnedBadges = badges,
        )
    }

    private fun buildBadges(
        attempts: List<AttemptRecord>,
        masteredCount: Int,
        streak: Int,
        nowEpochMs: Long,
    ): List<BadgeId> {
        val earned = mutableListOf<BadgeId>()
        val correct = attempts.count { it.isCorrect }

        // FIRST_SESSION: حداقل یک تلاش ثبت‌شده یعنی یک جلسه واقعاً آغاز و ثبت شده است
        if (attempts.isNotEmpty()) earned += BadgeId.FIRST_SESSION
        if (masteredCount >= 1) earned += BadgeId.FIRST_MASTERY
        if (correct >= 10) earned += BadgeId.TEN_CORRECT
        if (correct >= 50) earned += BadgeId.FIFTY_CORRECT
        if (streak >= 3) earned += BadgeId.STREAK_3
        if (streak >= 7) earned += BadgeId.STREAK_7
        if (attempts.size >= 100) earned += BadgeId.HUNDRED_ATTEMPTS

        // SESSION_PERFECT: آخرین جلسه با تمام پاسخ‌های درست (حداقل ۳ تلاش) و در ۴۸ ساعت اخیر بسته شده باشد
        val lastSessionId = attempts.last().sessionId
        val lastSession = attempts.filter { it.sessionId == lastSessionId }
        if (lastSession.size >= 3 &&
            lastSession.all { it.isCorrect } &&
            nowEpochMs - lastSession.maxOf { it.occurredAtEpochMs } <= 2 * DAY_MS
        ) {
            earned += BadgeId.SESSION_PERFECT
        }

        return earned
    }
}
