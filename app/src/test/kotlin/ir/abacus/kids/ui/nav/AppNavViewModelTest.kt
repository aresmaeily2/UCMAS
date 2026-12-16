package ir.abacus.kids.ui.nav

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * B2a (GAP G38): ناوبری قابل‌ذخیره. «مرگ فرایند» با ساخت ViewModel تازه روی همان
 * SavedStateHandle (همان چیزی که سیستم پس از بازسازی فرایند برمی‌گرداند) شبیه‌سازی می‌شود.
 */
@RunWith(RobolectricTestRunner::class)
class AppNavViewModelTest {

    @Test
    fun startsAtHome_whenNothingSaved() {
        assertEquals(AppScreen.Home, AppNavViewModel(SavedStateHandle()).screen)
    }

    @Test
    fun navigationIsWrittenToSavedState_andRestoredAfterProcessDeath() {
        val handle = SavedStateHandle()
        val vm = AppNavViewModel(handle)
        vm.navigate(AppScreen.Settings)
        assertEquals(AppScreen.Settings.name, handle.get<String>(AppNavViewModel.KEY_SCREEN))
        // فرایند می‌میرد؛ سیستم همان وضعیت ذخیره‌شده را به ViewModel تازه می‌دهد
        val restored = AppNavViewModel(SavedStateHandle(mapOf(AppNavViewModel.KEY_SCREEN to handle.get<String>(AppNavViewModel.KEY_SCREEN))))
        assertEquals(AppScreen.Settings, restored.screen)
    }

    @Test
    fun everyScreenExceptParentDashboard_restoresAsItself() {
        AppScreen.entries.filter { it != AppScreen.ParentDashboard }.forEach { s ->
            val restored = AppNavViewModel(SavedStateHandle(mapOf(AppNavViewModel.KEY_SCREEN to s.name)))
            assertEquals(s, restored.screen)
        }
    }

    @Test
    fun parentDashboard_neverRestoredWithoutPin_afterProcessDeath() {
        val handle = SavedStateHandle()
        val vm = AppNavViewModel(handle)
        vm.navigate(AppScreen.ParentGate)
        vm.onParentUnlocked()
        assertEquals(AppScreen.ParentDashboard, vm.screen)
        val restored = AppNavViewModel(SavedStateHandle(mapOf(AppNavViewModel.KEY_SCREEN to handle.get<String>(AppNavViewModel.KEY_SCREEN))))
        assertEquals(AppScreen.ParentGate, restored.screen)
    }

    @Test
    fun parentDashboard_requiresUnlock_andLeavingParentAreaRelocks() {
        val vm = AppNavViewModel(SavedStateHandle())
        vm.navigate(AppScreen.ParentDashboard)
        assertEquals(AppScreen.ParentGate, vm.screen)
        vm.onParentUnlocked()
        assertEquals(AppScreen.ParentDashboard, vm.screen)
        vm.navigate(AppScreen.Home)
        vm.navigate(AppScreen.ParentDashboard)
        assertEquals(AppScreen.ParentGate, vm.screen)
    }

    @Test
    fun unknownSavedValue_fallsBackToHome() {
        val vm = AppNavViewModel(SavedStateHandle(mapOf(AppNavViewModel.KEY_SCREEN to "NoSuchScreen")))
        assertEquals(AppScreen.Home, vm.screen)
    }

    @Test
    fun systemBackTargets() {
        val vm = AppNavViewModel(SavedStateHandle())
        assertNull(vm.systemBackTarget())
        listOf(AppScreen.Journey, AppScreen.Settings, AppScreen.ParentGate, AppScreen.Studio, AppScreen.Films, AppScreen.Progress).forEach {
            vm.navigate(it); assertEquals(AppScreen.Home, vm.systemBackTarget())
        }
        vm.onParentUnlocked(); assertEquals(AppScreen.Home, vm.systemBackTarget())
        // درس و تمرین فیزیکی BackHandler (دیالوگ تأیید) خودشان را دارند
        vm.navigate(AppScreen.Lesson); assertNull(vm.systemBackTarget())
        vm.navigate(AppScreen.PhysicalPractice); assertNull(vm.systemBackTarget())
    }
}
