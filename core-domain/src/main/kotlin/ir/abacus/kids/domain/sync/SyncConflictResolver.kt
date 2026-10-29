package ir.abacus.kids.domain.sync

import ir.abacus.kids.domain.model.SkillMasteryState

/**
 * سیاست حل تعارض همگام‌سازی بدون حذف خاموش پیشرفت کودک (FR-10).
 * در هر ادغام، شواهد موفقیت مستقل و تعداد تلاش‌ها هرگز کاهش نمی‌یابند.
 */
object SyncConflictResolver {

    fun mergeSkillMastery(local: SkillMasteryState, remote: SkillMasteryState): SkillMasteryState {
        if (local.profileId != remote.profileId || local.skillId != remote.skillId) {
            throw IllegalArgumentException("عدم تطابق شناسه پروفایل یا مهارت هنگام ادغام")
        }
        // هرگز شواهد موفقیت مستقل یا تعداد تلاش‌های کودک را کاهش نده
        val mergedIndependent = maxOf(local.independentSuccessCount, remote.independentSuccessCount)
        val mergedTotal = maxOf(local.totalAttemptCount, remote.totalAttemptCount)
        val mergedSessions = maxOf(local.distinctSessionsCount, remote.distinctSessionsCount)
        val latestTimestamp = listOfNotNull(local.lastEvidenceAtEpochMs, remote.lastEvidenceAtEpochMs).maxOrNull()

        val statusPriority = mapOf(
            "LIKELY_MASTERED" to 3,
            "REVIEW_DUE" to 2,
            "LEARNING" to 1,
            "NEW" to 0,
        )
        // اگر آخرین شواهد محلی جدیدتر است، وضعیت محلی اولویت دارد، اما شواهد عددی ادغام می‌شوند
        val localIsNewer = (local.lastEvidenceAtEpochMs ?: 0L) >= (remote.lastEvidenceAtEpochMs ?: 0L)
        val chosenStatus = if (localIsNewer) {
            local.status
        } else {
            if ((statusPriority[remote.status.name] ?: 0) >= (statusPriority[local.status.name] ?: 0)) {
                remote.status
            } else {
                local.status
            }
        }

        return local.copy(
            status = chosenStatus,
            independentSuccessCount = mergedIndependent,
            totalAttemptCount = mergedTotal,
            distinctSessionsCount = mergedSessions,
            reviewStageIndex = maxOf(local.reviewStageIndex, remote.reviewStageIndex),
            lastEvidenceAtEpochMs = latestTimestamp,
            nextReviewDueAtEpochMs = if (localIsNewer) local.nextReviewDueAtEpochMs else remote.nextReviewDueAtEpochMs,
        )
    }
}
