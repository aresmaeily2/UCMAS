package ir.abacus.kids.ui.parent

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * B2b (GAP G27): خروجی JSON والد با URI امن FileProvider و مجوز خواندن موقت قابل‌اشتراک است.
 *
 * همهٔ ادعاها در یک متد است: FileProvider ریشه‌های مسیر را در کش ایستا (sCache) بر اساس authority
 * نگه می‌دارد و Robolectric برای هر متد آزمون dataDir تازه می‌سازد؛ چند متد جدا، ریشهٔ کهنهٔ متد قبلی
 * را می‌دیدند (run #322: «Failed to find configured root»). روی دستگاه واقعی filesDir ثابت است.
 */
@RunWith(RobolectricTestRunner::class)
class ExportShareTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun exportJson_isShareableOnlyFromExportsDir_withReadGrant() {
        val dir = ExportShare.exportDir(context).apply { mkdirs() }
        val file = File(dir, "ucmas_export_test.json").apply { writeText("{\"ok\":true}") }

        // ۱) Intent ارسال با URI محتوای FileProvider و مجوز خواندن موقت
        val intent = ExportShare.sendIntent(context, file)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("application/json", intent.type)
        @Suppress("DEPRECATION")
        val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull(uri)
        assertEquals("content", uri!!.scheme)
        assertEquals("ir.abacus.kids.exports", uri.authority)
        assertTrue("uri should name the file: $uri", uri.path!!.endsWith("ucmas_export_test.json"))
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(uri, intent.clipData!!.getItemAt(0).uri)

        // ۲) خواندن دوبارهٔ JSON از مسیر URI روی شبیه‌ساز سنجیده می‌شود (ExportShareInstrumentedTest):
        // Robolectric روی JDK 21 هنگام بستن ParcelFileDescriptor خطای ماژول java.io می‌دهد (run #324).

        // ۳) chooser همان Intent ارسال را می‌پیچد
        val chooser = ExportShare.chooser(context, file, "t")
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val inner = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertEquals(Intent.ACTION_SEND, inner!!.action)

        // ۴) فایل بیرون از پوشهٔ exports قابل‌اشتراک نیست
        val outside = File(context.filesDir, "secret.json").apply { writeText("{}") }
        try {
            ExportShare.sendIntent(context, outside)
            fail("file outside exports/ must not be shareable")
        } catch (expected: IllegalArgumentException) {
            // FileProvider: Failed to find configured root
        }
    }
}
