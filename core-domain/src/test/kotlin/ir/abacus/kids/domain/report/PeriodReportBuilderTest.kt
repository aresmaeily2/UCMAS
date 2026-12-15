package ir.abacus.kids.domain.report

import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillMasteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PeriodReportBuilderTest {

    private val day = PeriodReportBuilder.DAY_MS
    private val tehran = (3L * 60L + 30L) * 60_000L
    // یک لحظهٔ ثابت در ۲۰۲۶-۱۲-۱۴ (عصر به وقت تهران)
    private val now = 1_797_235_200_000L + 12 * 3_600_000L - tehran

    private fun a(daysAgo: Int, skill: String, ok: Boolean, session: String, hints: Int = 0, ms: Long = 30_000L) = AttemptRecord(
        id = "$daysAgo-$skill-$session-$ok-${Math.random()}",
        profileId = "p", skillId = skill, itemId = "i", sessionId = session, promptType = "T",
        expectedNumber = 1, submittedNumber = if (ok) 1 else 2,
        isCorrect = ok, errorType = if (ok) ErrorType.NONE else ErrorType.E_COUNT, hintsUsedCount = hints,
        responseTimeMs = ms, isDelayedReview = false, occurredAtEpochMs = now - daysAgo * day,
    )

    @Test
    fun `empty period is reported honestly with zeros and no data flag`() {
        val r = PeriodReportBuilder.build(ReportPeriod.WEEKLY, emptyList(), emptyList(), now, tehran)
        assertFalse(r.hasData)
        assertEquals(0, r.attempts)
        assertEquals(0, r.learningMinutes)
        assertNull(r.accuracyDeltaVsPrevious)
        assertTrue(PeriodReportBuilder.shareTextFa("نیکا", r).contains("تمرینی ثبت نشده"))
    }

    @Test
    fun `weekly report counts only the last 7 local days, sessions, minutes and streak`() {
        val attempts = buildList {
            repeat(6) { add(a(0, "L1", ok = true, session = "s0")) }
            repeat(4) { add(a(1, "L1", ok = it < 3, session = "s1")) }
            repeat(4) { add(a(2, "L2", ok = it < 1, session = "s2", hints = 1)) }
            add(a(20, "L0", ok = true, session = "old")) // بیرون از هفته و هفتهٔ قبل
        }
        val r = PeriodReportBuilder.build(ReportPeriod.WEEKLY, attempts, emptyList(), now, tehran)
        assertTrue(r.hasData)
        assertEquals(14, r.attempts)
        assertEquals(3, r.sessions)
        assertEquals(3, r.activeDays)
        assertEquals(3, r.currentStreakDays)
        assertEquals(7, r.learningMinutes) // 14 × 30 ثانیه
        assertEquals(71, r.accuracyPercent) // 10/14
        assertEquals(listOf("L1", "L2"), r.skills.map { it.skillId })
        assertTrue(r.strengthsFa.isNotEmpty()) // L1: 9/10
        assertEquals(1, r.needsPracticeFa.size) // L2: 1/4
        assertNull(r.accuracyDeltaVsPrevious) // هفتهٔ قبل داده ندارد
    }

    @Test
    fun `monthly report includes older attempts and compares with previous period`() {
        val attempts = listOf(a(10, "L0", true, "a"), a(20, "L0", false, "b"), a(40, "L0", false, "c"))
        val r = PeriodReportBuilder.build(ReportPeriod.MONTHLY, attempts, emptyList(), now, tehran)
        assertEquals(2, r.attempts)
        assertEquals(50, r.accuracyPercent)
        assertEquals(50, r.accuracyDeltaVsPrevious) // ۵۰٪ در برابر ۰٪
        assertEquals(0, r.currentStreakDays)
    }

    @Test
    fun `response time is capped per attempt so an idle phone does not inflate minutes`() {
        val r = PeriodReportBuilder.build(ReportPeriod.WEEKLY, listOf(a(0, "L0", true, "s", ms = 60 * 60_000L)), emptyList(), now, tehran)
        assertEquals(3, r.learningMinutes)
    }

    @Test
    fun `streak tolerates today without practice yet`() {
        assertEquals(2, PeriodReportBuilder.streak(setOf(9L, 8L, 6L), 10L))
        assertEquals(3, PeriodReportBuilder.streak(setOf(10L, 9L, 8L), 10L))
        assertEquals(0, PeriodReportBuilder.streak(setOf(5L), 10L))
    }

    @Test
    fun `due review from mastery appears in needs practice`() {
        val m = SkillMasteryState("p", "L3", MasteryStatus.REVIEW_DUE, 3, 6, 2, 1, now - day, now - 1)
        val r = PeriodReportBuilder.build(ReportPeriod.WEEKLY, listOf(a(0, "L3", true, "s")), listOf(m), now, tehran)
        assertEquals(1, r.needsPracticeFa.size)
        val text = PeriodReportBuilder.shareTextFa("نیکا", r)
        assertTrue(text.contains("نیازمند تمرین"))
        assertTrue(text.contains("فقط روی همین گوشی"))
    }
}
