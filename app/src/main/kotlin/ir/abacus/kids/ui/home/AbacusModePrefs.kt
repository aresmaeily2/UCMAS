package ir.abacus.kids.ui.home

import android.content.Context

/**
 * دستور مالک b4826a3d بند ۶: انتخاب روشن بین «چرتکهٔ مجازی» (روی صفحه) و «چرتکهٔ فیزیکی» (چرتکهٔ خود کودک).
 * انتخاب کودک فقط روی همین گوشی ذخیره می‌شود (SharedPreferences خصوصی اپ؛ بدون شبکه).
 */
enum class AbacusMode { VIRTUAL, PHYSICAL }

object AbacusModePrefs {
    private const val FILE = "abacus_mode_prefs"
    private const val KEY_MODE = "abacus_mode"

    fun get(context: Context): AbacusMode {
        val saved = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_MODE, null)
        return AbacusMode.entries.firstOrNull { it.name == saved } ?: AbacusMode.VIRTUAL
    }

    fun set(context: Context, mode: AbacusMode) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY_MODE, mode.name).apply()
    }
}
