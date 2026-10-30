package ir.abacus.kids.data.sync

import ir.abacus.kids.data.local.SyncOperationEntity

/**
 * قرارداد ارسال واقعی عملیات صف به سرور (TSD §۸ — POST /v1/sync/batch با idempotency key).
 *
 * قاعده CR-02: «تلاش» یعنی فراخوانی واقعی send روی یک transport واقعی.
 * - وقتی سرور وجود ندارد، transport باید null باشد: عملیات PENDING می‌مانند و
 *   هیچ retry/dead-letter کاذبی ثبت نمی‌شود.
 * - هر پیاده‌سازی فیک فقط در کد آزمون مجاز است (SyncManagerTest) و هرگز به‌عنوان
 *   سرور واقعی معرفی نمی‌شود.
 */
interface SyncTransport {
    suspend fun send(operation: SyncOperationEntity): TransportResult
}

/** نتیجه یک تلاش واقعی ارسال */
sealed interface TransportResult {
    /** سرور عملیات را با idempotency key پذیرفت */
    data object Success : TransportResult

    /** خطای موقت (timeout، قطع اتصال، 5xx) — ارزش تلاش مجدد با backoff را دارد */
    data class RetryableFailure(val reason: String) : TransportResult

    /** خطای دائمی (4xx اعتبارسنجی، پاسخ حل‌ناشدنی) — تلاش مجدد بی‌فایده است */
    data class PermanentFailure(val reason: String) : TransportResult
}
