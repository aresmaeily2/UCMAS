package ir.abacus.kids.domain.studio

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.abacus.StrategyType

/**
 * G55 — استودیوی تعاملی چرتکه (ADR-17، ۲۰۲۶-۱۲-۱۴).
 * فیلمنامهٔ پخش فقط از گام‌های AbacusEngine ساخته می‌شود؛ لایهٔ نمایش هیچ محاسبه‌ای ندارد و
 * فقط وضعیت هر قاب را رسم می‌کند. هر قاب یک AbacusState معتبر است (RodState نامعتبر قابل ساخت نیست).
 */
data class StudioFrame(
    /** ۰ = وضعیت شروع؛ ۱..n = پس از گام n‌ام موتور. */
    val index: Int,
    val state: AbacusState,
    val value: Long,
    /** ستونی که در این قاب تغییر کرد (برای برجسته‌سازی)؛ برای قاب شروع null. */
    val changedRod: Int?,
    val strategy: StrategyType?,
    val explanationFa: String,
)

class AbacusStudioScript private constructor(
    val startNumber: Long,
    val operand: Long,
    val isAddition: Boolean,
    val frames: List<StudioFrame>,
) {
    val expected: Long get() = if (isAddition) startNumber + operand else startNumber - operand
    val lastIndex: Int get() = frames.lastIndex

    companion object {
        fun build(startNumber: Long, operand: Long, isAddition: Boolean, rodCount: Int = AbacusState.DEFAULT_ROD_COUNT): AbacusStudioScript {
            require(operand > 0) { "عدد دوم باید مثبت باشد" }
            val start = AbacusState.fromNumber(startNumber, rodCount)
            val steps = AbacusEngine.explainOperationSteps(start, operand, isAddition)
            val frames = mutableListOf(
                StudioFrame(0, start, start.toNumber(), null, null, "شروع: عدد ${fa(startNumber)} روی چرتکه است."),
            )
            var state = start
            for ((i, step) in steps.withIndex()) {
                val rods = state.rods.toMutableList()
                rods[step.rodIndex] = step.targetRodState
                state = state.copy(rods = rods)
                frames += StudioFrame(i + 1, state, state.toNumber(), step.rodIndex, step.strategyType, step.explanationFa)
            }
            val script = AbacusStudioScript(startNumber, operand, isAddition, frames)
            check(frames.last().value == script.expected) { "قاب پایانی با جواب موتور یکی نیست" }
            return script
        }

        private const val PERSIAN = "۰۱۲۳۴۵۶۷۸۹"
        fun fa(n: Long): String = n.toString().map { if (it.isDigit()) PERSIAN[it - '0'] else it }.joinToString("")
    }

    fun titleFa(): String = "${fa(startNumber)} ${if (isAddition) "+" else "−"} ${fa(operand)}"
}

/** کنترل پخش: قاب جاری، قبل/بعد، پخش/توقف، پخش مجدد و بازنشانی. حالت خالص و قابل آزمون. */
class AbacusStudioPlayer(val script: AbacusStudioScript) {
    var position: Int = 0
        private set
    var playing: Boolean = false
        private set

    val current: StudioFrame get() = script.frames[position]
    /** وضعیت «قبل» از قاب جاری (برای نمایش قبل/بعد)؛ برای قاب شروع null. */
    val previous: StudioFrame? get() = if (position == 0) null else script.frames[position - 1]
    val isAtEnd: Boolean get() = position == script.lastIndex

    fun next(): Boolean {
        if (isAtEnd) { playing = false; return false }
        position++
        if (isAtEnd) playing = false
        return true
    }

    fun previousStep(): Boolean {
        if (position == 0) return false
        position--
        return true
    }

    fun play() { if (isAtEnd) position = 0; playing = true }
    fun pause() { playing = false }
    fun toggle() { if (playing) pause() else play() }
    /** پخش دوباره از ابتدا. */
    fun replay() { position = 0; playing = true }
    /** بازگشت به وضعیت شروع، بدون پخش. */
    fun reset() { position = 0; playing = false }

    /** توضیح کامل برای TalkBack. */
    fun accessibilityDescriptionFa(): String {
        val f = current
        val step = if (f.index == 0) "وضعیت شروع" else "گام ${AbacusStudioScript.fa(f.index.toLong())} از ${AbacusStudioScript.fa(script.lastIndex.toLong())}"
        return "چرتکه عدد ${AbacusStudioScript.fa(f.value)} را نشان می‌دهد. $step. ${f.explanationFa}"
    }
}
