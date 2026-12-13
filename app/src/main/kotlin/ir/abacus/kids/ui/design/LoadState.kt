package ir.abacus.kids.ui.design

import kotlinx.coroutines.CancellationException

/**
 * G33 (FINAL-AUDIT-2026-12): وضعیت بارگذاری یکسان برای صفحه‌هایی که داده را از Room می‌خوانند.
 *
 * هدف: هیچ صفحه‌ای هنگام خطای پایگاه‌داده سفید/خالیِ بی‌توضیح نماند یا crash نکند؛
 * هر خطا به [UcmasErrorState] با «تلاش دوباره» و هر انتظار به [UcmasLoadingState] نگاشت می‌شود.
 * اپ کاملاً آفلاین است (بدون مجوز INTERNET)، پس حالت «آفلاین» جداگانه معنا ندارد.
 */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Success<T>(val value: T) : LoadState<T>
    data class Failure(val cause: Throwable) : LoadState<Nothing>
}

/** اجرای [block] و نگاشت نتیجه به [LoadState]؛ لغو coroutine هرگز به «خطا» تبدیل نمی‌شود. */
suspend fun <T> loadCatching(block: suspend () -> T): LoadState<T> =
    try {
        LoadState.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        LoadState.Failure(e)
    }
