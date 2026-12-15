package ir.abacus.kids

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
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
import ir.abacus.kids.ui.theme.HighContrastDarkTheme
import ir.abacus.kids.ui.theme.HighContrastMode
import ir.abacus.kids.ui.theme.HighContrastTheme
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import ir.abacus.kids.ui.theme.UcmasTheme
import ir.abacus.kids.ui.theme.UcmasThemeSpec
import ir.abacus.kids.ui.theme.resolveThemeSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * حالت کنتراست بالا (۲۰۲۶-۱۲-۱۴) روی شبیه‌ساز: رندر واقعی اجزای اپ با هر دو نسخهٔ روشن و تیره
 * در ۴ عرض (۳۲۰، ۳۴۰، ۳۶۰، ۳۹۲dp) و فونت ۱٫۰ و ۱٫۳؛ بیرون‌نزدن از قاب، هدف لمسی ≥ ۴۸dp،
 * و نمونه‌برداری پیکسل پس‌زمینه برای اطمینان از اینکه پالت واقعاً اعمال شده است (نه فقط یک کلید).
 * تصاویر: files/screenshots/high-contrast-<theme>-w<dp>-fs<scale>.png
 */
@RunWith(AndroidJUnit4::class)
class HighContrastInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private data class Cfg(val theme: UcmasThemeSpec, val widthDp: Int, val fontScale: Float)

    private val cfgs = listOf(HighContrastTheme, HighContrastDarkTheme).flatMap { t ->
        listOf(320, 340, 360, 392).flatMap { w -> listOf(Cfg(t, w, 1.0f), Cfg(t, w, 1.3f)) }
    }

    @Test
    fun hc01_parentToggle_persists_andOverridesChildTheme() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        try {
            HighContrastMode.set(ctx, true)
            HighContrastMode.enabled.value = false
            HighContrastMode.init(ctx) // خواندن دوباره از حافظه (مثل اجرای مجدد اپ)
            assertTrue(HighContrastMode.enabled.value)
            assertEquals("high_contrast", resolveThemeSpec("magical_universe", HighContrastMode.enabled.value, false).id)
            HighContrastMode.set(ctx, false)
            HighContrastMode.init(ctx)
            assertEquals("magical_universe", resolveThemeSpec("magical_universe", HighContrastMode.enabled.value, false).id)
        } finally {
            HighContrastMode.set(ctx, false)
        }
    }

    @Test
    fun hc02_gallery_lightAndDark_fourWidths_twoFontScales_noOverflow_touch48_paletteApplied() {
        var cfg by mutableStateOf(cfgs.first())
        rule.setContent {
            UcmasTheme(themeSpec = cfg.theme) {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(base.density, cfg.fontScale),
                ) {
                    // پس‌زمینهٔ تم مانند AmbientBackground (CONTRAST بدون تزئین)، بدون انیمیشن بی‌پایان در آزمون
                    Box(modifier = Modifier.width(cfg.widthDp.dp).background(LocalUcmasSpec.current.bgTop).testTag("hc_root")) {
                        run {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val spec = LocalUcmasSpec.current
                                Text("۱۲ + ۹ را روی چرتکه حساب کن.", style = MaterialTheme.typography.titleLarge, color = spec.textPrimary)
                                Text("✓ آفرین! درست بود", style = MaterialTheme.typography.titleMedium, color = spec.success)
                                Text("✗ اشکالی ندارد، بیا با هم نگاه کنیم", style = MaterialTheme.typography.titleMedium, color = spec.error)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    UcmasGhostButton(text = "راهنما", onClick = {}, modifier = Modifier.weight(1f))
                                    UcmasGradientButton(text = "بررسی پاسخ", onClick = {}, modifier = Modifier.weight(1.8f))
                                }
                                UcmasSwitchRow(
                                    icon = UcmasIcons.Palette,
                                    title = "حالت کنتراست بالا",
                                    subtitle = "همهٔ صفحه‌ها با رنگ‌های پرکنتراست نمایش داده می‌شوند.",
                                    checked = true,
                                    onCheckedChange = {},
                                )
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        "راهنمای هانا — گام ۱ از ۴: در ستون یکان جا نداریم؛ یکی به دهگان می‌رود.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = spec.textPrimary,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                                InteractiveAbacusComposable(
                                    state = AbacusState.fromNumber(21),
                                    compact = cfg.widthDp < 360,
                                    interactive = false,
                                    fontScale = cfg.fontScale,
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
        for (c in cfgs) {
            rule.runOnIdle { cfg = c }
            rule.waitForIdle()
            val tag = "${c.theme.id}-w${c.widthDp}-fs${(c.fontScale * 100).toInt()}"
            val root = rule.onNodeWithTag("hc_root").fetchSemanticsNode().boundsInRoot
            val all = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("any") { true }, useUnmergedTree = true).fetchSemanticsNodes()
            for (n in all) {
                val isText = n.config.contains(SemanticsProperties.Text)
                val isClickable = n.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick)
                if (!isText && !isClickable) continue
                val b = n.boundsInRoot
                if (b.width > 0f && (b.left < root.left - 1f || b.right > root.right + 1f)) problems += "$tag: node outside frame $b"
            }
            val windowBottom = all.maxOf { it.boundsInRoot.bottom }
            rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
                .filter { it.boundsInRoot.bottom < windowBottom - 1f && it.boundsInRoot.top > 0f }
                .forEach { n -> if (n.size.height / density + 0.5f < 48f) problems += "$tag: touch target < 48dp" }
            val bmp = rule.onNodeWithTag("hc_root").captureToImage().asAndroidBitmap()
            // پالت واقعاً اعمال شده: پیکسل گوشهٔ بالا (پس‌زمینه) همان bgTop تم است
            val corner = bmp.copy(Bitmap.Config.ARGB_8888, false).getPixel(2, 2)
            if (corner != c.theme.bgTop.toArgb()) problems += "$tag: background pixel ${Integer.toHexString(corner)} != bgTop"
            File(dir, "high-contrast-$tag.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        assertTrue("مشکلات حالت کنتراست بالا:\n" + problems.joinToString("\n"), problems.isEmpty())
    }
}
