package ir.abacus.kids.ui.parent

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** B2b (GAP G27): خروجی JSON والد با URI امن FileProvider و مجوز خواندن موقت قابل‌اشتراک است. */
@RunWith(RobolectricTestRunner::class)
class ExportShareTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun exportFile(): File {
        val dir = ExportShare.exportDir(context).apply { mkdirs() }
        return File(dir, "ucmas_export_test.json").apply { writeText("{\"ok\":true}") }
    }

    @Test
    fun sendIntent_usesFileProviderContentUri_withReadGrant() {
        val intent = ExportShare.sendIntent(context, exportFile())
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("application/json", intent.type)
        @Suppress("DEPRECATION")
        val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull(uri)
        assertEquals("content", uri!!.scheme)
        assertEquals("ir.abacus.kids.exports", uri.authority)
        assertTrue("uri should name the exports root: $uri", uri.path!!.contains("ucmas_export_test.json"))
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(uri, intent.clipData!!.getItemAt(0).uri)
    }

    @Test
    fun sharedUri_readsBackTheExactJson() {
        val file = exportFile()
        @Suppress("DEPRECATION")
        val uri = ExportShare.sendIntent(context, file).getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!
        val text = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
        assertEquals("{\"ok\":true}", text)
    }

    @Test(expected = IllegalArgumentException::class)
    fun filesOutsideExportsDir_areNotShareable() {
        val outside = File(context.filesDir, "secret.json").apply { writeText("{}") }
        ExportShare.sendIntent(context, outside)
    }

    @Test
    fun chooserWrapsSendIntent() {
        val chooser = ExportShare.chooser(context, exportFile(), "t")
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val inner = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertEquals(Intent.ACTION_SEND, inner!!.action)
    }
}
