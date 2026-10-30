package ir.abacus.kids.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import ir.abacus.kids.data.local.AppDatabase
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.data.sync.SyncManager
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * فاز ۵ بند ۶ — آزمون crash-recovery (بستن اجباری → بازگشایی → ادامه درس).
 *
 * روش واقعی: پایگاه داده «فایل‌محور» (نه in-memory) ساخته می‌شود؛ پس از ثبت داده‌ها
 * نمونهٔ اول به‌طور کامل بسته می‌شود (معادل کشته‌شدن پروسه با flush تراکنش‌های Room) و
 * یک نمونهٔ کاملاً تازه از همان فایل باز می‌شود — همان مسیری که اپ پس از kill/restart می‌رود.
 * سپس صحت پروفایل، رضایت، تلاش‌ها، تسلط، صف همگام‌سازی و «ادامهٔ درس» (ثبت تلاش جدید و
 * idempotency پس از راه‌اندازی مجدد) راستی‌آزمایی می‌شود.
 */
@RunWith(RobolectricTestRunner::class)
class ProcessDeathRecoveryTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DB_NAME) // شروع تمیز
    }

    @After
    fun teardown() {
        context.deleteDatabase(DB_NAME)
    }

    private fun openDb(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .build()

    private fun repo(db: AppDatabase): LearningRepository =
        LearningRepository(db.abacusDao(), SyncManager(db.abacusDao()), Json { ignoreUnknownKeys = true; encodeDefaults = true })

    private fun attempt(id: String, profileId: String, sessionId: String, correct: Boolean, occurredAt: Long) =
        ir.abacus.kids.domain.model.AttemptRecord(
            id = id, profileId = profileId, skillId = "L3", itemId = "ex_l3_$id",
            sessionId = sessionId, promptType = "+", expectedNumber = 6,
            submittedNumber = if (correct) 6 else 3,
            isCorrect = correct, errorType = if (correct) ErrorType.NONE else ErrorType.E_OP,
            hintsUsedCount = 0, responseTimeMs = 2000, isDelayedReview = false,
            occurredAtEpochMs = occurredAt,
        )

    @Test
    fun dataSurvivesForcedCloseAndLessonContinuesAfterRelaunch() = runBlocking {
        // ---------- «اجرای اول اپ» ----------
        val db1 = openDb()
        val repo1 = repo(db1)
        val profile = repo1.createProfile("آرش", "AGE_7_9", nowEpochMs = 1_000L)
        val sessionId = "session-1"
        repo1.recordAttempt(attempt("a1", profile.id, sessionId, correct = true, occurredAt = 1_100L))
        repo1.recordAttempt(attempt("a2", profile.id, sessionId, correct = true, occurredAt = 1_200L))
        repo1.recordAttempt(attempt("a3", profile.id, sessionId, correct = false, occurredAt = 1_300L))
        repo1.saveMastery(
            SkillMasteryState(
                profileId = profile.id, skillId = "L3", status = MasteryStatus.LEARNING,
                independentSuccessCount = 2, totalAttemptCount = 3, distinctSessionsCount = 1,
                reviewStageIndex = 0, lastEvidenceAtEpochMs = 1_300L, nextReviewDueAtEpochMs = null,
            ),
        )
        // «بستن اجباری»: نمونهٔ اول به‌طور کامل بسته می‌شود
        db1.close()

        // ---------- «اجرای دوم اپ پس از kill» — نمونهٔ کاملاً تازه از همان فایل ----------
        val db2 = openDb()
        val dao2 = db2.abacusDao()
        val repo2 = repo(db2)
        val sync2 = SyncManager(dao2)

        // پروفایل سالم بازسازی می‌شود (ادامهٔ مسیر بدون آنبوردینگ مجدد)
        val restored = repo2.getFirstProfile()
        assertNotNull("پروفایل باید پس از بازگشایی موجود باشد", restored)
        assertEquals(profile.id, restored!!.id)
        assertEquals("آرش", restored.nickname)
        assertEquals("AGE_7_9", restored.ageBand)

        // رضایت نسخه‌بندی‌شده حفظ شده است
        val consent = dao2.getLatestConsent(profile.id)
        assertNotNull(consent)
        assertEquals("GRANTED", consent!!.status)
        assertEquals("1.0.0-mvp", consent.policyVersion)

        // تمام تلاش‌ها با جزئیات صحیح (نوع خطای E_OP روی a3 حفظ شده)
        assertEquals(3, repo2.countAttempts(profile.id))
        val l3Attempts = repo2.getAttemptsForSkill(profile.id, "L3")
        assertEquals(3, l3Attempts.size)
        assertEquals(1, l3Attempts.count { !it.isCorrect && it.errorType == ErrorType.E_OP })
        assertEquals(2, l3Attempts.count { it.isCorrect })

        // وضعیت تسلط با شمارنده‌های درست بازگشته (موتور تطبیقی می‌تواند از همان‌جا ادامه دهد)
        val mastery = repo2.getMasteries(profile.id).first { it.skillId == "L3" }
        assertEquals(MasteryStatus.LEARNING, mastery.status)
        assertEquals(3, mastery.totalAttemptCount)
        assertEquals(2, mastery.independentSuccessCount)

        // صف همگام‌سازی: همهٔ عملیات ثبت‌شده PENDING مانده‌اند (بدون سرور، هیچ تغییری نکرده‌اند)
        assertEquals(5, sync2.pendingCount()) // پروفایل + ۳ تلاش + تسلط
        val pending = dao2.getPendingSyncOperations(50)
        assertTrue(pending.all { it.status == SyncManager.STATUS_PENDING && it.retryCount == 0 })

        // ---------- «ادامهٔ درس در اجرای دوم» ----------
        repo2.recordAttempt(attempt("a4", profile.id, "session-2", correct = true, occurredAt = 9_000L))
        assertEquals(4, repo2.countAttempts(profile.id))
        assertEquals("عملیات تلاش جدید هم صف شده", 6, sync2.pendingCount())

        // تکرار (delivery مجدد) تلاش قدیمی پس از راه‌اندازی مجدد → idempotency حفظ می‌شود
        repo2.recordAttempt(attempt("a1", profile.id, sessionId, correct = true, occurredAt = 1_100L))
        assertEquals("درج تکراری باید IGNORE شود", 4, repo2.countAttempts(profile.id))
        assertEquals("صف هم نباید رکورد تکراری بگیرد", 6, sync2.pendingCount())

        db2.close()
    }

    @Test
    fun relaunchWithEmptyDatabaseIsCleanState_notCorruption() = runBlocking {
        // بستن اجباری «پیش از هر داده‌ای» → بازگشایی باید حالت خالی معتبر باشد (نه کرش/اسکیمای خراب)
        val db1 = openDb()
        db1.close()

        val db2 = openDb()
        val repo2 = repo(db2)
        val sync2 = SyncManager(db2.abacusDao())
        assertEquals(null, repo2.getFirstProfile())
        assertEquals(0, sync2.pendingCount())
        db2.close()
    }

    private companion object {
        const val DB_NAME = "phase5_recovery_test.db"
    }
}
