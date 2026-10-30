package ir.abacus.kids.data

import ir.abacus.kids.data.local.AttemptEntity
import ir.abacus.kids.data.local.ChildDataExportBundle
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.local.ConsentRecordEntity
import ir.abacus.kids.data.local.SkillMasteryEntity
import ir.abacus.kids.data.local.SyncOperationEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * رگرسیون CR-12 (بحرانی — کشف‌شده در فاز ۳ با آزمون سطح ریپازیتوری):
 * پیش از اصلاح، موجودیت‌های Room و بسته خروجی فاقد @Serializable بودند؛ کد کامپایل
 * می‌شد ولی json.encodeToString در runtime خطای SerializationException می‌داد و
 * ثبت تلاش/ساخت پروفایل/خروجی روی دستگاه واقعی کرش می‌کرد (کامیت cd750a6 اصلاحش کرد).
 *
 * این آزمون تضمین می‌کند که همه ۵ موجودیت + بسته خروجی JSON واقعاً encode/decode
 * می‌شوند (همان مسیر Outbox و خروجی FR-12). جایگزین پروب موقت تشخیصی جلسه قبل.
 */
class EntitySerializationRegressionTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun allRoomEntitiesAndExportBundleSerializeRoundTrip_coversCR12() {
        val profile = ChildProfileEntity(
            id = "p1", guardianId = "g1", nickname = "آرش", ageBand = "AGE_7_9",
            createdAtEpochMs = 1000L, updatedAtEpochMs = 1000L,
        )
        val consent = ConsentRecordEntity(
            id = "c1", guardianId = "g1", profileId = "p1",
            policyVersion = "1.0.0-mvp", status = "GRANTED", timestampEpochMs = 1000L,
        )
        val attempt = AttemptEntity(
            id = "a1", profileId = "p1", skillId = "L3", itemId = "ex_l3_1", sessionId = "s1",
            promptType = "+", expectedNumber = 6, submittedNumber = 6, isCorrect = true,
            errorTypeCode = "NONE", hintsUsedCount = 0, responseTimeMs = 1500,
            isDelayedReview = false, occurredAtEpochMs = 1100L,
        )
        val mastery = SkillMasteryEntity(
            profileId = "p1", skillId = "L3", status = "LEARNING",
            independentSuccessCount = 2, totalAttemptCount = 3, distinctSessionsCount = 1,
            reviewStageIndex = 0, lastEvidenceAtEpochMs = 1100L, nextReviewDueAtEpochMs = null, version = 1,
        )
        val outboxOp = SyncOperationEntity(
            id = "o1", idempotencyKey = "ik-1", profileId = "p1", entityType = "ATTEMPT",
            entityId = "a1", operation = "UPSERT", payloadJson = "{}", version = 1,
            status = "PENDING", retryCount = 0, createdAtEpochMs = 1100L,
        )
        val bundle = ChildDataExportBundle(
            exportedAtEpochMs = 2000L,
            profile = profile,
            latestConsent = consent,
            masteries = listOf(mastery),
            attempts = listOf(attempt),
        )

        // هر ۵ موجودیت + بسته خروجی باید بدون خطا encode شوند (مسیر واقعی Outbox/FR-12)
        for ((name, encoded) in mapOf(
            "ChildProfileEntity" to json.encodeToString(profile),
            "ConsentRecordEntity" to json.encodeToString(consent),
            "AttemptEntity" to json.encodeToString(attempt),
            "SkillMasteryEntity" to json.encodeToString(mastery),
            "SyncOperationEntity" to json.encodeToString(outboxOp),
            "ChildDataExportBundle" to json.encodeToString(bundle),
        )) {
            assertEquals("encode $name نباید خالی باشد", false, encoded.isBlank())
        }

        // decode هم باید همین داده‌ها را برگرداند
        assertEquals(profile, json.decodeFromString<ChildProfileEntity>(json.encodeToString(profile)))
        assertEquals(attempt, json.decodeFromString<AttemptEntity>(json.encodeToString(attempt)))
        assertEquals(bundle, json.decodeFromString<ChildDataExportBundle>(json.encodeToString(bundle)))
    }
}
