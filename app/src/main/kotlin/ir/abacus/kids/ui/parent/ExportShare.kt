package ir.abacus.kids.ui.parent

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * B2b (GAP G27): خروجی JSON والد پیش‌تر فقط در filesDir می‌ماند و والد راهی برای برداشتن آن نداشت.
 * این کمک‌کننده یک Intent «ارسال» با URI امن FileProvider می‌سازد تا والد فایل را با برگهٔ اشتراک
 * سیستم در Files/Drive/ایمیل ذخیره کند. فقط فایل‌های پوشهٔ `filesDir/exports` قابل‌اشتراک‌اند.
 */
object ExportShare {
    const val MIME_JSON = "application/json"

    fun authority(context: Context): String = "${context.packageName}.exports"

    fun exportDir(context: Context): File = File(context.filesDir, "exports")

    /** Intent ارسال (بدون chooser) — برای آزمون‌پذیری جدا از [chooser]. */
    fun sendIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        return Intent(Intent.ACTION_SEND).apply {
            type = MIME_JSON
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, file.name)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun chooser(context: Context, file: File, title: String): Intent =
        Intent.createChooser(sendIntent(context, file), title)
}
