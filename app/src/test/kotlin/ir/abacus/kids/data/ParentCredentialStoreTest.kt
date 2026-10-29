package ir.abacus.kids.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ir.abacus.kids.data.repository.ParentCredentialStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * آزمون واقعی امنیت قفل والد (SEC-02): هش پین، مقایسه امن و محدودیت تلاش ناموفق.
 * اجرا روی JVM با Robolectric — SharedPreferences واقعی در محیط شبیه‌سازی‌شده اندروید.
 */
@RunWith(RobolectricTestRunner::class)
class ParentCredentialStoreTest {

    private lateinit var store: ParentCredentialStore

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // هر آزمون با state تمیز شروع می‌شود
        context.getSharedPreferences("parent_gate", Context.MODE_PRIVATE).edit().clear().commit()
        store = ParentCredentialStore(context)
    }

    @Test
    fun `pin is never stored in plaintext - only salted hash remains`() {
        store.savePin("1234")
        val prefs =
            ApplicationProvider.getApplicationContext<Context>()
                .getSharedPreferences("parent_gate", Context.MODE_PRIVATE)
        // هیچ کلیدی نباید مقدار خام پین را نگه دارد
        for ((_, value) in prefs.all) {
            if (value is String) {
                assertTrue("پین خام نباید در حافظه باشد", "1234" != value)
            }
        }
        assertTrue(prefs.contains("pin_salt"))
        assertTrue(prefs.contains("pin_hash"))
    }

    @Test
    fun `correct pin verifies and wrong pin fails`() {
        store.savePin("9876")
        assertTrue(store.verifyPin("9876", nowMs = 1000L))
        assertFalse(store.verifyPin("0000", nowMs = 1001L))
        assertFalse(store.verifyPin("98765", nowMs = 1002L))
    }

    @Test
    fun `five wrong attempts lock the gate even for the correct pin`() {
        store.savePin("2468")
        val t0 = 10_000L
        // ۵ تلاش ناموفق متوالی
        repeat(ParentCredentialStore.MAX_FAILED_ATTEMPTS) { i ->
            assertFalse(store.verifyPin("1111", nowMs = t0 + i))
        }
        // قفل فعال است: حتی پین درست هم رد می‌شود
        assertTrue(store.isLockedOut(nowMs = t0 + 10_000L))
        assertFalse(store.verifyPin("2468", nowMs = t0 + 10_000L))
        // بعد از پایان مهلت قفل، پین درست پذیرفته می‌شود
        // (قفل از لحظه آخرین تلاش ناموفق یعنی t0 + 4 شمرده می‌شود)
        val lastFailAt = t0 + ParentCredentialStore.MAX_FAILED_ATTEMPTS - 1L
        val afterLock = lastFailAt + ParentCredentialStore.LOCKOUT_DURATION_MS + 1L
        assertFalse(store.isLockedOut(nowMs = afterLock))
        assertTrue(store.verifyPin("2468", nowMs = afterLock))
    }

    @Test
    fun `successful verification resets the failure counter`() {
        store.savePin("1357")
        val t0 = 5_000L
        repeat(ParentCredentialStore.MAX_FAILED_ATTEMPTS - 1) { i ->
            assertFalse(store.verifyPin("9999", nowMs = t0 + i))
        }
        // موفقیت شمارنده را صفر می‌کند
        assertTrue(store.verifyPin("1357", nowMs = t0 + 100L))
        // اکنون تکرار خطاها بلافاصله قفل نمی‌سازد تا سقف کامل شود
        repeat(ParentCredentialStore.MAX_FAILED_ATTEMPTS - 1) { i ->
            assertFalse(store.verifyPin("9999", nowMs = t0 + 200L + i))
        }
        assertFalse(store.isLockedOut(nowMs = t0 + 300L))
        assertTrue(store.verifyPin("1357", nowMs = t0 + 301L))
    }

    @Test
    fun `remaining lockout seconds reports non-negative countdown`() {
        store.savePin("4321")
        val t0 = 1_000L
        repeat(ParentCredentialStore.MAX_FAILED_ATTEMPTS) { i ->
            store.verifyPin("0000", nowMs = t0 + i)
        }
        val remaining = store.remainingLockoutSeconds(nowMs = t0 + 100L)
        assertTrue("باقیمانده باید بین ۱ تا ۳۰ ثانیه باشد: $remaining", remaining in 1..30)
        assertEquals(0, store.remainingLockoutSeconds(nowMs = t0 + ParentCredentialStore.LOCKOUT_DURATION_MS + 5_000L))
    }

    @Test
    fun `pin length and character validation is enforced`() {
        // ذخیره پین غیرمجاز باید با exception رد شود
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { store.savePin("123") }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { store.savePin("123456789") }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { store.savePin("12a4") }
        // پین تنظیم‌نشده → verify همیشه false بدون کرش
        assertFalse(store.verifyPin("1234", nowMs = 1L))
        assertFalse(store.isPinConfigured())
    }
}
