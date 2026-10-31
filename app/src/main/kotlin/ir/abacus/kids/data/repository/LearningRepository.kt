package ir.abacus.kids.data.repository

import ir.abacus.kids.data.local.AbacusDao
import ir.abacus.kids.data.local.AttemptEntity
import ir.abacus.kids.data.local.ChildDataExportBundle
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.local.ConsentRecordEntity
import ir.abacus.kids.data.local.PhysicalPracticeSessionEntity
import ir.abacus.kids.data.local.SkillMasteryEntity
import ir.abacus.kids.data.sync.SyncManager
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState
import ir.abacus.kids.domain.sync.SyncConflictResolver
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * تنها نقطه دسترسی UI به داده‌ها (Offline-First).
 * هر ثبت تلاش/تسلط همزمان یک عملیات Outbox با کلید idempotency ایجاد می‌کند تا
 * اتصال سرور آینده بدون از دست رفتن پیشرفت انجام شود (FR-09 / FR-10).
 */
class LearningRepository(
    private val dao: AbacusDao,
    private val syncManager: SyncManager,
    private val json: Json,
) {

    suspend fun createProfile(nickname: String, ageBand: String, nowEpochMs: Long): ChildProfileEntity {
        val profile = ChildProfileEntity(
            id = UUID.randomUUID().toString(),
            guardianId = GUARDIAN_LOCAL_ID,
            nickname = nickname.ifBlank { "کودک" },
            ageBand = ageBand,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs,
        )
        dao.upsertProfile(profile)
        dao.insertConsent(
            ConsentRecordEntity(
                id = UUID.randomUUID().toString(),
                guardianId = profile.guardianId,
                profileId = profile.id,
                policyVersion = POLICY_VERSION,
                status = "GRANTED",
                timestampEpochMs = nowEpochMs,
            ),
        )
        syncManager.enqueueProfileUpsert(profile)
        return profile
    }

    suspend fun getProfile(profileId: String): ChildProfileEntity? = dao.getProfileById(profileId)

    /** نخستین پروفایل ثبت‌شده برای سرپرست محلی (MVP تک‌پروفایلی) */
    suspend fun getFirstProfile(): ChildProfileEntity? = dao.getFirstProfile(GUARDIAN_LOCAL_ID)

    suspend fun updateProfileSettings(profile: ChildProfileEntity, nowEpochMs: Long) {
        val updated = profile.copy(updatedAtEpochMs = nowEpochMs, version = profile.version + 1)
        dao.upsertProfile(updated)
        if (isConsentGranted(profile.id)) {
            syncManager.enqueueProfileUpsert(updated)
        }
        // رضایت لغوشده (CR-05): ذخیره محلی ادامه دارد؛ ارسال سروری متوقف می‌شود
    }

    suspend fun recordAttempt(record: AttemptRecord) {
        val entity = AttemptEntity(
            id = record.id,
            profileId = record.profileId,
            skillId = record.skillId,
            itemId = record.itemId,
            sessionId = record.sessionId,
            promptType = record.promptType,
            expectedNumber = record.expectedNumber,
            submittedNumber = record.submittedNumber,
            isCorrect = record.isCorrect,
            errorTypeCode = record.errorType.code,
            hintsUsedCount = record.hintsUsedCount,
            responseTimeMs = record.responseTimeMs,
            isDelayedReview = record.isDelayedReview,
            occurredAtEpochMs = record.occurredAtEpochMs,
        )
        // درج یکتا: اگر همان تلاش قبلاً ثبت شده باشد، IGNORE می‌شود (idempotency)
        dao.insertAttemptIdempotent(entity)
        if (isConsentGranted(record.profileId)) {
            syncManager.enqueueAttempt(entity, json)
        }
        // رضایت لغوشده (CR-05): ثبت محلی برای ادامه یادگیری آفلاین حفظ می‌شود ولی
        // هیچ داده جدیدی به صف ارسال سروری افزوده نمی‌شود
    }

    suspend fun getAttemptsForSkill(profileId: String, skillId: String): List<AttemptRecord> =
        dao.getAttemptsForSkill(profileId, skillId).map { it.toDomain() }

    suspend fun getAllAttempts(profileId: String): List<AttemptRecord> =
        dao.getAllAttemptsForProfile(profileId).map { it.toDomain() }

    suspend fun countAttempts(profileId: String): Int = dao.countAttemptsForProfile(profileId)

    // ── تمرین با چرتکه فیزیکی (P0-R2 بخش B) ──

    suspend fun upsertPhysicalSession(session: PhysicalPracticeSessionEntity) {
        dao.upsertPhysicalPracticeSession(session)
    }

    suspend fun getPhysicalSession(sessionId: String): PhysicalPracticeSessionEntity? =
        dao.getPhysicalPracticeSession(sessionId)

    suspend fun getRecentPhysicalSessions(profileId: String, limit: Int = 20): List<PhysicalPracticeSessionEntity> =
        dao.getRecentPhysicalSessions(profileId, limit)

    suspend fun getAttemptsForSession(profileId: String, sessionId: String): List<AttemptRecord> =
        dao.getAttemptsForSession(profileId, sessionId).map { it.toDomain() }

    suspend fun saveMastery(state: SkillMasteryState) {
        val local = dao.getMasteriesForProfile(state.profileId).firstOrNull { it.skillId == state.skillId }
        val entity = SkillMasteryEntity(
            profileId = state.profileId,
            skillId = state.skillId,
            status = state.status.name,
            independentSuccessCount = state.independentSuccessCount,
            totalAttemptCount = state.totalAttemptCount,
            distinctSessionsCount = state.distinctSessionsCount,
            reviewStageIndex = state.reviewStageIndex,
            lastEvidenceAtEpochMs = state.lastEvidenceAtEpochMs,
            nextReviewDueAtEpochMs = state.nextReviewDueAtEpochMs,
            version = (local?.version ?: 0) + 1,
        )
        dao.upsertSkillMastery(entity)
        if (isConsentGranted(state.profileId)) {
            syncManager.enqueueMastery(entity, json)
        }
    }

    suspend fun getMasteries(profileId: String): List<SkillMasteryState> =
        dao.getMasteriesForProfile(profileId).map { it.toDomain() }

    suspend fun mergeRemoteMastery(remote: SkillMasteryState) {
        val local = dao.getMasteriesForProfile(remote.profileId).firstOrNull { it.skillId == remote.skillId }
        val merged = if (local == null) {
            remote
        } else {
            SyncConflictResolver.mergeSkillMastery(local.toDomain(), remote)
        }
        saveMastery(merged)
    }

    suspend fun exportChildData(profileId: String): String {
        val profile = dao.getProfileById(profileId)
            ?: throw IllegalArgumentException("پروفایل یافت نشد")
        val bundle = ChildDataExportBundle(
            exportedAtEpochMs = System.currentTimeMillis(),
            profile = profile,
            latestConsent = dao.getLatestConsent(profileId),
            masteries = dao.getMasteriesForProfile(profileId),
            attempts = dao.getAllAttemptsForProfile(profileId),
            physicalPracticeSessions = dao.getRecentPhysicalSessions(profileId, limit = 200),
        )
        return json.encodeToString(bundle)
    }

    /** حذف کامل و تراکنشی داده کودک (FR-12) — با حفظ سنگ‌قبر PROFILE_DELETE برای سرور آینده (CR-04) */
    suspend fun deleteEntireProfile(profileId: String) {
        dao.deleteEntireChildProfileData(profileId)
        // تنها رکورد مجاز باقی‌مانده در صف: درخواست حذف برای سرور آینده.
        // idempotencyKey یکتا مانع دوباره‌نویسی می‌شود (حذف دوباره هم دقیقاً یک عملیات می‌گذارد).
        syncManager.enqueueProfileDeletion(profileId)
    }

    /** لغو رضایت (CR-05): رکورد REVOKED ثبت و خودِ اعلان لغو به صف ارسال افزوده می‌شود */
    suspend fun revokeConsent(profileId: String, nowEpochMs: Long): Boolean {
        val profile = dao.getProfileById(profileId) ?: return false
        val record = ConsentRecordEntity(
            id = UUID.randomUUID().toString(),
            guardianId = profile.guardianId,
            profileId = profileId,
            policyVersion = POLICY_VERSION,
            status = "REVOKED",
            timestampEpochMs = nowEpochMs,
        )
        dao.insertConsent(record)
        // خودِ اعلان لغو باید به سرور برسد؛ مستقل از وضعیت رضایت فعلی صف می‌شود
        syncManager.enqueueConsent(record, json)
        return true
    }

    /** آیا آخرین رکورد رضایت این پروفایل GRANTED است؟ (نگهبان همه صف‌های ارسال) */
    suspend fun isConsentGranted(profileId: String): Boolean =
        dao.getLatestConsent(profileId)?.status == "GRANTED"

    private fun AttemptEntity.toDomain(): AttemptRecord = AttemptRecord(
        id = id,
        profileId = profileId,
        skillId = skillId,
        itemId = itemId,
        sessionId = sessionId,
        promptType = promptType,
        expectedNumber = expectedNumber,
        submittedNumber = submittedNumber,
        isCorrect = isCorrect,
        errorType = ErrorType.entries.firstOrNull { it.code == errorTypeCode } ?: ErrorType.E_CARELESS,
        hintsUsedCount = hintsUsedCount,
        responseTimeMs = responseTimeMs,
        isDelayedReview = isDelayedReview,
        occurredAtEpochMs = occurredAtEpochMs,
    )

    private fun SkillMasteryEntity.toDomain(): SkillMasteryState = SkillMasteryState(
        profileId = profileId,
        skillId = skillId,
        status = MasteryStatus.entries.firstOrNull { it.name == status } ?: MasteryStatus.NEW,
        independentSuccessCount = independentSuccessCount,
        totalAttemptCount = totalAttemptCount,
        distinctSessionsCount = distinctSessionsCount,
        reviewStageIndex = reviewStageIndex,
        lastEvidenceAtEpochMs = lastEvidenceAtEpochMs,
        nextReviewDueAtEpochMs = nextReviewDueAtEpochMs,
    )

    companion object {
        // MVP تک‌پروفایلی روی دستگاه محلی است؛ هویت سرپرست صرفاً نشانگر محلی است.
        const val GUARDIAN_LOCAL_ID = "local-guardian"
        const val POLICY_VERSION = "1.0.0-mvp"
    }
}

/** کارخانه کوچک برای ساخت Json مشترک (قابل تزریق در تست‌ها) */
object RepositoryJson {
    fun create(): Json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
}

/** تایپ‌alias برای خوانایی امضای DAO در UI */
typealias MasteryFlow = Flow<List<SkillMasteryEntity>>

/** متادیتا برای عملیات Outbox */
object OutboxEntityTypes {
    const val ATTEMPT = "ATTEMPT"
    const val MASTERY = "MASTERY"
    const val CONSENT = "CONSENT"
    const val PROFILE_DELETE = "PROFILE_DELETE"
}

suspend fun SyncManager.enqueueProfileUpsert(profile: ChildProfileEntity, json: Json = RepositoryJson.create()) {
    enqueue(
        profileId = profile.id,
        entityType = "PROFILE",
        entityId = profile.id,
        operation = "UPSERT",
        payloadJson = json.encodeToString(profile),
        version = profile.version,
    )
}

suspend fun SyncManager.enqueueAttempt(attempt: AttemptEntity, json: Json = RepositoryJson.create()) {
    enqueue(
        profileId = attempt.profileId,
        entityType = OutboxEntityTypes.ATTEMPT,
        entityId = attempt.id,
        operation = "UPSERT",
        payloadJson = json.encodeToString(attempt),
        version = 1,
    )
}

suspend fun SyncManager.enqueueMastery(mastery: SkillMasteryEntity, json: Json = RepositoryJson.create()) {
    enqueue(
        profileId = mastery.profileId,
        entityType = OutboxEntityTypes.MASTERY,
        entityId = "${mastery.profileId}:${mastery.skillId}",
        operation = "UPSERT",
        payloadJson = json.encodeToString(mastery),
        version = mastery.version,
    )
}

suspend fun SyncManager.enqueueConsent(consent: ConsentRecordEntity, json: Json = RepositoryJson.create()) {
    enqueue(
        profileId = consent.profileId,
        entityType = OutboxEntityTypes.CONSENT,
        entityId = consent.id,
        operation = "UPSERT",
        payloadJson = json.encodeToString(consent),
        version = 1,
    )
}

suspend fun SyncManager.enqueueProfileDeletion(profileId: String) {
    enqueue(
        profileId = profileId,
        entityType = OutboxEntityTypes.PROFILE_DELETE,
        entityId = profileId,
        operation = "DELETE",
        payloadJson = "{\"profileId\":\"$profileId\"}",
        version = 1,
    )
}
