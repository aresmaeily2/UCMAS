package ir.abacus.kids

import android.app.Application
import ir.abacus.kids.data.repository.AppContainer

class UcmasApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // FR-14: همگام‌کردن زمان‌بندی یادآور با تنظیم ذخیره‌شده (پس از به‌روزرسانی اپ یا تغییر منطقهٔ زمانی)
        runCatching { ir.abacus.kids.reminder.PracticeReminder.reschedule(this) }
            .onFailure { android.util.Log.w("UcmasApp", "reminder reschedule failed", it) }
        container = AppContainer(this)
    }
}
