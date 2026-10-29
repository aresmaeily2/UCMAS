package ir.abacus.kids.data.sync

import ir.abacus.kids.data.local.AbacusDao
import ir.abacus.kids.data.local.SyncOperationEntity
import java.util.UUID

/**
 * مدیریت صف همگام‌سازی مقاوم (SYNC-01 / OFF-01 / FR-10).
 *
 * وضعیت واقعی MVP (طبق ADR-12 در docs/DECISIONS.md):
 * - مکانیزم Outbox با کلید یکتای idempotencyKey، شمارنده retry و وضعیت‌ها کامل است.
 * - در MVP هیچ کلاینت شبکه‌ای به سرور واقعی وصل نمی‌شود؛ processPendingOutbox عملیات
 *   در صف را به‌صورت محلی مهر "PENDING" نگه می‌دارد و پس از سقف تلاش به DEAD_LETTER می‌برد.
 * - هنگام اتصال سرور، تنها کافی است sendOperation به REST واقعی متصل شود؛ قرارداد
 *   پیشنهادی در 02-TSD بخش ۸ (POST /v1/sync/batch با idempotency key) مستند است.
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
     * پردازش محلی صف. در حالت Local-Only هیچ عملیاتی SYNCED نمی‌شود مگر اینکه
     * فراخوان ارسال واقعی (سرور آینده) نتیجه موفق برگرداند؛ بنابراین وضعیت
     * PENDING حفظ می‌شود و پس از crossing MAX_RETRY به DEAD_LETTER می‌رود.
     */
    suspend fun processPendingOutbox(maxOperations: Int = 50): OutboxProcessReport {
        val pending = dao.getPendingSyncOperations(maxOperations)
        var deadLettered = 0
        var retried = 0
        for (op in pending) {
            val newRetryCount = op.retryCount + 1
            retried++
            if (newRetryCount >= MAX_RETRY_BEFORE_DEAD_LETTER) {
                dao.updateSyncOperationStatus(op.id, STATUS_DEAD_LETTER, newRetryCount)
                deadLettered++
            } else {
                // backoff نمایی در سطح زمان‌بندی Worker اعمال می‌شود؛ اینجا فقط شمارنده
                dao.updateSyncOperationStatus(op.id, STATUS_PENDING, newRetryCount)
            }
        }
        return OutboxProcessReport(scanned = pending.size, retried = retried, deadLettered = deadLettered)
    }

    suspend fun pendingCount(): Int = dao.getPendingSyncOperations(Int.MAX_VALUE).size

    data class OutboxProcessReport(val scanned: Int, val retried: Int, val deadLettered: Int)

    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_SYNCED = "SYNCED"
        const val STATUS_DEAD_LETTER = "DEAD_LETTER"

        // سقف تلاش قبل از انتقال به dead-letter (بازنگری پس از اتصال سرور واقعی)
        const val MAX_RETRY_BEFORE_DEAD_LETTER = 5
    }
}
