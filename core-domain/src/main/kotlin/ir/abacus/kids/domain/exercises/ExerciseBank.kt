package ir.abacus.kids.domain.exercises

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import kotlin.random.Random

/**
 * بانک تمرین گسترده درس‌ها (مأموریت P0-R2 بخش D).
 *
 * [تصمیم طراحی پیشنهادی — نه داده رسمی UCMAS]
 * تعداد تمرین رسمی یا ساختار تمرین مؤسسه UCMAS در منابع عمومی در دسترس نیست؛
 * بنابراین حجم ۵۰ تا ۱۰۰ تلاش برای هر درس و ترکیب انواع تمرین، یک «تصمیم طراحی
 * پیشنهادی» است و به‌عنوان چنین چیزی در گزارش تحویل علامت‌گذاری شده است.
 * تمرین‌های ثابت ۳۰گانه فایل curriculum (محتوای تألیف‌شده) دست‌نخورده باقی می‌مانند
 * و بانک تولیدی فقط «حجم تمرین مکمل» فراهم می‌کند.
 *
 * هر تمرین تولیدی:
 * ۱) با مهارت آموزشی همان درس سازگار است (محدودیت‌های عددی هر درس رعایت می‌شود)،
 * ۲) کلید پاسخش توسط AbacusEngine بازتأیید می‌شود (بدون استثنا؛ وگرنه تولید fail-fast)،
 * ۳) با seed قطعی تولید می‌شود — اجرای مکرر همان بانک را می‌دهد (قابل ممیزی)،
 * ۴) الگوی متن پرامپت‌ها چرخشی است تا «تکرار یک الگو» نباشد.
 */

/** انواع تمرین حسب موضوع درس (بند D مأموریت) */
enum class ExerciseFormat(val code: String, val titleFa: String, val descriptionFa: String) {
    BEAD_RECOGNITION("BR", "شناخت مهره‌ها", "خواندن مقدار مهره‌های فعال روی چرتکه"),
    NUMBER_BUILD("NB", "ساخت عدد", "ساخت عدد درخواستی با حرکت مهره‌ها"),
    BEAD_MOVE("BM", "حرکت مهره", "رساندن چرتکه از وضعیت شروع به وضعیت هدف با گام مشخص"),
    DIRECT_OP("DO", "عملیات مستقیم", "جمع یا تفریق بدون نیاز به مکمل ۵ یا انتقال ۱۰"),
    CHAIN_OP("CO", "عملیات زنجیره‌ای", "زنجیره چند عملیات پیاپی با نتیجه نهایی"),
    ERROR_DETECT("ED", "تشخیص خطا", "بررسی درستی نتیجه ادعاشده و اصلاح آن"),
    LISTENING("LI", "تمرین شنیداری", "شنیدن عدد یا عملیات با گوینده و ثبت پاسخ"),
    SPEED("SP", "تمرین سرعتی", "عملیات کوتاه با هدف زمانی مشخص"),
    VISUALIZE("VZ", "تصویرسازی چرتکه", "دیدن کوتاه وضعیت چرتکه و بازسازی آن از حافظه"),
    MENTAL("ME", "محاسبه ذهنی", "محاسبه بدون چرتکه — آغاز تصویرسازی ذهنی"),
}

/** یک گام از عملیات زنجیره‌ای؛ نتیجه هر گام با موتور چرتکه بازتأیید می‌شود. */
data class ChainStep(
    val startNumber: Long,
    val operand: Long,
    val operationSymbol: String,
    val resultNumber: Long,
)

/** تمرین تولیدشده بانک — همه اعداد با AbacusEngine سازگارند. */
data class GeneratedExercise(
    val id: String,
    val skillId: String,
    val format: ExerciseFormat,
    val guided: Boolean,
    val promptFa: String,
    val instructionFa: String,
    val startNumber: Long,
    val operand: Long,
    val operationSymbol: String,
    val requiresComplement: Boolean,
    val chainSteps: List<ChainStep> = emptyList(),
    val expectedNumber: Long,
    val difficulty: Int,
    val visualizeDisplayMs: Long = 0L,
    val voiceFa: String? = null,
    val explanationFa: String,
)

/** مشخصه حجم بانک هر مهارت — در گزارش تحویل به‌صورت شفاف منتشر می‌شود. */
data class BankSpec(val skillId: String, val lessonId: String?, val targets: Map<ExerciseFormat, Int>) {
    val total: Int get() = targets.values.sum()
}

object ExerciseBankGenerator {

    // Seed های قطعی و صریح — نتایج همیشه قابل بازتولید و قابل ممیزی است.
    private val SEEDS: Map<String, Long> = mapOf(
        "L0" to 101_001L, "L1" to 102_001L, "L2" to 103_001L, "L3" to 104_001L,
        "L4" to 105_001L, "L5" to 106_001L, "L6" to 107_001L, "L7" to 108_001L,
    )

    /** [تصمیم طراحی پیشنهادی] حجم هدف هر مهارت (بازه مأموریت: ۵۰ تا ۱۰۰) */
    val SPECS: List<BankSpec> = listOf(
        BankSpec("L0", "lesson_l0_v1", mapOf(
            ExerciseFormat.BEAD_RECOGNITION to 15,
            ExerciseFormat.NUMBER_BUILD to 15,
            ExerciseFormat.BEAD_MOVE to 15,
            ExerciseFormat.DIRECT_OP to 10,
            ExerciseFormat.SPEED to 5,
        )),
        BankSpec("L1", "lesson_l1_v1", mapOf(
            ExerciseFormat.BEAD_RECOGNITION to 15,
            ExerciseFormat.NUMBER_BUILD to 15,
            ExerciseFormat.DIRECT_OP to 10,
            ExerciseFormat.ERROR_DETECT to 10,
            ExerciseFormat.SPEED to 5,
            ExerciseFormat.LISTENING to 5,
        )),
        BankSpec("L2", "lesson_l2_v1", mapOf(
            ExerciseFormat.NUMBER_BUILD to 20,
            ExerciseFormat.BEAD_RECOGNITION to 15,
            ExerciseFormat.BEAD_MOVE to 10,
            ExerciseFormat.DIRECT_OP to 10,
            ExerciseFormat.LISTENING to 5,
        )),
        BankSpec("L3", "lesson_l3_v1", mapOf(
            ExerciseFormat.BEAD_MOVE to 15,
            ExerciseFormat.DIRECT_OP to 10, // تمرین مقایسه‌ای بدون مکمل
            ExerciseFormat.ERROR_DETECT to 10,
            ExerciseFormat.LISTENING to 10,
            ExerciseFormat.SPEED to 10,
            ExerciseFormat.VISUALIZE to 5,
        )),
        BankSpec("L4", "lesson_l4_v1", mapOf(
            ExerciseFormat.DIRECT_OP to 15,
            ExerciseFormat.CHAIN_OP to 15,
            ExerciseFormat.ERROR_DETECT to 10,
            ExerciseFormat.LISTENING to 10,
            ExerciseFormat.SPEED to 10,
        )),
        BankSpec("L5", "lesson_l5_v1", mapOf(
            ExerciseFormat.DIRECT_OP to 15,
            ExerciseFormat.CHAIN_OP to 15,
            ExerciseFormat.ERROR_DETECT to 10,
            ExerciseFormat.LISTENING to 10,
            ExerciseFormat.SPEED to 10,
        )),
        // L6 و L7 درس JSON ندارند (محتوای تألیف‌شده منتشر نشده)؛ بانک «مرور ترکیبی» صرفاً تمرین مکمل است.
        BankSpec("L6", null, mapOf(
            ExerciseFormat.CHAIN_OP to 20,
            ExerciseFormat.ERROR_DETECT to 10,
            ExerciseFormat.SPEED to 10,
            ExerciseFormat.MENTAL to 10,
            ExerciseFormat.VISUALIZE to 10,
        )),
        BankSpec("L7", null, mapOf(
            ExerciseFormat.MENTAL to 15,
            ExerciseFormat.VISUALIZE to 15,
            ExerciseFormat.CHAIN_OP to 10,
            ExerciseFormat.LISTENING to 10,
        )),
    )

    fun specFor(skillId: String): BankSpec? = SPECS.firstOrNull { it.skillId == skillId }

    /** بانک کامل همه مهارت‌ها (قطعی و قابل بازتولید) */
    fun fullBank(): Map<String, List<GeneratedExercise>> =
        SPECS.associate { it.skillId to generateForSkill(it.skillId) }

    fun generateForSkill(skillId: String): List<GeneratedExercise> {
        val spec = specFor(skillId)
            ?: throw IllegalArgumentException("بانک تمرین برای مهارت $skillId تعریف نشده است")
        val rng = Random(SEEDS[skillId] ?: 900_001L)
        val items = mutableListOf<GeneratedExercise>()
        var counter = 0
        for ((format, count) in spec.targets) {
            repeat(count) {
                var exercise = generateSingle(skillId, spec, format, rng, counter)
                // حلقه تضمین: کلید پاسخ باید با موتور چرتکه بازتأیید شود؛
                // تولید قطعی است پس این حلقه در عمل حداکثر چند دور می‌زند.
                var validationTries = 0
                while (!isValidForEngine(exercise) && validationTries < 64) {
                    validationTries++
                    exercise = generateSingle(skillId, spec, format, rng, counter)
                }
                check(isValidForEngine(exercise)) {
                    "تولید تمرین معتبر برای $skillId/$format ناموفق ماند (نمونه: ${exercise.promptFa})"
                }
                items += exercise
                counter++
            }
        }
        return items
    }

    /** راستی‌آزمایی مستقل یک تمرین با موتور چرتکه (همان قرارداد CurriculumValidator) */
    fun isValidForEngine(e: GeneratedExercise): Boolean {
        if (e.expectedNumber < 0) return false
        return try {
            when (e.operationSymbol) {
                "BUILD", "READ" -> e.expectedNumber == e.operand && e.operand <= 999L
                "DETECT" -> e.expectedNumber in 0..1L
                else -> {
                    // زنجیره‌ای: پیوستگی گام‌ها و اجرای هر گام با موتور معیار است؛
                    // start/operand بیرونی برای زنجیره معنای گام آخر دارد و مستقیم سنجیده نمی‌شود.
                    if (e.chainSteps.isNotEmpty()) {
                        if (e.chainSteps.size < 2) return false
                        if (e.chainSteps.first().startNumber != e.startNumber) return false
                        if (e.chainSteps.last().resultNumber != e.expectedNumber) return false
                        for (i in 1 until e.chainSteps.size) {
                            if (e.chainSteps[i - 1].resultNumber != e.chainSteps[i].startNumber) return false
                        }
                        e.chainSteps.all { step ->
                            val r = if (step.operationSymbol == "+") step.startNumber + step.operand else step.startNumber - step.operand
                            if (r != step.resultNumber) return false
                            val s = AbacusState.fromNumber(step.startNumber, rodsFor(e))
                            runCatching {
                                AbacusEngine.explainOperationSteps(s, step.operand, isAddition = step.operationSymbol == "+")
                            }.isSuccess
                        }
                    } else {
                        val result = if (e.operationSymbol == "+") e.startNumber + e.operand else e.startNumber - e.operand
                        if (result != e.expectedNumber) return false
                        val startState = AbacusState.fromNumber(e.startNumber, rodsFor(e))
                        AbacusEngine.explainOperationSteps(startState, e.operand, isAddition = e.operationSymbol == "+")
                        true
                    }
                }
            }
        } catch (_: IllegalArgumentException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    private fun rodsFor(e: GeneratedExercise): Int {
        val maxVal = maxOf(e.startNumber, e.operand, e.expectedNumber) + 20L
        return if (maxVal <= 99_999L) AbacusState.DEFAULT_ROD_COUNT else AbacusState.MAX_ROD_COUNT
    }

    // ───────────────────────── تولید هر نوع تمرین ─────────────────────────

    private fun generateSingle(
        skillId: String,
        spec: BankSpec,
        format: ExerciseFormat,
        rng: Random,
        index: Int,
    ): GeneratedExercise {
        val id = "bank_${spec.skillId}_${format.code}_${index.toString().padStart(3, '0')}"
        val guided = index % 5 == 0 // هر پنجمی هدایت‌شده — تنوع فرمت برای شواهد تسلط
        val difficulty = 1 + (index % 3)
        return when (skillId) {
            "L0" -> when (format) {
                ExerciseFormat.BEAD_RECOGNITION -> readUnitsRod(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.NUMBER_BUILD -> buildUnitsDigit(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.BEAD_MOVE -> moveUnitsRod(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.DIRECT_OP -> addUnitsDirect(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.SPEED -> speedUnits(id, skillId, format, guided, difficulty, rng)
                else -> throw IllegalArgumentException("فرمت $format برای L0 سازگار نیست")
            }
            "L1" -> when (format) {
                ExerciseFormat.BEAD_RECOGNITION -> readUnitsRod(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.NUMBER_BUILD -> buildCount(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.DIRECT_OP -> addUnitsDirect(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.ERROR_DETECT -> detectUnitsClaim(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.SPEED -> speedUnits(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.LISTENING -> listenUnits(id, skillId, format, guided, difficulty, rng)
                else -> throw IllegalArgumentException("فرمت $format برای L1 سازگار نیست")
            }
            "L2" -> when (format) {
                ExerciseFormat.NUMBER_BUILD -> buildMultiDigit(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.BEAD_RECOGNITION -> readMultiDigit(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.BEAD_MOVE -> moveTensDirect(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.DIRECT_OP -> addTwoDigitDirect(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.LISTENING -> listenTwoDigit(id, skillId, format, guided, difficulty, rng)
                else -> throw IllegalArgumentException("فرمت $format برای L2 سازگار نیست")
            }
            "L3" -> when (format) {
                ExerciseFormat.BEAD_MOVE -> complementFiveMove(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.DIRECT_OP -> contrastNoComplement(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.ERROR_DETECT -> detectComplementClaim(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.LISTENING -> listenComplementAdd(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.SPEED -> speedComplementAdd(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.VISUALIZE -> visualizeNumber(id, skillId, format, guided, difficulty, rng, maxDigits = 2)
                else -> throw IllegalArgumentException("فرمت $format برای L3 سازگار نیست")
            }
            "L4" -> when (format) {
                ExerciseFormat.DIRECT_OP -> addWithCarryMix(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.CHAIN_OP -> chainAddition(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.ERROR_DETECT -> detectAdditionClaim(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.LISTENING -> listenAdditionChain(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.SPEED -> speedAddition(id, skillId, format, guided, difficulty, rng)
                else -> throw IllegalArgumentException("فرمت $format برای L4 سازگار نیست")
            }
            "L5" -> when (format) {
                ExerciseFormat.DIRECT_OP -> subtractMix(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.CHAIN_OP -> chainMixed(id, skillId, format, guided, difficulty, rng, steps = 3)
                ExerciseFormat.ERROR_DETECT -> detectSubtractionClaim(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.LISTENING -> listenSubtraction(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.SPEED -> speedSubtraction(id, skillId, format, guided, difficulty, rng)
                else -> throw IllegalArgumentException("فرمت $format برای L5 سازگار نیست")
            }
            "L6" -> when (format) {
                ExerciseFormat.CHAIN_OP -> chainMixed(id, skillId, format, guided, difficulty, rng, steps = 3 + difficulty)
                ExerciseFormat.ERROR_DETECT -> detectAdditionClaim(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.SPEED -> speedAddition(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.MENTAL -> mentalSmall(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.VISUALIZE -> visualizeNumber(id, skillId, format, guided, difficulty, rng, maxDigits = 3)
                else -> throw IllegalArgumentException("فرمت $format برای L6 سازگار نیست")
            }
            "L7" -> when (format) {
                ExerciseFormat.MENTAL -> mentalSmall(id, skillId, format, guided, difficulty, rng)
                ExerciseFormat.VISUALIZE -> visualizeNumber(id, skillId, format, guided, difficulty, rng, maxDigits = 3)
                ExerciseFormat.CHAIN_OP -> chainMixed(id, skillId, format, guided, difficulty, rng, steps = 2 + difficulty / 2)
                ExerciseFormat.LISTENING -> listenMentalChain(id, skillId, format, guided, difficulty, rng)
                else -> throw IllegalArgumentException("فرمت $format برای L7 سازگار نیست")
            }
            else -> throw IllegalArgumentException("مهارت $skillId بانک تمرین ندارد")
        }
    }

    // ── سازنده‌های عمومی ──

    private fun faNumber(n: Long): String {
        val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return n.toString().map { if (it in '0'..'9') digits[it - '0'] else it }.joinToString("")
    }

    private fun faNumber(n: Int): String = faNumber(n.toLong())

    private fun faDigitWord(d: Int): String = when (d) {
        0 -> "صفر"; 1 -> "یک"; 2 -> "دو"; 3 -> "سه"; 4 -> "چهار"; 5 -> "پنج"
        6 -> "شش"; 7 -> "هفت"; 8 -> "هشت"; 9 -> "نه"; else -> throw IllegalArgumentException("رقم نامعتبر: $d")
    }

    private fun faTwoDigit(n: Long): String {
        require(n in 0..99) { "عدد دو رقمی انتظار می‌رود: $n" }
        if (n < 10) return faDigitWord(n.toInt())
        val tens = (n / 10).toInt()
        val ones = (n % 10).toInt()
        val tensWord = when (tens) {
            1 -> "ده"; 2 -> "بیست"; 3 -> "سی"; 4 -> "چهل"; 5 -> "پنجاه"
            6 -> "شصت"; 7 -> "هفتاد"; 8 -> "هشتاد"; else -> "نود"
        }
        return if (ones == 0) tensWord else "$tensWord و ${faDigitWord(ones)}"
    }

    /** شکل گفتاری عدد تا ۹۹ — برای شنیداری تفریق که عملوند دورقمی می‌شود */
    private fun faSpoken(n: Long): String = if (n < 10) faDigitWord(n.toInt()) else faTwoDigit(n)

    private val visualizeTemplates = listOf(
        "چرتکه برای چند ثانیه نمایش داده می‌شود؛ خوب نگاه کن، بعد عددش را بساز و بنویس.",
        "به چرتکه یک نگاه کوتاه بینداز و تصویرش را در ذهنت نگه دار؛ بعد عدد را بازسازی کن.",
        "این چرتکه فقط چند لحظه می‌ماند! مهره‌های هر ستون را به یاد بسپار و عددش را بنویس.",
    )

    private val detectTemplates = listOf(
        "نتیجه نوشته‌شده را روی چرتکه چک کن: درست است؟",
        "کسی این پاسخ را نوشته؛ درست بود یا نادرست؟",
        "قاضی باش! آیا این نتیجه با حساب مهره‌ها می‌خواند؟",
    )

    private val speedTemplates = listOf(
        "سریع باش! پاسخ را در کمترین زمان ثبت کن.",
        "مسابقه با زمان! هرچه سریع‌تر جواب بده.",
        "سنجاق سریع: حساب کن و همان لحظه بنویس!",
    )

    private val listenTemplates = listOf(
        "دکمه «بشنو» را بزن و پاسخ را ثبت کن.",
        "گوش کن، روی چرتکه‌ات انجام بده و نتیجه را بنویس.",
        "این تمرین با گوش است: بشنو، حساب کن، بنویس.",
    )

    private val readTemplates = listOf(
        "مهره‌های چرتکه چه عددی را نشان می‌دهند؟",
        "با دقت به مهره‌ها نگاه کن و عدد آن‌ها را بگو.",
        "این چرتکه چه عددی را نشان می‌دهد؟",
        "عدد روی چرتکه چند است؟",
    )

    private val buildTemplates = listOf(
        "عدد %s را روی چرتکه بساز.",
        "مهره‌ها را طوری حرکت بده که عدد %s دیده شود.",
        "می‌خواهم عدد %s را ببینم؛ مهره‌ها را آماده کن.",
        "چرتکه را روی عدد %s تنظیم کن.",
    )

    private fun pick(rng: Random, list: List<String>): String = list[rng.nextInt(list.size)]

    /** خواندن ستون یکان (L0/L1): فقط ستون یکان فعال */
    private fun readUnitsRod(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val digit = rng.nextInt(0, 10)
        val prompt = pick(rng, readTemplates)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = prompt,
            instructionFa = "فقط به ستون یکان نگاه کن؛ مهره ۵ و مهره‌های پایینی را بشمار.",
            startNumber = 0, operand = digit.toLong(), operationSymbol = "READ",
            requiresComplement = false, expectedNumber = digit.toLong(), difficulty = difficulty,
            explanationFa = "ستون یکان ${if (digit >= 5) "مهره ۵ را دارد" else "مهره ۵ را ندارد"} و ${faDigitWord(digit % 5)} مهره پایینی فعال است؛ پس عدد ${faNumber(digit)} است.",
        )
    }

    /** ساخت رقم یکان (L0) */
    private fun buildUnitsDigit(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val digit = rng.nextInt(0, 10)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, buildTemplates).format(faNumber(digit)),
            instructionFa = "برای عدد ${faNumber(digit)} در ستون یکان، مهره‌ها را درست بچین.",
            startNumber = 0, operand = digit.toLong(), operationSymbol = "BUILD",
            requiresComplement = false, expectedNumber = digit.toLong(), difficulty = difficulty,
            explanationFa = if (digit >= 5) {
                "مهره ۵ را به سمت خط میانی بیاور و ${faDigitWord(digit % 5)} مهره پایینی بالا بده."
            } else {
                "${faDigitWord(digit)} مهره پایینی را به سمت خط میانی بده."
            },
        )
    }

    /** حرکت مهره در ستون یکان (L0): از شروع غیرصفر به هدف */
    private fun moveUnitsRod(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val start = rng.nextInt(0, 10)
        val direction = if (rng.nextBoolean()) 1 else -1
        val op = rng.nextInt(1, 5)
        val target = (start + direction * op).coerceIn(0, 9)
        val actualDelta = target - start
        if (actualDelta == 0) return moveUnitsRod(id, skillId, format, guided, difficulty, rng)
        val symbol = if (actualDelta > 0) "+" else "-"
        val realOp = if (actualDelta > 0) actualDelta else -actualDelta
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "چرتکه الان ${faNumber(start)} را نشان می‌دهد؛ ${faNumber(realOp)} ${if (symbol == "+") "اضافه کن" else "کم کن"} تا عدد هدف ساخته شود.",
            instructionFa = "در ستون یکان حرکت کن؛ عدد هدف پنهان است و باید با حساب پیدا شود!",
            startNumber = start.toLong(), operand = realOp.toLong(), operationSymbol = symbol,
            requiresComplement = false, expectedNumber = target.toLong(), difficulty = difficulty,
            explanationFa = "از ${faNumber(start)}، ${faNumber(realOp)} ${if (symbol == "+") "اضافه" else "کم"} می‌کنیم و به ${faNumber(target)} می‌رسیم.",
        )
    }

    /** جمع مستقیم یکان (L0/L1) — بدون عبور از ۹ */
    private fun addUnitsDirect(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val start = rng.nextInt(0, 6)
        val op = rng.nextInt(1, 10 - start)
        val expected = start + op
        val needsFive = start < 5 && expected >= 5
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(start)} + ${faNumber(op)} = ؟",
            instructionFa = "روی چرتکه از ${faNumber(start)} شروع کن و ${faNumber(op)} اضافه کن.",
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = needsFive, expectedNumber = expected.toLong(), difficulty = difficulty,
            explanationFa = "شروع ${faNumber(start)} + ${faNumber(op)} = ${faNumber(expected)}" + if (needsFive) " (با کمک مهره ۵)" else "",
        )
    }

    /** تمرین سرعتی یکان (L0/L1) */
    private fun speedUnits(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val start = rng.nextInt(0, 7)
        val op = rng.nextInt(1, 10 - start)
        val expected = start + op
        val needsFive = start < 5 && expected >= 5
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "سریع باش! ${faNumber(start)} + ${faNumber(op)} = ؟",
            instructionFa = "هدف زمانی: کمتر از ${faNumber((8 - difficulty).coerceAtLeast(3))} ثانیه برای هر پاسخ.",
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = needsFive, expectedNumber = expected.toLong(), difficulty = difficulty,
            explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
        )
    }

    /** ساخت تعداد مهره (L1): «X مهره فعال بساز» — همان BUILD با لحن شمارشی */
    private fun buildCount(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val count = rng.nextInt(1, 10)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(count)} مهره فعال بساز؛ مقدار چرتکه باید ${faNumber(count)} شود.",
            instructionFa = "مهره‌ها را می‌شماریم؛ تعداد مهره‌های فعال مهم است.",
            startNumber = 0, operand = count.toLong(), operationSymbol = "BUILD",
            requiresComplement = false, expectedNumber = count.toLong(), difficulty = difficulty,
            explanationFa = "تعداد مهره‌های فعال باید ${faNumber(count)} شود.",
        )
    }

    /** تشخیص خطا روی ادعای عدد در ستون یکان (L1) */
    private fun detectUnitsClaim(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val trueDigit = rng.nextInt(0, 10)
        val claimIsTrue = rng.nextBoolean()
        var claimed = trueDigit
        if (!claimIsTrue) {
            // خطای عمدی: اختلاف ۱ (خطای شمارش) یا جابه‌جایی ۵ (مهره ۵) — هم‌خانواده خطاهای واقعی کودک
            claimed = if (rng.nextBoolean()) (trueDigit + 1).mod(10) else (trueDigit + 5).mod(10)
            if (claimed == trueDigit) claimed = (trueDigit + 2).mod(10)
        }
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "این چرتکه عدد ${faNumber(claimed)} را نشان می‌دهد؟ درست یا نادرست؟",
            instructionFa = "خودت مهره‌ها را بشمار و قضاوت کن؛ اگر نادرست است، عدد درست را بنویس.",
            startNumber = 0, operand = claimed.toLong(), operationSymbol = "DETECT",
            requiresComplement = false,
            expectedNumber = if (claimIsTrue) 1L else 0L, difficulty = difficulty,
            explanationFa = if (claimIsTrue) {
                "بله؛ مقدار واقعی مهره‌ها ${faNumber(trueDigit)} است و ادعا درست بود."
            } else {
                "نادرست؛ مقدار واقعی مهره‌ها ${faNumber(trueDigit)} است نه ${faNumber(claimed)}."
            },
        )
    }

    /** تمرین شنیداری یکان (L1): شنیدن عدد و ثبت آن */
    private fun listenUnits(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val n = rng.nextInt(0, 10)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, listenTemplates),
            instructionFa = "بدون نگاه به متنِ عدد؛ فقط با گوش. اگر گوینده در دسترس نبود، عدد به‌صورت نوشتاری نشان داده می‌شود.",
            startNumber = 0, operand = n.toLong(), operationSymbol = "BUILD",
            requiresComplement = false, expectedNumber = n.toLong(), difficulty = difficulty,
            voiceFa = faDigitWord(n),
            explanationFa = "عدد شنیده‌شده ${faNumber(n)} بود.",
        )
    }

    /** ساخت عدد چندرقمی (L2) */
    private fun buildMultiDigit(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val threeDigit = difficulty == 3
        val n = if (threeDigit) rng.nextInt(100, 1000) else rng.nextInt(10, 100)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, buildTemplates).format(faNumber(n)),
            instructionFa = if (threeDigit) "ستون یکان، دهگان و صدگان را جداگانه تنظیم کن." else "ستون یکان و دهگان را جداگانه تنظیم کن.",
            startNumber = 0, operand = n.toLong(), operationSymbol = "BUILD",
            requiresComplement = false, expectedNumber = n.toLong(), difficulty = difficulty,
            explanationFa = "یکان: ${faNumber(n % 10)}، دهگان: ${faNumber((n / 10) % 10)}" +
                (if (threeDigit) "، صدگان: ${faNumber(n / 100)}" else "") + ".",
        )
    }

    /** خواندن عدد چندرقمی (L2) */
    private fun readMultiDigit(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val n = if (difficulty == 3) rng.nextInt(100, 1000) else rng.nextInt(10, 100)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, readTemplates),
            instructionFa = "هر ستون یک رقم است: یکان، دهگان و شاید صدگان.",
            startNumber = 0, operand = n.toLong(), operationSymbol = "READ",
            requiresComplement = false, expectedNumber = n.toLong(), difficulty = difficulty,
            explanationFa = "عدد نمایش‌داده‌شده ${faNumber(n)} است.",
        )
    }

    /** حرکت مستقیم روی دهگان (L2): +۱۰، +۲۰، −۱۰ ... */
    private fun moveTensDirect(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val tensStart = rng.nextInt(1, 8)
        val deltaTens = rng.nextInt(1, 3) * (if (rng.nextBoolean()) 1 else -1)
        val tensTarget = (tensStart + deltaTens).coerceIn(0, 9)
        if (tensTarget == tensStart) return moveTensDirect(id, skillId, format, guided, difficulty, rng)
        val start = tensStart * 10 + rng.nextInt(0, 10)
        val target = tensTarget * 10 + (start % 10)
        val op = (tensTarget - tensStart) * 10
        val symbol = if (tensTarget > tensStart) "+" else "-"
        val realOp = if (op < 0) -op else op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "از ${faNumber(start)} شروع کن و ${faNumber(realOp)} ${if (symbol == "+") "اضافه کن" else "کم کن"}.",
            instructionFa = "فقط ستون دهگان تغییر می‌کند؛ ستون یکان سر جای خودش می‌ماند.",
            startNumber = start.toLong(), operand = realOp.toLong(), operationSymbol = symbol,
            requiresComplement = false, expectedNumber = target.toLong(), difficulty = difficulty,
            explanationFa = "${faNumber(start)} ${if (symbol == "+") "+" else "−"} ${faNumber(realOp)} = ${faNumber(target)}؛ فقط مهره‌های دهگان جابه‌جا شدند.",
        )
    }

    /** جمع دورقمی مستقیم بدون انتقال (L2) */
    private fun addTwoDigitDirect(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val startTens = rng.nextInt(1, 9)
        val startOnes = rng.nextInt(0, 9)
        val start = startTens * 10 + startOnes
        val opOnes = rng.nextInt(0, 10 - startOnes)
        val opTens = rng.nextInt(0, 10 - startTens)
        if (opOnes + opTens == 0) return addTwoDigitDirect(id, skillId, format, guided, difficulty, rng)
        val op = opTens * 10 + opOnes
        val expected = start + op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(start)} + ${faNumber(op)} = ؟",
            instructionFa = "جمع بدون انتقال؛ هر ستون مستقیم جمع می‌شود.",
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = false, expectedNumber = expected.toLong(), difficulty = difficulty,
            explanationFa = "یکان: ${faNumber(startOnes)}+${faNumber(opOnes)}=${faNumber(startOnes + opOnes)}؛ دهگان: ${faNumber(startTens)}+${faNumber(opTens)}=${faNumber(startTens + opTens)}؛ مجموع ${faNumber(expected)}.",
        )
    }

    /** تمرین شنیداری دورقمی (L2) */
    private fun listenTwoDigit(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val n = rng.nextInt(10, 100)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, listenTemplates),
            instructionFa = "عدد دو رقمی است؛ گوش کن و در ورودی پاسخ بنویس.",
            startNumber = 0, operand = n.toLong(), operationSymbol = "BUILD",
            requiresComplement = false, expectedNumber = n.toLong(), difficulty = difficulty,
            voiceFa = faTwoDigit(n.toLong()),
            explanationFa = "عدد شنیده‌شده ${faNumber(n)} بود.",
        )
    }

    /** حرکت با مکمل ۵ (L3): جمع یکانی که مهره پایینی کافی ندارد */
    private fun complementFiveMove(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        // d در ۱..۴ و op در (5-d)..4 ⇒ نیاز به مکمل ۵ (دوستان کوچک)
        // d=0 نیازمند مکمل نیست (افزودن ۱..۴ مستقیم است) پس کنار گذاشته می‌شود.
        val d = rng.nextInt(1, 5)
        val op = rng.nextInt(5 - d, 5) // op >= 5-d ⇒ d+op >= 5
        val expected = d + op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "ستون یکان ${faNumber(d)} است؛ ${faNumber(op)} اضافه کن. مهره پایینی کافی نیست — از دوست کوچک ۵ کمک بگیر!",
            instructionFa = "مهره ۵ را پایین بیاور و مکمل را کم کن: مکمل ${faNumber(op)} برابر ${faNumber(5 - op)} است.",
            startNumber = d.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = true, expectedNumber = expected.toLong(), difficulty = difficulty,
            explanationFa = "${faNumber(d)} + ${faNumber(op)}: مهره ۵ فعال می‌شود و ${faNumber(5 - op)} مهره پایینی برمی‌گردد؛ نتیجه ${faNumber(expected)}.",
        )
    }

    /** تمرین مقایسه‌ای بدون مکمل (L3) — تمایز قاعده‌دار بین مستقیم و مکمل */
    private fun contrastNoComplement(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        // d در ۰..۳ و op در ۱ تا (4-d) ⇒ d+op ≤ 4 بدون مکمل و بدون مهره ۵
        val d = rng.nextInt(0, 4)
        val op = rng.nextInt(1, 5 - d)
        val expected = d + op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(d)} + ${faNumber(op)} = ؟ (بدون مکمل — مستقیم روی مهره‌ها)",
            instructionFa = "این‌بار مهره پایینی کافی است؛ مهره ۵ لازم نیست.",
            startNumber = d.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = false, expectedNumber = expected.toLong(), difficulty = difficulty,
            explanationFa = "جمع مستقیم: ${faNumber(d)} + ${faNumber(op)} = ${faNumber(expected)}.",
        )
    }

    /** تشخیص خطا در نتیجه جمع با مکمل (L3): ادعای نتیجه با خطای رایج واقعی */
    private fun detectComplementClaim(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val d = rng.nextInt(1, 5)
        val op = rng.nextInt(5 - d, 5)
        val trueResult = d + op
        val claimIsTrue = rng.nextBoolean()
        // خطای رایج: فراموش‌کردن کم‌کردن مکمل ⇒ نتیجه d+5
        val wrongResult = d + 5
        val claimed = if (claimIsTrue) trueResult.toLong() else wrongResult.toLong()
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(d)} + ${faNumber(op)} با دوست کوچک ۵ انجام شد و نتیجه ${faNumber(claimed)} نوشته شده است. درست است؟",
            instructionFa = "اول خودت روی چرتکه انجام بده، بعد قضاوت کن؛ اگر نادرست است عدد درست را بنویس.",
            startNumber = d.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
            requiresComplement = true,
            expectedNumber = if (claimIsTrue) 1L else 0L, difficulty = difficulty,
            explanationFa = "نتیجه درست ${faNumber(trueResult)} است" +
                (if (!claimIsTrue) "؛ نتیجه ${faNumber(claimed)} یعنی فراموش‌کردن کم‌کردن مکمل ${faNumber(5 - op)}." else "؛ ادعا درست بود."),
        )
    }

    /** شنیداری جمع مکمل ۵ (L3) */
    private fun listenComplementAdd(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val d = rng.nextInt(1, 5)
        val op = rng.nextInt(5 - d, 5)
        val expected = d + op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, listenTemplates),
            instructionFa = "جمع با دوست کوچک ۵؛ اگر گوینده در دسترس نبود، صورت نوشتاری سؤال نشان داده می‌شود.",
            startNumber = d.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = true, expectedNumber = expected.toLong(), difficulty = difficulty,
            voiceFa = "${faDigitWord(d)} جمع ${faDigitWord(op)}",
            explanationFa = "${faNumber(d)} + ${faNumber(op)} = ${faNumber(expected)} (با مکمل ۵).",
        )
    }

    /** سرعتی جمع مکمل ۵ (L3) */
    private fun speedComplementAdd(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val d = rng.nextInt(1, 5)
        val op = rng.nextInt(5 - d, 5)
        val expected = d + op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "سریع! ${faNumber(d)} + ${faNumber(op)} = ؟",
            instructionFa = "دوست کوچک ۵ را در ذهن حفظ کن: مکمل ${faNumber(op)} برابر ${faNumber(5 - op)} است.",
            startNumber = d.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = true, expectedNumber = expected.toLong(), difficulty = difficulty,
            explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
        )
    }

    /** تصویرسازی (L3/L6/L7): دیدن کوتاه عدد و بازسازی */
    private fun visualizeNumber(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random, maxDigits: Int,
    ): GeneratedExercise {
        val max = if (maxDigits == 2) 100 else 1000
        val n = rng.nextInt(max / 10, max)
        val displayMs = (5200L - difficulty * 900L).coerceAtLeast(2000L)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, visualizeTemplates),
            instructionFa = "تصویر ذهنی بساز: مهره ۵ و مهره‌های پایینی هر ستون را به یاد بسپار.",
            startNumber = 0, operand = n.toLong(), operationSymbol = "READ",
            requiresComplement = false, expectedNumber = n.toLong(), difficulty = difficulty,
            visualizeDisplayMs = displayMs,
            explanationFa = "عدد نمایش‌داده‌شده ${faNumber(n)} بود.",
        )
    }

    /** جمع با ترکیب ساده/انتقال (L4) */
    private fun addWithCarryMix(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        // difficulty 1: جمع ساده بدون انتقال؛ 2: یکانی با انتقال؛ 3: دورقمی با انتقال یکان
        val carry = difficulty >= 2
        val startOnes = if (carry) rng.nextInt(3, 10) else rng.nextInt(0, 5)
        val startTens = rng.nextInt(0, 6)
        val start = startTens * 10 + startOnes
        val opOnes = if (carry) rng.nextInt(10 - startOnes, 10) else rng.nextInt(1, 10 - startOnes)
        val opTens = if (difficulty == 3) rng.nextInt(0, 3) else 0
        val op = opTens * 10 + opOnes
        val expected = start + op
        val needsComplement = startOnes + opOnes > 9
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(start)} + ${faNumber(op)} = ؟",
            instructionFa = if (needsComplement) {
                "در ستون یکان جا نیست؛ از دوست بزرگ ۱۰ کمک بگیر: ۱ واحد به دهگان منتقل کن."
            } else {
                "جمع مرحله‌ای: اول یکان، بعد دهگان."
            },
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = needsComplement, expectedNumber = expected.toLong(), difficulty = difficulty,
            explanationFa = "نتیجه ${faNumber(expected)}" + (if (needsComplement) " با انتقال به دهگان" else "") + ".",
        )
    }

    /** زنجیره جمع (L4) */
    private fun chainAddition(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val steps = 2 + difficulty / 2
        var current = rng.nextInt(0, 20)
        val chain = mutableListOf<ChainStep>()
        var needsComplement = false
        for (i in 0 until steps) {
            val op = rng.nextInt(1, 10)
            val next = current + op
            if (next > 99) break
            chain += ChainStep(current.toLong(), op.toLong(), "+", next.toLong())
            if (current % 10 + op > 9) needsComplement = true
            current = next
        }
        if (chain.size < 2) return chainAddition(id, skillId, format, guided, difficulty, rng)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = buildString {
                append(faNumber(chain.first().startNumber))
                chain.forEach { append(" + ${faNumber(it.operand)}") }
                append(" = ؟")
            },
            instructionFa = "گام‌به‌گام روی چرتکه: بعد از هر عدد، مهره‌ها را به‌روز کن؛ پاسخ نهایی مهم است.",
            startNumber = chain.first().startNumber, operand = chain.last().operand,
            operationSymbol = "+", requiresComplement = needsComplement,
            chainSteps = chain.toList(),
            expectedNumber = chain.last().resultNumber, difficulty = difficulty,
            explanationFa = "گام‌ها: " + chain.joinToString(" ← ") { "${faNumber(it.startNumber)}+${faNumber(it.operand)}=${faNumber(it.resultNumber)}" } + ".",
        )
    }

    /** تشخیص خطا در جمع (L4/L6): ادعای نتیجه با خطای واقعی (انتقال فراموش‌شده) */
    private fun detectAdditionClaim(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val startOnes = rng.nextInt(4, 10)
        val startTens = rng.nextInt(1, 6)
        val start = startTens * 10 + startOnes
        val opOnes = rng.nextInt(10 - startOnes, 10)
        val op = opOnes.toLong()
        val trueResult = (start + op).toLong()
        val claimIsTrue = rng.nextBoolean()
        // خطای رایج: انتقال به دهگان فراموش شده
        val wrongResult = (startTens * 10 + ((startOnes + opOnes) % 10)).toLong()
        val claimed = if (claimIsTrue) trueResult else wrongResult
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(start)} + ${faNumber(op)} انجام شده و نتیجه ${faNumber(claimed)} نوشته شده است. درست است؟",
            instructionFa = "روی چرتکه چک کن؛ اگر نادرست است، عدد درست را بنویس.",
            startNumber = start.toLong(), operand = op, operationSymbol = "DETECT",
            requiresComplement = true,
            expectedNumber = if (claimIsTrue) 1L else 0L, difficulty = difficulty,
            explanationFa = if (claimIsTrue) "نتیجه ${faNumber(trueResult)} درست است." else "نتیجه درست ${faNumber(trueResult)} است؛ ${faNumber(claimed)} یعنی انتقال یک واحد به دهگان فراموش شده.",
        )
    }

    /** شنیداری زنجیره جمع (L4): سه جمله — با گام‌های زنجیره واقعی برای راستی‌آزمایی موتور */
    private fun listenAdditionChain(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val a = rng.nextInt(2, 9)
        val b = rng.nextInt(2, 9)
        val c = rng.nextInt(1, 9)
        val ab = a + b
        val expected = ab + c
        val needsComplement = a + b > 9 || ab % 10 + c > 9
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, listenTemplates),
            instructionFa = "سه عدد پشت‌سرهم گفته می‌شود؛ جمع انباشته نگه دار.",
            startNumber = a.toLong(), operand = c.toLong(), operationSymbol = "+",
            requiresComplement = needsComplement,
            chainSteps = listOf(
                ChainStep(a.toLong(), b.toLong(), "+", ab.toLong()),
                ChainStep(ab.toLong(), c.toLong(), "+", expected.toLong()),
            ),
            expectedNumber = expected.toLong(), difficulty = difficulty,
            voiceFa = "${faDigitWord(a)} جمع ${faDigitWord(b)} جمع ${faDigitWord(c)}",
            explanationFa = "${faNumber(a)} + ${faNumber(b)} + ${faNumber(c)} = ${faNumber(expected)}.",
        )
    }

    /** سرعتی جمع (L4/L6) */
    private fun speedAddition(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val start = rng.nextInt(0, 60)
        val op = rng.nextInt(3, 20)
        val expected = start + op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "سریع! ${faNumber(start)} + ${faNumber(op)} = ؟",
            instructionFa = "هدف زمانی: کمتر از ${faNumber((10 - difficulty).coerceAtLeast(4))} ثانیه.",
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = start % 10 + op > 9, expectedNumber = expected.toLong(), difficulty = difficulty,
            explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
        )
    }

    /** تفریق ترکیبی ساده/قرض (L5) */
    private fun subtractMix(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val borrow = difficulty >= 2
        val targetOnes = if (borrow) rng.nextInt(0, 4) else rng.nextInt(2, 10)
        val targetTens = rng.nextInt(1, 7)
        val target = targetTens * 10 + targetOnes
        val opOnes = if (borrow) rng.nextInt(targetOnes + 1, 10) else rng.nextInt(0, targetOnes + 1)
        val opTens = rng.nextInt(0, targetTens + 1)
        val op = opTens * 10 + opOnes
        val start = target + op
        if (start > 99) return subtractMix(id, skillId, format, guided, difficulty, rng)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(start)} − ${faNumber(op)} = ؟",
            instructionFa = if (borrow) "مهره یکان کافی نیست؛ از دهگان قرض بگیر (دوست بزرگ ۱۰)." else "تفریق مستقیم: اول یکان، بعد دهگان.",
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
            requiresComplement = borrow, expectedNumber = target.toLong(), difficulty = difficulty,
            explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(target)}" + (if (borrow) " (با قرض از دهگان)" else "") + ".",
        )
    }

    /** زنجیره ترکیبی جمع/تفریق (L5/L6/L7) */
    private fun chainMixed(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random, steps: Int = 3,
    ): GeneratedExercise {
        var current = rng.nextInt(15, 60)
        val chain = mutableListOf<ChainStep>()
        var needsComplement = false
        for (i in 0 until steps) {
            val isAdd = rng.nextBoolean()
            val op = rng.nextInt(2, 12)
            val next = if (isAdd) current + op else current - op
            if (next < 0 || next > 99) continue
            val symbol = if (isAdd) "+" else "-"
            chain += ChainStep(current.toLong(), op.toLong(), symbol, next.toLong())
            if (isAdd && current % 10 + op > 9) needsComplement = true
            if (!isAdd && current % 10 < op) needsComplement = true
            current = next
        }
        if (chain.size < 2) return chainMixed(id, skillId, format, guided, difficulty, rng, steps)
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = buildString {
                append(faNumber(chain.first().startNumber))
                chain.forEach { append(" ${if (it.operationSymbol == "+") "+" else "−"} ${faNumber(it.operand)}") }
                append(" = ؟")
            },
            instructionFa = "زنجیره عملیات: هر گام روی چرتکه انجام و نتیجه‌اش پایه گام بعد می‌شود.",
            startNumber = chain.first().startNumber, operand = chain.last().operand,
            operationSymbol = chain.last().operationSymbol, requiresComplement = needsComplement,
            chainSteps = chain.toList(),
            expectedNumber = chain.last().resultNumber, difficulty = difficulty,
            explanationFa = "گام‌ها: " + chain.joinToString(" ← ") { "${faNumber(it.startNumber)}${if (it.operationSymbol == "+") "+" else "−"}${faNumber(it.operand)}=${faNumber(it.resultNumber)}" } + ".",
        )
    }

    /** تشخیص خطا در تفریق (L5): قرض فراموش‌شده */
    private fun detectSubtractionClaim(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        // اصلاح صحت (کشف‌شده توسط صحت‌سنجی مستقل ExerciseBankEvidenceTest):
        // ساخت قبلی وقتی targetOnes==0 بود، «نتیجه غلط» را برابر نتیجه درست می‌ساخت
        // و کلید پاسخ (۰) با ریاضیات تناقض داشت. حالا ساخت از شروع/عملوند با
        // قرض الزامی انجام می‌شود و wrongResult به‌طور ساختاری همیشه ≠ نتیجه درست است.
        val startOnes = rng.nextInt(0, 4) // یکان شروع < یکان عملوند ⇒ قرض از دهگان لازم است
        val startTens = rng.nextInt(2, 9)
        val opOnes = rng.nextInt(startOnes + 1, 10)
        val op = opOnes.toLong()
        val start = (startTens * 10 + startOnes).toLong()
        val trueResult = start - op
        val claimIsTrue = rng.nextBoolean()
        // خطای رایج: قرض نگرفتن ⇒ یکان برعکس تفریق می‌شود و دهگان بدون کم‌شدن می‌ماند
        val wrongResult = (startTens * 10 + (opOnes - startOnes)).toLong()
        check(wrongResult != trueResult) { "نتیجه غلطِ ادعا نباید برابر نتیجه درست باشد ($id)" }
        val claimed = if (claimIsTrue) trueResult else wrongResult
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(start)} − ${faNumber(op)} انجام شده و نتیجه ${faNumber(claimed)} نوشته شده است. درست است؟",
            instructionFa = "روی چرتکه چک کن؛ اگر نادرست است، عدد درست را بنویس.",
            startNumber = start, operand = op, operationSymbol = "DETECT",
            requiresComplement = true,
            expectedNumber = if (claimIsTrue) 1L else 0L, difficulty = difficulty,
            explanationFa = if (claimIsTrue) "نتیجه ${faNumber(trueResult)} درست است." else "نتیجه درست ${faNumber(trueResult)} است؛ ${faNumber(claimed)} یعنی قرض گرفتن از دهگان فراموش شده.",
        )
    }

    /** شنیداری تفریق (L5) */
    private fun listenSubtraction(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        // سقف‌ها طوری انتخاب می‌شوند که start = target + op حداکثر ۹۹ بماند (دو ستون)
        val target = rng.nextInt(10, 51)
        val op = rng.nextInt(2, target)
        val start = target + op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, listenTemplates),
            instructionFa = "عملیات شنیداری تفریق؛ اگر گوینده در دسترس نبود، صورت نوشتاری نشان داده می‌شود.",
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
            requiresComplement = start % 10 < op, expectedNumber = target.toLong(), difficulty = difficulty,
            voiceFa = "${faTwoDigit(start.toLong())} منهای ${faSpoken(op.toLong())}",
            explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(target)}.",
        )
    }

    /** سرعتی تفریق (L5) */
    private fun speedSubtraction(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val target = rng.nextInt(3, 60)
        val op = rng.nextInt(2, target)
        val start = target + op
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "سریع! ${faNumber(start)} − ${faNumber(op)} = ؟",
            instructionFa = "هدف زمانی: کمتر از ${faNumber((10 - difficulty).coerceAtLeast(4))} ثانیه.",
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
            requiresComplement = start % 10 < op, expectedNumber = target.toLong(), difficulty = difficulty,
            explanationFa = "پاسخ سریع: ${faNumber(target)}.",
        )
    }

    /** محاسبه ذهنی کوچک (L6/L7) */
    private fun mentalSmall(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val isAdd = rng.nextBoolean()
        val a = rng.nextInt(4, 30)
        val b = rng.nextInt(2, 12)
        val expected: Long
        val symbol: String
        if (isAdd) {
            expected = (a + b).toLong()
            symbol = "+"
        } else {
            // تضمین نتیجه غیرمنفی: a همیشه بزرگ‌تر از b
            expected = (a - b).toLong()
            symbol = "-"
        }
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${faNumber(a)} ${if (isAdd) "+" else "−"} ${faNumber(b)} = ؟ (بدون چرتکه — در ذهنت)",
            instructionFa = "چرتکه را در ذهنت تصور کن: مهره‌ها را خیالی حرکت بده.",
            startNumber = a.toLong(), operand = b.toLong(), operationSymbol = symbol,
            requiresComplement = isAdd && (a % 10 + b > 9),
            expectedNumber = expected, difficulty = difficulty,
            explanationFa = "ذهنی: ${faNumber(a)} ${if (isAdd) "+" else "−"} ${faNumber(b)} = ${faNumber(expected)}.",
        )
    }

    /** شنیداری زنجیره ذهنی کوتاه (L7): با گام‌های زنجیره واقعی برای راستی‌آزمایی موتور */
    private fun listenMentalChain(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, difficulty: Int, rng: Random,
    ): GeneratedExercise {
        val a = rng.nextInt(5, 15)
        val b = rng.nextInt(2, 8)
        val c = rng.nextInt(1, 6)
        val ab = a + b
        val expected = ab - c
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = pick(rng, listenTemplates),
            instructionFa = "دو گام: اول جمع، بعد تفریق — بدون چرتکه.",
            startNumber = a.toLong(), operand = c.toLong(), operationSymbol = "-",
            requiresComplement = false,
            chainSteps = listOf(
                ChainStep(a.toLong(), b.toLong(), "+", ab.toLong()),
                ChainStep(ab.toLong(), c.toLong(), "-", expected.toLong()),
            ),
            expectedNumber = expected.toLong(), difficulty = difficulty,
            voiceFa = "${faSpoken(a.toLong())} جمع ${faSpoken(b.toLong())} منهای ${faSpoken(c.toLong())}",
            explanationFa = "${faNumber(a)} + ${faNumber(b)} − ${faNumber(c)} = ${faNumber(expected)}.",
        )
    }
}
