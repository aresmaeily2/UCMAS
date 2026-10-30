package ir.abacus.kids.data.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import ir.abacus.kids.data.local.AbacusDao
import ir.abacus.kids.data.local.AppDatabase
import ir.abacus.kids.data.local.SyncOperationEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * آزمون ماشین وضعیت صف همگام‌سازی (فاز ۴ — CR-02):
 * بدون سرور → PENDING پایدار؛ با تلاش واقعی → SYNCED/retry/DEAD_LETTER طبق نتیجه واقعی.
 * transportهای فیک فقط در همین فایل آزمونی هستند و هرگز «سرور» معرفی نمی‌شوند.
 */
@RunWith(RobolectricTestRunner::class)
class SyncManagerOutboxTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: AbacusDao
    private lateinit var syncManager: SyncManager

    /** فیک: رفتار قابل تنظیم، شمارش تلاش‌های واقعی */
    private class FakeTransport(private val script: (SyncOperationEntity, Int) -> TransportResult) : SyncTransport {
        val attempts = mutableListOf<String>()
        override suspend fun send(operation: SyncOperationEntity): TransportResult {
            attempts.add(operation.idempotencyKey)
            return script(operation, attempts.size)
        }
    }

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

    private fun enqueueOps(count: Int) = runBlocking {
        repeat(count) { i ->
            syncManager.enqueue(
                profileId = "child1",
                entityType = "ATTEMPT",
                entityId = "a$i",
                operation = "UPSERT",
                payloadJson = "{}",
                version = 1,
            )
        }
    }

    @Test
    fun `without server the outbox stays pending forever and counters never move`() = runBlocking {
        enqueueOps(6)
        // ۷ دور پردازش محلی بدون transport — رفتار قدیمی (CR-02) آن‌ها را DEAD_LETTER می‌کرد
        repeat(7) { i ->
            val report = syncManager.processPendingOutbox()
            assertEquals(false, report.serverAvailable)
            assertEquals(6, report.scanned)
            assertEquals(0, report.sent)
            assertEquals(0, report.retried)
            assertEquals(0, report.deadLettered)
        }
        val pending = dao.getPendingSyncOperations(50)
        assertEquals(6, pending.size)
        assertTrue(pending.all { it.status == SyncManager.STATUS_PENDING && it.retryCount == 0 })
    }

    @Test
    fun `successful transport marks operations SYNCED and re-run is a no-op`() = runBlocking {
        enqueueOps(3)
        val transport = FakeTransport { _, _ -> TransportResult.Success }
        val report = syncManager.processPendingOutbox(transport)
        assertEquals(3, report.sent)
        assertEquals(0, report.deadLettered)
        assertEquals(3, transport.attempts.size)
        // اجرای مجدد Worker: چیزی برای ارسال نیست
        val rerun = syncManager.processPendingOutbox(transport)
        assertEquals(0, rerun.scanned)
        assertEquals(3, transport.attempts.size) // هیچ تلاش تکراری رخ نداده
        assertEquals(0, dao.countPendingSyncOperations())
    }

    @Test
    fun `retryable failures move to dead letter only after five real attempts`() = runBlocking {
        enqueueOps(1)
        val transport = FakeTransport { _, _ -> TransportResult.RetryableFailure("timeout") }
        // تلاش ۱ تا ۴: PENDING با شمارنده صعودی
        for (expectedRetry in 1..4) {
            val report = syncManager.processPendingOutbox(transport)
            assertEquals(1, report.retried)
            val pending = dao.getPendingSyncOperations(50)
            assertEquals(1, pending.size)
            assertEquals(expectedRetry, pending[0].retryCount)
        }
        // تلاش پنجم واقعی → DEAD_LETTER
        val report = syncManager.processPendingOutbox(transport)
        assertEquals(0, report.retried)
        assertEquals(1, report.deadLettered)
        assertEquals(5, transport.attempts.size) // دقیقاً پنج تلاش واقعی
        assertEquals(0, dao.countPendingSyncOperations()) // دیگر PENDING نیست
    }

    @Test
    fun `permanent failure dead letters immediately without more attempts`() = runBlocking {
        enqueueOps(1)
        val transport = FakeTransport { _, _ -> TransportResult.PermanentFailure("validation 4xx") }
        val report = syncManager.processPendingOutbox(transport)
        assertEquals(1, report.deadLettered)
        assertEquals(1, transport.attempts.size) // فقط یک تلاش واقعی
        val dead = dao.getPendingSyncOperations(50)
        assertEquals(0, dead.size)
    }

    @Test
    fun `mixed outcomes are applied independently per operation`() = runBlocking {
        enqueueOps(3)
        val transport = FakeTransport { op, _ ->
            when (op.entityId) {
                "a0" -> TransportResult.Success
                "a1" -> TransportResult.PermanentFailure("bad payload")
                else -> TransportResult.RetryableFailure("503")
            }
        }
        val report = syncManager.processPendingOutbox(transport)
        assertEquals(1, report.sent)
        assertEquals(1, report.deadLettered)
        assertEquals(1, report.retried)
        val pending = dao.getPendingSyncOperations(50)
        assertEquals(1, pending.size)
        assertEquals("a2", pending[0].entityId)
        assertEquals(1, pending[0].retryCount)
    }

    @Test
    fun `duplicate requests with same idempotency key keep a single row`() = runBlocking {
        repeat(3) {
            syncManager.enqueue(
                profileId = "child1",
                entityType = "ATTEMPT",
                entityId = "a1",
                operation = "UPSERT",
                payloadJson = "{}",
                version = 1,
            )
        }
        assertEquals("کلید یکتا مانع تکرار است", 1, dao.countOutboxByKey("ATTEMPT:a1:UPSERT:v1"))
        assertEquals(1, syncManager.pendingCount())
    }
}
