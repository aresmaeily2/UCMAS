package ir.abacus.kids.media

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.security.MessageDigest

/**
 * مانیفست رسانهٔ درس‌ها (WS4 — G35/G36): قرارداد واحد بین «کارخانهٔ ویدئو» (video-factory/)
 * و اپ. سند کامل: docs/MEDIA-MANIFEST.md
 *
 * اصول:
 *  - هر ویدئو به یک درس (lessonId = id درس در curriculum، مثل lesson_l0_v1) گره خورده است.
 *  - پیش از پخش، SHA-256 فایل با مانیفست مقایسه می‌شود؛ ناهمخوانی = عدم پخش (بدون استثنا).
 *  - زیرنویس فارسی (WebVTT) برای هر ویدئو الزامی است.
 *  - مسیرها نسبی‌اند (نسبت به ریشهٔ media/ در حافظهٔ داخلی اپ یا assets) و «..» ممنوع است.
 *  - این کلاس‌ها هیچ وابستگی Android ندارند تا در آزمون JVM خالص سنجیده شوند.
 */
@Serializable
data class MediaManifest(
    @SerialName("schemaVersion") val schemaVersion: Int,
    @SerialName("manifestVersion") val manifestVersion: String = "",
    @SerialName("videos") val videos: List<LessonVideoEntry> = emptyList(),
) {
    fun entryFor(lessonId: String): LessonVideoEntry? = videos.firstOrNull { it.lessonId == lessonId }
}

@Serializable
data class LessonVideoEntry(
    /** شناسهٔ درس در curriculum (مثلاً lesson_l0_v1). */
    @SerialName("lessonId") val lessonId: String,
    /** نسخهٔ خود ویدئو (عدد صحیح ≥۱)؛ با هر بازتولید ویدئو افزایش می‌یابد. */
    @SerialName("version") val version: Int,
    /** مسیر نسبی فایل ویدئو (mp4/webm) زیر ریشهٔ media/. */
    @SerialName("file") val file: String,
    /** SHA-256 فایل ویدئو، ۶۴ نویسهٔ هگز. */
    @SerialName("sha256") val sha256: String,
    /** مدت ویدئو به میلی‌ثانیه (> ۰). */
    @SerialName("durationMs") val durationMs: Long,
    /** مسیر نسبی زیرنویس WebVTT فارسی — الزامی. */
    @SerialName("subtitles") val subtitles: String? = null,
    /** زبان زیرنویس (BCP-47)؛ پیش‌فرض fa. */
    @SerialName("subtitleLanguage") val subtitleLanguage: String = "fa",
    /** مسیر نسبی تصویر بندانگشتی (اختیاری). */
    @SerialName("thumbnail") val thumbnail: String? = null,
)

class MediaManifestException(message: String, cause: Throwable? = null) : Exception(message, cause)

object MediaManifestParser {

    const val SUPPORTED_SCHEMA_VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val VIDEO_EXTENSIONS = setOf("mp4", "webm")

    /** تجزیه + اعتبارسنجی؛ در هر خطا [MediaManifestException] با پیام قابل‌خواندن پرتاب می‌شود. */
    fun parse(text: String): MediaManifest {
        val manifest = try {
            json.decodeFromString(MediaManifest.serializer(), text)
        } catch (t: Throwable) {
            throw MediaManifestException("JSON مانیفست رسانه قابل تجزیه نیست: ${t.message}", t)
        }
        val errors = validate(manifest)
        if (errors.isNotEmpty()) {
            throw MediaManifestException("مانیفست رسانه نامعتبر است:\n" + errors.joinToString("\n") { "- $it" })
        }
        return manifest
    }

    fun validate(manifest: MediaManifest): List<String> {
        val errors = mutableListOf<String>()
        if (manifest.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            errors += "schemaVersion=${manifest.schemaVersion} پشتیبانی نمی‌شود (فقط $SUPPORTED_SCHEMA_VERSION)"
        }
        val seen = mutableSetOf<String>()
        manifest.videos.forEachIndexed { i, v ->
            val p = "videos[$i]"
            if (v.lessonId.isBlank()) errors += "$p.lessonId خالی است"
            else if (!seen.add(v.lessonId)) errors += "$p.lessonId تکراری است: ${v.lessonId}"
            if (v.version < 1) errors += "$p.version باید ≥ ۱ باشد"
            if (!isSafeRelativePath(v.file)) errors += "$p.file مسیر نسبی امن نیست: ${v.file}"
            else if (v.file.substringAfterLast('.', "").lowercase() !in VIDEO_EXTENSIONS) {
                errors += "$p.file پسوند ویدئوی پشتیبانی‌شده ندارد (mp4/webm): ${v.file}"
            }
            if (!SHA256_REGEX.matches(v.sha256)) errors += "$p.sha256 باید ۶۴ نویسهٔ هگز باشد"
            if (v.durationMs <= 0) errors += "$p.durationMs باید مثبت باشد"
            val subs = v.subtitles
            if (subs.isNullOrBlank()) {
                errors += "$p.subtitles (زیرنویس فارسی VTT) الزامی است"
            } else {
                if (!isSafeRelativePath(subs)) errors += "$p.subtitles مسیر نسبی امن نیست: $subs"
                else if (!subs.lowercase().endsWith(".vtt")) errors += "$p.subtitles باید WebVTT (.vtt) باشد"
            }
            if (v.subtitleLanguage.isBlank()) errors += "$p.subtitleLanguage خالی است"
            v.thumbnail?.let { t -> if (!isSafeRelativePath(t)) errors += "$p.thumbnail مسیر نسبی امن نیست: $t" }
        }
        return errors
    }

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank()) return false
        if (path.startsWith("/") || path.startsWith("\\")) return false
        if (path.contains("://")) return false
        if (path.contains('\\')) return false
        return path.split('/').none { it == ".." || it.isEmpty() }
    }
}

/** محاسبهٔ SHA-256 جریانی (بدون بارگذاری کل فایل در حافظه). */
object Sha256 {
    fun hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        input.use { stream ->
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        val sb = StringBuilder(64)
        for (b in digest.digest()) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    fun matches(input: InputStream, expectedHex: String): Boolean =
        hex(input).equals(expectedHex.trim(), ignoreCase = true)

    private val HEX = "0123456789abcdef".toCharArray()
}
