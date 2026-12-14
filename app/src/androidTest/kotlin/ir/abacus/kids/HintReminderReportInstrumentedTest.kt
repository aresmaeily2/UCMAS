package ir.abacus.kids

import android.Manifest
import android.app.NotificationManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.domain.reminder.ReminderSettings
import ir.abacus.kids.reminder.PracticeReminder
import ir.abacus.kids.ui.lesson.LessonPhase
import ir.abacus.kids.ui.lesson.LessonViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * ۲۰۲۶-۱۲ — شواهد روی دستگاه/شبیه‌ساز برای:
 * G22 نردبان راهنمای هانا (روی ViewModel واقعی با محتوای واقعی assets)،
 * FR-14 یادآور (WorkManager یکتا + اعلان واقعی + عدم تکرار)،
 * بدون نوشتن در پایگاه‌دادهٔ مشترک تست‌های دیگر.
 */
@RunWith(AndroidJUnit4::class)
class HintReminderReportInstrumentedTest {

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val app get() = context.applicationContext as UcmasApplication

    private fun waitUntil(timeoutMs: Long = 10_000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (cond()) return
            Thread.sleep(50)
        }
        assertTrue("شرط در زمان مقرر برقرار نشد", cond())
    }

    @Test
    fun h01_hanaHintLadder_escalatesFourLevels_withoutRevealingAnswerEarly() {
        // پروفایل فقط در حافظه (ذخیره نمی‌شود) → نشست تشخیصی، چون هیچ تلاشی برای این شناسه نیست
        val profile = ChildProfileEntity(
            id = "hint-test-" + UUID.randomUUID(),
            guardianId = "local",
            nickname = "آزمون",
            ageBand = "7-9",
            createdAtEpochMs = 0,
            updatedAtEpochMs = 0,
        )
        val vm = InstrumentationRegistry.getInstrumentation().let { inst ->
            var created: LessonViewModel? = null
            inst.runOnMainSync {
                created = LessonViewModel(profile, app.container.learningRepository, app.container.curriculumProvider)
            }
            created!!
        }
        waitUntil { !vm.state.value.isLoading && vm.state.value.phase is LessonPhase.Diagnostic }
        val expected = vm.state.value.expectedNumber
        val persianAnswer = expected.toString().map { "۰۱۲۳۴۵۶۷۸۹"[it - '0'] }.joinToString("")
        val levels = mutableListOf<Int>()
        repeat(4) { i ->
            InstrumentationRegistry.getInstrumentation().runOnMainSync { vm.requestHint() }
            val h = requireNotNull(vm.state.value.hanaHint) { "راهنمای پلهٔ ${i + 1} ساخته نشد" }
            levels += h.level
            assertTrue(h.titleFa.contains("گام"))
            if (h.level <= 2) {
                assertFalse(
                    "پلهٔ ${h.level} جواب ($expected) را لو داد: ${h.bodyFa}",
                    Regex("(?<![۰-۹])$persianAnswer(?![۰-۹])").containsMatchIn(h.bodyFa),
                )
                assertTrue(vm.state.value.guidedSteps.isEmpty())
            }
            if (h.level == 3) assertTrue("مثال حل‌شده گام ندارد", vm.state.value.guidedSteps.isNotEmpty())
        }
        assertEquals(listOf(1, 2, 3, 4), levels)
        // در آزمون تشخیصی تمرین مشابه پیشنهاد نمی‌شود
        assertEquals(null, vm.state.value.hanaHint?.similarPromptFa)
    }

    @Test
    fun r01_reminder_schedulesUniqueWork_postsOneNotification_andCancels() {
        val wm = WorkManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        try {
            PracticeReminder.save(context, ReminderSettings(enabled = true, hour = 17, minute = 30))
            PracticeReminder.save(context, ReminderSettings(enabled = true, hour = 18, minute = 0)) // REPLACE، نه دو کار
            val infos = wm.getWorkInfosForUniqueWork(PracticeReminder.WORK_NAME).get()
            val active = infos.filter { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING }
            assertEquals("دقیقاً یک یادآور زمان‌بندی‌شده", 1, active.size)
            assertEquals(18, PracticeReminder.load(context).hour)

            assertTrue("اعلان ارسال نشد", PracticeReminder.showNow(context))
            val nm = context.getSystemService(NotificationManager::class.java)
            waitUntil(5_000) { nm.activeNotifications.any { it.id == PracticeReminder.NOTIFICATION_ID } }
            assertEquals(1, nm.activeNotifications.count { it.id == PracticeReminder.NOTIFICATION_ID })
            nm.cancel(PracticeReminder.NOTIFICATION_ID)

            PracticeReminder.save(context, ReminderSettings(enabled = false, hour = 18, minute = 0))
            val after = wm.getWorkInfosForUniqueWork(PracticeReminder.WORK_NAME).get()
            assertTrue("پس از خاموش‌کردن، کار فعالی نباید بماند", after.none { it.state == WorkInfo.State.ENQUEUED })
        } finally {
            PracticeReminder.save(context, ReminderSettings(enabled = false))
        }
    }

    @Test
    fun r03_reminder_timezoneBroadcastReschedules_corruptPrefsClamped_lockScreenTextGeneric() {
        val wm = WorkManager.getInstance(context)
        try {
            // مقدار خراب/قدیمی خارج از بازه در SharedPreferences هرگز خارج از ۰۷:۰۰..۲۰:۳۰ بارگذاری نمی‌شود
            context.getSharedPreferences("ucmas_reminder", android.content.Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", true).putInt("hour", 22).putInt("minute", 45).commit()
            val loaded = PracticeReminder.load(context)
            assertEquals(20, loaded.hour)
            assertEquals(30, loaded.minute)

            // broadcast تغییر منطقهٔ زمانی → کار یکتا دوباره زمان‌بندی می‌شود (نه دو کار)
            wm.cancelUniqueWork(PracticeReminder.WORK_NAME).result.get()
            ir.abacus.kids.reminder.ReminderTimeChangeReceiver()
                .onReceive(context, android.content.Intent(android.content.Intent.ACTION_TIMEZONE_CHANGED))
            val active = wm.getWorkInfosForUniqueWork(PracticeReminder.WORK_NAME).get()
                .filter { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING }
            assertEquals(1, active.size)

            // متن اعلان عمومی است و نام کودک ندارد (صفحهٔ قفل)
            val title = context.getString(ir.abacus.kids.R.string.reminder_notification_title)
            val text = context.getString(ir.abacus.kids.R.string.reminder_notification_text)
            assertFalse(title.contains("%") || text.contains("%"))
        } finally {
            PracticeReminder.save(context, ReminderSettings(enabled = false))
            val left = wm.getWorkInfosForUniqueWork(PracticeReminder.WORK_NAME).get()
            assertTrue(left.none { it.state == WorkInfo.State.ENQUEUED })
        }
    }
}
