package ir.abacus.kids.domain.sync

import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncConflictResolverTest {

    private fun mastery(
        status: MasteryStatus = MasteryStatus.LEARNING,
        independent: Int = 2,
        total: Int = 3,
        sessions: Int = 1,
        stage: Int = 0,
        lastEvidence: Long? = 1000L,
        nextReview: Long? = null,
    ) = SkillMasteryState(
        profileId = "child1",
        skillId = "L3",
        status = status,
        independentSuccessCount = independent,
        totalAttemptCount = total,
        distinctSessionsCount = sessions,
        reviewStageIndex = stage,
        lastEvidenceAtEpochMs = lastEvidence,
        nextReviewDueAtEpochMs = nextReview,
    )

    @Test
    fun `merge never decreases evidence counters`() {
        val local = mastery(independent = 5, total = 7, sessions = 3, stage = 2, lastEvidence = 2000L)
        val remote = mastery(independent = 3, total = 4, sessions = 1, stage = 1, lastEvidence = 1500L)

        val merged = SyncConflictResolver.mergeSkillMastery(local, remote)

        assertEquals(5, merged.independentSuccessCount)
        assertEquals(7, merged.totalAttemptCount)
        assertEquals(3, merged.distinctSessionsCount)
        assertEquals(2, merged.reviewStageIndex)
    }

    @Test
    fun `merge takes newer remote status but still merges evidence`() {
        val local = mastery(status = MasteryStatus.LEARNING, independent = 2, lastEvidence = 1000L)
        val remote = mastery(status = MasteryStatus.LIKELY_MASTERED, independent = 4, lastEvidence = 5000L, nextReview = 9000L)

        val merged = SyncConflictResolver.mergeSkillMastery(local, remote)

        assertEquals(MasteryStatus.LIKELY_MASTERED, merged.status)
        assertEquals(4, merged.independentSuccessCount)
        assertEquals(9000L, merged.nextReviewDueAtEpochMs)
        assertEquals(5000L, merged.lastEvidenceAtEpochMs)
    }

    @Test
    fun `local status wins when local evidence is newer`() {
        val local = mastery(status = MasteryStatus.REVIEW_DUE, lastEvidence = 7000L, nextReview = 8000L)
        val remote = mastery(status = MasteryStatus.LEARNING, lastEvidence = 3000L)

        val merged = SyncConflictResolver.mergeSkillMastery(local, remote)

        assertEquals(MasteryStatus.REVIEW_DUE, merged.status)
        assertEquals(8000L, merged.nextReviewDueAtEpochMs)
    }

    @Test
    fun `merge with mismatched identity is rejected`() {
        val local = mastery()
        val remote = mastery().copy(skillId = "L4")
        try {
            SyncConflictResolver.mergeSkillMastery(local, remote)
            throw AssertionError("ادغام با شناسه ناسازگار باید رد شود")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("عدم تطابق"))
        }
    }

    @Test
    fun `merge handles missing timestamps without throwing`() {
        val local = mastery(lastEvidence = null)
        val remote = mastery(lastEvidence = null)
        val merged = SyncConflictResolver.mergeSkillMastery(local, remote)
        assertEquals(null, merged.lastEvidenceAtEpochMs)
    }
}
