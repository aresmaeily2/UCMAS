package ir.abacus.kids.ui.parent

import ir.abacus.kids.domain.reminder.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderShiftTest {
    @Test
    fun `shift moves by 30 minutes and stays inside the child friendly window`() {
        assertEquals(ReminderSettings(true, 17, 30), shift(ReminderSettings(true, 17, 0), 30))
        assertEquals(ReminderSettings(true, 16, 30), shift(ReminderSettings(true, 17, 0), -30))
        assertEquals(ReminderSettings(true, 7, 0), shift(ReminderSettings(true, 7, 0), -30))
        assertEquals(ReminderSettings(true, 20, 30), shift(ReminderSettings(true, 20, 30), 30))
    }
}
