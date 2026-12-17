package ir.abacus.kids.ui.lesson

import ir.abacus.kids.domain.abacus.AbacusState

/**
 * انتخاب «چرتکهٔ خودم» در هر تمرین (دستور مالک 5d15f8ba): کودک روی چرتکهٔ واقعی حساب می‌کند و
 * عدد نهایی را با صفحه‌کلید عددی وارد می‌کند. منطق خالص و آزمون‌پذیر.
 */
object PhysicalAnswer {
    val MAX_DIGITS: Int = AbacusState.MAX_ROD_COUNT

    fun append(typed: String, digit: Int): String {
        require(digit in 0..9) { "رقم نامعتبر: $digit" }
        if (typed.length >= MAX_DIGITS) return typed
        if (typed == "0") return digit.toString()
        return typed + digit
    }

    fun backspace(typed: String): String = typed.dropLast(1)

    /** عدد واردشده به وضعیت چرتکه تبدیل می‌شود تا ارزیابی/تشخیص خطا همان مسیر قبلی بماند. */
    fun toState(typed: String): AbacusState =
        AbacusState.fromNumber(typed.toLongOrNull() ?: 0L, AbacusState.DEFAULT_ROD_COUNT)
}
