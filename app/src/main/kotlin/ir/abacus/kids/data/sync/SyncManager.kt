package ir.abacus.kids.data.sync

import ir.abacus.kids.data.local.AbacusDao
import ir.abacus.kids.data.local.SyncOperationEntity
import java.util.UUID

/**
 * مدیریت صف همگام‌سازی مقاوم (SYNC-01 / OFF-01 / FR-10).
 *
 * وضعیت واقعی MVP (طبق ADR-12 در governance/DECISIONS/DECISIONS.md) + اصلاح CR-02:
 * - مکانیزم Outbox با کلید یکتای idempotencyKey، شمارنده retry و وضعیت‌ها کامل است.
 * - در MVP هیچ کلاینت شبکه‌ای به سرور واقعی وصل نمی‌شود؛ بنابراین processPendingOutbox
 *   باید با transport=null فراخوانی شود: عملیات در وضعیت PENDING می‌مانند، شمارنده‌ها
 *   بی‌حرکت می‌مانند و گزارش serverAvailable=false برمی‌گردد تا UI وضعیت صادقانه
 *   «همگام‌سازی در دسترس نیست» را نمایش دهد.
 * - retry یا dead-letter فقط و فقط پس از تلاش واقعی (transport واقعی) رخ می‌دهد:
 *   موفق → SYNCED؛ خطای موقت → retryCount+1 (سقف ۵)؛ خطای دائمی → مستقیم DEAD_LETTER.
 * - هنگام اتصال سرور، فقط یک پیاده‌سازی SyncTransport اضافه می‌شود؛ قرارداد
 *   پیشنهادی در 02-TSD بخش ۸ (POST /v1/sync/batch با idempotency key) مستند است.
 * - backoff نمایی در سطح زمان‌بندی Worker (هنگام اتصال سرور) اعمال می‌شود.
 */
class SyncManager(private val dao: AbacusDao) {

    suspend fun enqueue(
        profileId: String,
        entityType: String,
        entityId: String,
        operation: String,
        payloadJson: String,
        version: Int,
    ) {
        val idempotencyKey = "$entityType:$entityId:$operation:v$version"
        val op = SyncOperationEntity(
            id = UUID.randomUUID().toString(),
            idempotencyKey = idempotencyKey,
            profileId = profileId,
            entityType = entityType,
            entityId = entityId,
            operation = operation,
            payloadJson = payloadJson,
            version = version,
            status = STATUS_PENDING,
            retryCount = 0,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        // IGNORE: کلید یکتا مانع درج تکراری می‌شود (idempotent enqueue)
        dao.enqueueSyncOperation(op)
    }

    /**
     * پردازش صف.
     * @param transport در MVP همیشه null است (سرور وجود ندارد). هر مقدار غیر-null
     *   باید یک تلاش واقعی شبکه انجام دهد؛ ماشین وضعیت فقط بر اساس نتیجه واقعی تغییر می‌کند.
     */
    suspend fun processPendingOutbox(
        transport: SyncTransport? = null,
        maxOperations: Int = 50,
    ): OutboxProcessReport {
        val pending = dao.getPendingSyncOperations(maxOperations)
        if (transport == null) {
            // حالت Local-Only (ADR-12 / CR-02): بدون تلاش واقعی، هیچ رکوردی تغییر
            // نمی‌کند — نه شمارنده retry و نه وضعیت. صف صادقانه در انتظار می‌ماند.
            return OutboxProcessReport(
                scanned = pending.size,
                sent = 0,
                retried = 0,
                deadLettered = 0,
                serverAvailable = false,
            )
        }
        var sent = 0
        var retried = 0
        var deadLettered = 0
        for (op in pending) {
            when (val result = transport.send(op)) { // تلاش واقعی
                is TransportResult.Success -> {
                    dao.updateSyncOperationStatus(op.id, STATUS_SYNCED, 0)
                    sent++
                }
                is TransportResult.PermanentFailure -> {
                    // خطای دائمی با تلاش مجدد خوب نمی‌شود؛ مستقیم dead-letter
                    dao.updateSyncOperationStatus(op.id, STATUS_DEAD_LETTER, op.retryCount + 1)
                    deadLettered++
                }
                is TransportResult.RetryableFailure -> {
                    val newRetryCount = op.retryCount + 1
                    if (newRetryCount >= MAX_RETRY_BEFORE_DEAD_LETTER) {
                        dao.updateSyncOperationStatus(op.id, STATUS_DEAD_LETTER, newRetryCount)
                        deadLettered++
                    } else {
                        dao.updateSyncOperationStatus(op.id, STATUS_PENDING, newRetryCount)
                        retried++
                    }
                }
            }
        }
        return OutboxProcessReport(
            scanned = pending.size,
            sent = sent,
            retried = retried,
            deadLettered = deadLettered,
            serverAvailable = true,
        )
    }

    /** شمارش مستقیم در SQL — صف برای شمارش در حافظه بارگذاری نمی‌شود (CR-03) */
    suspend fun pendingCount(): Int = dao.countPendingSyncOperations()

    data class OutboxProcessReport(
        val scanned: Int,
        val sent: Int,
        val retried: Int,
        val deadLettered: Int,
        val serverAvailable: Boolean,
    )

    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_SYNCED = "SYNCED"
        const val STATUS_DEAD_LETTER = "DEAD_LETTER"

        // سقف تلاش واقعی قبل از انتقال به dead-letter (بازنگری پس از اتصال سرور واقعی)
        const val MAX_RETRY_BEFORE_DEAD_LETTER = 5
    }
}
