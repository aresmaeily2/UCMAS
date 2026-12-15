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
    fun `window boundaries 07_00 and 20_30 allowed, 06_59 and 20_31 rejected`() {
        assertTrue(ReminderSettings.isInWindow(7, 0))
        assertFalse(ReminderSettings.isInWindow(6, 59))
        assertTrue(ReminderSettings.isInWindow(20, 30))
        assertFalse(ReminderSettings.isInWindow(20, 31))
        assertFalse(ReminderSettings.isInWindow(21, 0))
        assertTrue(runCatching { ReminderSettings(true, 7, 0) }.isSuccess)
        assertTrue(runCatching { ReminderSettings(true, 20, 30) }.isSuccess)
        assertTrue(runCatching { ReminderSettings(true, 6, 59) }.isFailure)
        assertTrue(runCatching { ReminderSettings(true, 20, 31) }.isFailure)
        assertTrue(runCatching { ReminderSettings(true, 24, 0) }.isFailure)
        assertTrue(runCatching { ReminderSettings(true, 10, 60) }.isFailure)
        assertEquals("۰۷:۰۵", ReminderSettings(true, 7, 5).labelFa())
    }

    @Test
    fun `stored out of window values are clamped, never stored outside`() {
        assertEquals(ReminderSettings(true, 7, 0), ReminderSettings.clamped(true, 6, 59))
        assertEquals(ReminderSettings(true, 20, 30), ReminderSettings.clamped(true, 20, 31))
        assertEquals(ReminderSettings(false, 20, 30), ReminderSettings.clamped(false, 99, 99))
        assertEquals(ReminderSettings(true, 7, 0), ReminderSettings.clamped(true, -5, -5))
        assertEquals(ReminderSettings(true, 13, 15), ReminderSettings.clamped(true, 13, 15))
        for (h0 in -1..24) for (m0 in listOf(-1, 0, 29, 30, 59, 60)) {
            val s = ReminderSettings.clamped(true, h0, m0)
            assertTrue(ReminderSettings.isInWindow(s.hour, s.minute))
        }
    }

    @Test
    fun `shifted stays inside window`() {
        var s = ReminderSettings(true, 7, 0)
        repeat(60) { s = ReminderSettings.shifted(s, 30); assertTrue(ReminderSettings.isInWindow(s.hour, s.minute)) }
        assertEquals(ReminderSettings(true, 20, 30), s)
        repeat(60) { s = ReminderSettings.shifted(s, -30) }
        assertEquals(ReminderSettings(true, 7, 0), s)
    }

    @Test
    fun `daylight saving change between now and target keeps the wall clock time`() {
        // offset +1h before T, +2h after T (spring forward) — target 17:00 local
        val t = midnightUtc + 6 * h
        val offsetAt = { e: Long -> if (e < t) 1 * h else 2 * h }
        val now = midnightUtc + 2 * h // 03:00 local (offset +1)
        val d = ReminderSchedule.delayUntilNextMs(now, 17, 0, offsetAt)
        // 17:00 local with +2h = 15:00 UTC → 13h after 02:00 UTC
        assertEquals(13 * h, d)
        // no DST change: identical to the simple function
        assertEquals(
            ReminderSchedule.delayUntilNextMs(now, tehran, 17, 0),
            ReminderSchedule.delayUntilNextMs(now, 17, 0) { tehran },
        )
    }

    @Test
    fun `timezone change rescheduling targets the new local time`() {
        val now = midnightUtc + 10 * h // 10:00 UTC
        // Tehran 13:30 → 17:00 is 3.5h; after moving to UTC, 10:00 → 17:00 is 7h
        assertEquals(3 * h + 30 * 60_000L, ReminderSchedule.delayUntilNextMs(now, tehran, 17, 0))
        assertEquals(7 * h, ReminderSchedule.delayUntilNextMs(now, 0L, 17, 0))
    }
}
