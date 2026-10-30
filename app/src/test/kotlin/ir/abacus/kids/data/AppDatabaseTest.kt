package ir.abacus.kids.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import ir.abacus.kids.data.local.AbacusDao
import ir.abacus.kids.data.local.AppDatabase
import ir.abacus.kids.data.local.AttemptEntity
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.local.ConsentRecordEntity
import ir.abacus.kids.data.local.SkillMasteryEntity
import ir.abacus.kids.data.sync.SyncManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * آزمون واقعی ذخیره‌سازی محلی، idempotency صف Outbox و حذف کامل داده کودک (FR-09 / FR-10 / FR-12).
 * اجرا روی JVM با Robolectric — بدون نیاز به شبیه‌ساز.
 */
@RunWith(RobolectricTestRunner::class)
class AppDatabaseTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: AbacusDao
    private lateinit var syncManager: SyncManager

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.abacusDao()
        syncManager = SyncManager(dao)
    }

    @After
    fun teardown() {
        db.close()
    }

    private fun profile(id: String = "child1") = ChildProfileEntity(
        id = id,
        guardianId = TestGuardian.GUARDIAN,
        nickname = "کودک",
        ageBand = "AGE_7_9",
        createdAtEpochMs = 1000L,
        updatedAtEpochMs = 1000L,
    )

    @Test
    fun profileUpsertAndFetchWorks() = runBlocking {
        dao.upsertProfile(profile())
        val fetched = dao.getFirstProfile(TestGuardian.GUARDIAN)
        assertNotNull(fetched)
        assertEquals("child1", fetched!!.id)
        assertEquals("AGE_7_9", fetched.ageBand)
    }

    @Test
    fun attemptInsertIsIdempotentByPrimary() = runBlocking {
        val attempt = attemptEntity("a1")
        dao.insertAttemptIdempotent(attempt)
        dao.insertAttemptIdempotent(attempt) // تکرار همان شناسه باید IGNORE شود
        val all = dao.getAllAttemptsForProfile("child1")
        assertEquals(1, all.size)
    }

    @Test
    fun outboxEnqueueIsIdempotentByKeyAndPendingOrderingHolds() = runBlocking {
        syncManager.enqueue(profileId = "child1", entityType = "ATTEMPT", entityId = "a1", operation = "UPSERT", payloadJson = "{}", version = 1)
        syncManager.enqueue(profileId = "child1", entityType = "ATTEMPT", entityId = "a1", operation = "UPSERT", payloadJson = "{}", version = 1)
        syncManager.enqueue(profileId = "child1", entityType = "ATTEMPT", entityId = "a2", operation = "UPSERT", payloadJson = "{}", version = 1)
        assertEquals(2, dao.getPendingSyncOperations(50).size)

        // ترتیب FIFO بر اساس زمان ایجاد
        val pending = dao.getPendingSyncOperations(50)
        assertTrue(pending[0].createdAtEpochMs <= pending[1].createdAtEpochMs)
    }

    @Test
    fun outboxStaysPendingForeverWithoutRealServer_coversOldBug_CR02() = runBlocking {
        // رگرسیون CR-02: رفتار قدیمی پس از ۵ دور پردازش محلی، عملیات سالم را DEAD_LETTER می‌کرد.
        // قرارداد جدید: بدون transport واقعی هیچ وضعیتی تغییر نمی‌کند.
        syncManager.enqueue(profileId = "child1", entityType = "MASTERY", entityId = "m1", operation = "UPSERT", payloadJson = "{}", version = 1)
        repeat(SyncManager.MAX_RETRY_BEFORE_DEAD_LETTER + 2) {
            val report = syncManager.processPendingOutbox()
            assertEquals(false, report.serverAvailable)
            assertEquals(0, report.deadLettered)
        }
        val pending = dao.getPendingSyncOperations(50)
        assertEquals(1, pending.size)
        assertEquals(SyncManager.STATUS_PENDING, pending[0].status)
        assertEquals(0, pending[0].retryCount)
    }

    @Test
    fun outboxDeletionKeepsProfileDeleteTombstoneForFutureServer() = runBlocking {
        syncManager.enqueue(profileId = "child1", entityType = "PROFILE_DELETE", entityId = "child1", operation = "DELETE", payloadJson = "{}", version = 1)
        syncManager.enqueue(profileId = "child1", entityType = "ATTEMPT", entityId = "a1", operation = "UPSERT", payloadJson = "{}", version = 1)
        dao.deleteOutboxForProfile("child1")
        val pending = dao.getPendingSyncOperations(50)
        assertEquals("فقط سنگ‌قبر حذف باید بماند (CR-04)", 1, pending.size)
        assertEquals("PROFILE_DELETE", pending[0].entityType)
        assertEquals("شمارش SQL باید با صف بخواند (CR-03)", 1, dao.countPendingSyncOperations())
    }

    @Test
    fun deleteEntireChildProfileDataRemovesEveryTraceIncludingConsent() = runBlocking {
        dao.upsertProfile(profile())
        dao.insertConsent(
            ConsentRecordEntity("c1", TestGuardian.GUARDIAN, "child1", "1.0.0-mvp", "GRANTED", 1000L),
        )
        dao.insertAttemptIdempotent(attemptEntity("a1"))
        dao.upsertSkillMastery(
            SkillMasteryEntity("child1", "L3", "LEARNING", 1, 2, 1, 0, 1000L, null),
        )
        syncManager.enqueue(profileId = "child1", entityType = "ATTEMPT", entityId = "a1", operation = "UPSERT", payloadJson = "{}", version = 1)

        dao.deleteEntireChildProfileData("child1")

        assertNull(dao.getProfileById("child1"))
        assertNull(dao.getLatestConsent("child1"))
        assertEquals(0, dao.getAllAttemptsForProfile("child1").size)
        assertEquals(0, dao.getMasteriesForProfile("child1").size)
        assertEquals(0, dao.getPendingSyncOperations(50).size)
    }

    @Test
    fun masteryUpsertReplacesByCompositeKey() = runBlocking {
        dao.upsertSkillMastery(SkillMasteryEntity("child1", "L3", "NEW", 0, 0, 0, 0, null, null, 1))
        dao.upsertSkillMastery(SkillMasteryEntity("child1", "L3", "LEARNING", 2, 3, 1, 0, 2000L, null, 2))
        val masteries = dao.getMasteriesForProfile("child1")
        assertEquals(1, masteries.size)
        assertEquals("LEARNING", masteries[0].status)
        assertEquals(2, masteries[0].version)
    }

    private fun attemptEntity(id: String) = AttemptEntity(
        id = id,
        profileId = "child1",
        skillId = "L3",
        itemId = "ex_l3_1",
        sessionId = "s1",
        promptType = "+",
        expectedNumber = 6,
        submittedNumber = 6,
        isCorrect = true,
        errorTypeCode = "NONE",
        hintsUsedCount = 0,
        responseTimeMs = 1000,
        isDelayedReview = false,
        occurredAtEpochMs = System.currentTimeMillis(),
    )
}

object TestGuardian {
    const val GUARDIAN = "local-guardian"
}
