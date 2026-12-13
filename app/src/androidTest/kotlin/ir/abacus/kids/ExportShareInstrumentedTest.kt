package ir.abacus.kids

import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.ui.parent.ExportShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * B2b (GAP G27) روی شبیه‌ساز: فایل خروجی والد از مسیر URI امن FileProvider (همان URI که به برگهٔ
 * اشتراک داده می‌شود) بایت‌به‌بایت خوانده می‌شود. برگهٔ اشتراک سیستم (chooser UI) خودش این‌جا باز نمی‌شود.
 */
@RunWith(AndroidJUnit4::class)
class ExportShareInstrumentedTest {

    @Test
    fun x01_exportUri_readsBackExactJson_throughFileProvider() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = ExportShare.exportDir(context).apply { mkdirs() }
        val json = "{\"schema\":\"ucmas-export-test\",\"nickname\":\"آزیتا\"}"
        val file = File(dir, "ucmas_export_instrumented.json").apply { writeText(json) }
        try {
            val intent = ExportShare.sendIntent(context, file)
            @Suppress("DEPRECATION")
            val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!
            assertEquals("ir.abacus.kids.exports", uri.authority)
            assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            val read = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
            assertEquals(json, read)
        } finally {
            file.delete()
        }
    }
}
