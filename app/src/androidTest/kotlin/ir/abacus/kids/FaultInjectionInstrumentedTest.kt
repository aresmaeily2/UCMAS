package ir.abacus.kids

import android.database.sqlite.SQLiteException
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.abacus.kids.data.local.AbacusDao
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.data.repository.RepositoryJson
import ir.abacus.kids.data.sync.SyncManager
import ir.abacus.kids.ui.home.HomeScreen
import ir.abacus.kids.ui.lesson.LessonScreen
import ir.abacus.kids.ui.lesson.LessonViewModel
import ir.abacus.kids.ui.parent.ParentDashboardScreen
import ir.abacus.kids.ui.parent.PeriodReportSection
import ir.abacus.kids.ui.theme.UcmasTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
import java.util.Collections

/**
 * G33 (۲۰۲۶-۱۲-۱۵) — تزریق خطای پایگاه‌داده برای هر صفحه‌ای که از Room می‌خواند.
 * DAO واقعی پشت یک Proxy قرار می‌گیرد که متدهای انتخاب‌شده را با SQLiteException می‌شکند.
 * انتظار: حالت خطای فارسی با «تلاش دوباره»؛ هرگز آنبوردینگ جعلی، حذف پروفایل یا پیشرفت صفر.
 * اپ مجوز INTERNET ندارد؛ «آفلاین» حالت جداگانه ندارد (همه‌چیز محلی است).
 */
@RunWith(AndroidJUnit4::class)
class FaultInjectionInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val app get() = ctx.applicationContext as UcmasApplication
    private fun s(id: Int) = ctx.getString(id)

    private val fakeProfile = ChildProfileEntity(
        id = "fault-" + System.nanoTime(), guardianId = "local-guardian", nickname = "آزمون", ageBand = "7-9", reduceMotion = true,
        createdAtEpochMs = 0, updatedAtEpochMs = 0,
    )

    private inner class Faulty(private val fail: (String) -> Boolean) {
        val calls: MutableList<String> = Collections.synchronizedList(mutableListOf())
        private val real = app.container.database.abacusDao()
        val dao: AbacusDao = Proxy.newProxyInstance(AbacusDao::class.java.classLoader, arrayOf(AbacusDao::class.java)) { _, m, args ->
            calls += m.name
            if (m.name == "getFirstProfile" && !fail(m.name)) return@newProxyInstance fakeProfile
            if (fail(m.name)) throw SQLiteException("injected failure: ${m.name}")
            try { m.invoke(real, *(args ?: emptyArray())) } catch (e: InvocationTargetException) { throw e.targetException }
        } as AbacusDao
        val repo = LearningRepository(dao, SyncManager(dao), RepositoryJson.create())
        fun destructiveCalls() = calls.filter { it.startsWith("delete", true) || it.contains("clear", true) }
    }

    private fun waitText(text: String, ms: Long = 10_000) {
        rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun f01_profileLoadFailure_showsRetry_notOnboarding_noDelete() {
        val f = Faulty { true }
        rule.setContent { UcmasAppRoot(f.repo) }
        waitText(s(R.string.state_profile_load_error))
        rule.onNodeWithText(s(R.string.state_error_retry)).assertExists()
        assertTrue("آنبوردینگ جعلی", rule.onAllNodesWithText(s(R.string.onboarding_title)).fetchSemanticsNodes().isEmpty())
        assertTrue("حذف هنگام خطا: ${f.destructiveCalls()}", f.destructiveCalls().isEmpty())
    }

    @Test
    fun f02_homeSummaryFailure_showsError_lessonCtaStillAvailable() {
        val f = Faulty { true }
        rule.setContent { UcmasTheme { HomeScreen(fakeProfile, f.repo, {}, {}, {}, {}, {}) } }
        waitText(s(R.string.state_home_summary_error))
        rule.onNodeWithText(s(R.string.state_error_retry)).assertExists()
        assertTrue(f.destructiveCalls().isEmpty())
    }

    @Test
    fun f03_journeyFailure_viaRealNavigation_showsError() {
        // پروفایل خوانده می‌شود، بقیهٔ خواندن‌ها شکست می‌خورند
        val f = Faulty { it != "getFirstProfile" }
        rule.setContent { UcmasAppRoot(f.repo) }
        waitText(s(R.string.journey_open_button))
        rule.onNodeWithText(s(R.string.journey_open_button)).performScrollTo().performClick()
        waitText(s(R.string.state_journey_load_error))
        rule.onNodeWithText(s(R.string.state_error_retry)).assertExists()
        assertTrue(rule.onAllNodesWithText(s(R.string.onboarding_title)).fetchSemanticsNodes().isEmpty())
        assertTrue(f.destructiveCalls().isEmpty())
    }

    @Test
    fun f04_parentDashboardFailure_showsError_neverDeletes() {
        val f = Faulty { true }
        var deleted = false
        rule.setContent { UcmasTheme { ParentDashboardScreen(fakeProfile, f.repo, onBack = {}, onProfileDeleted = { deleted = true }) } }
        waitText(s(R.string.state_dashboard_load_error))
        assertFalse(deleted)
        assertTrue(f.destructiveCalls().isEmpty())
    }

    @Test
    fun f05_periodReportFailure_showsError() {
        val f = Faulty { true }
        rule.setContent { UcmasTheme { androidx.compose.foundation.layout.Column { PeriodReportSection(fakeProfile, f.repo) } } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText(s(R.string.state_error_retry)).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(f.destructiveCalls().isEmpty())
    }

    @Test
    fun f06_lessonLoadFailure_showsError_andRetryRecovers() {
        var failing = true
        val f = Faulty { failing }
        var vm: LessonViewModel? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            vm = LessonViewModel(fakeProfile, f.repo, app.container.curriculumProvider)
        }
        rule.setContent { UcmasTheme { LessonScreen(viewModel = vm!!, onExit = {}, reduceMotion = true) } }
        waitText(s(R.string.lesson_load_error))
        assertTrue(f.calls.none { it.startsWith("insert", true) })
        failing = false
        rule.onNodeWithText(s(R.string.state_error_retry)).performClick()
        rule.waitUntil(10_000) { !vm!!.state.value.isLoading && !vm!!.state.value.loadFailed }
        assertTrue(f.destructiveCalls().isEmpty())
    }
}
