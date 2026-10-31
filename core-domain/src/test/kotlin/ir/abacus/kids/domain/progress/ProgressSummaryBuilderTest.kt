package ir.abacus.kids.domain.progress

import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون‌های خلاصه پیشرفت واقعی (صفحه خانه/دستاوردها).
 * تمرکز: صداقت داده — بدون تلاش واقعی، هیچ آمار یا نشانی تولید نمی‌شود.
 */
class ProgressSummaryBuilderTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 1_800_000_000_000L // شروع یک روز فرضی (ضریب روز کامل)

    private fun attempt(
        id: String,
        atEpochMs: Long,
        isCorrect: Boolean,
        sessionId: String = "s1",
        skillId: String = "L0",
    ) = AttemptRecord(
        id = id, profileId = "p1", skillId = skillId, itemId = "i$id", sessionId = sessionId,
        promptType = "+", expectedNumber = 5, submittedNumber = if (isCorrect) 5 else 6,
        isCorrect = isCorrect, errorType = if (isCorrect) ErrorType.NONE else ErrorType.E_CARELESS,
        hintsUsedCount = 0, responseTimeMs = 1000, isDelayedReview = false,
        occurredAtEpochMs = atEpochMs,
    )

    private fun mastery(skillId: String, status: MasteryStatus) = SkillMasteryState(
        profileId = "p1", skillId = skillId, status = status,
        independentSuccessCount = 3, totalAttemptCount = 5, distinctSessionsCount = 2,
        reviewStageIndex = 0, lastEvidenceAtEpochMs = now, nextReviewDueAtEpochMs = null,
    )

    @Test
    fun emptyAttemptsProducesHonestZeroSummary() {
        val s = ProgressSummaryBuilder.build(emptyList(), emptyList(), now)
        assertEquals(0, s.totalAttempts)
        assertEquals(0, s.accuracyPercent)
        assertEquals(0, s.currentStreakDays)
        assertTrue(s.earnedBadges.isEmpty())
    }

    @Test
    fun basicCountersAreComputedFromRealAttempts() {
        val attempts = listOf(
            attempt("a1", now - 1000, true),
            attempt("a2", now - 2000, true),
            attempt("a3", now - 3000, false),
        )
        val s = ProgressSummaryBuilder.build(attempts, emptyList(), now)
        assertEquals(3, s.totalAttempts)
        assertEquals(2, s.correctAttempts)
        assertEquals(66, s.accuracyPercent)
        assertEquals(1, s.totalSessions)
        assertEquals(1, s.activeDaysLast7)
        assertEquals(1, s.currentStreakDays)
        assertEquals(listOf(BadgeId.FIRST_SESSION), s.earnedBadges)
    }

    @Test
    fun streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        // امروز، دیروز، دو روز قبل → زنجیره ۳ روزه
        val attempts = listOf(
            attempt("a1", now - 1000, true),
            attempt("a2", now - day - 1000, true),
            attempt("a3", now - 2 * day - 1000, true),
        )
        val s = ProgressSummaryBuilder.build(attempts, emptyList(), now)
        assertEquals(3, s.currentStreakDays)
        assertTrue(s.earnedBadges.contains(BadgeId.STREAK_3))
        assertEquals(3, s.activeDaysLast7)
    }

    @Test
    fun streakBreaksWhenGapExists() {
        val attempts = listOf(
            attempt("a1", now - 1000, true),
            // دو روز قبل تمرینی نیست
            attempt("a2", now - 3 * day - 1000, true),
        )
        val s = ProgressSummaryBuilder.build(attempts, emptyList(), now)
        assertEquals(1, s.currentStreakDays)
        assertTrue(!s.earnedBadges.contains(BadgeId.STREAK_3))
    }

    @Test
    fun streakStartsFromYesterdayWhenTodayHasNoAttempt() {
        val attempts = listOf(attempt("a1", now - day - 1000, true))
        val s = ProgressSummaryBuilder.build(attempts, emptyList(), now)
        assertEquals(1, s.currentStreakDays)
    }

    @Test
    fun badgesUnlockAtExactThresholds() {
        val correctTen = (1..10).map { attempt("c$it", now - it * 1000L, true) }
        val s = ProgressSummaryBuilder.build(correctTen, emptyList(), now)
        assertTrue(s.earnedBadges.contains(BadgeId.FIRST_SESSION))
        assertTrue(s.earnedBadges.contains(BadgeId.TEN_CORRECT))
        assertTrue(!s.earnedBadges.contains(BadgeId.FIFTY_CORRECT))
        assertTrue(!s.earnedBadges.contains(BadgeId.HUNDRED_ATTEMPTS))
    }

    @Test
    fun masteryBadgesComeFromRealMasteryStates() {
        val attempts = listOf(attempt("a1", now - 1000, true))
        val s = ProgressSummaryBuilder.build(
            attempts,
            listOf(mastery("L0", MasteryStatus.LIKELY_MASTERED), mastery("L1", MasteryStatus.LEARNING)),
            now,
        )
        assertEquals(1, s.masteredSkillCount)
        assertEquals(1, s.learningSkillCount)
        assertTrue(s.earnedBadges.contains(BadgeId.FIRST_MASTERY))
    }

    @Test
    fun perfectSessionBadgeRequiresThreeCorrectAttemptsInLastTwoDays() {
        val sessionId = "perfect"
        val attempts = (1..3).map { attempt("p$it", now - 1000L * it, true, sessionId = sessionId) }
        val s = ProgressSummaryBuilder.build(attempts, emptyList(), now)
        assertTrue(s.earnedBadges.contains(BadgeId.SESSION_PERFECT))

        // جلسه قدیمی (>۴۸ ساعت) نشان نمی‌گیرد
        val old = (1..3).map { attempt("q$it", now - 3 * day - 1000L * it, true, sessionId = "old") }
        val s2 = ProgressSummaryBuilder.build(old, emptyList(), now)
        assertTrue(!s2.earnedBadges.contains(BadgeId.SESSION_PERFECT))

        // جلسه با خطا نشان نمی‌گیرد
        val mixed = listOf(
            attempt("m1", now - 1000, true, sessionId = "mix"),
            attempt("m2", now - 2000, false, sessionId = "mix"),
            attempt("m3", now - 3000, true, sessionId = "mix"),
        )
        val s3 = ProgressSummaryBuilder.build(mixed, emptyList(), now)
        assertTrue(!s3.earnedBadges.contains(BadgeId.SESSION_PERFECT))
    }
}
