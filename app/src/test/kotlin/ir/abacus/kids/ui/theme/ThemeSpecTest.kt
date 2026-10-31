package ir.abacus.kids.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * آزمون توکن‌های تم UCMAS (بند ۴ مأموریت P0):
 * شش تم کامل، متمایز، با شناسه یکتا و پوشش کامل نقش‌ها.
 */
class ThemeSpecTest {

    @Test
    fun sixThemesExistWithUniqueIds() {
        assertEquals(6, UcmasThemes.size)
        assertEquals(6, UcmasThemes.map { it.id }.toSet().size)
        // ترتیب و هویت تم‌ها مطابق سند طراحی
        assertEquals("wonder_garden", UcmasThemes[0].id)
        assertEquals("dreamy_sky", UcmasThemes[1].id)
        assertEquals("magical_universe", UcmasThemes[2].id)
        assertEquals("creative_studio", UcmasThemes[3].id)
        assertEquals("premium_nature", UcmasThemes[4].id)
        assertEquals("high_contrast", UcmasThemes[5].id)
    }

    @Test
    fun themeByIdResolvesAllThemesAndFallsBackToDefault() {
        UcmasThemes.forEach { theme ->
            assertEquals(theme.id, themeById(theme.id).id)
        }
        assertEquals(DefaultUcmasTheme.id, themeById(null).id)
        assertEquals(DefaultUcmasTheme.id, themeById("nonexistent").id)
        assertEquals("wonder_garden", DefaultUcmasTheme.id)
    }

    @Test
    fun allThemesDeclareCompleteColorRoles() {
        UcmasThemes.forEach { theme ->
            val roles = listOf(
                theme.bgTop, theme.bgBottom,
                theme.primary, theme.onPrimary, theme.primarySoft,
                theme.secondary, theme.onSecondary, theme.secondarySoft,
                theme.tertiary,
                theme.surface, theme.surfaceHigh, theme.surfaceBorder,
                theme.textPrimary, theme.textSecondary, theme.textFaint,
                theme.success, theme.error, theme.warning,
                theme.abacusFrame, theme.abacusRod, theme.abacusBeam,
                theme.heavenBead, theme.heavenBeadActive,
                theme.earthBead, theme.earthBeadActive,
                theme.mascotBody, theme.mascotBlush, theme.mascotSprout,
                theme.previewA, theme.previewB, theme.previewC,
            )
            roles.forEachIndexed { i, c ->
                assertTrue("تم ${theme.id}: نقش رنگی #$i باید آلفای کامل داشته باشد", c.alpha == 1f)
            }
        }
    }

    @Test
    fun textOnPrimaryIsReadableInEveryTheme() {
        // کنتراست نسبی متن روی دکمه اصلی (مطابق بند ۱۴ مأموریت: خوانایی در همه ترکیب‌ها)
        UcmasThemes.forEach { theme ->
            val ratio = contrastRatio(theme.primary, theme.onPrimary)
            assertTrue(
                "کنتراست متن روی دکمه اصلی در تم ${theme.id} باید حداقل ۳٫۵ باشد (فعلی=$ratio)",
                ratio >= 3.5,
            )
        }
    }

    @Test
    fun textPrimaryOnBackgroundIsReadableInEveryTheme() {
        UcmasThemes.forEach { theme ->
            val ratio = contrastRatio(theme.textPrimary, theme.bgBottom)
            assertTrue(
                "کنتراست متن اصلی روی پس‌زمینه در تم ${theme.id} باید حداقل ۷ باشد (فعلی=$ratio)",
                ratio >= 7.0,
            )
        }
    }

    @Test
    fun themesAreVisuallyDistinctFromEachOther() {
        // تم پیش‌فرض با هر تم دیگر باید حداقل در چند توکن کلیدی تفاوت داشته باشد
        UcmasThemes.drop(1).forEach { theme ->
            val distinct = listOf(
                theme.primary.value.toLong() != DefaultUcmasTheme.primary.value.toLong(),
                theme.bgTop.value.toLong() != DefaultUcmasTheme.bgTop.value.toLong(),
                theme.bgBottom.value.toLong() != DefaultUcmasTheme.bgBottom.value.toLong(),
            )
            assertNotEquals(DefaultUcmasTheme.id, theme.id)
            assertTrue("تم ${theme.id} باید از تم پیش‌فرض متمایز باشد", distinct.count { it } >= 2)
        }
    }

    // ── محاسبه کنتراست WCAG ──
    private fun contrastRatio(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Double {
        fun lum(c: androidx.compose.ui.graphics.Color): Double {
            fun channel(v: Float): Double {
                val s = v.toDouble()
                return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
        }
        val l1 = lum(a)
        val l2 = lum(b)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
