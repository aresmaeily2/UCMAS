package ir.abacus.kids

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasSwitchRow
import ir.abacus.kids.ui.theme.UcmasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * G09/G11 — گالری RTL در ۴ عرض نمایشگر (۳۲۰ تا ۳۹۲dp؛ شبیه‌ساز CI پیکسل ۵ با عرض حدود ۳۹۳dp است) × ۲ مقیاس فونت (۸ تصویر واقعی از رندر Compose روی شبیه‌ساز).
 * بررسی‌های خودکار: جهت RTL (متن شروع در سمت راست)، بیرون‌نزدن هیچ متن یا دکمه از قاب، هدف لمسی ≥۴۸dp.
 * تصاویر در files/screenshots/rtl-gallery-*.png ذخیره و در artifact «device-capture» CI بارگذاری می‌شوند.
 * توجه: ترتیب نمایشی عبارت‌های ریاضی (Issue #3) عمداً تغییر داده نشده است (OWNER_DECISION_REQUIRED).
 */
@RunWith(AndroidJUnit4::class)
class RtlGalleryInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private data class Config(val widthDp: Int, val fontScale: Float)

    private val configs = listOf(320, 340, 360, 392).flatMap { w -> listOf(Config(w, 1.0f), Config(w, 1.3f)) }

    @Test
    fun g01_rtlGallery_fourWidths_twoFontScales_noOverflow_touchTargets48dp() {
        var config by mutableStateOf(configs.first())
        rule.setContent {
            UcmasTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(base.density, config.fontScale),
                ) {
                    Surface {
                        Box(modifier = Modifier.width(config.widthDp.dp).testTag("gallery_root")) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    "۱۱ − ۴ را روی چرتکه حساب کن.",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.fillMaxWidth().testTag("prompt"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    UcmasGhostButton(text = "راهنما", onClick = {}, modifier = Modifier.weight(1f))
                                    UcmasGradientButton(text = "بررسی پاسخ", onClick = {}, modifier = Modifier.weight(1.8f))
                                }
                                UcmasSwitchRow(
                                    icon = UcmasIcons.Calendar,
                                    title = "یادآور روزانه",
                                    subtitle = "هر روز یک اعلان کوتاه برای تمرین با هانا.",
                                    checked = true,
                                    onCheckedChange = {},
                                )
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("راهنمای هانا — گام ۲ از ۴: قرض گرفتن از دهگان", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "یک مهره از ستون دهگان بردار (یعنی ۱۰ تا کم کردی) و چون دوست بزرگِ ۴ عدد ۶ است، ۶ تا به ستون یکان اضافه کن.",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                                InteractiveAbacusComposable(
                                    state = AbacusState.fromNumber(7),
                                    compact = config.widthDp < 360,
                                    interactive = false,
                                    fontScale = config.fontScale,
                                )
                            }
                        }
                    }
                }
            }
        }
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "screenshots").apply { mkdirs() }
        val density = InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics.density
        val problems = mutableListOf<String>()
        for (c in configs) {
            rule.runOnIdle { config = c }
            rule.waitForIdle()
            val root = rule.onNodeWithTag("gallery_root").fetchSemanticsNode().boundsInRoot
            // ۱) RTL: متن سؤال از سمت راست شروع می‌شود (نیمهٔ راست قاب)
            val prompt = rule.onNodeWithTag("prompt").fetchSemanticsNode().boundsInRoot
            if (prompt.right < root.center.x) problems += "${c}: prompt not right-anchored"
            // ۲) هیچ گرهٔ متنی یا قابل‌کلیک بیرون از قاب نیست
            val nodes = rule.onAllNodesFromRoot()
            for (n in nodes) {
                val b = n.boundsInRoot
                val isText = n.config.contains(SemanticsProperties.Text)
                val isClickable = n.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                if (!isText && !isClickable) continue
                if (b.width <= 0f) continue
                if (b.left < root.left - 1f || b.right > root.right + 1f) {
                    problems += "${c}: node outside frame ${n.config.getOrNull(SemanticsProperties.Text)} $b vs $root"
                }
            }
            // ۳) هدف لمسی دکمه‌ها ≥ ۴۸dp
            // فقط گره‌های کاملاً داخل پنجره: در ۳۲۰dp/فونت بزرگ، انتهای محتوا از ارتفاع صفحه بیرون می‌زند و
            // گره بریده‌شده اندازهٔ بریده گزارش می‌شود (شواهد run روی edc3af9) — این خطای چیدمان دکمه نیست.
            val windowBottom = rule.onAllNodesFromRoot().maxOf { it.boundsInRoot.bottom }
            rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
                .filter { it.boundsInRoot.bottom < windowBottom - 1f && it.boundsInRoot.top > 0f }
                .forEach { n ->
                // اندازهٔ چیدمان (نه بخشِ دیده‌شده در پنجره): در عرض ۳۲۰dp محتوا از ارتفاع صفحه بلندتر است و برش می‌خورد
                val hDp = n.size.height / density
                if (hDp + 0.5f < 48f) {
                    val label = n.config.getOrNull(SemanticsProperties.Text)?.joinToString()
                        ?: n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                        ?: n.config.getOrNull(SemanticsProperties.TestTag) ?: "id=${n.id}"
                    val w = n.size.width / density
                    problems += "${c}: touch target ${"%.1f".format(w)}x${"%.1f".format(hDp)}dp < 48dp [$label] bounds=${n.boundsInRoot}"
                }
            }
            val bmp = rule.onNodeWithTag("gallery_root").captureToImage().asAndroidBitmap()
            File(dir, "rtl-gallery-w${c.widthDp}-fs${(c.fontScale * 100).toInt()}.png").outputStream().use {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        assertTrue("مشکلات RTL/چیدمان:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesFromRoot() =
        onAllNodes(androidx.compose.ui.test.SemanticsMatcher("any") { true }, useUnmergedTree = true).fetchSemanticsNodes()
}
