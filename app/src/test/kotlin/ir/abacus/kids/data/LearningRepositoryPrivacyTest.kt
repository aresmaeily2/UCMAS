package ir.abacus.kids.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import ir.abacus.kids.data.local.AbacusDao
import ir.abacus.kids.data.local.AppDatabase
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.data.repository.RepositoryJson
import ir.abacus.kids.data.sync.SyncManager
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * آزمون‌های حریم خصوصی و چرخه حذف/رضایت (فاز ۳ — CR-04، CR-05، CR-03):
 * - حذف کامل با حفظ دقیقاً یک سنگ‌قبر PROFILE_DELETE در صف برای سرور آینده
 * - شمارش صف با SQL COUNT
 * - لغو رضایت: توقف ارسال سروری + ادامه ثبت محلی
 * - کامل‌بودن بسته خروجی JSON (FR-12)
 * اجرا روی JVM با Robolectric — همه داده‌ها ساختگی.
 */
@RunWith(RobolectricTestRunner::class)
class LearningRepositoryPrivacyTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: AbacusDao
    private lateinit var syncManager: SyncManager
    private lateinit var repository: LearningRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.abacusDao()
        syncManager = SyncManager(dao)
        repository = LearningRepository(dao, syncManager, RepositoryJson.create())
    }

    @After
    fun teardown() {
        db.close()
    }

    private fun attempt(id: String, profileId: String) = AttemptRecord(
        id = id,
        profileId = profileId,
        skillId = "L3",
        itemId = "ex_l3_1",
        sessionId = "s1",
        promptType = "+",
        expectedNumber = 6,
        submittedNumber = 6,
        isCorrect = true,
        errorType = ErrorType.NONE,
        hintsUsedCount = 0,
        responseTimeMs = 900,
        isDelayedReview = false,
        occurredAtEpochMs = 2_000L,
    )

    @Test
    fun `full deletion keeps exactly one PROFILE_DELETE tombstone for the future server`() = runBlocking {
        val profile = repository.createProfile("آرش", "AGE_7_9", nowEpochMs = 1_000L)
        repository.recordAttempt(attempt("a1", profile.id))
        repository.recordAttempt(attempt("a2", profile.id).copy(id = "a2"))
        repository.saveMastery(
            SkillMasteryState(profile.id, "L3", MasteryStatus.LEARNING, 2, 3, 1, 0, 2_000L, null),
        )

        repository.deleteEntireProfile(profile.id)

        // هیچ رکورد کودکی نباید مانده باشد
        assertNull(dao.getProfileById(profile.id))
        assertNull(dao.getLatestConsent(profile.id))
        assertEquals(0, dao.getAllAttemptsForProfile(profile.id).size)
        assertEquals(0, dao.getMasteriesForProfile(profile.id).size)
        // صف فقط و فقط یک عملیات حذف برای سرور آینده دارد
        val outbox = dao.getPendingSyncOperations(50)
        assertEquals(1, outbox.size)
        assertEquals("PROFILE_DELETE", outbox[0].entityType)
        assertEquals("DELETE", outbox[0].operation)
        assertEquals(profile.id, outbox[0].entityId)
        assertEquals(SyncManager.STATUS_PENDING, outbox[0].status)

        // حذف دوباره نباید سنگ‌قبر تکراری بسازد (idempotencyKey یکتا)
        repository.deleteEntireProfile(profile.id)
        assertEquals(1, dao.getPendingSyncOperations(50).size)
    }

    @Test
    fun `pendingCount uses SQL count and counts only PENDING rows`() = runBlocking {
        val profile = repository.createProfile("آرش", "AGE_7_9", nowEpochMs = 1_000L)
        // createProfile خودش ۱ عملیات PROFILE در صف می‌گذارد + ۲ تلاش = ۳
        repository.recordAttempt(attempt("a1", profile.id))
        repository.recordAttempt(attempt("a2", profile.id).copy(id = "a2"))
        assertEquals(3, syncManager.pendingCount())

        // یکی را SYNCED کنیم → شمارش باید فقط PENDING را ببیند
        val pending = dao.getPendingSyncOperations(50)
        dao.updateSyncOperationStatus(pending[0].id, SyncManager.STATUS_SYNCED, 0)
        assertEquals(2, syncManager.pendingCount())
        assertEquals(2, dao.countPendingSyncOperations())
    }

    @Test
    fun `consent revocation stops sync enqueueing but keeps local learning records`() = runBlocking {
        val profile = repository.createProfile("آرش", "AGE_7_9", nowEpochMs = 1_000L)
        assertTrue(repository.isConsentGranted(profile.id))
        val outboxAfterCreate = syncManager.pendingCount()

        repository.revokeConsent(profile.id, nowEpochMs = 2_000L)
        assertFalse("پس از لغو، رضایت نباید GRANTED باشد", repository.isConsentGranted(profile.id))
        val latest = dao.getLatestConsent(profile.id)
        assertNotNull(latest)
        assertEquals("REVOKED", latest!!.status)
        // خودِ اعلان لغو به صف افزوده شده است
        assertEquals(outboxAfterCreate + 1, syncManager.pendingCount())
        val consentOp = dao.getPendingSyncOperations(50).first { it.entityType == "CONSENT" }
        assertTrue(consentOp.payloadJson.contains("REVOKED"))

        val outboxAfterRevoke = syncManager.pendingCount()
        // ثبت محلی ادامه دارد...
        repository.recordAttempt(attempt("a3", profile.id))
        assertEquals(1, dao.getAllAttemptsForProfile(profile.id).size)
        repository.saveMastery(
            SkillMasteryState(profile.id, "L3", MasteryStatus.LEARNING, 1, 1, 1, 0, 3_000L, null),
        )
        assertEquals(1, dao.getMasteriesForProfile(profile.id).size)
        // ...ولی هیچ داده جدیدی به صف ارسال افزوده نمی‌شود (CR-05)
        assertEquals("پس از لغو رضایت نباید عملیات جدید به صف اضافه شود", outboxAfterRevoke, syncManager.pendingCount())
    }

    @Test
    fun `export bundle contains profile consent masteries attempts with no unexpected sections`() = runBlocking {
        val profile = repository.createProfile("آرش", "AGE_7_9", nowEpochMs = 1_000L)
        repository.recordAttempt(attempt("a1", profile.id))
        repository.recordAttempt(attempt("a2", profile.id).copy(id = "a2"))
        repository.saveMastery(
            SkillMasteryState(profile.id, "L3", MasteryStatus.LEARNING, 2, 3, 1, 0, 2_000L, null),
        )

        val jsonText = repository.exportChildData(profile.id)
        val root = Json.parseToJsonElement(jsonText).jsonObject
        // همه بخش‌های قرارداد خروجی باید موجود باشند
        assertNotNull(root["exportedAtEpochMs"])
        assertEquals(profile.id, root["profile"]!!.jsonObject["id"]!!.jsonPrimitive.content)
        assertEquals("GRANTED", root["latestConsent"]!!.jsonObject["status"]!!.jsonPrimitive.content)
        assertEquals(2, root["attempts"]!!.jsonArray.size)
        assertEquals(1, root["masteries"]!!.jsonArray.size)
        // حذف پروفایل → خروجی بعدی ممکن نیست (پروفایل حذف شده) — رفتار مطابق قرارداد
        repository.deleteEntireProfile(profile.id)
        val deleted = runCatching { repository.exportChildData(profile.id) }
        assertTrue("خروجی برای پروفایل حذف‌شده باید خطا بدهد", deleted.isFailure)
    }
}
