package ir.abacus.kids.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * حالت کنتراست بالا (۲۰۲۶-۱۲-۱۴): سنجش خودکار نسبت کنتراست WCAG همهٔ جفت‌های مهم در هر دو نسخهٔ
 * روشن و تیره، و قاعدهٔ انتخاب تم (حالت والد بر تم کودک مقدم است).
 * آستانه‌ها: متن ≥ ۷ (AAA)، متن روی دکمه و رنگ‌های معنایی ≥ ۴٫۵ (AA)، مهره‌ها و حاشیه (غیرمتنی) ≥ ۳.
 */
class HighContrastThemeTest {

    private val themes = listOf(HighContrastTheme, HighContrastDarkTheme)

    private fun ratio(a: Color, b: Color): Double {
        fun ch(v: Float): Double { val s = v.toDouble(); return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
        fun lum(c: Color) = 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
        val l1 = lum(a); val l2 = lum(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    private fun check(t: UcmasThemeSpec, name: String, a: Color, b: Color, min: Double, bad: MutableList<String>) {
        val r = ratio(a, b)
        if (r < min) bad += "${t.id} $name = ${"%.2f".format(r)} < $min"
    }

    @Test
    fun `every important pair meets WCAG thresholds in light and dark high contrast`() {
        val bad = mutableListOf<String>()
        for (t in themes) {
            for ((bgName, bg) in listOf("bgTop" to t.bgTop, "bgBottom" to t.bgBottom, "surface" to t.surface, "surfaceHigh" to t.surfaceHigh)) {
                check(t, "textPrimary/$bgName", t.textPrimary, bg, 7.0, bad)
                check(t, "textSecondary/$bgName", t.textSecondary, bg, 7.0, bad)
                check(t, "textFaint/$bgName", t.textFaint, bg, 4.5, bad)
            }
            check(t, "onPrimary/primary", t.onPrimary, t.primary, 4.5, bad)
            check(t, "onSecondary/secondary", t.onSecondary, t.secondary, 4.5, bad)
            check(t, "onTertiary/tertiary", t.onTertiary, t.tertiary, 4.5, bad)
            check(t, "onSuccess/success", t.onSuccess, t.success, 4.5, bad)
            check(t, "onError/error", t.onError, t.error, 4.5, bad)
            check(t, "onWarning/warning", t.onWarning, t.warning, 4.5, bad)
            check(t, "success/surface", t.success, t.surface, 4.5, bad)
            check(t, "error/surface", t.error, t.surface, 4.5, bad)
            check(t, "warning/surface", t.warning, t.surface, 4.5, bad)
            check(t, "textPrimary/successSoft", t.textPrimary, t.successSoft, 7.0, bad)
            check(t, "textPrimary/errorSoft", t.textPrimary, t.errorSoft, 7.0, bad)
            check(t, "textPrimary/warningSoft", t.textPrimary, t.warningSoft, 7.0, bad)
            check(t, "textPrimary/primarySoft", t.textPrimary, t.primarySoft, 7.0, bad)
            check(t, "surfaceBorder/surface", t.surfaceBorder, t.surface, 3.0, bad)
            check(t, "earthBead/surface", t.earthBead, t.surface, 3.0, bad)
            check(t, "earthBeadActive/surface", t.earthBeadActive, t.surface, 3.0, bad)
            check(t, "abacusLabel/abacusFrame", t.abacusLabel, t.abacusFrame, 4.5, bad)
        }
        assertTrue("جفت‌های کم‌کنتراست:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun `parent high contrast overrides the child theme, light or dark by system mode`() {
        for (child in UcmasThemes.map { it.id } + listOf(null, "unknown")) {
            assertEquals(themeById(child).id, resolveThemeSpec(child, highContrast = false, systemDark = true).id)
            assertEquals("high_contrast", resolveThemeSpec(child, highContrast = true, systemDark = false).id)
            assertEquals("high_contrast_dark", resolveThemeSpec(child, highContrast = true, systemDark = true).id)
        }
        assertTrue(HighContrastDarkTheme.isDark)
        assertFalse(HighContrastTheme.isDark)
        // نسخهٔ تیره در انتخاب‌گر شش‌گانهٔ کودک نیست
        assertFalse(UcmasThemes.any { it.id == HighContrastDarkTheme.id })
    }

    @Test
    fun `dark high contrast declares opaque colors for every role`() {
        val t = HighContrastDarkTheme
        listOf(t.bgTop, t.bgBottom, t.primary, t.onPrimary, t.surface, t.textPrimary, t.textSecondary, t.textFaint,
            t.success, t.error, t.warning, t.abacusFrame, t.abacusRod, t.abacusBeam, t.earthBead, t.earthBeadActive,
            t.heavenBead, t.heavenBeadActive, t.mascotBody, t.previewA, t.previewB, t.previewC,
        ).forEach { assertEquals(1f, it.alpha) }
    }
}
