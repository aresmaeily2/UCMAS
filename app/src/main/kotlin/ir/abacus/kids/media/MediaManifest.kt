package ir.abacus.kids.media

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.security.MessageDigest

/**
 * مانیفست رسانهٔ درس‌ها (WS4 — G35/G36): همان قالبی که «کارخانهٔ ویدئو» تولید می‌کند
 * (video-factory/media-manifest.json — schemaVersion 1). سند کامل: docs/MEDIA-MANIFEST.md
 *
 * اصول:
 *  - هر درس (lessonId = id درس در curriculum، مثل lesson_l0_v1) چند نسخهٔ ویدئو دارد
 *    (variants: mobile = نسخهٔ گوشی — در بستهٔ اپ ۴۸۰p، در کارخانه ۷۲۰p؛ master = 1080p)؛ اپ نسخهٔ mobile را ترجیح می‌دهد.
 *  - پیش از پخش، SHA-256 فایل ویدئو (و زیرنویس، اگر checksum داشته باشد) با مانیفست مقایسه
 *    می‌شود؛ ناهمخوانی = عدم پخش (بدون استثنا).
 *  - زیرنویس فارسی WebVTT برای هر درس الزامی است.
 *  - مسیرها نسبی‌اند (نسبت به ریشهٔ media/ در حافظهٔ داخلی اپ یا assets) و «..» ممنوع است.
 *  - این کلاس‌ها هیچ وابستگی Android ندارند تا در آزمون JVM خالص سنجیده شوند.
 */
@Serializable
data class MediaManifest(
    @SerialName("schemaVersion") val schemaVersion: Int,
    @SerialName("assetVersion") val assetVersion: String = "",
    @SerialName("curriculumVersion") val curriculumVersion: String = "",
    @SerialName("lessons") val lessons: List<LessonMedia> = emptyList(),
) {
    /** ورودی قابل پخش برگزیده برای یک درس (نسخهٔ mobile، زیرنویس fa/WebVTT) یا null. */
    fun entryFor(lessonId: String): LessonVideoEntry? {
        val lesson = lessons.firstOrNull { it.lessonId == lessonId } ?: return null
        val variant = lesson.preferredVariant() ?: return null
        val subtitle = lesson.persianWebVtt() ?: return null
        return LessonVideoEntry(
            lessonId = lesson.lessonId,
            version = lesson.lessonVersion,
            assetVersion = lesson.assetVersion.ifBlank { assetVersion },
            file = variant.file,
            sha256 = variant.sha256,
            durationMs = variant.durationMs,
            subtitles = subtitle.file,
            subtitleSha256 = subtitle.sha256,
            subtitleLanguage = subtitle.lang,
            thumbnail = lesson.thumbnail?.file,
        )
    }
}

@Serializable
data class LessonMedia(
    @SerialName("lessonId") val lessonId: String,
    @SerialName("lessonVersion") val lessonVersion: Int,
    @SerialName("assetVersion") val assetVersion: String = "",
    @SerialName("titleFa") val titleFa: String = "",
    /** کلید نسخه (mobile/master) → فایل ویدئو. */
    @SerialName("variants") val variants: Map<String, VideoVariant> = emptyMap(),
    @SerialName("subtitles") val subtitles: List<SubtitleTrack> = emptyList(),
    @SerialName("thumbnail") val thumbnail: MediaFileRef? = null,
) {
    fun preferredVariant(): VideoVariant? =
        PREFERRED_VARIANTS.firstNotNullOfOrNull { variants[it] }

    fun persianWebVtt(): SubtitleTrack? = subtitles.firstOrNull { it.isPersianWebVtt() }

    companion object {
        /** ترتیب انتخاب نسخه برای گوشی: mobile (سبک‌تر؛ در بسته ۴۸۰p)، سپس master. */
        val PREFERRED_VARIANTS = listOf("mobile", "master")
    }
}

@Serializable
data class VideoVariant(
    @SerialName("file") val file: String,
    @SerialName("sha256") val sha256: String,
    @SerialName("durationMs") val durationMs: Long,
    @SerialName("sizeBytes") val sizeBytes: Long? = null,
    @SerialName("codec") val codec: String? = null,
    @SerialName("resolution") val resolution: String? = null,
)

@Serializable
data class SubtitleTrack(
    @SerialName("file") val file: String,
    @SerialName("format") val format: String,
    @SerialName("lang") val lang: String,
    @SerialName("sha256") val sha256: String? = null,
) {
    fun isPersianWebVtt(): Boolean =
        (format.equals("webvtt", ignoreCase = true) || format.equals("vtt", ignoreCase = true)) &&
            lang.lowercase().startsWith("fa") &&
            file.lowercase().endsWith(".vtt")
}

@Serializable
data class MediaFileRef(
    @SerialName("file") val file: String,
    @SerialName("sha256") val sha256: String? = null,
)

/** ورودی تخت و برگزیدهٔ پخش یک درس (نتیجهٔ [MediaManifest.entryFor]). */
data class LessonVideoEntry(
    val lessonId: String,
    val version: Int,
    val assetVersion: String,
    val file: String,
    val sha256: String,
    val durationMs: Long,
    val subtitles: String,
    val subtitleSha256: String?,
    val subtitleLanguage: String,
    val thumbnail: String?,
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
        manifest.lessons.forEachIndexed { i, l ->
            val p = "lessons[$i]"
            if (l.lessonId.isBlank()) errors += "$p.lessonId خالی است"
            else if (!seen.add(l.lessonId)) errors += "$p.lessonId تکراری است: ${l.lessonId}"
            if (l.lessonVersion < 1) errors += "$p.lessonVersion باید ≥ ۱ باشد"
            if (l.preferredVariant() == null) {
                errors += "$p.variants باید دست‌کم یکی از ${LessonMedia.PREFERRED_VARIANTS} را داشته باشد"
            }
            l.variants.forEach { (key, v) ->
                val vp = "$p.variants.$key"
                if (!isSafeRelativePath(v.file)) errors += "$vp.file مسیر نسبی امن نیست: ${v.file}"
                else if (v.file.substringAfterLast('.', "").lowercase() !in VIDEO_EXTENSIONS) {
                    errors += "$vp.file پسوند ویدئوی پشتیبانی‌شده ندارد (mp4/webm): ${v.file}"
                }
                if (!SHA256_REGEX.matches(v.sha256)) errors += "$vp.sha256 باید ۶۴ نویسهٔ هگز باشد"
                if (v.durationMs <= 0) errors += "$vp.durationMs باید مثبت باشد"
            }
            if (l.persianWebVtt() == null) errors += "$p.subtitles زیرنویس فارسی WebVTT (.vtt) ندارد"
            l.subtitles.forEachIndexed { j, s ->
                val sp = "$p.subtitles[$j]"
                if (!isSafeRelativePath(s.file)) errors += "$sp.file مسیر نسبی امن نیست: ${s.file}"
                s.sha256?.let { if (!SHA256_REGEX.matches(it)) errors += "$sp.sha256 باید ۶۴ نویسهٔ هگز باشد" }
            }
            l.thumbnail?.let { t ->
                if (!isSafeRelativePath(t.file)) errors += "$p.thumbnail.file مسیر نسبی امن نیست: ${t.file}"
            }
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
