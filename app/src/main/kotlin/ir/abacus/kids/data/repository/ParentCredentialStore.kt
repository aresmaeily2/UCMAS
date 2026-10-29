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

    fun verifyPin(pin: String): Boolean {
        val saltHex = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = saltHex.hexToBytes()
        // مقایسه با زمان ثابت برای جلوگیری از حملات timing
        return MessageDigest.isEqual(hash(pin, salt).toByteArray(StandardCharsets.UTF_8), storedHash.toByteArray(StandardCharsets.UTF_8))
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
