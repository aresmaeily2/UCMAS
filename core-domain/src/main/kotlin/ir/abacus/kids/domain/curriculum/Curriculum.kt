package ir.abacus.kids.domain.curriculum

import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.abacus.BeadMoveResult
import ir.abacus.kids.domain.model.SkillId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * قرارداد محتوای آموزشی نسخه‌بندی‌شده (CUR-02 / LESS-01 / 02-TSD بخش ۶).
 * ساختار فایل JSON در assets با همین مدل اعتبارسنجی می‌شود.
 */
@Serializable
data class Curriculum(
    @SerialName("schemaVersion") val schemaVersion: Int,
    @SerialName("curriculumVersion") val curriculumVersion: String,
    @SerialName("locale") val locale: String,
    @SerialName("authorApproval") val authorApproval: AuthorApproval,
    @SerialName("diagnosticItems") val diagnosticItems: List<DiagnosticItem> = emptyList(),
    @SerialName("lessons") val lessons: List<Lesson> = emptyList(),
)

@Serializable
data class AuthorApproval(
    @SerialName("status") val status: String,
    @SerialName("reviewerRole") val reviewerRole: String,
    @SerialName("approvedAt") val approvedAt: String,
)

@Serializable
data class DiagnosticItem(
    @SerialName("itemId") val itemId: String,
    @SerialName("skillId") val skillId: String,
    @SerialName("promptFa") val promptFa: String,
    @SerialName("startNumber") val startNumber: Long,
    @SerialName("operand") val operand: Long,
    @SerialName("operationSymbol") val operationSymbol: String,
    @SerialName("expectedNumber") val expectedNumber: Long,
    /** وضعیت مورد انتظار مهره‌ها پس از پاسخ درست (CONTENT-AUDIT 2026-12). */
    @SerialName("expectedBeads") val expectedBeads: List<RodSpec> = emptyList(),
)

/**
 * CONTENT-AUDIT 2026-12: وضعیت ساختاریافتهٔ یک ستون چرتکه در محتوای آموزشی.
 * rod=0 ستون یکان است؛ heaven یعنی مهرهٔ بالایی (۵) فعال؛ earth تعداد مهره‌های پایینی فعال (۰..۴).
 */
@Serializable
data class RodSpec(
    @SerialName("rod") val rod: Int,
    @SerialName("heaven") val heaven: Boolean,
    @SerialName("earth") val earth: Int,
)

@Serializable
data class Lesson(
    @SerialName("id") val id: String,
    @SerialName("version") val version: Int,
    @SerialName("skillId") val skillId: String,
    @SerialName("prerequisites") val prerequisites: List<String>,
    @SerialName("objectiveFa") val objectiveFa: String,
    @SerialName("estimatedDurationMinutes") val estimatedDurationMinutes: Int,
    @SerialName("workedExample") val workedExample: WorkedExample,
    @SerialName("exercises") val exercises: List<Exercise>,
    /** G23 (schemaVersion 2): مفاهیم سه‌مرحله‌ای عینی ← تصویری ← نمادین. */
    @SerialName("cpa") val cpa: List<CpaConcept> = emptyList(),
)

@Serializable
data class WorkedExample(
    @SerialName("titleFa") val titleFa: String,
    @SerialName("stepsFa") val stepsFa: List<String>,
    /** عدد آغاز مثال روی چرتکه (۰ برای ساختن/خواندن). */
    @SerialName("startNumber") val startNumber: Long? = null,
    /** نتیجهٔ نهایی مثال؛ با موتور چرتکه و با عبارت عنوان تطبیق داده می‌شود. */
    @SerialName("finalNumber") val finalNumber: Long? = null,
    /** وضعیت نهایی مهره‌ها که متن آخرین گام باید دقیقاً همان را توصیف کند. */
    @SerialName("finalBeads") val finalBeads: List<RodSpec> = emptyList(),
)

@Serializable
data class Exercise(
    @SerialName("itemId") val itemId: String,
    @SerialName("guided") val guided: Boolean,
    @SerialName("promptType") val promptType: String,
    @SerialName("promptFa") val promptFa: String,
    @SerialName("startNumber") val startNumber: Long,
    @SerialName("operand") val operand: Long,
    @SerialName("operationSymbol") val operationSymbol: String,
    @SerialName("requiresComplement") val requiresComplement: Boolean = false,
    @SerialName("expectedNumber") val expectedNumber: Long,
    /** وضعیت مورد انتظار مهره‌ها پس از پاسخ درست؛ با AbacusEngine اجرا و با expectedNumber تطبیق داده می‌شود. */
    @SerialName("expectedBeads") val expectedBeads: List<RodSpec> = emptyList(),
)

/** G23 — یک مفهوم با سه مرحلهٔ Concrete → Pictorial → Abstract. */
@Serializable
data class CpaConcept(
    @SerialName("conceptId") val conceptId: String,
    @SerialName("titleFa") val titleFa: String,
    @SerialName("concrete") val concrete: CpaConcrete,
    @SerialName("pictorial") val pictorial: CpaPictorial,
    @SerialName("abstract") val abstractStage: CpaAbstract,
)

/** عینی: کودک عدد را خودش روی چرتکه می‌سازد. */
@Serializable
data class CpaConcrete(
    @SerialName("promptFa") val promptFa: String,
    @SerialName("number") val number: Long,
)

/**
 * تصویری: مدل دیداری بدون مهره (رسم Canvas، بدون دارایی جدید).
 * مدل‌ها: BEAD_VALUE (بلوک ۵ + واحدها)، PLACE_VALUE (میلهٔ ده‌تایی + نقطهٔ یکی)، FIVE_FRIENDS (نوار ۵ تقسیم‌شده)،
 * TEN_FRIENDS (قاب ده‌تایی)، NUMBER_JUMP (پرش روی محور اعداد).
 */
@Serializable
data class CpaPictorial(
    @SerialName("model") val model: String,
    @SerialName("a") val a: Long,
    @SerialName("b") val b: Long = 0,
    @SerialName("op") val op: String = "+",
    @SerialName("questionFa") val questionFa: String,
    @SerialName("options") val options: List<Long>,
    @SerialName("answer") val answer: Long,
)

/** نمادین: رابطهٔ ریاضی left op right = ؟ */
@Serializable
data class CpaAbstract(
    @SerialName("left") val left: Long,
    @SerialName("op") val op: String,
    @SerialName("right") val right: Long,
    @SerialName("questionFa") val questionFa: String,
    @SerialName("options") val options: List<Long>,
    @SerialName("answer") val answer: Long,
)

object CpaRules {
    val MODELS = setOf("BEAD_VALUE", "PLACE_VALUE", "FIVE_FRIENDS", "TEN_FRIENDS", "NUMBER_JUMP")

    /** پاسخ درست مدل تصویری از روی خود مدل (منبع حقیقت؛ پاسخ ثبت‌شده باید با آن برابر باشد). */
    fun pictorialAnswer(p: CpaPictorial): Long? = when (p.model) {
        "BEAD_VALUE" -> p.a.takeIf { it in 0..9 }
        "PLACE_VALUE" -> p.a.takeIf { it in 0..99 }
        "FIVE_FRIENDS" -> p.a.takeIf { it in 1..4 }?.let { 5 - it }
        "TEN_FRIENDS" -> p.a.takeIf { it in 1..9 }?.let { 10 - it }
        "NUMBER_JUMP" -> when (p.op) { "+" -> p.a + p.b; "-" -> p.a - p.b; else -> null }?.takeIf { it >= 0 }
        else -> null
    }

    fun abstractAnswer(x: CpaAbstract): Long? = when (x.op) {
        "+" -> x.left + x.right
        "-" -> (x.left - x.right).takeIf { it >= 0 }
        else -> null
    }

    private const val PERSIAN = "۰۱۲۳۴۵۶۷۸۹"
    fun fa(n: Long): String = n.toString().map { if (it.isDigit()) PERSIAN[it - '0'] else it }.joinToString("")

    /** متن معادله برای نمایش؛ جواب هرگز در آن نیست. */
    fun equationFa(x: CpaAbstract): String = "${fa(x.left)} ${if (x.op == "+") "+" else "−"} ${fa(x.right)} = ؟"

    fun containsNumber(text: String, n: Long): Boolean =
        Regex("(?<![۰-۹0-9])${fa(n)}(?![۰-۹0-9])").containsMatchIn(text) ||
            Regex("(?<![0-9۰-۹])$n(?![0-9۰-۹])").containsMatchIn(text)

    fun validate(lessonId: String, c: CpaConcept, errors: MutableList<String>) {
        val id = "$lessonId/${c.conceptId}"
        if (c.titleFa.isBlank()) errors.add("CPA $id: عنوان خالی")
        if (c.concrete.promptFa.isBlank()) errors.add("CPA $id: متن مرحلهٔ عینی خالی")
        if (runCatching { AbacusState.fromNumber(c.concrete.number) }.isFailure) errors.add("CPA $id: عدد عینی خارج از چرتکه")
        val p = c.pictorial
        if (p.model !in MODELS) errors.add("CPA $id: مدل تصویری ناشناخته ${p.model}")
        val pa = pictorialAnswer(p)
        if (pa == null || pa != p.answer) errors.add("CPA $id: پاسخ تصویری ${p.answer} با مدل (${pa}) برابر نیست")
        checkOptions(id, "تصویری", p.options, p.answer, errors)
        if (containsNumber(p.questionFa, p.answer)) errors.add("CPA $id: پرسش تصویری جواب را لو می‌دهد")
        val x = c.abstractStage
        val xa = abstractAnswer(x)
        if (xa == null || xa != x.answer) errors.add("CPA $id: پاسخ نمادین ${x.answer} با رابطه (${xa}) برابر نیست")
        checkOptions(id, "نمادین", x.options, x.answer, errors)
        if (containsNumber(x.questionFa, x.answer)) errors.add("CPA $id: پرسش نمادین جواب را لو می‌دهد")
        if (containsNumber(c.concrete.promptFa, p.answer) && p.answer != c.concrete.number) {
            errors.add("CPA $id: متن مرحلهٔ عینی جواب مرحلهٔ تصویری را پیش از آن نشان می‌دهد")
        }
    }

    private fun checkOptions(id: String, stage: String, options: List<Long>, answer: Long, errors: MutableList<String>) {
        if (options.size !in 2..4) errors.add("CPA $id: گزینه‌های $stage باید ۲ تا ۴ باشد")
        if (options.toSet().size != options.size) errors.add("CPA $id: گزینهٔ تکراری در $stage")
        if (answer !in options) errors.add("CPA $id: جواب $stage در گزینه‌ها نیست")
        if (options.any { it < 0 }) errors.add("CPA $id: گزینهٔ منفی در $stage")
    }
}

data class CurriculumValidationResult(
    val errors: List<String>,
    val checkedExercises: Int,
) {
    val isValid: Boolean get() = errors.isEmpty()
}

object CurriculumValidator {

    private val KNOWN_OPERATION_SYMBOLS = setOf("+", "-", "BUILD", "READ")

    /**
     * اعتبارسنجی ساختاری و ریاضی کامل برنامه درسی:
     * ۱) همه شناسه مهارت‌ها باید در SkillId تعریف شده باشند.
     * ۲) پیش‌نیازهای هر درس باید مهارت‌های شناخته‌شده باشند.
     * ۳) پاسخ مرجع هر تمرین باید با موتور چرتکه بازتأیید شود (کلید پاسخ معتبر).
     */
    fun validate(curriculum: Curriculum): CurriculumValidationResult {
        val errors = mutableListOf<String>()
        val knownSkillCodes = SkillId.entries.map { it.code }.toSet()

        if (curriculum.schemaVersion !in 1..2) {
            errors.add("schemaVersion پشتیبانی‌نشده: ${curriculum.schemaVersion}")
        }
        if (curriculum.locale != "fa") {
            errors.add("locale انتظاررفته fa است، یافت‌شده: ${curriculum.locale}")
        }
        if (curriculum.authorApproval.status.isBlank() || curriculum.authorApproval.reviewerRole.isBlank()) {
            errors.add("authorApproval ناقص است؛ وضعیت تأیید متخصص باید شفاف ثبت شود.")
        }

        val seenDiagnosticIds = mutableSetOf<String>()
        for (item in curriculum.diagnosticItems) {
            if (item.itemId in seenDiagnosticIds) errors.add("آیتم تشخیصی تکراری: ${item.itemId}")
            seenDiagnosticIds.add(item.itemId)
            if (item.skillId !in knownSkillCodes) errors.add("مهارت ناشناخته در آیتم تشخیصی ${item.itemId}: ${item.skillId}")
            validateAnswerKey(
                exerciseId = item.itemId,
                startNumber = item.startNumber,
                operand = item.operand,
                operationSymbol = item.operationSymbol,
                expectedNumber = item.expectedNumber,
                errors = errors,
            )
            validateBeadsAndText(
                id = item.itemId,
                promptFa = item.promptFa,
                startNumber = item.startNumber,
                operand = item.operand,
                operationSymbol = item.operationSymbol,
                expectedNumber = item.expectedNumber,
                expectedBeads = item.expectedBeads,
                errors = errors,
            )
        }

        val seenLessonIds = mutableSetOf<String>()
        val seenExerciseIds = mutableSetOf<String>()
        for (lesson in curriculum.lessons) {
            if (lesson.id in seenLessonIds) errors.add("درس تکراری: ${lesson.id}")
            seenLessonIds.add(lesson.id)
            if (lesson.skillId !in knownSkillCodes) errors.add("مهارت ناشناخته در درس ${lesson.id}: ${lesson.skillId}")
            for (prereq in lesson.prerequisites) {
                if (prereq !in knownSkillCodes) {
                    errors.add("پیش‌نیاز ناشناخته در درس ${lesson.id}: $prereq")
                }
            }
            if (lesson.objectiveFa.isBlank()) errors.add("هدف درس ${lesson.id} خالی است.")
            if (lesson.estimatedDurationMinutes <= 0) errors.add("مدت تخمینی نامعتبر در درس ${lesson.id}.")
            if (lesson.workedExample.stepsFa.isEmpty()) errors.add("مثال حل‌شده درس ${lesson.id} خالی است.")
            validateWorkedExample(lesson.id, lesson.workedExample, errors)
            if (lesson.exercises.isEmpty()) errors.add("درس ${lesson.id} فاقد تمرین است.")
            // G23: از schemaVersion 2 هر درس دستکم یک مفهوم سه‌مرحله‌ای دارد
            if (curriculum.schemaVersion >= 2 && lesson.cpa.isEmpty()) errors.add("درس ${lesson.id} مفهوم سه‌مرحله‌ای (cpa) ندارد.")
            val seenConcepts = mutableSetOf<String>()
            for (c in lesson.cpa) {
                if (!seenConcepts.add(c.conceptId)) errors.add("مفهوم تکراری ${c.conceptId} در ${lesson.id}")
                CpaRules.validate(lesson.id, c, errors)
            }

            for (exercise in lesson.exercises) {
                if (exercise.itemId in seenExerciseIds) errors.add("تمرین تکراری: ${exercise.itemId}")
                seenExerciseIds.add(exercise.itemId)
                if (exercise.promptFa.isBlank()) errors.add("متن تمرین ${exercise.itemId} خالی است.")
                if (exercise.promptType.isBlank()) errors.add("promptType تمرین ${exercise.itemId} خالی است.")
                validateAnswerKey(
                    exerciseId = exercise.itemId,
                    startNumber = exercise.startNumber,
                    operand = exercise.operand,
                    operationSymbol = exercise.operationSymbol,
                    expectedNumber = exercise.expectedNumber,
                    errors = errors,
                )
                validateBeadsAndText(
                    id = exercise.itemId,
                    promptFa = exercise.promptFa,
                    startNumber = exercise.startNumber,
                    operand = exercise.operand,
                    operationSymbol = exercise.operationSymbol,
                    expectedNumber = exercise.expectedNumber,
                    expectedBeads = exercise.expectedBeads,
                    errors = errors,
                )
            }
        }
        return CurriculumValidationResult(errors, curriculum.lessons.sumOf { it.exercises.size } + curriculum.diagnosticItems.size)
    }

    private fun validateAnswerKey(
        exerciseId: String,
        startNumber: Long,
        operand: Long,
        operationSymbol: String,
        expectedNumber: Long,
        errors: MutableList<String>,
    ) {
        if (operationSymbol !in KNOWN_OPERATION_SYMBOLS) {
            errors.add("نماد عملیات ناشناخته در ${exerciseId}: $operationSymbol")
            return
        }
        val computed = when (operationSymbol) {
            "BUILD", "READ" -> operand
            "+" -> startNumber + operand
            "-" -> startNumber - operand
            else -> null
        }
        if (computed == null || computed != expectedNumber) {
            errors.add("کلید پاسخ نامعتبر در $exerciseId: انتظار $expectedNumber، محاسبه‌شده $computed")
            return
        }
        if (expectedNumber < 0) {
            errors.add("نتیجه منفی در $exerciseId روی چرتکه پایه قابل نمایش نیست.")
            return
        }
        // راستی‌آزمایی با موتور چرتکه: اجرای گام‌های آموزشی باید به همان عدد برسد
        val startState = AbacusState.fromNumber(if (operationSymbol == "BUILD" || operationSymbol == "READ") 0L else startNumber)
        val isAddition = when (operationSymbol) {
            "-", "BUILD", "READ" -> operationSymbol == "BUILD"
            else -> true
        }
        if (operationSymbol == "-") {
            // برای تفریق، گام‌ها فقط وقتی تولید می‌شوند که نتیجه در محدوده باشد
            runCatching {
                AbacusEngine.explainOperationSteps(startState, operand, isAddition = false)
            }.onFailure {
                errors.add("تولید گام آموزشی برای $exerciseId ناموفق بود: ${it.message}")
            }
        } else {
            runCatching {
                AbacusEngine.explainOperationSteps(startState, operand, isAddition = true)
            }.onFailure {
                errors.add("تولید گام آموزشی برای $exerciseId ناموفق بود: ${it.message}")
            }
        }
    }

    // ───────────── CONTENT-AUDIT 2026-12: تطبیق متن، مهره و موتور چرتکه ─────────────

    private val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private val ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"
    private val NUMBER_WORDS = mapOf("یک" to 1, "دو" to 2, "سه" to 3, "چهار" to 4)

    /** ارقام فارسی/عربی → لاتین و علامت منفیِ ریاضی (−) → '-' تا عبارت‌ها قابل محاسبه باشند. */
    fun normalize(text: String): String = buildString {
        for (c in text) {
            val p = PERSIAN_DIGITS.indexOf(c)
            val a = ARABIC_DIGITS.indexOf(c)
            when {
                p >= 0 -> append('0' + p)
                a >= 0 -> append('0' + a)
                c == '−' || c == '–' -> append('-')
                c == '\u200F' || c == '\u200E' -> Unit
                else -> append(c)
            }
        }
    }

    private val EQUATION = Regex("""(\d+)\s*([+\-])\s*(\d+)\s*=\s*(\d+)""")
    private val EXPRESSION = Regex("""(\d+)\s*([+\-])\s*(\d+)""")
    private val EARTH_CLAIM = Regex("""(\d|یک|دو|سه|چهار)\s+مهره(?:\u0654|ٔ|\u200Cی|ی)?\s+(?:پایینی|1)""")
    private val HEAVEN_CLAIM = Regex("""مهره(?:\u0654|ٔ|\u200Cی|ی)?\s+(?:بالایی|5)""")

    /** هر برابری حسابی که در متن نوشته شده («۵+۴=۷») باید درست باشد. */
    fun arithmeticErrors(id: String, text: String): List<String> {
        val out = mutableListOf<String>()
        for (m in EQUATION.findAll(normalize(text))) {
            val (a, op, b, c) = m.destructured
            val v = if (op == "+") a.toLong() + b.toLong() else a.toLong() - b.toLong()
            if (v != c.toLong()) out.add("$id: برابری نادرست در متن «${m.value}» (درست: $v)")
        }
        return out
    }

    /**
     * ادعای وضعیت مهره در یک بند متن (بندی که «فعال» دارد) باید با وضعیت ستون یکان یکی باشد:
     * تعداد مهره‌های پایینی و فعال‌بودن مهرهٔ بالایی. بندهای «کم کن/اضافه کن» ادعای وضعیت نیستند.
     */
    fun beadClaimErrors(id: String, text: String, ones: RodSpec): List<String> {
        val out = mutableListOf<String>()
        val clauses = normalize(text).split('.', '؛', '—', ':', '!')
        for (clause in clauses) {
            if (!clause.contains("فعال")) continue
            for (m in EARTH_CLAIM.findAll(clause)) {
                val token = m.groupValues[1]
                val n = token.toIntOrNull() ?: NUMBER_WORDS[token] ?: continue
                if (n != ones.earth) {
                    out.add("$id: متن می‌گوید $n مهرهٔ پایینی فعال است اما وضعیت درست ${ones.earth} مهره است («${clause.trim()}»)")
                }
            }
            if (HEAVEN_CLAIM.containsMatchIn(clause) && !ones.heaven) {
                out.add("$id: متن مهرهٔ بالایی را فعال می‌داند اما در وضعیت درست مهرهٔ بالایی فعال نیست («${clause.trim()}»)")
            }
        }
        return out
    }

    /** اجرای واقعی حرکت‌ها با AbacusEngine از وضعیت آغاز تا وضعیت ساختاریافتهٔ مورد انتظار. */
    fun executeBeads(startNumber: Long, beads: List<RodSpec>): AbacusState? {
        var state = AbacusState.fromNumber(startNumber)
        val byRod = beads.associateBy { it.rod }
        for (rod in state.rods.indices) {
            val spec = byRod[rod] ?: RodSpec(rod, heaven = false, earth = 0)
            if (spec.earth !in 0..4) return null
            if (state.rods[rod].heavenActive != spec.heaven) {
                val r = AbacusEngine.toggleHeavenBead(state, rod, spec.heaven)
                state = (r as? BeadMoveResult.Success)?.newState ?: return null
            }
            if (state.rods[rod].activeEarthCount != spec.earth) {
                val r = AbacusEngine.setEarthBeads(state, rod, spec.earth)
                state = (r as? BeadMoveResult.Success)?.newState ?: return null
            }
        }
        if (beads.any { it.rod !in state.rods.indices }) return null
        return state
    }

    private fun validateBeadsAndText(
        id: String,
        promptFa: String,
        startNumber: Long,
        operand: Long,
        operationSymbol: String,
        expectedNumber: Long,
        expectedBeads: List<RodSpec>,
        errors: MutableList<String>,
    ) {
        if (expectedBeads.isEmpty()) {
            errors.add("$id: expectedBeads (وضعیت ساختاریافتهٔ مهره‌ها) تعریف نشده است.")
        } else {
            val isBuild = operationSymbol == "BUILD" || operationSymbol == "READ"
            val end = executeBeads(if (isBuild) 0L else startNumber, expectedBeads)
            if (end == null) {
                errors.add("$id: expectedBeads با موتور چرتکه قابل اجرا نیست.")
            } else {
                if (end.toNumber() != expectedNumber) {
                    errors.add("$id: اجرای expectedBeads روی موتور ${end.toNumber()} می‌دهد، نه $expectedNumber")
                }
                if (end != AbacusState.fromNumber(expectedNumber)) {
                    errors.add("$id: expectedBeads با نمایش استاندارد عدد $expectedNumber یکی نیست")
                }
            }
        }
        errors += arithmeticErrors(id, promptFa)
        val norm = normalize(promptFa)
        if (operationSymbol == "BUILD" || operationSymbol == "READ") {
            if (!Regex("""(?<!\d)$expectedNumber(?!\d)""").containsMatchIn(norm)) {
                errors.add("$id: عدد هدف $expectedNumber در متن تمرین نیامده است.")
            }
            val ones = expectedBeads.firstOrNull { it.rod == 0 }
                ?: RodSpec(0, heaven = expectedNumber % 10 >= 5, earth = (expectedNumber % 10 % 5).toInt())
            if (expectedNumber < 10) errors += beadClaimErrors(id, promptFa, ones)
        } else {
            val m = EXPRESSION.find(norm)
            if (m == null) {
                errors.add("$id: عبارت «عدد ± عدد» در متن تمرین پیدا نشد.")
            } else {
                val (a, op, b) = m.destructured
                if (a.toLong() != startNumber || b.toLong() != operand || op != operationSymbol) {
                    errors.add("$id: متن «${m.value}» با داده‌های تمرین ($startNumber $operationSymbol $operand) یکی نیست.")
                }
            }
        }
    }

    private fun validateWorkedExample(lessonId: String, example: WorkedExample, errors: MutableList<String>) {
        val id = "$lessonId/workedExample"
        errors += arithmeticErrors(id, example.titleFa)
        example.stepsFa.forEachIndexed { i, step -> errors += arithmeticErrors("$id/step${i + 1}", step) }
        val finalNumber = example.finalNumber
        if (finalNumber == null || example.finalBeads.isEmpty()) {
            errors.add("$id: finalNumber و finalBeads مثال حل‌شده تعریف نشده است.")
            return
        }
        val end = executeBeads(0L, example.finalBeads)
        if (end == null || end.toNumber() != finalNumber || end != AbacusState.fromNumber(finalNumber)) {
            errors.add("$id: finalBeads روی موتور چرتکه به $finalNumber نمی‌رسد (${end?.toNumber()})")
        }
        val titleExpr = EXPRESSION.find(normalize(example.titleFa))
        if (titleExpr != null) {
            val (a, op, b) = titleExpr.destructured
            val v = if (op == "+") a.toLong() + b.toLong() else a.toLong() - b.toLong()
            if (v != finalNumber) errors.add("$id: عنوان «${titleExpr.value}» = $v اما finalNumber = $finalNumber")
            if (example.startNumber != null && example.startNumber != a.toLong()) {
                errors.add("$id: startNumber ${example.startNumber} با عنوان «${titleExpr.value}» یکی نیست")
            }
        }
        val ones = example.finalBeads.firstOrNull { it.rod == 0 } ?: RodSpec(0, heaven = false, earth = 0)
        errors += beadClaimErrors("$id/lastStep", example.stepsFa.last(), ones)
    }
}
