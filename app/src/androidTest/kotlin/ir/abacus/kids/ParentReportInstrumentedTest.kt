package ir.abacus.kids

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.report.PeriodReportBuilder
import ir.abacus.kids.domain.report.ReportPeriod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.TimeZone
import java.util.UUID

/**
 * G27 (۲۰۲۶-۱۲-۱۴) — گزارش هفتگی/ماهانه از دادهٔ واقعی Room (نه دادهٔ ساختگی در حافظه):
 * پروفایل و تلاش‌ها از مسیر واقعی LearningRepository نوشته و خوانده می‌شوند، سپس پاک می‌شوند.
 * شواهد شبیه‌ساز است؛ باز شدن Share Sheet و دریافت متن در اپ مقصد فقط با گوشی واقعی تأیید می‌شود.
 */
@RunWith(AndroidJUnit4::class)
class ParentReportInstrumentedTest {
    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as UcmasApplication
    private val day = 24L * 60 * 60 * 1000

    private fun attempt(profileId: String, skill: String, session: String, at: Long, correct: Boolean, hints: Int, ms: Long) =
        AttemptRecord(
            id = UUID.randomUUID().toString(), profileId = profileId, skillId = skill, itemId = "it-" + UUID.randomUUID(),
            sessionId = session, promptType = "BUILD", expectedNumber = 7, submittedNumber = if (correct) 7 else 2,
            isCorrect = correct, errorType = if (correct) ErrorType.NONE else ErrorType.E_REP,
            hintsUsedCount = hints, responseTimeMs = ms, isDelayedReview = false, occurredAtEpochMs = at,
        )

    @Test
    fun g27_reportFromRealRoomData_weeklyMonthly_emptyState_shareTextNicknameOnly() = runBlocking {
        val repo = app.container.learningRepository
        val now = System.currentTimeMillis()
        val nickname = "گزارش‌آزمون"
        val profile = repo.createProfile(nickname, "7-9", now)
        try {
            val offset = TimeZone.getDefault().getOffset(now).toLong()
            // بدون داده: وضعیت خالی واقعی، نه صفرهای ساختگی به‌عنوان داده
            val empty = PeriodReportBuilder.build(ReportPeriod.WEEKLY, repo.getAllAttempts(profile.id), repo.getMasteries(profile.id), now, offset)
            assertFalse(empty.hasData)
            assertNull(empty.accuracyDeltaVsPrevious)
            assertTrue(PeriodReportBuilder.shareTextFa(nickname, empty).contains("تمرینی ثبت نشده"))

            // امروز: ۴ تلاش (۳ درست، ۲ بدون راهنما)، ۱۰ روز پیش: ۲ تلاش (۱ درست) → فقط در ماهانه
            val s1 = "s-" + UUID.randomUUID()
            repo.recordAttempt(attempt(profile.id, "L1", s1, now - 60_000, true, 0, 30_000))
            repo.recordAttempt(attempt(profile.id, "L1", s1, now - 50_000, true, 0, 30_000))
            repo.recordAttempt(attempt(profile.id, "L1", s1, now - 40_000, true, 1, 30_000))
            repo.recordAttempt(attempt(profile.id, "L2", s1, now - 30_000, false, 2, 10 * 60_000)) // سقف ۳ دقیقه
            val old = "s-" + UUID.randomUUID()
            repo.recordAttempt(attempt(profile.id, "L2", old, now - 10 * day, true, 0, 60_000))
            repo.recordAttempt(attempt(profile.id, "L2", old, now - 10 * day + 1000, false, 0, 60_000))

            val stored = repo.getAllAttempts(profile.id)
            assertEquals(6, stored.size)
            val weekly = PeriodReportBuilder.build(ReportPeriod.WEEKLY, stored, repo.getMasteries(profile.id), now, offset)
            assertTrue(weekly.hasData)
            assertEquals(4, weekly.attempts)
            assertEquals(1, weekly.sessions)
            assertEquals(1, weekly.activeDays)
            assertEquals(75, weekly.accuracyPercent)
            assertEquals(50, weekly.independentPercent)
            assertEquals(4, weekly.learningMinutes) // 3×0.5 + 3 (capped) = 4.5 → 4
            assertEquals(listOf("L1", "L2"), weekly.skills.map { it.skillId })

            val monthly = PeriodReportBuilder.build(ReportPeriod.MONTHLY, stored, repo.getMasteries(profile.id), now, offset)
            assertEquals(6, monthly.attempts)
            assertEquals(2, monthly.sessions)
            assertEquals(2, monthly.activeDays)

            val share = PeriodReportBuilder.shareTextFa(nickname, weekly)
            assertTrue(share.contains(nickname))
            assertFalse("شناسهٔ داخلی نباید در متن اشتراک باشد", share.contains(profile.id))
            assertFalse("شناسهٔ جلسه نباید در متن اشتراک باشد", share.contains(s1))
            assertFalse("گروه سنی نباید در متن اشتراک باشد", share.contains("7-9"))
        } finally {
            repo.deleteEntireProfile(profile.id)
        }
        assertEquals(0, repo.countAttempts(profile.id))
    }
}
