package ir.abacus.kids.ui.theme

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/**
 * حالت کنتراست بالا (۲۰۲۶-۱۲-۱۴): تنظیم سطح دستگاه که فقط والد در داشبورد (پشت PIN) تغییر می‌دهد.
 * در SharedPreferences خصوصی ذخیره می‌شود (بدون تغییر اسکیمای Room) و به‌صورت State خوانده می‌شود
 * تا تغییرش بلافاصله کل اپ را دوباره رنگ کند.
 */
object HighContrastMode {
    private const val PREFS = "ucmas_a11y"
    private const val KEY = "high_contrast"

    val enabled = mutableStateOf(false)

    fun init(context: Context) {
        enabled.value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun set(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
        enabled.value = on
    }
}
