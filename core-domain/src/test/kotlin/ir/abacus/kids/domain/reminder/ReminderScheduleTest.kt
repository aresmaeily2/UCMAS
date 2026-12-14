package ir.abacus.kids.domain.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderScheduleTest {
    private val h = 3_600_000L
    private val tehran = 3 * h + 30 * 60_000L
    private val midnightUtc = 1_797_206_400_000L // 2026-12-14 00:00 UTC

    @Test
    fun `next trigger later today`() {
        // 10:00 UTC = 13:30 Tehran → 17:00 Tehran is 3.5h later
        assertEquals(3 * h + 30 * 60_000L, ReminderSchedule.delayUntilNextMs(midnightUtc + 10 * h, tehran, 17, 0))
    }

    @Test
    fun `time already passed rolls to tomorrow and exact time is not fired twice`() {
        val at1730Tehran = midnightUtc + 14 * h // 17:30 Tehran
        assertEquals(23 * h + 30 * 60_000L, ReminderSchedule.delayUntilNextMs(at1730Tehran, tehran, 17, 0))
        val exact = midnightUtc + 13 * h + 30 * 60_000L // 17:00 Tehran
        assertEquals(ReminderSchedule.DAY_MS, ReminderSchedule.delayUntilNextMs(exact, tehran, 17, 0))
    }

    @Test
    fun `delay is always within one day for every minute of the day`() {
        for (m in 0 until 24 * 60 step 7) {
            val d = ReminderSchedule.delayUntilNextMs(midnightUtc + m * 60_000L, tehran, 8, 15)
            assertTrue(d in 1..ReminderSchedule.DAY_MS)
        }
    }

    @Test
    fun `no duplicate notification on the same local day`() {
        val s = ReminderSettings(enabled = true, hour = 17, minute = 0)
        val now = midnightUtc + 14 * h
        val today = ReminderSchedule.localDay(now, tehran)
        assertTrue(ReminderSchedule.shouldNotify(s, null, now, tehran))
        assertTrue(ReminderSchedule.shouldNotify(s, today - 1, now, tehran))
        assertFalse(ReminderSchedule.shouldNotify(s, today, now, tehran))
        assertFalse(ReminderSchedule.shouldNotify(s.copy(enabled = false), null, now, tehran))
    }

    @Test
    fun `invalid time is rejected and child friendly window is 7 to 20`() {
        assertTrue(runCatching { ReminderSettings(true, 24, 0) }.isFailure)
        assertTrue(ReminderSettings(true, 7, 0).isChildFriendlyHour)
        assertFalse(ReminderSettings(true, 21, 0).isChildFriendlyHour)
        assertEquals("۰۷:۰۵", ReminderSettings(true, 7, 5).labelFa())
    }
}
