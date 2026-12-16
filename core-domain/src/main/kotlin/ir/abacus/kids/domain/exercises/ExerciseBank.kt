package ir.abacus.kids.domain.exercises

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import kotlin.random.Random

/**
 * بانک تمرین گسترده درس‌ها — نسخه P1-BLOCK-01 (بازطراحی P1-2؛ مأموریت‌های ۳، ۴۱، ۴۲ منشور).
 *
 * [منابع پژوهشی طراحی — راستی‌آزمایی‌شده ۲۰۲۶-۱۱-۱۰؛ تفکیک یافته/توصیه/تصمیم طراحی
 * در docs/education/EXERCISE-GENERATOR-DESIGN.md §۲]:
 * - تنوع/درهم‌بافی تمرین: Rohrer & Taylor 2007 (Instructional Science 35:481-498,
 *   DOI 10.1007/s11251-007-9015-8)؛ Rohrer, Dedrick & Stershic 2015 (JEP 107(3):900-908,
 *   DOI 10.1037/edu0000001)؛ Brunmair & Richter 2019 (Psych Bulletin 145(11):1029-1052,
 *   DOI 10.1037/bul0000209) — «تمرین‌های هم‌خانواده باید درهم بافته شوند».
 * - بار شناختی/CRA: Sweller 1988 (Cognitive Science 12:257-285, DOI
 *   10.1207/s15516709cog1202_4)؛ Bouck, Satsangi & Park 2018 (Remedial & Special
 *   Education 39(4):211-228, DOI 10.1177/0741932517721712) — نردبان ملموس→تصویری→ذهنی.
 * - تسلط/روان‌بخشی: Bloom 1968 (ERIC ED053419)؛ Kulik, Kulik & Bangert-Drowns 1990
 *   (RER 60:265-299, DOI 10.3102/00346543060002265)؛ Hasselbring, Goin & Bransford 1988
 *   (Focus on Exceptional Children 20(6), DOI 10.17161/foec.v20i6.7504) — تسلط =
 *   دقت + تأخیر پاسخ (در لایه AdaptiveEngine پیاده می‌شود).
 * - بازیابی/فاصله‌دار: Roediger & Karpicke 2006 (Psych Science 17:249-255, DOI
 *   10.1111/j.1467-9280.2006.01693.x)؛ Cepeda et al. 2006 (Psych Bulletin 132:354-380,
 *   DOI 10.1037/0033-2909.132.3.354).
 * - خطاهای نظام‌مند: Brown & Burton 1978 (Cognitive Science 2:155-192, DOI
 *   10.1207/s15516709cog0202_4)؛ VanLehn 1990 (MIT Press, ISBN 0-262-22036-9).
 * - چرتکه ذهنی: Stigler 1984 (Cognitive Psychology 16:145-176, DOI
 *   10.1016/0010-0285(84)90006-9)؛ Frank & Barner 2012 (JEP:General 141:134-149,
 *   DOI 10.1037/a0024427)؛ Hu et al. 2011 (Human Brain Mapping 32:10-21, DOI
 *   10.1002/hbm.20996).
 *
 * [تصمیم طراحی پیشنهادی — نه داده رسمی UCMAS]
 * تعداد/ساختار رسمی تمرین مؤسسه UCMAS در منابع عمومی در دسترس نیست؛ حجم ۵۰..۱۰۰
 * تمرین برای هر مهارت و ترکیب قالب‌ها، «تصمیم طراحی پیشنهادی» است و صادقانه برچسب
 * خورده. تمرین‌های ثابت ۳۰گانه فایل curriculum (محتوای تألیف‌شده) دست‌نخورده‌اند و
 * بانک فقط «حجم تمرین مکمل» فراهم می‌کند.
 *
 * قراردادهای این نسخه (P1-2):
 * ۱) هر تمرین [variantId] دارد — «الگوی معنایی» مستقل از اعداد. دو تمرین با
 *    variantId یکسان و اعداد متفاوت «تکرار ساختاری»اند، نه تنوع کامل (مأموریت §۵).
 * ۲) [difficulty] دیگر تزئینی نیست: از پارامترهای واقعی تمرین (اندازه عملوند،
 *    طول زنجیره، عبور از ۵/۱۰) ساخته می‌شود؛ مقیاس ۱..۵ و سقف صادقانه هر مهارت
 *    (L0..L2 ⇒ ۳، L3 ⇒ ۴، بقیه ⇒ ۵) — مهرهٔ درس تک‌رقمی نمی‌تواند «سطح ۵» باشد.
 * ۳) کلید پاسخ مستقل از متن نمایشی است و با [AbacusEngine] بازتأیید می‌شود؛
 *    برای ادعاهای درست/نادرست ([claimNumber]) صحت ادعا با موتور سنجیده می‌شود.
 * ۴) تولید قطعی با seed ثبت‌شده — دو اجرا بایت‌به‌بایت یکسان (قابل ممیزی).
 * ۵) تکرار الگوی پرامپت: هر خانواده قالب ≥۶ واریانت معنایی دارد و واریانت‌ها
 *    به‌صورت چرخشی توزیع می‌شوند تا هیچ الگویی غالب نشود (نگهبان آزمونی دارد).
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
    /** الگوی معنایی تمرین — مستقل از اعداد (P1-2؛ مبنای متریک تنوع سه‌گانه) */
    val variantId: String = "",
    /** ادعای عددی در تمرین‌های تشخیص خطا — صحت ادعا با موتور سنجیده می‌شود */
    val claimNumber: Long? = null,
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

    /** سقف صادقانه سطح دشواری هر مهارت — تک‌رقمی نمی‌تواند سطح ۵ باشد */
    private val MAX_LEVEL: Map<String, Int> = mapOf(
        "L0" to 3, "L1" to 3, "L2" to 3, "L3" to 4,
        "L4" to 5, "L5" to 5, "L6" to 5, "L7" to 5,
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
        // L6 و L7 از ۲۰۲۶-۱۲-۱۶ درس JSON دارند (در انتظار بازبینی SME)؛ این بانک‌ها تمرین مکمل همان مهارت‌ها هستند.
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

    /** پخش قطعی سطوح دشواری روی شمارندهٔ درون-قالب: پوشش کامل نردبان هر مهارت */
    private fun levelFor(index: Int, count: Int, skillId: String): Int {
        val maxL = MAX_LEVEL[skillId] ?: 5
        val spread = 1 + (index * 5) / count.coerceAtLeast(1)
        return spread.coerceIn(1, maxL)
    }

    fun generateForSkill(skillId: String): List<GeneratedExercise> {
        val spec = specFor(skillId)
            ?: throw IllegalArgumentException("بانک تمرین برای مهارت $skillId تعریف نشده است")
        val rng = Random(SEEDS[skillId] ?: 900_001L)
        val items = mutableListOf<GeneratedExercise>()
        var counter = 0
        for ((format, count) in spec.targets) {
            repeat(count) { i ->
                val level = levelFor(i, count, skillId)
                var exercise = generateSingle(skillId, spec, format, level, rng, counter)
                // حلقه تضمین: کلید پاسخ باید با موتور چرتکه بازتأیید شود؛
                // تولید قطعی است پس این حلقه در عمل حداکثر چند دور می‌زند.
                var validationTries = 0
                while (!isValidForEngine(exercise) && validationTries < 64) {
                    validationTries++
                    exercise = generateSingle(skillId, spec, format, level, rng, counter)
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
                "DETECT" -> {
                    if (e.expectedNumber !in 0..1L) return false
                    val trueValue = e.claimNumber
                    if (trueValue == null) {
                        // قرارداد قدیمی بدون ادعای عددی — کلید در تولید قطعی مهر شده است
                        true
                    } else {
                        // کلید = تطابق ادعا (startNumber) با مقدار واقعی (claimNumber) — مستقل از متن نمایشی
                        expectedDetectFor(e.startNumber, trueValue) == e.expectedNumber
                    }
                }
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

    /**
     * قرارداد تمرین‌های DETECT با ادعا (P1-2): [claimedValue] = مقدار ادعاشده،
     * [trueValue] = مقدار واقعی. کلید درست: ادعا درست است ⟺ ادعا با واقعیت برابر است.
     * این قرارداد کلید را مستقل از متن نمایشی و بازتأییدشدنی با موتور می‌کند.
     */
    fun expectedDetectFor(claimedValue: Long, trueValue: Long): Long =
        if (claimedValue == trueValue) 1L else 0L

    /**
     * آیا جمع [start]+[op] واقعاً مکمل ۵ یا انتقال ۱۰ لازم دارد؟ (تحلیل ستون‌به‌ستون
     * با زنجیره انتقال — قرارداد صادقانه پرچم requiresComplement)
     */
    fun needsComplementPlus(start: Long, op: Long): Boolean {
        var carry = 0L
        var s = start
        var o = op
        var rod = 0
        while (s > 0 || o > 0 || carry > 0) {
            val sum = (s % 10) + (o % 10) + carry
            if (rod == 0 && sum > 9) return true          // انتقال ۱۰ در یکان
            if (rod == 0 && sum > 4 && sum <= 9 && (s % 10) + (o % 10) > 4 && o % 10 <= 4 && s % 10 + o % 10 > 4) {
                // مکمل ۵ درون ستون: جمع رقمی بین ۵..۹ با مهره‌های پایینی ناکافی
                if ((s % 5) + (o % 5) > 4 && o % 10 <= 4) return true
            }
            carry = if (sum > 9) 1 else 0
            s /= 10; o /= 10; rod++
            if (rod > 6) break
        }
        return false
    }

    /** آیا تفریق [start]−[op] واقعاً مکمل/قرض لازم دارد؟ (زنجیره قرض ستون‌ها) */
    fun needsComplementMinus(start: Long, op: Long): Boolean {
        var borrow = 0L
        var s = start
        var o = op
        var rod = 0
        while (s > 0 || o > 0) {
            val diff = (s % 10) - (o % 10) - borrow
            if (diff < 0) {
                if (rod == 0) return true // قرض در یکان
                return true               // قرض در ستون‌های بالاتر هم انتقال محسوب می‌شود
            }
            borrow = 0
            s /= 10; o /= 10; rod++
            if (rod > 6) break
        }
        return false
    }

    private fun rodsFor(e: GeneratedExercise): Int {
        val maxVal = maxOf(e.startNumber, e.operand, e.expectedNumber, e.claimNumber ?: 0L) + 20L
        return if (maxVal <= 99_999L) AbacusState.DEFAULT_ROD_COUNT else AbacusState.MAX_ROD_COUNT
    }

    // ───────────────────────── تولید هر نوع تمرین ─────────────────────────

    private fun generateSingle(
        skillId: String,
        spec: BankSpec,
        format: ExerciseFormat,
        level: Int,
        rng: Random,
        index: Int,
    ): GeneratedExercise {
        val id = "bank_${spec.skillId}_${format.code}_${index.toString().padStart(3, '0')}"
        val guided = index % 5 == 0 // هر پنجمی هدایت‌شده — تنوع فرمت برای شواهد تسلط
        return when (skillId) {
            "L0" -> when (format) {
                ExerciseFormat.BEAD_RECOGNITION -> readUnitsRod(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.NUMBER_BUILD -> buildUnitsDigit(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.BEAD_MOVE -> moveUnitsRod(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.DIRECT_OP -> unitsDirect(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.SPEED -> speedUnits(id, skillId, format, guided, level, rng, index)
                else -> throw IllegalArgumentException("فرمت $format برای L0 سازگار نیست")
            }
            "L1" -> when (format) {
                ExerciseFormat.BEAD_RECOGNITION -> readUnitsRod(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.NUMBER_BUILD -> buildUnitsDigit(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.DIRECT_OP -> unitsDirect(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.ERROR_DETECT -> detectUnitsClaim(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.SPEED -> speedUnits(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.LISTENING -> listenUnits(id, skillId, format, guided, level, rng, index)
                else -> throw IllegalArgumentException("فرمت $format برای L1 سازگار نیست")
            }
            "L2" -> when (format) {
                ExerciseFormat.NUMBER_BUILD -> buildMultiDigit(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.BEAD_RECOGNITION -> readMultiDigit(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.BEAD_MOVE -> moveTensDirect(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.DIRECT_OP -> twoDigitDirect(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.LISTENING -> listenTwoDigit(id, skillId, format, guided, level, rng, index)
                else -> throw IllegalArgumentException("فرمت $format برای L2 سازگار نیست")
            }
            "L3" -> when (format) {
                ExerciseFormat.BEAD_MOVE -> complementFiveMove(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.DIRECT_OP -> contrastNoComplement(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.ERROR_DETECT -> detectComplementClaim(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.LISTENING -> listenComplementAdd(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.SPEED -> speedComplementAdd(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.VISUALIZE -> visualizeNumber(id, skillId, format, guided, level, rng, index, maxDigits = 2)
                else -> throw IllegalArgumentException("فرمت $format برای L3 سازگار نیست")
            }
            "L4" -> when (format) {
                ExerciseFormat.DIRECT_OP -> addWithCarryMix(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.CHAIN_OP -> chainAddition(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.ERROR_DETECT -> detectAdditionClaim(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.LISTENING -> listenAdditionChain(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.SPEED -> speedAddition(id, skillId, format, guided, level, rng, index)
                else -> throw IllegalArgumentException("فرمت $format برای L4 سازگار نیست")
            }
            "L5" -> when (format) {
                ExerciseFormat.DIRECT_OP -> subtractMix(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.CHAIN_OP -> chainMixed(id, skillId, format, guided, level, rng, index, steps = 2 + level / 2)
                ExerciseFormat.ERROR_DETECT -> detectSubtractionClaim(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.LISTENING -> listenSubtraction(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.SPEED -> speedSubtraction(id, skillId, format, guided, level, rng, index)
                else -> throw IllegalArgumentException("فرمت $format برای L5 سازگار نیست")
            }
            "L6" -> when (format) {
                ExerciseFormat.CHAIN_OP -> chainMixed(id, skillId, format, guided, level, rng, index, steps = 2 + level)
                ExerciseFormat.ERROR_DETECT -> detectAdditionClaim(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.SPEED -> speedAddition(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.MENTAL -> mentalSmall(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.VISUALIZE -> visualizeNumber(id, skillId, format, guided, level, rng, index, maxDigits = 3)
                else -> throw IllegalArgumentException("فرمت $format برای L6 سازگار نیست")
            }
            "L7" -> when (format) {
                ExerciseFormat.MENTAL -> mentalSmall(id, skillId, format, guided, level, rng, index)
                ExerciseFormat.VISUALIZE -> visualizeNumber(id, skillId, format, guided, level, rng, index, maxDigits = 3)
                ExerciseFormat.CHAIN_OP -> chainMixed(id, skillId, format, guided, level, rng, index, steps = 2 + level / 2)
                ExerciseFormat.LISTENING -> listenMentalChain(id, skillId, format, guided, level, rng, index)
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

    // ── استخرهای واریانت (P1-2: ≥۶ الگوی معنایی برای هر خانواده پرکاربرد) ──
    // هر واریانت «هدف آموزشی متمایز» دارد؛ اعداد داخل قالب جای‌گذاری می‌شوند.

    private val readTemplates = listOf(
        "مهره‌های چرتکه چه عددی را نشان می‌دهند؟",
        "با دقت به مهره‌ها نگاه کن و عدد آن‌ها را بگو.",
        "این چرتکه چه عددی را نشان می‌دهد؟",
        "عدد روی چرتکه چند است؟",
        "مقدار نمایش‌داده‌شده روی مهره‌ها را بخوان و بنویس.",
        "چرتکه آماده است؛ عددش را تشخیص بده!",
    )

    private val buildTemplates = listOf(
        "عدد %s را روی چرتکه بساز.",
        "مهره‌ها را طوری حرکت بده که عدد %s دیده شود.",
        "می‌خواهم عدد %s را ببینم؛ مهره‌ها را آماده کن.",
        "چرتکه را روی عدد %s تنظیم کن.",
        "با مهره‌ها عدد %s را نمایش بده.",
        "هدف ما عدد %s است؛ ستون‌ها را درست کن.",
    )

    private val detectTemplates = listOf(
        "نتیجه نوشته‌شده را روی چرتکه چک کن: درست است؟",
        "کسی این پاسخ را نوشته؛ درست بود یا نادرست؟",
        "قاضی باش! آیا این نتیجه با حساب مهره‌ها می‌خواند؟",
        "این ادعا را با مهره‌ها بسنج: درست یا نادرست؟",
        "حساب دوستمان اشتباه شده؟ درستی را مشخص کن.",
        "پاسخ پیشنهادی را بررسی کن و درست/نادرست را اعلام کن.",
    )

    private val speedTemplates = listOf(
        "سریع باش! پاسخ را در کمترین زمان ثبت کن.",
        "مسابقه با زمان! هرچه سریع‌تر جواب بده.",
        "سنجاق سریع: حساب کن و همان لحظه بنویس!",
        "زمان در حال گذشتن است؛ پاسخ سریع!",
        "یک نگاه، یک حساب، یک پاسخ!",
        "رکوردت را بشکن: سریع حساب کن!",
    )

    private val listenTemplates = listOf(
        "دکمه «بشنو» را بزن و پاسخ را ثبت کن.",
        "گوش کن، روی چرتکه‌ات انجام بده و نتیجه را بنویس.",
        "این تمرین با گوش است: بشنو، حساب کن، بنویس.",
        "عدد را بشنو و در حافظه‌ات بساز.",
        "با گوشِ تیز: بشنو و همان را بنویس.",
        "شنیدن، ساخت، نوشتن — به ترتیب انجام بده.",
    )

    private val chainTemplates = listOf(
        "زنجیره را گام‌به‌گام روی چرتکه انجام بده و نتیجه آخر را بنویس.",
        "حساب‌های پیاپی: هر گام را روی مهره‌ها ببین و عدد نهایی را ثبت کن.",
        "این زنجیره چند گام دارد؛ مراقب هر مهره باش و نتیجه را بنویس.",
        "گام اول، گام دوم،… تا آخر؛ عدد نهایی چیست؟",
        "زنجیره حساب را کامل کن و فقط پاسخ آخر را بنویس.",
        "هر گام روی چرتکه؛ در پایان عدد نهایی را بگو.",
    )

    private val visualizeTemplates = listOf(
        "چرتکه برای چند ثانیه نمایش داده می‌شود؛ خوب نگاه کن، بعد عددش را بساز و بنویس.",
        "به چرتکه یک نگاه کوتاه بینداز و تصویرش را در ذهنت نگه دار؛ بعد عدد را بازسازی کن.",
        "این چرتکه فقط چند لحظه می‌ماند! مهره‌های هر ستون را به یاد بسپار و عددش را بنویس.",
        "نگاه کوتاه، حافظهٔ قوی: عدد چرتکه را بعد از محو شدن بنویس.",
        "تصویر چرتکه را در ذهنت عکس بگیر؛ بعد از ناپدید شدن عددش را بنویس.",
        "چشم‌هایت را آماده کن؛ چرتکه یک لحظه دیده می‌شود و بعد عددش را می‌خواهیم.",
    )

    /** تصویرسازی دورقمی — توصیف ساختار در پرامپت (کاهش تکرار دقیق؛ بدون لو دادن عدد) */
    private val vzTwoDigitTemplates = listOf(
        "چرتکهٔ دوستونی برای چند ثانیه نمایش داده می‌شود؛ خوب نگاه کن و عدد دورقمی‌اش را بنویس.",
        "به چرتکه دوستونی یک نگاه کوتاه بینداز؛ تصویرش را در ذهنت نگه دار و عدد را بازسازی کن.",
        "این چرتکه دوستونی فقط چند لحظه می‌ماند! مهره‌های دهگان و یکان را به یاد بسپار.",
        "نگاه کوتاه، حافظهٔ قوی: عدد دورقمی چرتکه را بعد از محو شدن بنویس.",
        "چرتکهٔ دوستونی یک لحظه دیده می‌شود؛ تصویر هر دو ستون را در ذهنت عکس بگیر.",
        "چشم‌هایت را آماده کن؛ دو ستون مهره می‌بینی و بعد عددشان را می‌خواهیم.",
        "دو ستون مهره در انتظار توست؛ نگاه کوتاه، سپس عدد را از حافظه بنویس.",
        "چرتکه کوچک دوستونی، پرسش بزرگ: عددش چه بود؟ بعد از محو شدن بنویس.",
    )

    /** تصویرسازی سه‌رقمی — توصیف ساختار در پرامپت */
    private val vzThreeDigitTemplates = listOf(
        "چرتکهٔ سه‌ستونی برای چند ثانیه نمایش داده می‌شود؛ عدد سه‌رقمی‌اش را به یاد بسپار.",
        "سه ستون مهره یک لحظه دیده می‌شود؛ صدگان، دهگان و یکان را در ذهنت عکس بگیر.",
        "این چرتکهٔ سه‌ستونی فقط چند لحظه می‌ماند! هر سه ستون را به یاد بسپار و عدد را بنویس.",
        "نگاه کوتاه، حافظهٔ قوی: عدد سه‌رقمی چرتکه را بعد از محو شدن بنویس.",
        "چرتکهٔ بزرگ سه‌ستونی می‌بینی؛ تصویرش را نگه دار و عدد کامل را بازسازی کن.",
        "چشم‌هایت را آماده کن؛ سه ستون مهره می‌بینی و بعد عددشان را می‌خواهیم.",
        "سه ستون، سه رقم، یک عدد: تصویر را نگه دار و بعد بنویس.",
        "چرتکهٔ سه‌ستونی در چشمک یک لحظه می‌رود؛ عدد کامل را از حافظه بیاور.",
    )

    private val mentalTemplates = listOf(
        "بدون چرتکه، در ذهنت مهره‌ها را تصور کن و حساب کن.",
        "چرتکه چشمی: تصویر مهره‌ها را در ذهنت بساز و جواب را بنویس.",
        "این بار چرتکه روی میز نیست؛ در ذهنت حساب کن.",
        "مهره‌های خیالی: جمع/کم کردن را در ذهن انجام بده.",
        "ذهنت چرتکه‌ات است؛ حساب کن و بنویس.",
        "بدون لمس، فقط با تصویر ذهنی مهره‌ها جواب بده.",
    )

    private fun pick(rng: Random, list: List<String>): String = list[rng.nextInt(list.size)]

    // ── جفت‌های عملوند بر اساس سطح واقعی دشواری (P1-2 قرارداد B-4) ──

    /** جمع تک‌رقمی: پرچم فقط وقتی «مکمل ۵ واقعی» لازم است (عملوند ≤۴ و مهره‌های پایینی ناکافی) */
    private fun unitsAddPair(level: Int, rng: Random): Triple<Int, Int, Boolean> {
        return when (level) {
            1 -> {
                val start = rng.nextInt(0, 5)
                val op = rng.nextInt(1, 5 - start + 1).coerceAtMost(9 - start)
                Triple(start, op, false)
            }
            2 -> {
                // نیمی از حالت‌ها: مکمل ۵ واقعی (op ≤ ۴ و عبور از مرز ۵)، نیمی: عبور مستقیم با مهره ۵ (op ≥ ۵)
                val start = rng.nextInt(1, 5)
                if (rng.nextBoolean()) {
                    val op = rng.nextInt(5 - start, 5) // ۵−start..۴ ⇒ مکمل ۵ واقعی
                    Triple(start, op, true)
                } else {
                    val op = rng.nextInt(5, 10 - start) // ۵..۹−start ⇒ عبور مستقیم از مرز با مهره ۵
                    Triple(start, op, false)
                }
            }
            else -> {
                val start = rng.nextInt(0, 9)
                val op = rng.nextInt(1, 10 - start)
                Triple(start, op, op <= 4 && (start % 5) + op > 4)
            }
        }
    }

    /** تفریق تک‌رقمی: پرچم فقط وقتی خروج واقعی از ۵ لازم است (عملوند ≤۴ و مهره‌های پایینی ناکافی) */
    private fun unitsSubPair(level: Int, rng: Random): Triple<Int, Int, Boolean> {
        return when (level) {
            1 -> {
                val start = rng.nextInt(1, 5)
                val op = rng.nextInt(1, start + 1)
                Triple(start, op, false)
            }
            2 -> {
                // نیم: خروج واقعی از ۵ (مکمل)، نیم: خاموش‌شدن سادهٔ مهره پایینی
                // (در هرکدام بازهٔ start جداگانه تا هیچ‌گاه nextInt با کران نامعتبر روبه‌رو نشود)
                if (rng.nextBoolean()) {
                    val start = rng.nextInt(5, 9)
                    val op = rng.nextInt(start % 5 + 1, 5) // مکمل ۵ واقعی
                    Triple(start, op, true)
                } else {
                    val start = rng.nextInt(6, 10)
                    val op = rng.nextInt(1, start % 5 + 1) // فقط مهره پایینی
                    Triple(start, op, false)
                }
            }
            else -> {
                val start = rng.nextInt(1, 10)
                val op = rng.nextInt(1, start + 1)
                Triple(start, op, op <= 4 && (start % 5) < op)
            }
        }
    }

    // ── L0/L1: خواندن ستون یکان (واریانت‌های معنایی متعدد) ──
    private fun readUnitsRod(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val digit = rng.nextInt(0, 10)
        val variant = index % 6
        val prompt: String
        val instruction: String
        when (variant) {
            0 -> { prompt = pick(rng, readTemplates); instruction = "مهره ۵ و مهره‌های پایینی را بشمار." }
            1 -> {
                prompt = pick(rng, listOf(
                    "اگر فقط ستون یکان را بخوانیم، چه عددی می‌بینی؟",
                    "ستون یکان را جدا بخوان: عددش چند است؟",
                    "بقیه ستون‌ها صفرند؛ ستون یکان چه عددی دارد؟",
                    "فقط مهره‌های ستون آخر فعال‌اند؛ عدد کل چند است؟",
                ))
                instruction = "فقط ستون یکان؛ بقیه ستون‌ها صفرند."
            }
            2 -> {
                prompt = if (digit >= 5) pick(rng, listOf(
                    "مهره ۵ این چرتکه فعال است؛ کل عدد چند است؟",
                    "مهره بالایی (۵) بالا رفته؛ عدد کامل را بخوان.",
                    "مهره ۵ در کار است؛ با شمردن پایینی‌ها عدد را پیدا کن.",
                )) else pick(rng, listOf(
                    "مهره ۵ این چرتکه غیرفعال است؛ کل عدد چند است؟",
                    "مهره بالایی (۵) پایین است؛ عدد کامل را بخوان.",
                    "فقط مهره‌های پایینی بالاست؛ عدد چرتکه چند است؟",
                ))
                instruction = "ارزش مهره ۵ برابر ۵ است."
            }
            3 -> { prompt = "از میان ${faNumber(digit)} و ${faNumber((digit + 3) % 10)}، کدام روی چرتکه دیده می‌شود؟"; instruction = "دو گزینه را با مهره‌ها مقایسه کن." }
            4 -> { prompt = "عدد این چرتکه را با حروف بنویس: ${faDigitWord(digit)} یا ${faDigitWord((digit + 1) % 10)}؟"; instruction = "گزینه درست را انتخاب و رقمش را ثبت کن." }
            else -> {
                prompt = pick(rng, listOf(
                    "چشم‌هایت را روی مهره‌های بالا-رفته بگذار: عدد چند است؟",
                    "مهره‌های فعال را جمع بزن؛ عدد چرتکه چند می‌شود؟",
                    "هر مهره بالا‌آمده را با ارزشش بنویس و جمع کن.",
                ))
                instruction = "هر مهره پایینی ۱ و مهره بالایی ۵ ارزش دارد."
            }
        }
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = prompt,
            instructionFa = instruction,
            startNumber = 0, operand = digit.toLong(), operationSymbol = "READ",
            requiresComplement = false, expectedNumber = digit.toLong(),
            difficulty = if (digit >= 5) 2 else 1,
            explanationFa = "ستون یکان ${if (digit >= 5) "مهره ۵ را دارد" else "مهره ۵ را ندارد"} و ${faDigitWord(digit % 5)} مهره پایینی فعال است؛ پس عدد ${faNumber(digit)} است.",
            variantId = "BR_units_v$variant",
        )
    }

    // ── L0/L1: ساخت رقم یکان ──
    private fun buildUnitsDigit(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val digit = rng.nextInt(0, 10)
        val variant = index % 5
        val prompt = when (variant) {
            0 -> pick(rng, buildTemplates).format(faNumber(digit))
            1 -> pick(rng, listOf(
                "با حروف گفته می‌شود: «${faDigitWord(digit)}» — روی چرتکه بسازش.",
                "بشنو و بساز: «${faDigitWord(digit)}».",
                "اسم این عدد با حروف: «${faDigitWord(digit)}»؛ مهره‌هایش را بچین.",
            ))
            2 -> "چرتکه را خالی کن و فقط عدد ${faNumber(digit)} را نشان بده."
            3 -> pick(rng, listOf(
                "دوستت عدد ${faNumber(digit)} را گفت؛ روی مهره‌ها پیاده‌اش کن.",
                "پیام دوستت: «${faNumber(digit)}» — روی چرتکه نمایشش بده.",
                "عدد ${faNumber(digit)} روی مهره‌ها بیاید؛ دستت آماده باشد.",
            ))
            else -> "قبل از ${faNumber((digit + 1) % 10)} کدام عدد است؟ آن را بساز. (پاسخ: ${faNumber(digit)})"
        }
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = prompt,
            instructionFa = "برای عدد ${faNumber(digit)} در ستون یکان، مهره‌ها را درست بچین.",
            startNumber = 0, operand = digit.toLong(), operationSymbol = "BUILD",
            requiresComplement = false, expectedNumber = digit.toLong(),
            difficulty = if (digit >= 5) 2 else 1,
            explanationFa = if (digit >= 5) {
                "مهره ۵ را به سمت خط میانی بیاور و ${faDigitWord(digit % 5)} مهره پایینی بالا بده."
            } else {
                "${faDigitWord(digit)} مهره پایینی را به سمت خط میانی بده."
            },
            variantId = "NB_units_v$variant",
        )
    }

    // ── L0/L1: حرکت مهره در ستون یکان ──
    private fun moveUnitsRod(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val variant = index % 4
        return when (variant) {
            0 -> {
                // حرکت تک‌گامی ساده
                val start = rng.nextInt(0, 10)
                val direction = if (rng.nextBoolean()) 1 else -1
                val op = rng.nextInt(1, 5)
                val target = (start + direction * op).coerceIn(0, 9)
                val delta = target - start
                if (delta == 0) return moveUnitsRod(id, skillId, format, guided, level, rng, index)
                val symbol = if (delta > 0) "+" else "-"
                val realOp = if (delta > 0) delta else -delta
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "چرتکه الان ${faNumber(start)} را نشان می‌دهد؛ ${faNumber(realOp)} ${if (symbol == "+") "اضافه کن" else "کم کن"} تا عدد هدف ساخته شود.",
                    instructionFa = "در ستون یکان حرکت کن؛ عدد هدف پنهان است و باید با حساب پیدا شود!",
                    startNumber = start.toLong(), operand = realOp.toLong(), operationSymbol = symbol,
                    requiresComplement = false, expectedNumber = target.toLong(),
                    difficulty = 1.coerceAtLeast(if (start < 5 && target >= 5) 2 else 1),
                    explanationFa = "از ${faNumber(start)}، ${faNumber(realOp)} ${if (symbol == "+") "اضافه" else "کم"} می‌کنیم و به ${faNumber(target)} می‌رسیم.",
                    variantId = "BM_units_single",
                )
            }
            1 -> {
                // حرکت با عبور از مرز ۵ (مکمل ۵ درون ستون)
                val start = rng.nextInt(1, 5)
                val op = rng.nextInt(5 - start, 5) // op ≤ ۴ ⇒ مکمل ۵ واقعی
                val target = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "از ${faNumber(start)} شروع کن و ${faNumber(op)} اضافه کن؛ مرز ۵ با مکمل رد می‌شود.",
                    instructionFa = "مکمل ۵: مهره ۵ را فعال و ${faNumber(5 - op)} مهره پایینی را خاموش کن.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = target.toLong(),
                    difficulty = 2,
                    explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(target)}؛ عبور از ۵ با مکمل پنج انجام شد.",
                    variantId = "BM_units_cross5",
                )
            }
            2 -> {
                // بازگشت به صفر (پاک‌سازی کامل)
                val start = rng.nextInt(3, 10)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "چرتکه روی ${faNumber(start)} است؛ همه مهره‌ها را جمع کن تا صفر شود.",
                    instructionFa = "تمام مهره‌های فعال را به حالت اول برگردان.",
                    startNumber = start.toLong(), operand = start.toLong(), operationSymbol = "-",
                    requiresComplement = false, expectedNumber = 0L,
                    difficulty = 2,
                    explanationFa = "${faNumber(start)} − ${faNumber(start)} = ۰؛ همه مهره‌ها پایین آمدند.",
                    variantId = "BM_units_to_zero",
                )
            }
            else -> {
                // زنجیره دومرحله‌ای درون ستون یکان
                val a = rng.nextInt(1, 5)
                val op1 = rng.nextInt(1, 10 - a)
                val mid = a + op1
                val down = rng.nextInt(1, mid + 1)
                val end = mid - down
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "از ${faNumber(a)} شروع کن؛ ${faNumber(op1)} اضافه و بعد ${faNumber(down)} کم کن.",
                    instructionFa = "دو گام پشت‌سرهم در ستون یکان؛ عدد نهایی را بنویس.",
                    startNumber = a.toLong(), operand = down.toLong(), operationSymbol = "-",
                    requiresComplement = false, expectedNumber = end.toLong(),
                    difficulty = 3,
                    explanationFa = "${faNumber(a)} + ${faNumber(op1)} = ${faNumber(mid)}؛ ${faNumber(mid)} − ${faNumber(down)} = ${faNumber(end)}.",
                    chainSteps = listOf(
                        ChainStep(a.toLong(), op1.toLong(), "+", mid.toLong()),
                        ChainStep(mid.toLong(), down.toLong(), "-", end.toLong()),
                    ),
                    variantId = "BM_units_two_step",
                )
            }
        }
    }

    // ── L0/L1: عملیات مستقیم تک‌رقمی (چهار واریانت معنایی: جمع/تفریق/صفر/دوبل) ──
    private fun unitsDirect(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                val (start, op, needsFive) = unitsAddPair(level, rng)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} + ${faNumber(op)} = ؟",
                    instructionFa = "روی چرتکه از ${faNumber(start)} شروع کن و ${faNumber(op)} اضافه کن.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = needsFive, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "شروع ${faNumber(start)} + ${faNumber(op)} = ${faNumber(expected)}" + if (needsFive) " (با کمک مهره ۵)" else "",
                    variantId = "DO_units_add",
                )
            }
            1 -> {
                val (start, op, crossedFive) = unitsSubPair(level, rng)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} − ${faNumber(op)} = ؟",
                    instructionFa = "روی چرتکه از ${faNumber(start)} شروع کن و ${faNumber(op)} کم کن.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = crossedFive, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(expected)}" + if (crossedFive) " (مهره ۵ خاموش شد)" else "",
                    variantId = "DO_units_sub",
                )
            }
            2 -> {
                // خاموش‌کردن کامل: بازگشت به صفر (هدف آموزشی: چگونگی خالی‌کردن ستون)
                val start = rng.nextInt(level.coerceAtLeast(2), 10)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "چرتکه روی ${faNumber(start)} است؛ همهٔ مهره‌ها را خاموش کن: ${faNumber(start)} − ${faNumber(start)} = ؟",
                    instructionFa = "تمام مهره‌های فعال ستون یکان را پایین بیاور تا صفر شود.",
                    startNumber = start.toLong(), operand = start.toLong(), operationSymbol = "-",
                    requiresComplement = start >= 5, expectedNumber = 0L,
                    difficulty = level,
                    explanationFa = "${faNumber(start)} − ${faNumber(start)} = ۰؛ ستون کامل خاموش شد.",
                    variantId = "DO_units_to_zero",
                )
            }
            else -> {
                // دوبل: جمع عدد با خودش (شالودهٔ ضرب؛ تشخیص الگوی قرینگی مهره‌ها)
                val a = rng.nextInt(1 + level.coerceAtMost(3), 4 + level.coerceAtMost(3))
                val expected = a + a
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(a)} + ${faNumber(a)} = ؟ (عدد با خودش جمع می‌شود)",
                    instructionFa = "همان عدد را دو بار روی ستون یکان بگذار.",
                    startNumber = a.toLong(), operand = a.toLong(), operationSymbol = "+",
                    requiresComplement = a + a > 5, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "دوبل: ${faNumber(a)} + ${faNumber(a)} = ${faNumber(expected)}.",
                    variantId = "DO_units_double",
                )
            }
        }
    }

    // ── L0/L1: سرعتی تک‌رقمی (چهار واریانت معنایی) ──
    private fun speedUnits(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val timeGoal = "هدف زمانی: کمتر از ${faNumber((10 - level * 2).coerceAtLeast(4))} ثانیه برای هر پاسخ."
        return when (index % 4) {
            0 -> {
                val (start, op, needsFive) = unitsAddPair(level, rng)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} + ${faNumber(op)} = ؟",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = needsFive, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_units_add",
                )
            }
            1 -> {
                val (start, op, crossed) = unitsSubPair(level, rng)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} − ${faNumber(op)} = ؟",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = crossed, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_units_sub",
                )
            }
            2 -> {
                // سرعتی مکمل ۵: عبور از مرز ۵ در یک نگاه
                val start = rng.nextInt(2, 5)
                val op = rng.nextInt(5 - start, 5)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} + ${faNumber(op)} = ؟ (با مکمل ۵)",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}؛ مرز ۵ با مکمل.",
                    variantId = "SP_units_c5",
                )
            }
            else -> {
                // پاک‌سازی سریع: خاموش‌کردن کامل ستون در یک حرکت
                val start = rng.nextInt(3 + level.coerceAtLeast(0), 10)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} − ${faNumber(start)} = ؟ (خاموش کامل)",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = start.toLong(), operationSymbol = "-",
                    requiresComplement = start >= 5, expectedNumber = 0L,
                    difficulty = level,
                    explanationFa = "پاسخ سریع: ۰؛ ستون خاموش شد.",
                    variantId = "SP_units_zero",
                )
            }
        }
    }

    // ── L1: تشخیص ادعا روی ستون یکان (چهار واریانت معنایی) ──
    private fun detectUnitsClaim(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                // ادعای خواندن چرتکه — کلید با claimNumber مهر می‌شود
                val trueDigit = rng.nextInt(0, 10)
                val claimIsTrue = level >= 2 || rng.nextBoolean()
                val claimed = if (claimIsTrue) trueDigit else (trueDigit + rng.nextInt(1, 10)) % 10
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "این چرتکه عدد ${faNumber(claimed)} را نشان می‌دهد؟ درست یا نادرست؟",
                    instructionFa = "خودت مهره‌ها را بشمار؛ ۱ برای درست، ۰ برای نادرست.",
                    startNumber = claimed.toLong(), operand = trueDigit.toLong(), operationSymbol = "DETECT",
                    requiresComplement = false,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueDigit.toLong()),
                    difficulty = level.coerceAtLeast(1),
                    explanationFa = if (claimIsTrue) {
                        "بله؛ مقدار واقعی مهره‌ها ${faNumber(trueDigit)} است و ادعا درست بود."
                    } else {
                        "نادرست؛ مقدار واقعی مهره‌ها ${faNumber(trueDigit)} است نه ${faNumber(claimed)}."
                    },
                    variantId = "ED_units_read",
                    claimNumber = trueDigit.toLong(),
                )
            }
            1 -> {
                // ادعای نتیجه جمع
                val (start, op, _) = unitsAddPair(level.coerceAtMost(3), rng)
                val trueSum = start + op
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueSum else {
                    if (trueSum >= 9) trueSum - rng.nextInt(1, 4) else trueSum + rng.nextInt(1, 10 - trueSum)
                }
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "روی چرتکه حساب کن؛ ۱ برای درست، ۰ برای نادرست.",
                    startNumber = claimed.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
                    requiresComplement = false,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueSum.toLong()),
                    difficulty = level.coerceAtLeast(1),
                    explanationFa = "مقدار واقعی ${faNumber(start)} + ${faNumber(op)} = ${faNumber(trueSum)} است؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"} بود.",
                    variantId = "ED_units_sum",
                    claimNumber = trueSum.toLong(),
                )
            }
            2 -> {
                // ادعای نتیجه تفریق یکانی (ساختار جدید نسبت به جمع)
                val (start, op, _) = unitsSubPair(level.coerceAtMost(3), rng)
                val trueDiff = start - op
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueDiff else {
                    if (trueDiff >= 9) trueDiff - rng.nextInt(1, 4) else trueDiff + rng.nextInt(1, 10 - trueDiff)
                }
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "کم‌کردن را روی مهره‌ها ببین؛ ۱ برای درست، ۰ برای نادرست.",
                    startNumber = claimed.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
                    requiresComplement = false,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueDiff.toLong()),
                    difficulty = level.coerceAtLeast(1),
                    explanationFa = "مقدار واقعی ${faNumber(start)} − ${faNumber(op)} = ${faNumber(trueDiff)} است؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"} بود.",
                    variantId = "ED_units_diff",
                    claimNumber = trueDiff.toLong(),
                )
            }
            else -> {
                // ادعای دوبل: عدد با خودش جمع شده (الگوی قرینگی؛ بازه با سطح)
                val a = rng.nextInt(1, 2 + level * 2)
                val trueSum = a + a
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueSum else {
                    if (trueSum >= 9) trueSum - rng.nextInt(1, 4) else trueSum + rng.nextInt(1, 10 - trueSum)
                }
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(a)} + ${faNumber(a)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "دوبل را با مهره‌های قرینه بسنج؛ ۱ برای درست، ۰ برای نادرست.",
                    startNumber = claimed.toLong(), operand = a.toLong(), operationSymbol = "DETECT",
                    requiresComplement = false,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueSum.toLong()),
                    difficulty = level.coerceAtLeast(1),
                    explanationFa = "دوبل درست: ${faNumber(a)} + ${faNumber(a)} = ${faNumber(trueSum)}؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"} بود.",
                    variantId = "ED_units_double",
                    claimNumber = trueSum.toLong(),
                )
            }
        }
    }

    // ── L1/L2: شنیداری (چهار واریانت معنایی: ساخت/جمع/تفریق/گام) ──
    private fun listenUnits(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val note = "بدون نگاه به متنِ عدد؛ فقط با گوش. اگر گوینده در دسترس نبود، عدد به‌صورت نوشتاری نشان داده می‌شود."
        return when (index % 4) {
            0 -> {
                val n = rng.nextInt(0, 4 + level * 2)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "عدد یک‌رقمی شنیده می‌شود؛ روی چرتکه بسازش. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = note,
                    startNumber = 0, operand = n.toLong(), operationSymbol = "BUILD",
                    requiresComplement = false, expectedNumber = n.toLong(),
                    difficulty = 1,
                    voiceFa = faDigitWord(n),
                    explanationFa = "عدد شنیده‌شده ${faNumber(n)} بود.",
                    variantId = "LI_units_build",
                )
            }
            1 -> {
                // دو عدد تک‌رقمی پشت‌سرهم؛ جمع (سرعت شنیداری)
                val a = rng.nextInt(0, 2 + level * 2)
                val b = rng.nextInt(0, (9 - a).coerceAtLeast(1))
                val expected = a + b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "دو عدد تک‌رقمی پشت‌سرهم می‌شنوی؛ جمعشان را ثبت کن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = note,
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "+",
                    requiresComplement = a + b > 5, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(1),
                    voiceFa = "${faDigitWord(a)} به‌علاوهٔ ${faDigitWord(b)}",
                    explanationFa = "شنیداری: ${faNumber(a)} + ${faNumber(b)} = ${faNumber(expected)}.",
                    variantId = "LI_units_sum",
                )
            }
            2 -> {
                // تفریق شنیداری یکانی
                val a = rng.nextInt(1 + level.coerceAtMost(2), 10)
                val b = rng.nextInt(1, a)
                val expected = a - b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "کم‌کردن شنیداری: اولی را بشنو، بعد دومی را کم کن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = note,
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "-",
                    requiresComplement = a <= 4 && b <= 4 && a - b < 0 || (a % 5 < b && b <= 4), expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(1),
                    voiceFa = "${faDigitWord(a)} منهای ${faDigitWord(b)}",
                    explanationFa = "شنیداری: ${faNumber(a)} − ${faNumber(b)} = ${faNumber(expected)}.",
                    variantId = "LI_units_diff",
                )
            }
            else -> {
                // گام: عدد شنیده + ۱ (درک پس‌وحرف عددی)
                val n = rng.nextInt(level * 2, 9)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "عدد شنیده می‌شود؛ یکی بیشترش را ثبت کن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = note,
                    startNumber = n.toLong(), operand = 1L, operationSymbol = "+",
                    requiresComplement = false, expectedNumber = n + 1L,
                    difficulty = level.coerceAtLeast(1),
                    voiceFa = faDigitWord(n),
                    explanationFa = "شنیده‌شده ${faNumber(n)} + ۱ = ${faNumber(n + 1)}.",
                    variantId = "LI_units_step",
                )
            }
        }
    }

    // ── L2: ساخت دورقمی (واریانت‌ها) ──
    private fun buildMultiDigit(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val variant = index % 6
        val n = when (level) {
            1 -> rng.nextInt(10, 50)
            2 -> rng.nextInt(10, 90)
            else -> rng.nextInt(11, 100)
        }
        val prompt = when (variant) {
            0 -> pick(rng, buildTemplates).format(faNumber(n))
            1 -> "این عدد شنیده می‌شود: «${faTwoDigit(n.toLong())}» — روی چرتکه بساز."
            2 -> "عدد ${faNumber(n)} یعنی ${faNumber(n / 10)} دهگان و ${faNumber(n % 10)} یکان؛ بسازش."
            3 -> "بین ${faNumber(n - 1)} و ${faNumber(n + 1)} این عدد است: ${faNumber(n)} — نمایشش بده."
            4 -> "چرتکه را روی ${faNumber(n)} تنظیم کن؛ به ستون دهگان دقت کن."
            else -> "با ${faNumber(n / 10)} مهره دهگان و ${faNumber(n % 10)} مهره یکان، عدد موردنظر را بساز."
        }
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = prompt,
            instructionFa = "ستون دهگان و یکان را جدا کن؛ هر رقم در ستون خودش.",
            startNumber = 0, operand = n.toLong(), operationSymbol = "BUILD",
            requiresComplement = false, expectedNumber = n.toLong(),
            difficulty = level,
            explanationFa = "${faNumber(n)} = ${faNumber(n / 10)}×۱۰ + ${faNumber(n % 10)}.",
            variantId = "NB_two_digit_v$variant",
        )
    }

    // ── L2: خواندن چندرقمی (واریانت‌ها؛ بازهٔ عدد با سطح — B-4) ──
    private fun readMultiDigit(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val n = when (level) {
            1, 2 -> rng.nextInt(10, 50)
            else -> rng.nextInt(50, 100)
        }
        val tens = n / 10
        val ones = n % 10
        val variant = index % 6
        val prompt = when (variant) {
            0 -> pick(rng, readTemplates)
            1 -> pick(rng, listOf(
                "ارزش ستون دهگان در این چرتکه چند است؟",
                "مهره‌های دهگان را بشمار: ارزش ستون دهگان چند می‌شود؟",
                "به ستون دوم نگاه کن؛ هر مهره‌اش ۱۰ است. ارزشش چند است؟",
            ))
            2 -> pick(rng, listOf(
                "در ستون یکان چه رقمی دیده می‌شود؟",
                "فقط ستون یکان را بخوان؛ چه رقمی می‌بینی؟",
                "مهره‌های پایینی ستون آخر را بشمار و رقمش را بنویس.",
            ))
            3 -> pick(rng, listOf(
                "کدام ستون فعال‌تر است، دهگان یا یکان؟ عدد کل را هم بنویس.",
                "ستون پرکارتر کدام است؟ بعد عدد کامل چرتکه را بنویس.",
                "مقایسه کن: دهگان پرتر است یا یکان؟ عدد کل را ثبت کن.",
            ))
            4 -> "عدد این چرتکه را بخوان: دهگانش ${faNumber(tens)} و یکانش ${faNumber(ones)} است."
            else -> pick(rng, listOf(
                "مقدار کل چرتکه را تشخیص بده و رقم‌هایش را جدا کن.",
                "عدد کامل را بخوان و بگو هر رقم در کدام ستون است.",
                "مهره‌های هر ستون را جمع کن و عدد نهایی را بنویس.",
            ))
        }
        val expected = when (variant) {
            1 -> tens.toLong()
            2 -> ones.toLong()
            else -> n.toLong()
        }
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = prompt,
            instructionFa = "ارزش مکانی: هر مهره در ستون دهگان ۱۰ برابر ستون یکان ارزش دارد.",
            startNumber = 0, operand = expected, operationSymbol = "READ",
            requiresComplement = false, expectedNumber = expected,
            difficulty = level.coerceAtLeast(2),
            explanationFa = "عدد چرتکه ${faNumber(n)} است (دهگان ${faNumber(tens)}، یکان ${faNumber(ones)}).",
            variantId = "BR_multi_v$variant",
        )
    }

    // ── L2: حرکت دهگان مستقیم (عملوند با سطح — B-4) ──
    private fun moveTensDirect(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val variant = index % 4
        val start = rng.nextInt(0, 6) * 10
        val opTens = when (level) {
            1, 2 -> rng.nextInt(1, 4)                    // ۱۰..۳۰
            else -> rng.nextInt(4, 10 - start / 10).coerceAtLeast(4) // ۴۰+
        }
        val op = opTens * 10
        val target = start + op
        val prompt = when (variant) {
            0 -> "چرتکه روی ${faNumber(start)} است؛ ${faNumber(op)} اضافه کن."
            1 -> "از ${faNumber(start)} به سمت ${faNumber(target)} برو: ${faNumber(op)} اضافه کردن کافی است؟ حساب کن."
            2 -> "مهره‌های دهگان را ${faNumber(opTens)} گام بالا ببر: عدد جدید چیست؟"
            else -> "شروع از ${faNumber(start)} با ${faNumber(op)} بیشتر — کجا می‌رسیم؟"
        }
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = prompt,
            instructionFa = "در ستون دهگان حرکت کن؛ هر مهره دهگان = ۱۰ واحد.",
            startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
            requiresComplement = false, expectedNumber = target.toLong(),
            difficulty = level.coerceAtLeast(2),
            explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(target)}.",
            variantId = "BM_tens_v$variant",
        )
    }

    // ── L2: عملیات مستقیم دورقمی (عملوند ستون-امن؛ چهار واریانت معنایی) ──
    private fun twoDigitDirect(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                val start = rng.nextInt(10, 90)
                val u = rng.nextInt(0, 10 - start % 10)          // یکان: بدون سرریز
                val t = rng.nextInt(0, 10 - start / 10)          // دهگان: بدون سرریز
                val op = (t * 10 + u).coerceAtLeast(1)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} + ${faNumber(op)} = ؟",
                    instructionFa = "هر رقم در ستون خودش؛ بدون انتقال بین ستون‌ها.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(expected)} (بدون مکمل).",
                    variantId = "DO_two_add",
                )
            }
            1 -> {
                val start = rng.nextInt(20, 99)
                val u = rng.nextInt(0, start % 10 + 1)           // یکان: بدون قرض
                val t = rng.nextInt(0, start / 10 + 1)           // دهگان: بدون قرض
                val op = (t * 10 + u).coerceAtLeast(1)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} − ${faNumber(op)} = ؟",
                    instructionFa = "هر رقم در ستون خودش؛ بدون قرض گرفتن.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(expected)} (بدون مکمل).",
                    variantId = "DO_two_sub",
                )
            }
            2 -> {
                // دوبل دورقمی: همان عدد دو بار (شالودهٔ ضرب در مقیاس بزرگ‌تر؛ بازه با سطح)
                val a = rng.nextInt(11 + level * 10, 45 + level * 15)
                val expected = a + a
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(a)} + ${faNumber(a)} = ؟ (دوبل دورقمی)",
                    instructionFa = "همان عدد را دو بار روی چرتکه بگذار؛ دهگان و یکان هر دو بالا می‌روند.",
                    startNumber = a.toLong(), operand = a.toLong(), operationSymbol = "+",
                    requiresComplement = a % 10 * 2 >= 10, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "دوبل: ${faNumber(a)} + ${faNumber(a)} = ${faNumber(expected)}.",
                    variantId = "DO_two_double",
                )
            }
            else -> {
                // تکمیل به ۱۰۰ (ایستگاه بعدی — مکمل صد؛ بازه با سطح)
                val a = rng.nextInt(15 + level * 10, 95)
                val op = 100 - a
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "چرتکه روی ${faNumber(a)} است؛ تا ${faNumber(100)} چقدر مانده؟",
                    instructionFa = "ایستگاه بعدی ۱۰۰ است؛ مکمل صد را بساز.",
                    startNumber = a.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = 100L,
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "${faNumber(a)} + ${faNumber(op)} = ۱۰۰؛ تکمیل به عدد گرد.",
                    variantId = "DO_two_to100",
                )
            }
        }
    }

    // ── L2: شنیداری دورقمی (چهار واریانت معنایی) ──
    private fun listenTwoDigit(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val note = "عدد دورقمی شنیده می‌شود؛ ستون‌ها را جدا بساز."
        return when (index % 4) {
            0 -> {
                val n = rng.nextInt(10, 40 + level * 15)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "عدد دورقمی شنیده می‌شود؛ هر رقم در ستون خودش. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = note,
                    startNumber = 0, operand = n.toLong(), operationSymbol = "BUILD",
                    requiresComplement = false, expectedNumber = n.toLong(),
                    difficulty = 2,
                    voiceFa = faTwoDigit(n.toLong()),
                    explanationFa = "عدد شنیده‌شده ${faNumber(n)} بود.",
                    variantId = "LI_two_build",
                )
            }
            1 -> {
                // جمع شنیداری دورقمی + تک‌رقمی (ارزش مکانی حین شنیدن)
                val a = rng.nextInt(10, 90)
                val b = rng.nextInt(1, 9)
                val expected = a + b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "دو عدد می‌شنوی: اولی دورقمی، دومی یکان؛ جمعشان را ثبت کن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = note,
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "+",
                    requiresComplement = a % 10 + b > 9, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = "${faTwoDigit(a.toLong())} به‌علاوهٔ ${faDigitWord(b)}",
                    explanationFa = "شنیداری: ${faNumber(a)} + ${faNumber(b)} = ${faNumber(expected)}.",
                    variantId = "LI_two_sum",
                )
            }
            2 -> {
                // تفریق شنیداری دورقمی − یکان
                val a = rng.nextInt(15, 95)
                val b = rng.nextInt(1, 9).coerceAtMost(a - 1)
                val expected = a - b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "شنیداری کم‌کردن: دورقمی شنیده می‌شود، بعد یکی کم کن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = note,
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "-",
                    requiresComplement = a % 10 < b, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = "${faTwoDigit(a.toLong())} منهای ${faDigitWord(b)}",
                    explanationFa = "شنیداری: ${faNumber(a)} − ${faNumber(b)} = ${faNumber(expected)}.",
                    variantId = "LI_two_diff",
                )
            }
            else -> {
                // ساخت ارزش مکانی: فقط دهگان‌ها (تمرکز ستونی)
                val n = rng.nextInt(10 + level * 20, 100)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "عدد دورقمی می‌شنوی؛ فقط مهره‌های دهگانش را بساز. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = note,
                    startNumber = 0, operand = (n / 10).toLong(), operationSymbol = "BUILD",
                    requiresComplement = false, expectedNumber = (n / 10).toLong(),
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = faTwoDigit(n.toLong()),
                    explanationFa = "دهگانِ عدد شنیده‌شده (${faNumber(n)}) = ${faNumber(n / 10)} بود.",
                    variantId = "LI_two_tens_only",
                )
            }
        }
    }

    // ── L3: حرکت با مکمل پنج (فقط حالت‌های مکمل واقعی) ──
    private fun complementFiveMove(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val variant = index % 4
        return if (variant < 2) {
            // جمع با مکمل ۵: op ≤ ۴ و (start%۵ + op) > ۴ ⇒ مهره‌های پایینی ناکافی
            val start = rng.nextInt(1, 5)
            val op = rng.nextInt(5 - start, 5)
            val target = start + op
            GeneratedExercise(
                id = id, skillId = skillId, format = format, guided = guided,
                promptFa = if (variant == 0) "از ${faNumber(start)} به عددی بزرگ‌تر برس: ${faNumber(op)} اضافه کن (با مکمل ۵)."
                else "مهره ۵ کمکت می‌کند: ${faNumber(start)} + ${faNumber(op)} = ؟",
                instructionFa = "مکمل ۵: چون ${faNumber(op)} = ۵ − ${faNumber(5 - op)}، مهره ۵ را روشن و ${faNumber(5 - op)} مهره پایینی را خاموش کن.",
                startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                requiresComplement = true, expectedNumber = target.toLong(),
                difficulty = level.coerceAtLeast(2),
                explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(target)}؛ با مکمل ۵ (مهره ۵ روشن، ${faNumber(5 - op)} مهره پایینی خاموش).",
                variantId = if (variant == 0) "BM_c5_add_direct" else "BM_c5_add_question",
            )
        } else {
            // تفریق با خروج واقعی از ۵: start در ۵..۸، op ≤ ۴ و (start%۵) < op
            val start = rng.nextInt(5, 9)
            val op = rng.nextInt(start % 5 + 1, 5)
            val target = start - op
            GeneratedExercise(
                id = id, skillId = skillId, format = format, guided = guided,
                promptFa = if (variant == 2) "${faNumber(start)} − ${faNumber(op)} = ؟ (مهره ۵ باید خاموش شود)"
                else "از ${faNumber(start)}، ${faNumber(op)} کم کن؛ به مکمل ۵ دقت کن.",
                instructionFa = "خروج از ۵: مهره ۵ را خاموش و ${faNumber(5 - op)} مهره پایینی را روشن کن.",
                startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                requiresComplement = true, expectedNumber = target.toLong(),
                difficulty = (level + 1).coerceAtMost(4),
                explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(target)}؛ خروج از ۵ با مکمل انجام شد.",
                variantId = if (variant == 2) "BM_c5_sub_direct" else "BM_c5_sub_question",
            )
        }
    }

    // ── L3: مقایسه بدون مکمل ──
    private fun contrastNoComplement(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                val start = rng.nextInt(0, 6)
                val op = rng.nextInt(1, 5)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "این یکی مکمل نمی‌خواهد: ${faNumber(start)} + ${faNumber(op)} = ؟",
                    instructionFa = "چون از مرز ۵ عبور نمی‌کنیم، فقط مهره‌های پایینی حرکت می‌کنند.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(1),
                    explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(expected)} — بدون مکمل.",
                    variantId = "DO_contrast_add",
                )
            }
            1 -> {
                val startS = rng.nextInt(4, 10)
                val opS = rng.nextInt(1, (startS % 5).coerceAtLeast(1) + 1).coerceAtMost(startS)
                val expected = startS - opS
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "تفریق ساده بدون مکمل: ${faNumber(startS)} − ${faNumber(opS)} = ؟",
                    instructionFa = "اگر از ۵ عبور نکنیم فقط مهره‌های پایینی پایین می‌آیند.",
                    startNumber = startS.toLong(), operand = opS.toLong(), operationSymbol = "-",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(1),
                    explanationFa = "${faNumber(startS)} − ${faNumber(opS)} = ${faNumber(expected)} — بدون مکمل.",
                    variantId = "DO_contrast_sub",
                )
            }
            2 -> {
                // جمع قرینه (جابجایی): همان جفت با ترتیب معکوس — درک جابجایی
                val a = rng.nextInt(1, 6)
                val b = rng.nextInt(1, 9 - a).coerceAtLeast(1)
                val expected = a + b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "ترتیب فرق دارد، جواب همان است: ${faNumber(b)} + ${faNumber(a)} = ؟",
                    instructionFa = "جابجایی جمع: با مهره‌ها امتحان کن؛ نتیجه یکی است.",
                    startNumber = b.toLong(), operand = a.toLong(), operationSymbol = "+",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(1),
                    explanationFa = "${faNumber(a)} + ${faNumber(b)} = ${faNumber(b)} + ${faNumber(a)} = ${faNumber(expected)}.",
                    variantId = "DO_contrast_commutative",
                )
            }
            else -> {
                // خاموش‌سازی بدون مکمل: عدد ≤ ۴ (فقط مهره‌های پایینی خاموش می‌شوند)
                val startZ = rng.nextInt(1, 2 + level.coerceAtLeast(1) * 1).coerceIn(1, 4)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "بدون مکمل تا صفر: ${faNumber(startZ)} − ${faNumber(startZ)} = ؟",
                    instructionFa = "فقط مهره‌های پایینی خاموش می‌شوند؛ مهره ۵ در کار نیست.",
                    startNumber = startZ.toLong(), operand = startZ.toLong(), operationSymbol = "-",
                    requiresComplement = false, expectedNumber = 0L,
                    difficulty = level.coerceAtLeast(1),
                    explanationFa = "${faNumber(startZ)} − ${faNumber(startZ)} = ۰ — بدون مکمل.",
                    variantId = "DO_contrast_zero",
                )
            }
        }
    }

    // ── L3: تشخیص ادعای مکمل ──
    private fun detectComplementClaim(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                val (start, op, _) = unitsAddPair(2, rng)
                val trueSum = start + op
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueSum else {
                    if (trueSum >= 9) trueSum - rng.nextInt(1, 3) else trueSum + rng.nextInt(1, 10 - trueSum)
                }
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "این جمع از مرز ۵ می‌گذرد؛ حواست به مکمل ۵ باشد (۱=درست، ۰=نادرست).",
                    startNumber = claimed.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
                    requiresComplement = true,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueSum.toLong()),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "مقدار واقعی ${faNumber(trueSum)} است؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"} بود.",
                    variantId = "ED_c5_sum",
                    claimNumber = trueSum.toLong(),
                )
            }
            1 -> {
                // ادعای تفریق با خروج از ۵
                val (start, op, _) = unitsSubPair(2, rng)
                val trueDiff = start - op
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueDiff else {
                    if (trueDiff >= 9) trueDiff - rng.nextInt(1, 3) else trueDiff + rng.nextInt(1, 10 - trueDiff)
                }
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "خروج از ۵ در تفریق؛ با مکمل بسنج (۱=درست، ۰=نادرست).",
                    startNumber = claimed.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
                    requiresComplement = true,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueDiff.toLong()),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "مقدار واقعی ${faNumber(trueDiff)} است؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"} بود.",
                    variantId = "ED_c5_sub",
                    claimNumber = trueDiff.toLong(),
                )
            }
            2 -> {
                // ادعای دوبل در حوزهٔ مکمل
                val a = rng.nextInt(3, 7)
                val trueSum = a + a
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueSum else {
                    if (trueSum >= 15) trueSum - rng.nextInt(1, 5) else trueSum + rng.nextInt(1, 6)
                }
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(a)} + ${faNumber(a)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "دوبل با مهره ۵؛ قرینگی را بسنج (۱=درست، ۰=نادرست).",
                    startNumber = claimed.toLong(), operand = a.toLong(), operationSymbol = "DETECT",
                    requiresComplement = true,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueSum.toLong()),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "دوبل درست: ${faNumber(trueSum)}؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"} بود.",
                    variantId = "ED_c5_double",
                    claimNumber = trueSum.toLong(),
                )
            }
            else -> {
                // ادعای خواندن در حوزهٔ مکمل (مهره ۵ فعال/غیرفعال)
                val trueDigit = rng.nextInt(5, 10)
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueDigit else (trueDigit + rng.nextInt(1, 6)) % 10
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "این چرتکه عدد ${faNumber(claimed)} را نشان می‌دهد؟ با مهره ۵ بسنج (۱=درست، ۰=نادرست).",
                    instructionFa = "مهره ۵ و پایینی‌ها را بشمار.",
                    startNumber = claimed.toLong(), operand = trueDigit.toLong(), operationSymbol = "DETECT",
                    requiresComplement = true,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueDigit.toLong()),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "مقدار واقعی ${faNumber(trueDigit)} است؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"} بود.",
                    variantId = "ED_c5_read",
                    claimNumber = trueDigit.toLong(),
                )
            }
        }
    }

    // ── L3: شنیداری/سرعتی مکمل (چهار واریانت معنایی شنیداری) ──
    private fun listenComplementAdd(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                val (start, op, _) = unitsAddPair(2, rng)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "جمع شنیداری از مرز ۵: ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faDigitWord(start)} به‌علاوهٔ ${faDigitWord(op)}». با مکمل ۵ حساب کن.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = 2,
                    voiceFa = "${faDigitWord(start)} به‌علاوهٔ ${faDigitWord(op)}",
                    explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(expected)}.",
                    variantId = "LI_c5_add",
                )
            }
            1 -> {
                // دوبل شنیداری با مهره ۵
                val a = rng.nextInt(3, 4 + level)
                val expected = a + a
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "دوبل شنیداری: همان عدد دو بار می‌شنوی. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faDigitWord(a)} به‌علاوهٔ ${faDigitWord(a)}».",
                    startNumber = a.toLong(), operand = a.toLong(), operationSymbol = "+",
                    requiresComplement = a + a > 8, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = "${faDigitWord(a)} به‌علاوهٔ ${faDigitWord(a)}",
                    explanationFa = "دوبل شنیداری: ${faNumber(a)} + ${faNumber(a)} = ${faNumber(expected)}.",
                    variantId = "LI_c5_double",
                )
            }
            2 -> {
                // تفریق شنیداری با خروج از ۵
                val (start, op, _) = unitsSubPair(2, rng)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "کم‌کردن شنیداری با خروج از ۵. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faDigitWord(start)} منهای ${faDigitWord(op)}».",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = "${faDigitWord(start)} منهای ${faDigitWord(op)}",
                    explanationFa = "شنیداری: ${faNumber(start)} − ${faNumber(op)} = ${faNumber(expected)}.",
                    variantId = "LI_c5_sub",
                )
            }
            else -> {
                // تکمیل شنیداری به ۱۰
                val a = rng.nextInt(maxOf(2, 8 - level), 8)
                val expected = 10
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "شنیداری تکمیل: تا ده چقدر مانده؟ ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faDigitWord(a)}» — مکمل ده را بساز.",
                    startNumber = a.toLong(), operand = (10 - a).toLong(), operationSymbol = "+",
                    requiresComplement = a > 5, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = faDigitWord(a),
                    explanationFa = "${faNumber(a)} + ${faNumber(10 - a)} = ۱۰؛ مکمل ده.",
                    variantId = "LI_c5_to10",
                )
            }
        }
    }

    private fun speedComplementAdd(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val timeGoal = "زمان هدف: ${faNumber((9 - level).coerceAtLeast(4))} ثانیه؛ مکمل ۵ را خودکار ببین."
        return when (index % 4) {
            0 -> {
                val (start, op, _) = unitsAddPair(level.coerceIn(2, 3), rng)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} + ${faNumber(op)} = ؟ (مکمل ۵)",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_c5_add",
                )
            }
            1 -> {
                // دوبل سریع با مهره ۵
                val a = rng.nextInt(3, 4 + level)
                val expected = a + a
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(a)} + ${faNumber(a)} = ؟ (دوبل)",
                    instructionFa = timeGoal,
                    startNumber = a.toLong(), operand = a.toLong(), operationSymbol = "+",
                    requiresComplement = a + a > 8, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_c5_double",
                )
            }
            2 -> {
                // تفریق سریع با خروج از ۵ (بازه با سطح)
                val (start, op, _) = unitsSubPair(level.coerceIn(2, 3), rng)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} − ${faNumber(op)} = ؟ (خروج از ۵)",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_c5_sub",
                )
            }
            else -> {
                // مکمل ده سریع
                val a = rng.nextInt(maxOf(2, 8 - level), 8)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(a)} + ؟ = ${faNumber(10)} (مکمل ده)",
                    instructionFa = timeGoal,
                    startNumber = a.toLong(), operand = (10 - a).toLong(), operationSymbol = "+",
                    requiresComplement = a > 5, expectedNumber = 10L,
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "پاسخ سریع: ${faNumber(10 - a)}؛ مکمل ده.",
                    variantId = "SP_c5_to10",
                )
            }
        }
    }

    // ── L4: جمع با انتقال (سطح‌محور) ──
    private fun addWithCarryMix(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val variant = index % 3
        return when (level) {
            1, 2 -> {
                // جمع دورقمی + تک‌رقمی بدون انتقال اجباری
                val start = rng.nextInt(10, 60)
                val op = rng.nextInt(1, 10)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = if (variant == 0) "${faNumber(start)} + ${faNumber(op)} = ؟"
                    else "ابتدا دهگان‌ها، بعد یکان‌ها: ${faNumber(start)} + ${faNumber(op)}",
                    instructionFa = if (start % 10 + op >= 10) "یکان‌ها از ۹ می‌گذرند؛ انتقال ۱ به دهگان یادت نره!" else "بدون انتقال؛ هر رقم در ستون خودش.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = start % 10 + op >= 10, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(expected)}.",
                    variantId = if (variant == 0) "DO_carry_two" else "DO_carry_order",
                )
            }
            3, 4 -> {
                // جمع دورقمی + دورقمی با انتقال یکان
                val start = rng.nextInt(15, 80)
                val op = rng.nextInt(11, 99 - start)
                val expected = start + op
                val hasCarry = start % 10 + op % 10 >= 10
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} + ${faNumber(op)} = ؟",
                    instructionFa = if (hasCarry) "انتقال ۱۰ از یکان به دهگان لازم است." else "جمع مستقیم ستون‌ها.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = hasCarry, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(expected)}" + if (hasCarry) " (با انتقال ۱۰)" else "",
                    variantId = "DO_carry_two_two",
                )
            }
            else -> {
                // سه‌رقمی + دورقمی با انتقال
                val start = rng.nextInt(105, 890)
                val op = rng.nextInt(11, 99)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "بزرگ‌ها: ${faNumber(start)} + ${faNumber(op)} = ؟",
                    instructionFa = "سه ستون؛ انتقال‌ها را گام‌به‌گام انجام بده.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = start % 10 + op % 10 >= 10, expectedNumber = expected.toLong(),
                    difficulty = 5,
                    explanationFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(expected)}.",
                    variantId = "DO_carry_three",
                )
            }
        }
    }

    // ── L4: زنجیره جمعی (طول با سطح؛ پرامپت هرگز نتیجه را لو نمی‌دهد) ──
    private fun chainAddition(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val steps = 1 + level // سطح ۱ ⇒ ۲ گام ... سطح ۵ ⇒ ۶ گام
        var cur = rng.nextInt(1, 20)
        val start0 = cur
        val chain = mutableListOf<ChainStep>()
        repeat(steps) {
            val op = rng.nextInt(1, 20)
            val next = cur + op
            chain += ChainStep(cur.toLong(), op.toLong(), "+", next.toLong())
            cur = next
        }
        val variant = index % 6
        val promptExpr = chain.joinToString(" ") { "${faNumber(it.startNumber)} ${it.operationSymbol} ${faNumber(it.operand)}" } + " = ؟"
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${pick(rng, chainTemplates)} $promptExpr",
            instructionFa = "${faNumber(chain.size)} گام جمع؛ فقط نتیجه نهایی را ثبت کن.",
            startNumber = start0.toLong(), operand = chain.last().operand, operationSymbol = "+",
            requiresComplement = false, expectedNumber = cur.toLong(),
            difficulty = level,
            explanationFa = chain.joinToString("؛ ") { "${faNumber(it.startNumber)} ${it.operationSymbol} ${faNumber(it.operand)} = ${faNumber(it.resultNumber)}" },
            chainSteps = chain.toList(),
            variantId = "CO_add_chain_v$variant",
        )
    }

    // ── L4/L6: تشخیص ادعای جمعی ──
    private fun detectAdditionClaim(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val variant = index % 4
        return if (variant == 3 && level >= 3) {
            // ادعای زنجیره (بازه با سطح)
            val a = rng.nextInt(2, 10 + level * 5); val b = rng.nextInt(2, 10 + level * 4); val c = rng.nextInt(2, 10 + level * 3)
            val trueSum = a + b + c
            val claimIsTrue = rng.nextBoolean()
            val claimed = if (claimIsTrue) trueSum else trueSum + rng.nextInt(1, 4)
            GeneratedExercise(
                id = id, skillId = skillId, format = format, guided = guided,
                promptFa = "${faNumber(a)} + ${faNumber(b)} + ${faNumber(c)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                instructionFa = "زنجیره را کامل حساب کن بعد قضاوت کن (۱=درست، ۰=نادرست).",
                startNumber = claimed.toLong(), operand = c.toLong(), operationSymbol = "DETECT",
                requiresComplement = false,
                expectedNumber = expectedDetectFor(claimed.toLong(), trueSum.toLong()),
                difficulty = level.coerceAtLeast(3),
                explanationFa = "مجموع واقعی ${faNumber(trueSum)} است؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"}.",
                variantId = "ED_chain_claim",
                claimNumber = trueSum.toLong(),
            )
        } else {
            // ادعای جمع دو عددی (بازه با سطح — B-4)
            val start = rng.nextInt(minOf(78, 12 + level * 12), 90)
            val op = rng.nextInt(5, 20 + level * 5)
            val trueSum = start + op
            val claimIsTrue = rng.nextBoolean()
            val claimed = if (claimIsTrue) trueSum else trueSum + rng.nextInt(1, 5)
            GeneratedExercise(
                id = id, skillId = skillId, format = format, guided = guided,
                promptFa = "${faNumber(start)} + ${faNumber(op)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                instructionFa = "روی چرتکه بساز و قضاوت کن (۱=درست، ۰=نادرست).",
                startNumber = claimed.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
                requiresComplement = false,
                expectedNumber = expectedDetectFor(claimed.toLong(), trueSum.toLong()),
                difficulty = level.coerceAtLeast(2),
                explanationFa = "مقدار واقعی ${faNumber(trueSum)} است؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"}.",
                variantId = "ED_add_claim_v$variant",
                claimNumber = trueSum.toLong(),
            )
        }
    }

    // ── L4: شنیداری زنجیره جمع ──
    private fun listenAdditionChain(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val note = "شنیداری؛ اگر گوینده در دسترس نبود، متن نوشتاری نشان داده می‌شود."
        return when (index % 4) {
            0 -> {
                val a = rng.nextInt(2, 20)
                val b = rng.nextInt(2, 20)
                val expected = a + b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "دو عدد می‌شنوی؛ جمع را ثبت کن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faSpoken(a.toLong())} به‌علاوهٔ ${faSpoken(b.toLong())}». $note",
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "+",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = "${faSpoken(a.toLong())} به‌علاوهٔ ${faSpoken(b.toLong())}",
                    explanationFa = "${faNumber(a)} + ${faNumber(b)} = ${faNumber(expected)}.",
                    variantId = "LI_add_chain",
                )
            }
            1 -> {
                // جمع دو دورقمی شنیداری (سنگین‌تر)
                val a = rng.nextInt(11 + level * 3, 60)
                val b = rng.nextInt(11, 40)
                val expected = a + b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "دو عدد دورقمی می‌شنوی؛ جمع را ثبت کن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faTwoDigit(a.toLong())} به‌علاوهٔ ${faTwoDigit(b.toLong())}». $note",
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "+",
                    requiresComplement = a % 10 + b % 10 >= 10, expectedNumber = expected.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    voiceFa = "${faTwoDigit(a.toLong())} به‌علاوهٔ ${faTwoDigit(b.toLong())}",
                    explanationFa = "${faNumber(a)} + ${faNumber(b)} = ${faNumber(expected)}.",
                    variantId = "LI_add_two_two",
                )
            }
            2 -> {
                // جمع با انتقال یکان (خطای رایج: فراموشی انتقال)
                val a = rng.nextInt(15, 40 + level * 10)
                val b = rng.nextInt(11 - a % 10, 20)
                val expected = a + b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "شنیداری با انتقال؛ یکان‌ها از ۹ می‌گذرند. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faSpoken(a.toLong())} به‌علاوهٔ ${faSpoken(b.toLong())}». $note",
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    voiceFa = "${faSpoken(a.toLong())} به‌علاوهٔ ${faSpoken(b.toLong())}",
                    explanationFa = "${faNumber(a)} + ${faNumber(b)} = ${faNumber(expected)} (با انتقال ۱۰).",
                    variantId = "LI_add_carry",
                )
            }
            else -> {
                // تکمیل شنیداری به ۱۰۰
                val a = rng.nextInt(20 + level * 5, 90)
                val expected = 100
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "تا صد چقدر مانده؟ شنیداری جواب بده. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faTwoDigit(a.toLong())}» — مکمل صد. $note",
                    startNumber = a.toLong(), operand = (100 - a).toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    voiceFa = faTwoDigit(a.toLong()),
                    explanationFa = "${faNumber(a)} + ${faNumber(100 - a)} = ۱۰۰؛ مکمل صد.",
                    variantId = "LI_add_to100",
                )
            }
        }
    }

    // ── L4/L6: سرعتی جمع (چهار واریانت معنایی) ──
    private fun speedAddition(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val timeGoal = "زمان هدف: ${faNumber((11 - level * 2).coerceAtLeast(4))} ثانیه."
        return when (index % 4) {
            0 -> {
                val start = rng.nextInt(5, 40 + level * 15)
                val op = rng.nextInt(2, 15 + level * 5)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} + ${faNumber(op)} = ؟",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = needsComplementPlus(start.toLong(), op.toLong()),
                    expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_add",
                )
            }
            1 -> {
                // سرعتی با انتقال یکان (بازه با سطح)
                val start = rng.nextInt(15, 40 + level * 10)
                val op = rng.nextInt(11 - start % 10, 25)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} + ${faNumber(op)} = ؟ (انتقال)",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_add_carry",
                )
            }
            2 -> {
                // دوبل سریع
                val a = rng.nextInt(6, 40 + level * 8)
                val expected = a + a
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(a)} + ${faNumber(a)} = ؟ (دوبل)",
                    instructionFa = timeGoal,
                    startNumber = a.toLong(), operand = a.toLong(), operationSymbol = "+",
                    requiresComplement = a % 10 * 2 >= 10, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_add_double",
                )
            }
            else -> {
                // مکمل صد سریع
                val a = rng.nextInt(15, 95)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(a)} + ؟ = ${faNumber(100)} (مکمل صد)",
                    instructionFa = timeGoal,
                    startNumber = a.toLong(), operand = (100 - a).toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = 100L,
                    difficulty = (level + 1).coerceAtMost(5),
                    explanationFa = "پاسخ سریع: ${faNumber(100 - a)}؛ مکمل صد.",
                    variantId = "SP_add_to100",
                )
            }
        }
    }

    // ── L5: تمرین سریع تفریق (چهار واریانت معنایی) ──
    private fun speedSubtraction(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val timeGoal = "زمان هدف: ${faNumber((11 - level * 2).coerceAtLeast(4))} ثانیه."
        return when (index % 4) {
            0 -> {
                val start = rng.nextInt(20, 60 + level * 15)
                val op = rng.nextInt(2, ((start / 2).coerceAtLeast(7)))
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} − ${faNumber(op)} = ؟",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = needsComplementMinus(start.toLong(), op.toLong()),
                    expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}.",
                    variantId = "SP_sub",
                )
            }
            1 -> {
                // قرض از دهگان (خطای رایج: فراموشی قرض)
                val start = rng.nextInt(25, 95)
                val op = rng.nextInt(start % 10 + 1, start % 10 + 11)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} − ${faNumber(op)} = ؟ (قرض)",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    explanationFa = "پاسخ سریع: ${faNumber(expected)}؛ با قرض ۱۰.",
                    variantId = "SP_sub_borrow",
                )
            }
            2 -> {
                // خاموش‌سازی سریع کامل
                val start = rng.nextInt(10 + level * 8, 90)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ${faNumber(start)} − ${faNumber(start)} = ؟ (خاموش کامل)",
                    instructionFa = timeGoal,
                    startNumber = start.toLong(), operand = start.toLong(), operationSymbol = "-",
                    requiresComplement = true, expectedNumber = 0L,
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "پاسخ سریع: ۰؛ ستون‌ها خاموش شدند.",
                    variantId = "SP_sub_zero",
                )
            }
            else -> {
                // معکوس سریع: نتیجه و عملوند شنیده می‌شود؛ عدد اول را بیاب
                val result = rng.nextInt(5 + level * 10, 50 + level * 10)
                val op = rng.nextInt(3, 20)
                val startNum = result + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, speedTemplates)} ؟ − ${faNumber(op)} = ${faNumber(result)} (معکوس)",
                    instructionFa = timeGoal,
                    startNumber = result.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = result % 10 + op % 10 >= 10, expectedNumber = startNum.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    explanationFa = "عدد اول = ${faNumber(result)} + ${faNumber(op)} = ${faNumber(startNum)}.",
                    variantId = "SP_sub_reverse",
                )
            }
        }
    }

    // ── L5: تفریق (ترکیب سطح‌محور) ──
    private fun subtractMix(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val variant = index % 4
        return when (level) {
            1, 2 -> {
                val start = rng.nextInt(20, 90)
                val op = rng.nextInt(1, 10)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = if (variant == 0) "${faNumber(start)} − ${faNumber(op)} = ؟"
                    else "کم کردن روی چرتکه: ${faNumber(start)} − ${faNumber(op)}",
                    instructionFa = "یکان‌ها را کم کن؛ اگر منفی شد یعنی از دهگان قرض بگیر.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = start % 10 < op, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(expected)}.",
                    variantId = if (variant == 0) "DO_sub_two" else "DO_sub_phrase",
                )
            }
            3, 4 -> {
                val start = rng.nextInt(35, 95)
                val op = rng.nextInt(11, 30)
                val expected = start - op
                val borrow = start % 10 < op % 10
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} − ${faNumber(op)} = ؟",
                    instructionFa = if (borrow) "قرض از دهگان لازم است (خروج از ۱۰ در یکان)." else "تفریق مستقیم ستون‌ها.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = borrow, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(expected)}" + if (borrow) " (با قرض ۱۰)" else "",
                    variantId = "DO_sub_borrow",
                )
            }
            else -> {
                val start = rng.nextInt(300, 950)
                val op = rng.nextInt(45, 200)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "تفریق بزرگ: ${faNumber(start)} − ${faNumber(op)} = ؟",
                    instructionFa = "سه ستون؛ قرض‌ها را گام‌به‌گام انجام بده.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = 5,
                    explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(expected)}.",
                    variantId = "DO_sub_three",
                )
            }
        }
    }

    // ── L5: تشخیص ادعای تفریق (چهار واریانت معنایی) ──
    private fun detectSubtractionClaim(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                val start = rng.nextInt(30, 95)
                val op = rng.nextInt(5, 25)
                val trueDiff = start - op
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueDiff else {
                    if (trueDiff <= 0) trueDiff + rng.nextInt(1, 4) else trueDiff - rng.nextInt(1, (trueDiff + 1).coerceAtMost(4))
                }
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "تفریق را روی چرتکه بساز و قضاوت کن (۱=درست، ۰=نادرست).",
                    startNumber = claimed.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
                    requiresComplement = false,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueDiff.toLong()),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "مقدار واقعی ${faNumber(trueDiff)} است؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"}.",
                    variantId = "ED_sub_claim",
                    claimNumber = trueDiff.toLong(),
                )
            }
            1 -> {
                // ادعا روی تفریق با قرض (خطای رایج: فراموشی قرض)
                val start = rng.nextInt(35, 95)
                val op = rng.nextInt(start % 10 + 1, start % 10 + 12)
                val trueDiff = start - op
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueDiff else trueDiff + 10 // خطای کلاسیک: نادیده‌گرفتن قرض
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "قرض از دهگان را بسنج؛ این خطا رایج است (۱=درست، ۰=نادرست).",
                    startNumber = claimed.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
                    requiresComplement = true,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueDiff.toLong()),
                    difficulty = (level + 1).coerceAtMost(5),
                    explanationFa = "مقدار واقعی با قرض = ${faNumber(trueDiff)}؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"}.",
                    variantId = "ED_sub_borrow_claim",
                    claimNumber = trueDiff.toLong(),
                )
            }
            2 -> {
                // ادعای معکوس: عدد اول با نتیجه و عملوند
                val result = rng.nextInt(10, 60)
                val op = rng.nextInt(5, 25)
                val trueStart = result + op
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) trueStart else trueStart + rng.nextInt(1, 10)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(claimed)} − ${faNumber(op)} = ${faNumber(result)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "عدد اول ادعا‌شده را بسنج (۱=درست، ۰=نادرست).",
                    startNumber = result.toLong(), operand = op.toLong(), operationSymbol = "DETECT",
                    requiresComplement = false,
                    expectedNumber = expectedDetectFor(claimed.toLong(), trueStart.toLong()),
                    difficulty = (level + 1).coerceAtMost(5),
                    explanationFa = "عدد اول درست = ${faNumber(result)} + ${faNumber(op)} = ${faNumber(trueStart)}؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"}.",
                    variantId = "ED_sub_reverse_claim",
                    claimNumber = trueStart.toLong(),
                )
            }
            else -> {
                // ادعای خاموش‌سازی کامل (نتیجه صفر)
                val start = rng.nextInt(20, 90)
                val trueDiff = 0L
                val claimIsTrue = rng.nextBoolean()
                val claimed = if (claimIsTrue) 0L else rng.nextInt(1, 10).toLong()
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${faNumber(start)} − ${faNumber(start)} = ${faNumber(claimed)} — ${pick(rng, detectTemplates)}",
                    instructionFa = "خاموش‌سازی کامل ستون‌ها؛ نتیجه را قضاوت کن (۱=درست، ۰=نادرست).",
                    startNumber = claimed, operand = start.toLong(), operationSymbol = "DETECT",
                    requiresComplement = true,
                    expectedNumber = expectedDetectFor(claimed, trueDiff),
                    difficulty = level.coerceAtLeast(2),
                    explanationFa = "هر عدد از خودش کم شود صفر (۰) می‌شود؛ ادعا ${if (claimIsTrue) "درست" else "نادرست"}.",
                    variantId = "ED_sub_zero_claim",
                    claimNumber = trueDiff,
                )
            }
        }
    }

    // ── L5: شنیداری تفریق (چهار واریانت معنایی) ──
    private fun listenSubtraction(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                val start = rng.nextInt(20 + level * 12, 90)
                val op = rng.nextInt(2, 15).coerceAtMost(start - 1)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "تفریق شنیداری دورقمی − تک‌رقمی. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faSpoken(start.toLong())} منهای ${faSpoken(op.toLong())}».",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = "${faSpoken(start.toLong())} منهای ${faSpoken(op.toLong())}",
                    explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(expected)}.",
                    variantId = "LI_sub",
                )
            }
            1 -> {
                // قرض شنیداری (خطای رایج: فراموشی قرض؛ بازه با سطح)
                val start = rng.nextInt(25 + level * 12, 95)
                val op = rng.nextInt(start % 10 + 1, start % 10 + 11)
                val expected = start - op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "شنیداری با قرض؛ یکان‌ها کم نمی‌آورند. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faTwoDigit(start.toLong())} منهای ${faTwoDigit(op.toLong())}».",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "-",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    voiceFa = "${faTwoDigit(start.toLong())} منهای ${faTwoDigit(op.toLong())}",
                    explanationFa = "${faNumber(start)} − ${faNumber(op)} = ${faNumber(expected)} (با قرض ۱۰).",
                    variantId = "LI_sub_borrow",
                )
            }
            2 -> {
                // خاموش‌سازی شنیداری کامل (نتیجه صفر)
                val start = rng.nextInt(10 + level * 8, 95)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "شنیداری خاموش‌سازی؛ نتیجه صفر می‌شود. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «${faTwoDigit(start.toLong())} منهای ${faTwoDigit(start.toLong())}».",
                    startNumber = start.toLong(), operand = start.toLong(), operationSymbol = "-",
                    requiresComplement = true, expectedNumber = 0L,
                    difficulty = level.coerceAtLeast(2),
                    voiceFa = "${faTwoDigit(start.toLong())} منهای ${faTwoDigit(start.toLong())}",
                    explanationFa = "${faNumber(start)} − ${faNumber(start)} = ۰.",
                    variantId = "LI_sub_zero",
                )
            }
            else -> {
                // معکوس شنیداری: نتیجه + عملوند شنیده می‌شود؛ عدد اول؟
                val result = rng.nextInt(5 + level * 8, 40 + level * 8)
                val op = rng.nextInt(2, 15)
                val startNum = result + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "معکوس شنیداری: عدد اول چیست؟ ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری: «؟ منهای ${faSpoken(op.toLong())} = ${faSpoken(result.toLong())}».",
                    startNumber = result.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = false, expectedNumber = startNum.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    voiceFa = "؟ منهای ${faSpoken(op.toLong())} برابر ${faSpoken(result.toLong())}؛ عدد اول چند بود؟",
                    explanationFa = "عدد اول = ${faNumber(result)} + ${faNumber(op)} = ${faNumber(startNum)}.",
                    variantId = "LI_sub_reverse",
                )
            }
        }
    }

    // ── L5/L7: زنجیره مخلوط ──
    private fun chainMixed(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
        steps: Int,
    ): GeneratedExercise {
        var cur = rng.nextInt(20, 60)
        val start0 = cur
        val chain = mutableListOf<ChainStep>()
        repeat(steps.coerceIn(2, 7)) {
            val isAdd = rng.nextBoolean()
            val op = rng.nextInt(2, 25)
            if (isAdd || cur - op < 0) {
                chain += ChainStep(cur.toLong(), op.toLong(), "+", (cur + op).toLong())
                cur += op
            } else {
                chain += ChainStep(cur.toLong(), op.toLong(), "-", (cur - op).toLong())
                cur -= op
            }
        }
        val variant = index % 6
        val promptExpr = chain.joinToString(" ") { "${faNumber(it.startNumber)} ${it.operationSymbol} ${faNumber(it.operand)}" } + " = ؟"
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${pick(rng, chainTemplates)} $promptExpr",
            instructionFa = "زنجیره مخلوط؛ هر گام را روی چرتکه ببین و فقط نتیجه آخر را بنویس.",
            startNumber = start0.toLong(), operand = chain.last().operand, operationSymbol = chain.last().operationSymbol,
            requiresComplement = false, expectedNumber = cur.toLong(),
            difficulty = level.coerceAtLeast(3),
            explanationFa = chain.joinToString("؛ ") { "${faNumber(it.startNumber)} ${it.operationSymbol} ${faNumber(it.operand)} = ${faNumber(it.resultNumber)}" },
            chainSteps = chain.toList(),
            variantId = "CO_mixed_v$variant",
        )
    }

    // ── L6/L7: ذهنی (سطح‌محور) ──
    private fun mentalSmall(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        val variant = index % 6
        return when {
            level <= 2 -> {
                val (start, op, _) = unitsAddPair(level, rng)
                val expected = start + op
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, mentalTemplates)} ${faNumber(start)} + ${faNumber(op)} = ؟",
                    instructionFa = "مهره‌ها را در ذهنت ببین؛ نتیجه را بنویس.",
                    startNumber = start.toLong(), operand = op.toLong(), operationSymbol = "+",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "ذهنی: ${faNumber(expected)}.",
                    variantId = "ME_units_v$variant",
                )
            }
            level <= 4 -> {
                val a = rng.nextInt(5, 30)
                val b = rng.nextInt(3, 20)
                val expected = a + b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, mentalTemplates)} ${faNumber(a)} + ${faNumber(b)} = ؟",
                    instructionFa = "دهگان‌ها را ذهنی جمع کن، بعد یکان‌ها.",
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "+",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level,
                    explanationFa = "ذهنی: ${faNumber(expected)}.",
                    variantId = "ME_two_digit_v$variant",
                )
            }
            else -> {
                val a = rng.nextInt(50, 150)
                val b = rng.nextInt(20, 90)
                val expected = a - b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "${pick(rng, mentalTemplates)} ${faNumber(a)} − ${faNumber(b)} = ؟",
                    instructionFa = "تصویر ذهنی سه‌ستونه؛ قرض را فراموش نکن.",
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "-",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = 5,
                    explanationFa = "ذهنی: ${faNumber(expected)}.",
                    variantId = "ME_subtract_big_v$variant",
                )
            }
        }
    }

    // ── L3/L6/L7: تصویرسازی (بزرگی عدد و پنجرهٔ نمایش هر دو با سطح — B-4) ──
    private fun visualizeNumber(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
        maxDigits: Int,
    ): GeneratedExercise {
        val variant = index % 6
        // بازهٔ عدد با سطح: سطح بالاتر ⇒ عدد بزرگ‌تر (تعداد رقم بیشتر در همان سقف)
        val lower: Int
        val upper: Int
        if (maxDigits == 2) {
            when (level) {
                1, 2 -> { lower = 10; upper = 40 }
                3 -> { lower = 40; upper = 70 }
                else -> { lower = 70; upper = 100 }
            }
        } else {
            when (level) {
                1, 2 -> { lower = 100; upper = 400 }
                3 -> { lower = 400; upper = 700 }
                else -> { lower = 700; upper = 1000 }
            }
        }
        val n = rng.nextInt(lower, upper)
        val digits = if (maxDigits == 2) 2 else 3
        // سطح بالاتر ⇒ نمایش کوتاه‌تر (باند مثبت سختی در حافظه دیداری)
        val displayMs = (3600L - level * 500L).coerceIn(1200L, 3600L)
        val seconds = (displayMs / 1000).toInt()
        val pools = if (digits == 2) vzTwoDigitTemplates else vzThreeDigitTemplates
        // قالب با شاخص قطعی و گام کپریم پخش می‌شود (حذف تکرار دقیق پرامپت) + طول پنجره در پرامپت
        return GeneratedExercise(
            id = id, skillId = skillId, format = format, guided = guided,
            promptFa = "${pools[(index * 7) % pools.size]} (پنجرهٔ ${faNumber(seconds)} ثانیه‌ای)",
            instructionFa = "نمایش ${faNumber((displayMs / 1000).toInt())} ثانیه؛ بعد از محو شدن عدد را بنویس.",
            startNumber = 0, operand = n.toLong(), operationSymbol = "BUILD",
            requiresComplement = false, expectedNumber = n.toLong(),
            difficulty = level.coerceAtLeast(2),
            visualizeDisplayMs = displayMs,
            explanationFa = "عدد نمایش‌داده‌شده ${faNumber(n)} بود.",
            variantId = "VZ_number_v$variant",
        )
    }

    // ── L7: شنیداری ذهنی زنجیره (چهار واریانت معنایی) ──
    private fun listenMentalChain(
        id: String, skillId: String, format: ExerciseFormat, guided: Boolean, level: Int, rng: Random, index: Int,
    ): GeneratedExercise {
        return when (index % 4) {
            0 -> {
                val a = rng.nextInt(10 + level * 8, 50 + level * 8)
                val b = rng.nextInt(5, 30)
                val expected = a + b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "شنیداری ذهنی دورقمی + دورقمی. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری ذهنی: «${faSpoken(a.toLong())} به‌علاوهٔ ${faSpoken(b.toLong())}» — بدون چرتکه.",
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "+",
                    requiresComplement = false, expectedNumber = expected.toLong(),
                    difficulty = level.coerceAtLeast(3),
                    voiceFa = "${faSpoken(a.toLong())} به‌علاوهٔ ${faSpoken(b.toLong())}",
                    explanationFa = "ذهنی: ${faNumber(a)} + ${faNumber(b)} = ${faNumber(expected)}.",
                    variantId = "LI_mental_chain",
                )
            }
            1 -> {
                // تفریق ذهنی شنیداری
                val a = rng.nextInt(30, 95)
                val b = rng.nextInt(5, 30)
                val expected = a - b
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "شنیداری ذهنی با کم‌کردن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری ذهنی: «${faTwoDigit(a.toLong())} منهای ${faSpoken(b.toLong())}» — بدون چرتکه.",
                    startNumber = a.toLong(), operand = b.toLong(), operationSymbol = "-",
                    requiresComplement = a % 10 < b % 10 || b % 10 == 0, expectedNumber = expected.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    voiceFa = "${faTwoDigit(a.toLong())} منهای ${faSpoken(b.toLong())}",
                    explanationFa = "ذهنی: ${faNumber(a)} − ${faNumber(b)} = ${faNumber(expected)}.",
                    variantId = "LI_mental_sub",
                )
            }
            2 -> {
                // دوبل ذهنی سه‌رقمی
                val a = rng.nextInt(50 + level * 20, 200 + level * 20)
                val expected = a + a
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "دوبل ذهنی؛ عدد شنیده‌شده را با خودش جمع کن. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری ذهنی: «${faNumber(a)}» — دوبلش را بدون چرتکه بنویس.",
                    startNumber = a.toLong(), operand = a.toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = expected.toLong(),
                    difficulty = (level + 1).coerceAtMost(5),
                    voiceFa = faNumber(a),
                    explanationFa = "ذهنی دوبل: ${faNumber(a)} + ${faNumber(a)} = ${faNumber(expected)}.",
                    variantId = "LI_mental_double",
                )
            }
            else -> {
                // مکمل صد ذهنی شنیداری
                val a = rng.nextInt(25, 95)
                GeneratedExercise(
                    id = id, skillId = skillId, format = format, guided = guided,
                    promptFa = "تا صد چقدر مانده؟ ذهنی و شنیداری. ${listenTemplates[index % listenTemplates.size]}",
                    instructionFa = "شنیداری ذهنی: «${faTwoDigit(a.toLong())}» — مکمل صد را بدون چرتکه بگو.",
                    startNumber = a.toLong(), operand = (100 - a).toLong(), operationSymbol = "+",
                    requiresComplement = true, expectedNumber = 100L,
                    difficulty = (level + 1).coerceAtMost(5),
                    voiceFa = faTwoDigit(a.toLong()),
                    explanationFa = "ذهنی: ${faNumber(a)} + ${faNumber(100 - a)} = ۱۰۰.",
                    variantId = "LI_mental_to100",
                )
            }
        }
    }
}
