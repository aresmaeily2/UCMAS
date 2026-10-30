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
        assertTrue("رکورد نسخه‌دار v2 باید ذخیره شود", prefs.contains("pin_hash_v2"))
        assertFalse("کلید legacy پس از ارتقای CR-01 دیگر نوشته نمی‌شود", prefs.contains("pin_hash"))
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

    // ---------- آزمون‌های ارتقای CR-01: PBKDF2 و مهاجرت ----------

    private fun prefs() = ApplicationProvider.getApplicationContext<Context>()
        .getSharedPreferences("parent_gate", Context.MODE_PRIVATE)

    @Test
    fun `saved pin uses versioned pbkdf2 format with documented parameters`() {
        store.savePin("5678")
        val record = prefs().getString("pin_hash_v2", null)
        assertTrue("رکورد نسخه‌دار PBKDF2 باید ذخیره شود", record != null)
        assertTrue(
            "فرمت باید pbkdf2-hmac-sha256$120000$ باشد: ${record?.take(30)}",
            record!!.startsWith("pbkdf2-hmac-sha256$${ParentCredentialStore.PBKDF2_ITERATIONS}$"),
        )
        val parts = record.split('$')
        assertEquals(4, parts.size)
        assertEquals("salt باید ۱۶ بایت (۳۲ hex) باشد", 32, parts[2].length)
        assertEquals("hash باید ۲۵۶ بیتی (۶۴ hex) باشد", 64, parts[3].length)
        // رکورد قدیمی نباید وجود داشته باشد
        assertFalse(prefs().contains("pin_hash"))
        assertFalse(prefs().contains("pin_salt"))
    }

    @Test
    fun `legacy sha256 record migrates to pbkdf2 after successful verification`() {
        // شبیه‌سازی نصب قدیمی: رکورد SHA-256 با salt
        val legacyStore = ParentCredentialStore(ApplicationProvider.getApplicationContext())
        // رکورد legacy دستی (قابل اجرا فقط برای مهاجرت — روی داده ساختگی)
        val salt = "0123456789abcdef0123456789abcdef"
        val md = java.security.MessageDigest.getInstance("SHA-256")
        md.update(salt.chunked(2).map { it.toInt(16).toByte() }.toByteArray())
        md.update("7777".toByteArray())
        val legacyHash = md.digest().joinToString("") { "%02x".format(it) }
        prefs().edit()
            .putString("pin_salt", salt)
            .putString("pin_hash", legacyHash)
            .putLong("pin_set_at", 1_000L)
            .commit()

        assertTrue(legacyStore.isPinConfigured())
        // نخستین verify موفق → مهاجرت شفاف
        assertTrue(legacyStore.verifyPin("7777", nowMs = 2_000L))
        assertTrue("پس از مهاجرت رکورد v2 باید باشد", prefs().contains("pin_hash_v2"))
        assertFalse("رکورد legacy باید حذف شود", prefs().contains("pin_hash"))
        assertFalse(prefs().contains("pin_salt"))
        // verify دوباره با موتور PBKDF2
        assertTrue(legacyStore.verifyPin("7777", nowMs = 3_000L))
        assertFalse(legacyStore.verifyPin("0000", nowMs = 4_000L))
    }

    @Test
    fun `legacy record with wrong pin fails without migrating`() {
        val salt = "fedcba9876543210fedcba9876543210"
        val md = java.security.MessageDigest.getInstance("SHA-256")
        md.update(salt.chunked(2).map { it.toInt(16).toByte() }.toByteArray())
        md.update("9999".toByteArray())
        prefs().edit()
            .putString("pin_salt", salt)
            .putString("pin_hash", md.digest().joinToString("") { "%02x".format(it) })
            .commit()
        assertFalse(store.verifyPin("1234", nowMs = 1_000L))
        assertFalse("بدون verify موفق نباید مهاجرت رخ دهد", prefs().contains("pin_hash_v2"))
        assertTrue(prefs().contains("pin_hash"))
    }

    @Test
    fun `corrupted v2 record fails verification without crash`() {
        store.savePin("1357")
        prefs().edit().putString("pin_hash_v2", "garbage\$not-a-number\$xx\$yy").commit()
        assertFalse(store.verifyPin("1357", nowMs = 1_000L))
        // پین درست روی رکورد خراب هم پذیرفته نمی‌شود (بدون کرش)
        assertFalse(store.verifyPin("1357", nowMs = 2_000L))
    }

    // ---------- آزمون‌های مرزی قفل (فاز ۲، بند ۵) ----------

    @Test
    fun `lockout persists across store recreation (app process death)`() {
        store.savePin("2468")
        val t0 = 10_000L
        repeat(ParentCredentialStore.MAX_FAILED_ATTEMPTS) { i ->
            store.verifyPin("1111", nowMs = t0 + i)
        }
        // «بازشدن دوباره برنامه»: نمونه جدید از store (state باید در SharedPreferences بماند)
        val restarted = ParentCredentialStore(ApplicationProvider.getApplicationContext())
        assertTrue("قفل باید پس از بازسازی store فعال بماند", restarted.isLockedOut(nowMs = t0 + 1_000L))
        assertFalse(restarted.verifyPin("2468", nowMs = t0 + 1_001L))
        assertEquals(29, restarted.remainingLockoutSeconds(nowMs = t0 + 1_500L))
    }

    @Test
    fun `lockout boundary - one ms before expiry locked, at expiry unlocked, then relocks on next failure`() {
        store.savePin("2468")
        val t0 = 10_000L
        repeat(ParentCredentialStore.MAX_FAILED_ATTEMPTS) { i ->
            store.verifyPin("0000", nowMs = t0 + i)
        }
        val lastFailAt = t0 + ParentCredentialStore.MAX_FAILED_ATTEMPTS - 1L
        val expiry = lastFailAt + ParentCredentialStore.LOCKOUT_DURATION_MS
        assertTrue("۱ میلی‌ثانیه قبل از پایان باید قفل باشد", store.isLockedOut(nowMs = expiry - 1L))
        assertFalse("در لحظه پایان قفل نباید باشد", store.isLockedOut(nowMs = expiry))
        // شمارنده خطا فقط با موفقیت صفر می‌شود؛ پس نخستین خطای پس از پایان قفل، قفل ۳۰ ثانیه‌ای جدید می‌سازد
        assertFalse(store.verifyPin("1111", nowMs = expiry + 1L))
        assertTrue("بلافاصله بعد از خطای جدید باید دوباره قفل شود", store.isLockedOut(nowMs = expiry + 2L))
        // پین درست پس از پایان قفل جدید هم پذیرفته نمی‌شود تا قفل دوم تمام شود
        assertFalse(store.verifyPin("2468", nowMs = expiry + 3L))
        val secondExpiry = expiry + 1L + ParentCredentialStore.LOCKOUT_DURATION_MS
        assertTrue(store.verifyPin("2468", nowMs = secondExpiry + 1L))
        assertFalse(store.isLockedOut(nowMs = secondExpiry + 2L))
    }

    @Test
    fun `clear data or reinstall resets the gate - documented android behaviour (CR-10)`() {
        store.savePin("2468")
        // شبیه‌سازی «پاک‌کردن داده اپ»: prefs خالی می‌شود — داده کودک هم پاک می‌شود
        prefs().edit().clear().commit()
        val fresh = ParentCredentialStore(ApplicationProvider.getApplicationContext())
        assertFalse(fresh.isPinConfigured())
        assertFalse(fresh.isLockedOut(nowMs = 1L))
        // نتیجه صادقانه: گیت ریست می‌شود ولی هیچ داده کودکی هم برای محافظت باقی نمی‌ماند
    }
}
