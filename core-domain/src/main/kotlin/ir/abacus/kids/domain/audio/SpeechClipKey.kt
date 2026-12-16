package ir.abacus.kids.domain.audio

import java.security.MessageDigest

/**
 * کلید فایل صوتی آماده برای یک متن گفتاری (دستور مالک b4826a3d بند ۴).
 * باید دقیقاً با work/ws11/build_audio.py یکی باشد:
 * key = ۱۶ نویسهٔ اول هگز sha1(utf8(متن با فاصله‌های فشرده و بدون فاصلهٔ ابتدا/انتها)).
 */
object SpeechClipKey {
    private val spaces = Regex("\\s+")

    fun normalize(text: String): String = text.replace(spaces, " ").trim()

    fun of(text: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(normalize(text).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.substring(0, 16)
    }
}
