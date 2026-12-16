package ir.abacus.kids.ui.nav

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel

/** صفحه‌های اصلی اپ (ناوبری حالت‌محور ADR-11). نام enum در SavedStateHandle ذخیره می‌شود. */
enum class AppScreen {
    Home,
    Lesson,
    PhysicalPractice,
    Journey,
    Settings,
    ParentGate,
    ParentDashboard,
    /** G55 — استودیوی تعاملی چرتکه (ADR-17). */
    Studio,
    /** دستور مالک b4826a3d بند ۲ — بخش مستقل «فیلم‌های آموزشی». */
    Films,
    /** دستور مالک b4826a3d بند ۱ — «پیشرفت من». */
    Progress,
}

/**
 * B2a (GAP G38 / P2-10): وضعیت ناوبری که از تغییر پیکربندی (چرخش، تغییر اندازه، تم سیستم)
 * و مرگ فرایند جان سالم به در می‌برد.
 *
 * - صفحهٔ جاری در [SavedStateHandle] نوشته می‌شود؛ پس از recreate یا بازسازی فرایند همان صفحه برمی‌گردد.
 * - قفل والد: «باز بودن» داشبورد والد فقط در حافظهٔ همین ViewModel است. با چرخش (ViewModel زنده)
 *   داشبورد می‌ماند؛ پس از مرگ فرایند (ViewModel تازه) داشبورد هرگز بدون پین دوباره باز نمی‌شود
 *   و به [AppScreen.ParentGate] برمی‌گردد.
 */
class AppNavViewModel(private val handle: SavedStateHandle) : ViewModel() {

    private var parentUnlocked: Boolean = false

    var screen: AppScreen by mutableStateOf(restore())
        private set

    private fun restore(): AppScreen {
        val saved = handle.get<String>(KEY_SCREEN)
            ?.let { name -> AppScreen.entries.firstOrNull { it.name == name } }
            ?: AppScreen.Home
        // ViewModel تازه = قفل والد بسته؛ داشبورد ذخیره‌شده فقط از مسیر پین قابل‌دسترسی است.
        val guarded = if (saved == AppScreen.ParentDashboard) AppScreen.ParentGate else saved
        handle[KEY_SCREEN] = guarded.name
        return guarded
    }

    /** رفتن به صفحهٔ [to]؛ داشبورد والد بدون باز شدن قفل به دروازهٔ والد هدایت می‌شود. */
    fun navigate(to: AppScreen) {
        val target = if (to == AppScreen.ParentDashboard && !parentUnlocked) AppScreen.ParentGate else to
        if (target != AppScreen.ParentDashboard && target != AppScreen.ParentGate) parentUnlocked = false
        screen = target
        handle[KEY_SCREEN] = target.name
    }

    /** دروازهٔ والد با پین درست باز شد. */
    fun onParentUnlocked() {
        parentUnlocked = true
        navigate(AppScreen.ParentDashboard)
    }

    /** مقصد دکمهٔ «بازگشت» سیستم برای صفحه‌هایی که دکمهٔ بازگشت اختصاصی ندارند؛ null یعنی رفتار پیش‌فرض سیستم. */
    fun systemBackTarget(): AppScreen? = when (screen) {
        AppScreen.Home -> null
        // درس و تمرین فیزیکی BackHandler خودشان را دارند (دیالوگ تأیید خروج)
        AppScreen.Lesson, AppScreen.PhysicalPractice -> null
        AppScreen.Journey, AppScreen.Settings, AppScreen.ParentGate, AppScreen.ParentDashboard, AppScreen.Studio,
        AppScreen.Films, AppScreen.Progress -> AppScreen.Home
    }

    companion object {
        const val KEY_SCREEN = "ucmas.nav.screen"
    }
}
