package ir.abacus.kids.data.repository

import android.content.Context
import android.content.SharedPreferences
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * قفل والد (PARENT-01 / PRIV-01):
 * پین ۴ تا ۸ رقمی + چالش ریاضی بزرگسال.
 *
 * تصمیم امنیتی MVP (ADR-09): هش SHA-256 با salt تصادفی در SharedPreferences
 * خصوصی اپ ذخیره می‌شود؛ ارتقا به Android Keystore پس از MVP ثبت شده است.
 * هیچ پین یا توکنی در کد/مخزن ذخیره نمی‌شود.
 */
class ParentCredentialStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("parent_gate", Context.MODE_PRIVATE)

    fun isPinConfigured(): Boolean = prefs.contains(KEY_PIN_SALT) && prefs.contains(KEY_PIN_HASH)

    fun savePin(pin: String) {
        require(pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH) { "طول پین باید ۴ تا ۸ رقم باشد" }
        require(pin.all { it.isDigit() }) { "پین فقط باید شامل رقم باشد" }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString(KEY_PIN_SALT, salt.toHex())
            .putString(KEY_PIN_HASH, hash(pin, salt))
            .putLong(KEY_PIN_SET_AT, System.currentTimeMillis())
            .apply()
    }

    fun verifyPin(pin: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        // محدودیت تلاش ناموفق (SEC-02): پس از ۵ پین اشتباه، قفل موقت ۳۰ ثانیه‌ای
        // برای جلوگیری از جستجوی فرسایشی پین ۴ رقمی (حداکثر ۱۰٫۰۰۰ ترکیب)
        if (isLockedOut(nowMs)) return false
        val saltHex = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = saltHex.hexToBytes()
        // مقایسه با زمان ثابت برای جلوگیری از حملات timing
        val ok = MessageDigest.isEqual(
            hash(pin, salt).toByteArray(StandardCharsets.UTF_8),
            storedHash.toByteArray(StandardCharsets.UTF_8),
        )
        recordAttemptOutcome(ok, nowMs)
        return ok
    }

    /** آیا قفل موقت تلاش‌های ناموفق فعال است؟ */
    fun isLockedOut(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (prefs.getInt(KEY_FAIL_COUNT, 0) < MAX_FAILED_ATTEMPTS) return false
        return nowMs < prefs.getLong(KEY_LOCKED_UNTIL, 0L)
    }

    /** ثانیه باقیمانده قفل (حداقل صفر) */
    fun remainingLockoutSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        val remainingMs = prefs.getLong(KEY_LOCKED_UNTIL, 0L) - nowMs
        return ((remainingMs + 999) / 1000).toInt().coerceAtLeast(0)
    }

    private fun recordAttemptOutcome(ok: Boolean, nowMs: Long) {
        if (ok) {
            prefs.edit().remove(KEY_FAIL_COUNT).remove(KEY_LOCKED_UNTIL).apply()
            return
        }
        val fails = prefs.getInt(KEY_FAIL_COUNT, 0) + 1
        val editor = prefs.edit().putInt(KEY_FAIL_COUNT, fails)
        if (fails >= MAX_FAILED_ATTEMPTS) {
            editor.putLong(KEY_LOCKED_UNTIL, nowMs + LOCKOUT_DURATION_MS)
        }
        editor.apply()
    }

    fun clearPin() {
        prefs.edit().clear().apply()
    }

    private fun hash(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.toByteArray(StandardCharsets.UTF_8))
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    companion object {
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SET_AT = "pin_set_at"
        const val MIN_PIN_LENGTH = 4
        const val MAX_PIN_LENGTH = 8
        private const val SALT_BYTES = 16

        // پارامترهای محدودیت تلاش (قابل بازنگری پس از پایلوت)
        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 30_000L
        private const val KEY_FAIL_COUNT = "pin_fail_count"
        private const val KEY_LOCKED_UNTIL = "pin_locked_until"
    }
}

/**
 * تولید چالش ریاضی بزرگسال (جمع دو عدد دو رقمی) — قطعی و بدون وابستگی به زمان.
 */
object AdultChallengeGenerator {
    data class Challenge(val questionFa: String, val answer: Int)

    fun generate(seed: Long = System.nanoTime()): Challenge {
        val rng = java.util.Random(seed)
        val a = 12 + rng.nextInt(80) // 12..91
        val b = 12 + rng.nextInt(80)
        return Challenge("$a + $b = ؟", a + b)
    }
}
