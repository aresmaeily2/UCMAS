package ir.abacus.kids

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.ui.theme.UcmasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Issue #3 / G13 (۲۰۲۶-۱۲-۱۴) — فقط تصویر دو گزینه برای تصمیم مالک؛ **رفتار اپ تغییر نمی‌کند**.
 * گزینهٔ B: رشتهٔ فعلی بدون تغییر در متن RTL. گزینهٔ A: همان رشته با جداسازی بخش ریاضی (LRI … PDI).
 * نمونه‌ها رشته‌های واقعی اپ‌اند (پرامپت L5 و برچسب گام تمرین فیزیکی) به‌علاوهٔ یک زنجیرهٔ عملیات.
 * خروجی: files/screenshots/issue3-option-A.png و issue3-option-B.png در artifact «device-capture».
 */
@RunWith(AndroidJUnit4::class)
class Issue3OptionsGalleryTest {

    @get:Rule
    val rule = createComposeRule()

    private val lri = "\u2066"
    private val pdi = "\u2069"

    /** (متن پیش از ریاضی، ریاضی، متن پس از ریاضی) */
    private val samples = listOf(
        Triple("", "۱۱ − ۴", " را روی چرتکه حساب کن."),
        Triple("گام: ", "۶ + ۲ = ۸", ""),
        Triple("گام: ", "۶ − ۲ = ۴", ""),
        Triple("زنجیره: ", "۱۲ + ۸ − ۵ = ۱۵", ""),
        Triple("عدد را ", "−۳", " کن."),
    )

    private fun render(option: Char, s: Triple<String, String, String>): String =
        if (option == 'A') s.first + lri + s.second + pdi + s.third else s.first + s.second + s.third

    @Test
    fun issue3_renderOptionsAandB_forOwnerDecision() {
        var option by mutableStateOf('B')
        rule.setContent {
            UcmasTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface {
                        Box(modifier = Modifier.width(360.dp).testTag("issue3_root")) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    if (option == 'A') "گزینهٔ A — جداسازی LRI/PDI (پیشنهادی، اعمال نشده)" else "گزینهٔ B — رفتار فعلی",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                samples.forEachIndexed { i, s ->
                                    Text(render(option, s), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("issue3_s$i"))
                                }
                            }
                        }
                    }
                }
            }
        }
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "screenshots").apply { mkdirs() }
        for (o in listOf('B', 'A')) {
            option = o
            rule.waitForIdle()
            val bmp = rule.onNodeWithTag("issue3_root").captureToImage().asAndroidBitmap()
            val f = File(dir, "issue3-option-$o.png")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue("تصویر گزینهٔ $o ذخیره نشد", f.length() > 0)
        }
    }
}
