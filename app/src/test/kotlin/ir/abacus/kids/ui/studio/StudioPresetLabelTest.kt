package ir.abacus.kids.ui.studio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** برچسب و خوانش دکمه‌های نمونهٔ استودیو (۲۰۲۶-۱۲-۱۶): قالب عبارت درس‌ها و قاعدهٔ روایت «به‌علاوهٔ/منهای». */
class StudioPresetLabelTest {

    @Test
    fun label_uses_lesson_expression_format_with_spaces() {
        assertEquals("۱۲ + ۹", studioPresetLabel(12, 9, true))
        assertEquals("۱۱ − ۴", studioPresetLabel(11, 4, false))
    }

    @Test
    fun spoken_form_has_words_and_no_symbols() {
        assertEquals("۸ به‌علاوهٔ ۵", studioPresetSpoken(8, 5, true))
        assertEquals("۷ منهای ۳", studioPresetSpoken(7, 3, false))
        StudioPresets.forEach { (s, o, add) ->
            val sp = studioPresetSpoken(s, o, add)
            assertFalse(sp, sp.contains('+') || sp.contains('−') || sp.contains('-'))
        }
    }

    @Test
    fun every_preset_label_is_short_enough_for_one_line() {
        StudioPresets.forEach { (s, o, add) -> assertTrue(studioPresetLabel(s, o, add).length <= 7) }
    }
}
