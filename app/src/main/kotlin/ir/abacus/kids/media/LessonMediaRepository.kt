package ir.abacus.kids.media

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/** نتیجهٔ یافتن و راستی‌آزمایی ویدئوی یک درس پیش از پخش. */
sealed interface VideoResolution {
    /** درس در مانیفست ویدئو ندارد (یا مانیفستی وجود ندارد) — حالت صادقانهٔ «به‌زودی». */
    data object NoVideo : VideoResolution

    /** مانیفست خوانده نشد یا نامعتبر بود. */
    data class ManifestInvalid(val detail: String) : VideoResolution

    /** فایل ویدئو یا زیرنویسِ اعلام‌شده روی دستگاه/بسته نیست. */
    data class FileMissing(val entry: LessonVideoEntry, val path: String) : VideoResolution

    /** SHA-256 فایل با مانیفست نمی‌خواند — پخش ممنوع. */
    data class ChecksumMismatch(val entry: LessonVideoEntry) : VideoResolution

    /** آمادهٔ پخش: فایل راستی‌آزمایی شده است. */
    data class Ready(
        val entry: LessonVideoEntry,
        val videoUri: Uri,
        val subtitleUri: Uri,
    ) : VideoResolution
}

/** یک فیلم در فهرست بخش «فیلم‌های آموزشی». */
data class FilmItem(
    val lessonId: String,
    val titleFa: String,
    val durationMs: Long,
    val thumbnailPath: String?,
)

/** نتیجهٔ خواندن فهرست فیلم‌ها. */
sealed interface FilmCatalog {
    data object Empty : FilmCatalog
    data object Invalid : FilmCatalog
    data class Films(val items: List<FilmItem>) : FilmCatalog
}

/**
 * منبع آفلاین ویدئوی درس‌ها (WS4 — G29/G35):
 *  ۱) مانیفست: اگر `filesDir/media/media-manifest.json` (دانلود/به‌روزرسانی آینده) وجود داشته
 *     باشد همان، وگرنه نسخهٔ همراه بسته در `assets/media/media-manifest.json`.
 *  ۲) هر فایل ابتدا در `filesDir/media/<file>` و سپس در `assets/media/<file>` جست‌وجو می‌شود.
 *  ۳) پیش از هر پخش SHA-256 فایل ویدئو (نسخهٔ mobile/master) و زیرنویس VTT محاسبه و با مانیفست
 *     مقایسه می‌شود.
 * هیچ دسترسی شبکه‌ای وجود ندارد (اپ مجوز INTERNET ندارد).
 */
class LessonMediaRepository(context: Context) {

    private val appContext = context.applicationContext

    private val internalRoot: File get() = File(appContext.filesDir, MEDIA_DIR)

    suspend fun resolve(lessonId: String): VideoResolution = withContext(Dispatchers.IO) {
        val manifestText = readManifestText() ?: return@withContext VideoResolution.NoVideo
        val manifest = try {
            MediaManifestParser.parse(manifestText)
        } catch (e: MediaManifestException) {
            android.util.Log.w(TAG, "media manifest invalid", e)
            return@withContext VideoResolution.ManifestInvalid(e.message ?: "")
        }
        val entry = manifest.entryFor(lessonId) ?: return@withContext VideoResolution.NoVideo
        val subtitlePath = entry.subtitles

        val videoSource = locate(entry.file) ?: return@withContext VideoResolution.FileMissing(entry, entry.file)
        val subtitleSource = locate(subtitlePath) ?: return@withContext VideoResolution.FileMissing(entry, subtitlePath)

        val checksumOk = try {
            Sha256.matches(videoSource.open(), entry.sha256)
        } catch (e: java.io.IOException) {
            android.util.Log.w(TAG, "video read failed", e)
            return@withContext VideoResolution.FileMissing(entry, entry.file)
        }
        if (!checksumOk) return@withContext VideoResolution.ChecksumMismatch(entry)
        // زیرنویس هم اگر checksum دارد راستی‌آزمایی می‌شود (زیرنویس دست‌کاری‌شده = عدم پخش)
        entry.subtitleSha256?.let { expected ->
            val subtitleOk = try {
                Sha256.matches(subtitleSource.open(), expected)
            } catch (e: java.io.IOException) {
                return@withContext VideoResolution.FileMissing(entry, subtitlePath)
            }
            if (!subtitleOk) return@withContext VideoResolution.ChecksumMismatch(entry)
        }
        VideoResolution.Ready(entry = entry, videoUri = videoSource.uri, subtitleUri = subtitleSource.uri)
    }

    /**
     * فهرست فیلم‌های آموزشی برای بخش مستقل «فیلم‌های آموزشی» (دستور مالک b4826a3d بند ۲):
     * هر درسی که در مانیفست نسخهٔ قابل‌پخش و زیرنویس فارسی دارد، به ترتیب مانیفست.
     * پخش هر فیلم همچنان از مسیر [resolve] با راستی‌آزمایی SHA-256 انجام می‌شود.
     */
    suspend fun catalog(): FilmCatalog = withContext(Dispatchers.IO) {
        val manifestText = readManifestText() ?: return@withContext FilmCatalog.Empty
        val manifest = try {
            MediaManifestParser.parse(manifestText)
        } catch (e: MediaManifestException) {
            android.util.Log.w(TAG, "media manifest invalid", e)
            return@withContext FilmCatalog.Invalid
        }
        val items = manifest.lessons.mapNotNull { lesson ->
            val entry = manifest.entryFor(lesson.lessonId) ?: return@mapNotNull null
            FilmItem(
                lessonId = lesson.lessonId,
                titleFa = lesson.titleFa,
                durationMs = entry.durationMs,
                thumbnailPath = entry.thumbnail,
            )
        }
        if (items.isEmpty()) FilmCatalog.Empty else FilmCatalog.Films(items)
    }

    /** خواندن بایت‌های تصویر بندانگشتی فیلم (از حافظهٔ داخلی یا assets)؛ null یعنی موجود نیست. */
    suspend fun thumbnailBytes(relativePath: String): ByteArray? = withContext(Dispatchers.IO) {
        val source = locate(relativePath) ?: return@withContext null
        runCatching { source.open().use { it.readBytes() } }.getOrNull()
    }

    private fun readManifestText(): String? {
        val internal = File(internalRoot, MANIFEST_NAME)
        if (internal.isFile) return runCatching { internal.readText() }.getOrNull()
        return try {
            appContext.assets.open("$MEDIA_DIR/$MANIFEST_NAME").bufferedReader().use { it.readText() }
        } catch (e: FileNotFoundException) {
            null
        } catch (e: java.io.IOException) {
            null
        }
    }

    private class Source(val uri: Uri, val open: () -> InputStream)

    private fun locate(relativePath: String): Source? {
        if (!MediaManifestParser.isSafeRelativePath(relativePath)) return null
        val internal = File(internalRoot, relativePath)
        if (internal.isFile) return Source(Uri.fromFile(internal)) { internal.inputStream() }
        val assetPath = "$MEDIA_DIR/$relativePath"
        val exists = try {
            appContext.assets.open(assetPath).close()
            true
        } catch (e: java.io.IOException) {
            false
        }
        if (!exists) return null
        return Source(Uri.parse("asset:///$assetPath")) { appContext.assets.open(assetPath) }
    }

    companion object {
        const val MEDIA_DIR = "media"
        const val MANIFEST_NAME = "media-manifest.json"
        private const val TAG = "UcmasMedia"
    }
}
