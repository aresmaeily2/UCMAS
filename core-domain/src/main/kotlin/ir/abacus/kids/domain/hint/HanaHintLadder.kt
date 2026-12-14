package ir.abacus.kids.domain.hint

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.abacus.StrategyType
import ir.abacus.kids.domain.model.ErrorType

/**
 * G22 — نردبان راهنمایی هانا بر اساس نوع خطا (۲۰۲۶-۱۲).
 *
 * اصول:
 * - پاسخ کامل همان تمرین هرگز در پلهٔ ۱ و ۲ نشان داده نمی‌شود.
 * - پلهٔ ۱ راهنمای کوتاه، پلهٔ ۲ راهنمای دقیق‌تر، پلهٔ ۳ مثال حل‌شده روی «تمرین هم‌ریخت»
 *   (همان راهبرد، اعداد دیگر) و پلهٔ ۴ پیشنهاد یک تمرین مشابه با اعداد متفاوت است.
 * - همهٔ اعداد و گام‌ها از AbacusEngine می‌آیند؛ هیچ متنی عدد ساختگی ندارد.
 */
enum class HintCategory(val titleFa: String) {
    COUNTING("شمردن مهره‌ها"),
    UPPER_LOWER("مهرهٔ بالایی و پایینی"),
    PLACE_VALUE("ارزش مکانی (یکان و دهگان)"),
    CARRY("انتقال به دهگان (دوست بزرگ ۱۰)"),
    BORROW("قرض گرفتن از دهگان"),
    FIVE_FRIEND("دوست کوچک ۵"),
    OPERATION("جمع یا تفریق"),
    RIGHT_ANSWER_WRONG_METHOD("جواب درست، روش نادرست"),
    REPEATED("تکرار اشتباه مشابه"),
    GENERAL("بررسی دوباره"),
}

enum class HintLevel(val number: Int) { SHORT(1), DETAILED(2), WORKED_EXAMPLE(3), SIMILAR_ITEM(4) }

/** پارامترهای یک سؤال؛ برای BUILD/READ مقدار start صفر است و operand همان عدد هدف. */
data class HintProblem(val startNumber: Long, val operand: Long, val operationSymbol: String) {
    val isBuild: Boolean get() = operationSymbol == "BUILD" || operationSymbol == "READ"
    val expected: Long
        get() = when (operationSymbol) {
            "+" -> startNumber + operand
            "-" -> startNumber - operand
            else -> operand
        }

    /** امضای راهبرد: نوع گام‌های موتور برای هر ستون؛ دو سؤال با امضای یکسان «هم‌ریخت»اند. */
    fun strategySignature(): List<StrategyType> =
        if (isBuild) {
            emptyList()
        } else {
            runCatching {
                AbacusEngine.explainOperationSteps(
                    AbacusState.fromNumber(startNumber), operand, operationSymbol != "-",
                ).map { it.strategyType }
            }.getOrDefault(emptyList())
        }

    fun promptFa(): String = when {
        isBuild -> "عدد ${HanaHintLadder.fa(operand)} را روی چرتکه بساز."
        operationSymbol == "+" -> "${HanaHintLadder.fa(startNumber)} + ${HanaHintLadder.fa(operand)} را روی چرتکه حساب کن."
        else -> "${HanaHintLadder.fa(startNumber)} − ${HanaHintLadder.fa(operand)} را روی چرتکه حساب کن."
    }
}

data class HanaHint(
    val category: HintCategory,
    val level: HintLevel,
    val titleFa: String,
    val bodyFa: String,
    /** فقط در پلهٔ ۳: گام‌های حل مثالِ هم‌ریخت. */
    val workedExample: HintProblem? = null,
    val workedStepsFa: List<String> = emptyList(),
    /** فقط در پلهٔ ۴: تمرین مشابه با اعداد متفاوت (کودک خودش حل می‌کند). */
    val similarItem: HintProblem? = null,
)

object HanaHintLadder {

    /**
     * دستهٔ خطا از نوع خطای ErrorClassifier و ساختار سؤال.
     * @param previousCategory دستهٔ خطای قبلی کودک در همین مهارت/جلسه؛ تکرار همان دسته = REPEATED.
     * @param clearedDuringAttempt کودک در میانهٔ کار چرتکه را صفر کرده و جواب را از نو ساخته است.
     */
    fun categorize(
        problem: HintProblem,
        errorType: ErrorType,
        isCorrect: Boolean,
        clearedDuringAttempt: Boolean = false,
        previousCategory: HintCategory? = null,
    ): HintCategory? {
        if (isCorrect) {
            return if (!problem.isBuild && problem.startNumber > 0 && clearedDuringAttempt) {
                HintCategory.RIGHT_ANSWER_WRONG_METHOD
            } else {
                null
            }
        }
        val base = when (errorType) {
            ErrorType.E_COUNT -> HintCategory.COUNTING
            ErrorType.E_REP -> HintCategory.UPPER_LOWER
            ErrorType.E_PLACE -> HintCategory.PLACE_VALUE
            ErrorType.E_OP -> HintCategory.OPERATION
            ErrorType.E_TRANS, ErrorType.E_CARELESS, ErrorType.E_HELP, ErrorType.NONE -> structuralCategory(problem)
        }
        return if (previousCategory != null && previousCategory == base) HintCategory.REPEATED else base
    }

    /** دستهٔ ساختاری سؤال: کدام راهبرد لازم است (انتقال، قرض، دوست کوچک ۵ یا ساختن). */
    fun structuralCategory(problem: HintProblem): HintCategory {
        if (problem.isBuild) {
            return when {
                problem.operand >= 10 -> HintCategory.PLACE_VALUE
                problem.operand >= 5 -> HintCategory.UPPER_LOWER
                else -> HintCategory.COUNTING
            }
        }
        val sig = problem.strategySignature()
        return when {
            sig.contains(StrategyType.COMPLEMENT_OF_TEN) && problem.operationSymbol == "-" -> HintCategory.BORROW
            sig.contains(StrategyType.COMPLEMENT_OF_TEN) -> HintCategory.CARRY
            sig.contains(StrategyType.COMPLEMENT_OF_FIVE) -> HintCategory.FIVE_FRIEND
            else -> HintCategory.COUNTING
        }
    }

    /** پلهٔ بعدی نردبان: تعداد کمک‌های قبلی همین تمرین (درخواست راهنما + پاسخ نادرست) تعیین می‌کند. */
    fun levelFor(helpCount: Int): HintLevel = when {
        helpCount <= 0 -> HintLevel.SHORT
        helpCount == 1 -> HintLevel.DETAILED
        helpCount == 2 -> HintLevel.WORKED_EXAMPLE
        else -> HintLevel.SIMILAR_ITEM
    }

    fun hint(problem: HintProblem, category: HintCategory, level: HintLevel, seed: Int = 0): HanaHint {
        val title = "راهنمای هانا — گام ${fa(level.number.toLong())} از ۴: ${category.titleFa}"
        return when (level) {
            HintLevel.SHORT -> HanaHint(category, level, title, withoutAnswer(shortText(category, problem), problem))
            HintLevel.DETAILED -> HanaHint(category, level, title, withoutAnswer(detailedText(category, problem), problem))
            HintLevel.WORKED_EXAMPLE -> {
                // هرگز خود سؤال کودک به‌عنوان «مثال» حل نمی‌شود (آن یعنی لو دادن جواب).
                val sibling = similarProblem(problem, seed)
                if (sibling == null) {
                    HanaHint(category, level, title, withoutAnswer(detailedText(category, problem), problem))
                } else {
                    HanaHint(
                        category, level, title,
                        "بیا یک مثال شبیه را با هم حل کنیم: ${sibling.promptFa()} بعد خودت سؤال خودت را حل کن.",
                        workedExample = sibling,
                        workedStepsFa = workedSteps(sibling),
                    )
                }
            }
            HintLevel.SIMILAR_ITEM -> {
                val worked = similarProblem(problem, seed)
                val item = similarProblem(problem, seed + 1, exclude = setOfNotNull(worked)) ?: worked
                HanaHint(
                    category, level, title,
                    if (item != null) {
                        "حالا یک تمرین شبیه با عددهای دیگر: ${item.promptFa()} اگر این را حل کنی، سؤال خودت هم آسان می‌شود."
                    } else {
                        "یک بار دیگر آرام و ستون‌به‌ستون امتحان کن؛ من کنارت هستم."
                    },
                    similarItem = item,
                )
            }
        }
    }

    /**
     * تضمین «پاسخ در پلهٔ ۱ و ۲ لو نمی‌رود»: اگر متن قاعده به‌طور اتفاقی همان عدد جواب را داشته باشد
     * (مثلاً «مهرهٔ بالایی ۵ می‌ارزد» وقتی جواب ۵ است)، نسخهٔ بی‌عدد همان راهنما جایگزین می‌شود.
     */
    fun containsAnswer(text: String, problem: HintProblem): Boolean =
        Regex("(?<![۰-۹0-9])${fa(problem.expected)}(?![۰-۹0-9])").containsMatchIn(text)

    private fun withoutAnswer(text: String, problem: HintProblem): String =
        if (!containsAnswer(text, problem)) text else NUMBER_FREE_HINT

    private const val NUMBER_FREE_HINT =
        "به ستون‌ها از راست نگاه کن: مهرهٔ بالایی ارزش بیشتری از هر مهرهٔ پایینی دارد. اول بگو کدام مهره‌ها لازم‌اند، بعد آن‌ها را آرام به خط وسط ببر."

    /** گام‌های حل یک سؤال از موتور چرتکه (برای ساختن: ستون‌به‌ستون). */
    fun workedSteps(problem: HintProblem): List<String> {
        if (problem.isBuild) {
            val state = AbacusState.fromNumber(problem.operand)
            return state.rods.withIndex().reversed().filter { it.value.digitValue > 0 }.map { (i, rod) ->
                val parts = buildList {
                    if (rod.heavenActive) add("مهرهٔ بالایی (۵) را پایین بیاور")
                    if (rod.activeEarthCount > 0) add("${fa(rod.activeEarthCount.toLong())} مهرهٔ پایینی را بالا ببر")
                }
                "در ستون ${placeFa(i)}: ${parts.joinToString(" و ")} (${fa(rod.digitValue.toLong())})."
            } + "حالا چرتکه عدد ${fa(problem.operand)} را نشان می‌دهد."
        }
        val steps = runCatching {
            AbacusEngine.explainOperationSteps(
                AbacusState.fromNumber(problem.startNumber), problem.operand, problem.operationSymbol != "-",
            ).map { it.explanationFa }
        }.getOrDefault(emptyList())
        return steps + "جواب ${fa(problem.expected)} است."
    }

    /**
     * سؤال هم‌ریخت: همان عملگر، همان امضای راهبرد، همان تعداد رقم عملوند، اعداد متفاوت.
     * جست‌وجوی قطعی (بدون تصادف) با نقطهٔ شروع وابسته به seed؛ نتیجه با موتور بازتأیید می‌شود.
     */
    fun similarProblem(problem: HintProblem, seed: Int, exclude: Set<HintProblem> = emptySet()): HintProblem? {
        val candidates = mutableListOf<HintProblem>()
        if (problem.isBuild) {
            val target = problem.operand
            val digits = target.toString().length
            val range = if (digits == 1) 1L..9L else (Math.pow(10.0, digits - 1.0).toLong())..(Math.pow(10.0, digits.toDouble()).toLong() - 1)
            val wantHeaven = AbacusState.fromNumber(target).rods.any { it.heavenActive }
            for (n in range) {
                if (n == target) continue
                if (AbacusState.fromNumber(n).rods.any { it.heavenActive } != wantHeaven) continue
                candidates += HintProblem(0, n, problem.operationSymbol)
            }
        } else {
            val sig = problem.strategySignature()
            val startRange = digitRange(problem.startNumber, allowZero = true)
            val opRange = digitRange(problem.operand, allowZero = false)
            var examined = 0
            outer@ for (s in startRange) for (o in opRange) {
                if (candidates.size >= MAX_CANDIDATES || examined >= MAX_EXAMINED) break@outer
                if (s == problem.startNumber && o == problem.operand) continue
                val p = HintProblem(s, o, problem.operationSymbol)
                if (p.expected < 0 || p.expected > 99_999) continue
                examined++
                if (p.strategySignature() == sig) candidates += p
            }
        }
        val pool = candidates.filter { it !in exclude }
        if (pool.isEmpty()) return null
        val start = Math.floorMod(seed * 7919 + 13, pool.size)
        return pool[start]
    }

    /** همان تعداد رقم (برای ۱ رقمی: ۰ یا ۱ تا ۹). */
    private fun digitRange(n: Long, allowZero: Boolean): LongRange {
        val d = n.coerceAtLeast(0).toString().length
        if (d == 1) return (if (allowZero) 0L else 1L)..9L
        var lo = 1L
        repeat(d - 1) { lo *= 10 }
        return lo..(lo * 10 - 1)
    }

    private const val MAX_CANDIDATES = 400
    private const val MAX_EXAMINED = 20_000

    private fun shortText(c: HintCategory, p: HintProblem): String = when (c) {
        HintCategory.COUNTING -> "خیلی نزدیکی! مهره‌های پایینیِ هر ستون را یکی‌یکی دوباره بشمار."
        HintCategory.UPPER_LOWER -> "یادت باشد مهرهٔ بالایی ۵ می‌ارزد و هر مهرهٔ پایینی ۱. کدام را لازم داری؟"
        HintCategory.PLACE_VALUE -> "ستون سمت راست یکان است و ستون کنارش در سمت چپ، دهگان. هر رقم را در ستون خودش بگذار."
        HintCategory.CARRY -> "در ستون یکان جا نداریم؛ وقتی یکان پر می‌شود، یکی به دهگان می‌رود."
        HintCategory.BORROW -> "در ستون یکان مهرهٔ کافی نداریم؛ می‌توانیم از دهگان یکی قرض بگیریم."
        HintCategory.FIVE_FRIEND -> "مهرهٔ پایینیِ کافی نیست؟ از مهرهٔ ۵ و دوست کوچکش کمک بگیر."
        HintCategory.OPERATION -> if (p.operationSymbol == "+") "علامت را ببین: باید اضافه کنیم، نه کم." else "علامت را ببین: باید کم کنیم، نه اضافه."
        HintCategory.RIGHT_ANSWER_WRONG_METHOD -> "جوابت درست است! این بار بدون پاک کردن چرتکه، از همان عدد شروع کن و فقط عدد دوم را حرکت بده."
        HintCategory.REPEATED -> "این اشتباه دوباره پیش آمد؛ اشکالی ندارد. بیا آهسته‌تر و یک ستون در هر بار پیش برویم."
        HintCategory.GENERAL -> "یک بار دیگر با آرامش مهره‌ها را نگاه کن."
    }

    private fun detailedText(c: HintCategory, p: HintProblem): String {
        val ones = (p.operand % 10)
        val numeric = !p.isBuild && ones in 1L..9L
        if (!numeric && c in setOf(HintCategory.CARRY, HintCategory.BORROW, HintCategory.FIVE_FRIEND)) {
            return "ستون یکان را جدا نگاه کن: اگر مهرهٔ کافی نیست، از مهرهٔ ۵ یا از ستون دهگان کمک بگیر و بعد بقیه را درست کن."
        }
        if (c == HintCategory.FIVE_FRIEND && ones >= 5L) {
            return "عدد دوم را به ۵ و باقی‌مانده‌اش بشکن: اول مهرهٔ ۵ را حرکت بده، بعد بقیه را با مهره‌های پایینی درست کن."
        }
        return when (c) {
            HintCategory.COUNTING -> "اول مهرهٔ بالایی را نگاه کن (۵ یا ۰)، بعد مهره‌های پایینیِ چسبیده به خط وسط را بشمار و با هم جمع کن."
            HintCategory.UPPER_LOWER -> "برای عددهای ۵ تا ۹ مهرهٔ بالایی را پایین می‌آوریم و بقیه را با مهره‌های پایینی می‌سازیم؛ برای ۱ تا ۴ فقط مهره‌های پایینی."
            HintCategory.PLACE_VALUE -> "عدد را رقم‌به‌رقم بخوان: رقم سمت راست در ستون یکان و رقم کنارش در ستون دهگان می‌نشیند."
            HintCategory.CARRY -> "در ستون یکان ${fa(10 - ones)} تا کم کن (دوست بزرگِ ${fa(ones)} عدد ${fa(10 - ones)} است) و در ستون دهگان یک مهرهٔ پایینی بالا ببر."
            HintCategory.BORROW -> "یک مهره از ستون دهگان بردار (یعنی ۱۰ تا کم کردی) و چون دوست بزرگِ ${fa(ones)} عدد ${fa(10 - ones)} است، ${fa(10 - ones)} تا به ستون یکان اضافه کن."
            HintCategory.FIVE_FRIEND -> if (p.operationSymbol == "-") {
                "مهرهٔ ۵ را بالا ببر (۵ تا کم شد) و دوست کوچکِ ${fa(ones)}، یعنی ${fa(5 - ones)}، را با مهره‌های پایینی اضافه کن."
            } else {
                "مهرهٔ ۵ را پایین بیاور (۵ تا اضافه شد) و دوست کوچکِ ${fa(ones)}، یعنی ${fa(5 - ones)}، را از مهره‌های پایینی کم کن."
            }
            HintCategory.OPERATION -> "اول عدد اول را روی چرتکه ببین، بعد عدد دوم را ${if (p.operationSymbol == "+") "اضافه" else "کم"} کن؛ جواب باید ${if (p.operationSymbol == "+") "بزرگ‌تر" else "کوچک‌تر"} از عدد اول باشد."
            HintCategory.RIGHT_ANSWER_WRONG_METHOD -> "روش چرتکه این است که عدد اول روی چرتکه بماند و فقط عدد دوم با حرکت مهره‌ها اضافه یا کم شود؛ این‌طوری در عددهای بزرگ هم سریع می‌شوی."
            HintCategory.REPEATED -> "چند بار به همین شکل اشتباه شد. اول فقط ستون یکان را درست کن و «بررسی» نزن؛ بعد سراغ ستون دهگان برو."
            HintCategory.GENERAL -> "ستون‌به‌ستون از راست به چپ پیش برو و هر ستون را جدا بررسی کن."
        }
    }

    private fun placeFa(rod: Int) = when (rod) { 0 -> "یکان"; 1 -> "دهگان"; 2 -> "صدگان"; 3 -> "هزارگان"; else -> "ده‌هزارگان" }

    private const val PERSIAN = "۰۱۲۳۴۵۶۷۸۹"
    fun fa(n: Long): String = n.toString().map { if (it.isDigit()) PERSIAN[it - '0'] else it }.joinToString("")
}
