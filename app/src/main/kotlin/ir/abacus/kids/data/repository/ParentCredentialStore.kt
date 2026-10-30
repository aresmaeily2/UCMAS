package ir.abacus.kids.data.repository

import android.content.Context
import android.content.SharedPreferences
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * قفل والد (PARENT-01 / PRIV-01):
 * پین ۴ تا ۸ رقمی + چالش ریاضی بزرگسال.
 *
 * تصمیم امنیتی (ارتقای CR-01 — ثبت در ADR-09 به‌روز و SECURITY-REVIEW.md):
 * - فرمت جدید نسخه‌دار: `pbkdf2-hmac-sha256$<iterations>$<salt_hex>$<hash_hex>`
 *   با PBKDF2WithHmacSHA256، ۱۲۰٬۰۰۰ تکرار، salt تصادفی ۱۶ بایتی، خروجی ۲۵۶ بیتی.
 * - مهاجرت شفاف: رکورد قدیمی SHA-256 (pin_salt + pin_hash) در نخستین verifyPin موفق
 *   به فرمت PBKDF2 بازنویسی می‌شود؛ پین خام هرگز ذخیره یا لاگ نمی‌شود.
 * - مقایسه همیشه زمان‌ثابت (MessageDigest.isEqual).
 * - Android Keystore: ارزیابی شد؛ نیازمند آزمون instrumentation روی دستگاه برای
 *   اطمینان از رفتار KeyStore در همه API levelها — به‌عنوان گام بعدی پس از دسترسی
 *   به شبیه‌ساز/دستگاه ثبت شد (SECURITY-REVIEW.md §۱). ریسک باقی‌مانده پذیرفتنی
 *   برای داده محلی و پیش از هر sync سروری باید ارتقا بررسی شود.
 * هیچ پین یا توکنی در کد/مخزن ذخیره نمی‌شود.
 */
class ParentCredentialStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("parent_gate", Context.MODE_PRIVATE)

    fun isPinConfigured(): Boolean =
        (prefs.contains(KEY_PIN_HASH_V2)) || (prefs.contains(KEY_PIN_SALT) && prefs.contains(KEY_PIN_HASH))

    fun savePin(pin: String) {
        require(pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH) { "طول پین باید ۴ تا ۸ رقم باشد" }
        require(pin.all { it.isDigit() }) { "پین فقط باید شامل رقم باشد" }
        writePbkdf2Record(pin)
        prefs.edit().putLong(KEY_PIN_SET_AT, System.currentTimeMillis()).apply()
    }

    fun verifyPin(pin: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        // محدودیت تلاش ناموفق (SEC-02): پس از ۵ پین اشتباه، قفل موقت ۳۰ ثانیه‌ای
        // برای جلوگیری از جستجوی فرسایشی پین ۴ رقمی (حداکثر ۱۰٫۰۰۰ ترکیب)
        if (isLockedOut(nowMs)) return false

        val ok = when {
            prefs.contains(KEY_PIN_HASH_V2) -> verifyPbkdf2(pin)
            prefs.contains(KEY_PIN_SALT) && prefs.contains(KEY_PIN_HASH) -> {
                // رکورد قدیمی (نسخه‌های قبل از CR-01): اعتبارسنجی با الگوریتم قدیمی
                val legacyOk = verifyLegacySha256(pin)
                if (legacyOk) {
                    // مهاجرت شفاف به PBKDF2 — پین خام ذخیره/لاگ نمی‌شود
                    writePbkdf2Record(pin)
                    prefs.edit().remove(KEY_PIN_SALT).remove(KEY_PIN_HASH).apply()
                }
                legacyOk
            }
            else -> false
        }
        recordAttemptOutcome(ok, nowMs)
        return ok
    }

    /** آیا قفل موقت تلاش‌های ناموفق فعال است؟ (state در SharedPreferences است و از بسته‌شدن اپ جان سالم می‌برد) */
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

    // ---------- PBKDF2 (فرمت v2) ----------

    private fun writePbkdf2Record(pin: String) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val record = buildString {
            append(PBKDF2_ALG_ID).append('$')
            append(PBKDF2_ITERATIONS).append('$')
            append(salt.toHex()).append('$')
            append(derivePbkdf2(pin, salt, PBKDF2_ITERATIONS).toHex())
        }
        prefs.edit().putString(KEY_PIN_HASH_V2, record).apply()
    }

    private fun verifyPbkdf2(pin: String): Boolean {
        val record = prefs.getString(KEY_PIN_HASH_V2, null) ?: return false
        val parts = record.split('$')
        if (parts.size != 4 || parts[0] != PBKDF2_ALG_ID) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations < 1 || iterations > MAX_PBKDF2_ITERATIONS_ACCEPTED) return false
        val salt = parts[2].hexToBytes()
        val expected = parts[3].toByteArray(StandardCharsets.UTF_8)
        val actual = derivePbkdf2(pin, salt, iterations).toHex().toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun derivePbkdf2(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val chars = pin.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, iterations, PBKDF2_KEY_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            Arrays.fill(chars, '\u0000') // به حداقل‌رساندن عمر پین در حافظه
        }
    }

    // ---------- مهاجرت: الگوریتم قدیمی SHA-256 ----------

    private fun verifyLegacySha256(pin: String): Boolean {
        val saltHex = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = saltHex.hexToBytes()
        val actual = hashLegacy(pin, salt).toByteArray(StandardCharsets.UTF_8)
        val expected = storedHash.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun hashLegacy(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.toByteArray(StandardCharsets.UTF_8))
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    companion object {
        private const val KEY_PIN_SALT = "pin_salt"          // legacy فقط برای مهاجرت
        private const val KEY_PIN_HASH = "pin_hash"          // legacy فقط برای مهاجرت
        private const val KEY_PIN_HASH_V2 = "pin_hash_v2"
        private const val KEY_PIN_SET_AT = "pin_set_at"
        const val MIN_PIN_LENGTH = 4
        const val MAX_PIN_LENGTH = 8
        private const val SALT_BYTES = 16

        /**
         * پارامترهای PBKDF2 (CR-01):
         * ۱۲۰٬۰۰۰ تکرار PBKDF2-HMAC-SHA256 برای احراز تعاملی روی دستگاه‌های پایین‌رده
         * معقول است (OWASP توصیه‌های بازه‌ای می‌دهد؛ انتخاب بین ۱۰۰k تا ۲۱۰k)؛
         * هزینه فقط هنگام بازکردن قفل والد پرداخت می‌شود، نه در مسیر لمس کودک.
         * تغییر این ثابت‌ها فقط رکوردهای جدید را متأثر می‌کند (فرمت نسخه‌دار).
         */
        const val PBKDF2_ITERATIONS = 120_000
        const val PBKDF2_KEY_BITS = 256
        const val PBKDF2_ALG_ID = "pbkdf2-hmac-sha256"
        private const val MAX_PBKDF2_ITERATIONS_ACCEPTED = 1_000_000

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
