package ir.abacus.kids.ui.physical

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.local.PhysicalPracticeSessionEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.adaptive.AdaptiveEngine
import ir.abacus.kids.domain.adaptive.ReviewInterleaver
import ir.abacus.kids.domain.model.AdaptiveReasonCode
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState
import ir.abacus.kids.domain.practice.PhysicalPracticeEngine
import ir.abacus.kids.domain.practice.PracticeCheckResult
import ir.abacus.kids.domain.practice.PracticeMode
import ir.abacus.kids.domain.practice.PracticeQuestion
import ir.abacus.kids.domain.practice.PracticeSessionConfig
import ir.abacus.kids.ui.abacus.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * ViewModel «تمرین با چرتکه فیزیکی» (P0-R2 بخش B).
 *
 * همه اعداد از موتور تمرین قطعی و بانک تمرین راستی‌آزمایی‌شده می‌آیند؛
 * هر پاسخ با همان ErrorClassifier درس مجازی طبقه‌بندی و در Room ثبت می‌شود
 * (سابقه پاسخ‌ها و خطاها الزام مأموریت). جلسه تمرین در جدول
 * physical_practice_sessions متادیتا می‌شود.
 *
 * معماری آینده: اگر روزی تشخیص تصویری مهره‌ها اضافه شود، فقط کافی است مقدار
 * عددی خوانده‌شده از دوربین به [submitTypedAnswer] داده شود — هیچ بخش دیگری
 * از این جریان به کانال ورودی وابسته نیست (AnswerCaptureChannel).
 */

sealed interface PhysicalPhase {
    data object Setup : PhysicalPhase
    data class Active(val question: PracticeQuestion, val index: Int, val total: Int) : PhysicalPhase
    data object Summary : PhysicalPhase
}

/** خلاصه پایان جلسه — همه اعداد واقعی از پاسخ‌های ثبت‌شده */
data class PhysicalSessionSummary(
    val answeredCount: Int,
    val correctCount: Int,
    val accuracyPercent: Int,
    val totalDurationMs: Long,
    val topErrorFa: String?,
    val adaptiveReasonFa: String?,
    val savedConfirmed: Boolean,
)

data class PhysicalPracticeUiState(
    val phase: PhysicalPhase = PhysicalPhase.Setup,
    val mode: PracticeMode? = null,
    val skillId: String? = null,
    val plannedQuestions: Int = 10,
    val timedBudgetMs: Long? = null,
    val typedAnswer: String = "",
    val feedback: PracticeCheckResult? = null,
    val hintsUsed: Int = 0,
    val hintStepsFa: List<String> = emptyList(),
    val showVisualize: Boolean = false,
    val remainingMs: Long? = null,
    /** لحظه توقف جلسه — null یعنی در حال اجرا (P0-R2 بند ۴: توقف/ادامه) */
    val pausedAtMs: Long? = null,
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val summary: PhysicalSessionSummary? = null,
    val masteryStatuses: Map<String, MasteryStatus> = emptyMap(),
    val isLoading: Boolean = true,
)

class PhysicalPracticeViewModel(
    private val profile: ChildProfileEntity,
    private val repository: LearningRepository,
) : ViewModel() {

    private val adaptiveEngine = AdaptiveEngine()

    private val _state = MutableStateFlow(PhysicalPracticeUiState())
    val state: StateFlow<PhysicalPracticeUiState> = _state.asStateFlow()

    private var sessionId: String = ""
    private var questionStartedAtMs = 0L
    private var sessionStartedAtMs = 0L
    private var questionIndexInSession = 0
    private var timerJob: Job? = null
    private var lastDecisionReason: AdaptiveReasonCode? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val masteries = repository.getMasteries(profile.id)
                .associate { it.skillId to it.status }
            _state.value = _state.value.copy(masteryStatuses = masteries, isLoading = false)
        }
    }

    fun selectMode(mode: PracticeMode) {
        _state.value = _state.value.copy(mode = mode)
    }

    fun selectSkill(skillId: String) {
        _state.value = _state.value.copy(skillId = skillId)
    }

    fun selectLength(questions: Int) {
        _state.value = _state.value.copy(plannedQuestions = questions)
    }

    fun selectBudget(budgetMs: Long) {
        _state.value = _state.value.copy(timedBudgetMs = budgetMs)
    }

    /** شروع جلسه: ایجاد رکورد جلسه در Room و اولین سؤال */
    fun startSession() {
        val s = _state.value
        val mode = s.mode ?: return
        val skillId = s.skillId ?: return
        val budget = if (mode == PracticeMode.TIMED) s.timedBudgetMs ?: 180_000L else null
        sessionId = UUID.randomUUID().toString()
        sessionStartedAtMs = System.currentTimeMillis()
        questionIndexInSession = 0

        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertPhysicalSession(
                PhysicalPracticeSessionEntity(
                    id = sessionId,
                    profileId = profile.id,
                    mode = mode.code,
                    skillId = skillId,
                    plannedQuestions = s.plannedQuestions,
                    answeredCount = 0,
                    correctCount = 0,
                    totalDurationMs = 0,
                    timedBudgetMs = budget,
                    startedAtEpochMs = sessionStartedAtMs,
                    finishedAtEpochMs = null,
                ),
            )
        }

        val question = PhysicalPracticeEngine.nextQuestion(
            config = PracticeSessionConfig(mode, skillId, s.plannedQuestions, budget),
            questionIndexInSession = questionIndexInSession,
            reviewSkillId = null,
        )
        beginQuestion(question, index = 0, total = s.plannedQuestions)

        if (mode == PracticeMode.TIMED && budget != null) {
            startTimer(budget)
        }
    }

    private fun startTimer(budgetMs: Long) {
        startTimerFromRemaining(budgetMs)
    }

    /** شروع زمان‌سنج از باقی‌مانده مشخص (پس از ادامه از توقف، بودجه کامل از نو شمارش نمی‌شود) */
    private fun startTimerFromRemaining(remainingBudgetMs: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val start = System.currentTimeMillis()
            while (isActive) {
                val elapsed = System.currentTimeMillis() - start
                val remaining = remainingBudgetMs - elapsed
                if (remaining <= 0) {
                    _state.value = _state.value.copy(remainingMs = 0L)
                    finishSession(reasonFa = "زمان تمام شد")
                    break
                }
                _state.value = _state.value.copy(remainingMs = remaining)
                delay(500)
            }
        }
    }

    /** توقف جلسه: زمان‌سنج و زمان‌سنجی سؤال می‌ایستد؛ وضعیت سؤال دست‌نخورده می‌ماند */
    fun pauseSession() {
        val s = _state.value
        if (s.phase !is PhysicalPhase.Active || s.pausedAtMs != null) return
        timerJob?.cancel()
        _state.value = s.copy(pausedAtMs = System.currentTimeMillis())
    }

    /** ادامه جلسه از توقف: مدت توقف از زمان‌سنجی سؤال/جلسه و بودجه TIMED کسر می‌شود */
    fun resumeSession() {
        val s = _state.value
        val pausedAt = s.pausedAtMs ?: return
        val pauseDurationMs = System.currentTimeMillis() - pausedAt
        questionStartedAtMs += pauseDurationMs
        sessionStartedAtMs += pauseDurationMs
        _state.value = s.copy(pausedAtMs = null)
        if (s.mode == PracticeMode.TIMED && s.timedBudgetMs != null) {
            startTimerFromRemaining(s.remainingMs ?: s.timedBudgetMs)
        }
    }

    /** تلاش دوباره همان سؤال پس از پاسخ نادرست — تلاش نادرست در سابقه Room می‌ماند (تاریخچه صادقانه) */
    fun retrySameQuestion() {
        val s = _state.value
        val phase = s.phase as? PhysicalPhase.Active ?: return
        if (s.feedback == null || s.feedback.isCorrect) return
        // RETRY-TRACE (پایدارسازی F-2): اثبات ماشینی اجراشدن تلاش‌دوباره در لاگ CI
        println("RETRY-TRACE: question=${phase.question.id} clearedTyped=${s.typedAnswer}")
        _state.value = s.copy(
            typedAnswer = "",
            feedback = null,
            hintsUsed = 0,
            hintStepsFa = emptyList(),
            showVisualize = phase.question.visualizeDisplayMs > 0,
        )
        questionStartedAtMs = System.currentTimeMillis()
    }

    private fun beginQuestion(question: PracticeQuestion, index: Int, total: Int) {
        val timed = _state.value.mode == PracticeMode.TIMED
        _state.value = _state.value.copy(
            phase = PhysicalPhase.Active(question, index, total),
            typedAnswer = "",
            feedback = null,
            hintsUsed = 0,
            hintStepsFa = emptyList(),
            showVisualize = question.visualizeDisplayMs > 0,
            remainingMs = if (timed) _state.value.remainingMs else null,
        )
        questionStartedAtMs = System.currentTimeMillis()
    }

    /**
     * ورود رقم (کی‌پد فارسی) — برای فرمت‌های عددی.
     * P1-BLOCK-01 (ریشه‌یابی run #199/#201/#205 — شکست a01/a02): پاسخ درستِ «۰» باید
     * قابل ورود باشد (مثلاً «همه مهره‌ها را جمع کن تا صفر شود» ⇒ ۰). رفتار صحیح:
     * • خالی + ۰ ⇒ «۰» (صفرِ تنها، پاسخ واقعی است — سرکوبش یعنی کودک نمی‌تواند پاسخ دهد؛
     *   submit خالی هم بی‌صدا return می‌کرد و هیچ بازخوردی نمی‌آمد)
     * • «۰» + رقم دیگر ⇒ جایگزینی (رفتار ماشین‌حساب؛ از «۰۵» جلوگیری می‌شود)
     * • طول ≤ ۶ رقم
     */
    fun appendDigit(d: Int) {
        val s = _state.value
        if (s.feedback != null) return
        if (s.typedAnswer.length >= 6) return
        _state.value = when {
            s.typedAnswer.isEmpty() && d == 0 -> s.copy(typedAnswer = "0")
            s.typedAnswer == "0" && d == 0 -> s // «۰۰» نمی‌سازیم؛ صفرِ تنها می‌ماند
            s.typedAnswer == "0" -> s.copy(typedAnswer = d.toString())
            else -> s.copy(typedAnswer = s.typedAnswer + d.toString())
        }
    }

    fun clearAnswer() {
        if (_state.value.feedback == null) _state.value = _state.value.copy(typedAnswer = "")
    }

    /** پایان پنجره نمایش تمرین تصویرسازی (فراخوانی از UI پس از تأخیر) */
    fun onVisualizeElapsed() {
        _state.value = _state.value.copy(showVisualize = false)
    }

    /** پاسخ درست/نادرست برای تمرین تشخیص خطا (DETECT) */
    fun submitDetectAnswer(claimIsTrue: Boolean) {
        submitTypedAnswer(if (claimIsTrue) 1L else 0L)
    }

    /**
     * ثبت و بررسی پاسخ عددی کودک. امروز از کی‌پد می‌آید؛ در آینده همان مقدار
     * می‌تواند از تشخیص تصویری مهره‌ها (دوربین) بیاید بدون تغییر در بقیه جریان.
     */
    fun submitTypedAnswer(typed: Long) {
        val s = _state.value
        val phase = s.phase as? PhysicalPhase.Active ?: return
        if (s.feedback != null) return
        val question = phase.question
        // SUBMIT-TRACE (پایدارسازی F-2، شواهد run #271-att1): ردپای ماشینی ورودی واقعی
        // ثبت‌شده در VM — برای خوانا‌شدن ریشهٔ ناهم‌خوانی بازخورد/ورودی در لاگ CI.
        // فقط تشخیصی است؛ هیچ تغییر رفتاری ندارد (همان الگوی TOUCH-REPORT در آزمون‌ها).
        println("SUBMIT-TRACE: received=$typed question=${question.id} expected=${question.expectedNumber} stateTyped=${s.typedAnswer}")
        val result = PhysicalPracticeEngine.checkTypedAnswer(question, typed)
        val responseTimeMs = System.currentTimeMillis() - questionStartedAtMs

        _state.value = s.copy(
            feedback = result,
            answeredCount = s.answeredCount + 1,
            correctCount = s.correctCount + if (result.isCorrect) 1 else 0,
        )

        viewModelScope.launch(Dispatchers.IO) {
            val record = AttemptRecord(
                id = UUID.randomUUID().toString(),
                profileId = profile.id,
                skillId = question.skillId,
                itemId = question.id,
                sessionId = sessionId,
                promptType = "PHYS_${question.format.code}",
                expectedNumber = question.expectedNumber,
                submittedNumber = typed,
                startNumber = question.startNumber,
                operand = question.operand,
                operationSymbol = question.operationSymbol,
                isCorrect = result.isCorrect,
                errorType = result.errorType,
                hintsUsedCount = s.hintsUsed,
                responseTimeMs = responseTimeMs,
                isDelayedReview = question.isReviewInterleave,
                occurredAtEpochMs = System.currentTimeMillis(),
            )
            repository.recordAttempt(record)
            evaluateAdaptiveStep(question.skillId)
        }
    }

    /** راهنمای گام‌به‌گام برای تمرین هدایت‌شده — همان موتور آموزشی درس مجازی */
    fun requestHint() {
        val s = _state.value
        val phase = s.phase as? PhysicalPhase.Active ?: return
        if (s.feedback != null) return
        val question = phase.question
        val steps: List<String> = if (question.chainSteps.isNotEmpty()) {
            question.chainSteps.map { chainStepLabelFa(it) }
        } else {
            runCatching {
                val startState = AbacusState.fromNumber(question.startNumber)
                AbacusEngine.explainOperationSteps(
                    startState,
                    question.operand,
                    isAddition = question.operationSymbol != "-",
                ).map { it.explanationFa }
            }.getOrDefault(emptyList())
        }
        _state.value = s.copy(hintsUsed = s.hintsUsed + 1, hintStepsFa = steps)
    }

    private fun chainStepLabelFa(step: ir.abacus.kids.domain.exercises.ChainStep): String =
        "${step.startNumber.toPersianDigits()} " +
            "${if (step.operationSymbol == "+") "+" else "−"} " +
            "${step.operand.toPersianDigits()} = " +
            step.resultNumber.toPersianDigits()

    private suspend fun evaluateAdaptiveStep(skillId: String) {
        val skill = SkillId.entries.firstOrNull { it.code == skillId } ?: return
        val mastery = repository.getMasteries(profile.id).firstOrNull { it.skillId == skillId }
            ?: SkillMasteryState(
                profileId = profile.id, skillId = skillId, status = MasteryStatus.NEW,
                independentSuccessCount = 0, totalAttemptCount = 0, distinctSessionsCount = 1,
                reviewStageIndex = 0, lastEvidenceAtEpochMs = null, nextReviewDueAtEpochMs = null,
            )
        val attempts = repository.getAttemptsForSkill(profile.id, skillId)
        val allMasteries = repository.getMasteries(profile.id)
        val decision = adaptiveEngine.evaluateNextStep(
            currentSkill = skill,
            currentMastery = mastery,
            recentAttemptsForSkill = attempts,
            prerequisiteMasteries = allMasteries.associate { it.skillId to it },
            allSkillsDueForReview = allMasteries,
            nowEpochMs = System.currentTimeMillis(),
        )
        repository.saveMastery(decision.updatedMastery)
        lastDecisionReason = decision.reasonCode
        val updated = _state.value.masteryStatuses + (skillId to decision.updatedMastery.status)
        _state.value = _state.value.copy(masteryStatuses = updated)
    }

    /** سؤال بعدی؛ در شیوه غیرزمان‌دار با پایان تعداد، جلسه بسته می‌شود */
    fun onNext() {
        val s = _state.value
        val phase = s.phase as? PhysicalPhase.Active ?: return
        if (s.feedback == null) return
        val nextIndex = questionIndexInSession + 1
        if (s.mode != PracticeMode.TIMED && nextIndex >= s.plannedQuestions) {
            finishSession(reasonFa = null)
            return
        }
        questionIndexInSession = nextIndex
        viewModelScope.launch(Dispatchers.IO) {
            // درهم‌تنیدگی مرور: هر پنجمین سؤال کاندیدای مرور فاصله‌دار (بخش E)
            val masteries = repository.getMasteries(profile.id)
            val due = ReviewInterleaver.pickReviewSkill(nextIndex, masteries, System.currentTimeMillis())
            val question = PhysicalPracticeEngine.nextQuestion(
                config = PracticeSessionConfig(
                    s.mode ?: PracticeMode.FREE, s.skillId ?: "L0", s.plannedQuestions, s.timedBudgetMs,
                ),
                questionIndexInSession = nextIndex,
                reviewSkillId = due?.skillId,
            )
            withContext(Dispatchers.Main) {
                beginQuestion(question, index = nextIndex, total = s.plannedQuestions)
            }
        }
    }

    /** پایان جلسه: بستن رکورد جلسه با آمار واقعی و ساخت خلاصه */
    fun finishSession(reasonFa: String?) {
        timerJob?.cancel()
        val s = _state.value
        if (s.phase is PhysicalPhase.Summary) return
        val durationMs = System.currentTimeMillis() - sessionStartedAtMs
        val answered = s.answeredCount
        val correct = s.correctCount
        val accuracy = if (answered == 0) 0 else (correct * 100) / answered

        viewModelScope.launch(Dispatchers.IO) {
            // خطای پرتکرار از تلاش‌های همین جلسه (داده واقعی Room)
            val sessionAttempts = repository.getAttemptsForSession(profile.id, sessionId)
            val topError = sessionAttempts
                .groupBy { it.errorType }
                .filterKeys { it != ErrorType.NONE }
                .maxByOrNull { it.value.size }?.key
            repository.upsertPhysicalSession(
                PhysicalPracticeSessionEntity(
                    id = sessionId,
                    profileId = profile.id,
                    mode = (s.mode ?: PracticeMode.FREE).code,
                    skillId = s.skillId ?: "L0",
                    plannedQuestions = s.plannedQuestions,
                    answeredCount = answered,
                    correctCount = correct,
                    totalDurationMs = durationMs,
                    timedBudgetMs = s.timedBudgetMs,
                    startedAtEpochMs = sessionStartedAtMs,
                    finishedAtEpochMs = System.currentTimeMillis(),
                ),
            )
            withContext(Dispatchers.Main) {
                _state.value = _state.value.copy(
                    phase = PhysicalPhase.Summary,
                    showVisualize = false,
                    summary = PhysicalSessionSummary(
                        answeredCount = answered,
                        correctCount = correct,
                        accuracyPercent = accuracy,
                        totalDurationMs = durationMs,
                        topErrorFa = topError?.let { "«${it.descriptionFa}» — ${it.pedagogicalFeedbackFa}" },
                        adaptiveReasonFa = lastDecisionReason?.explanationFa,
                        savedConfirmed = true,
                    ),
                    remainingMs = null,
                )
            }
        }
    }

    fun resetToSetup() {
        timerJob?.cancel()
        _state.value = PhysicalPracticeUiState(
            masteryStatuses = _state.value.masteryStatuses,
            isLoading = false,
        )
    }

    class Factory(
        private val profile: ChildProfileEntity,
        private val repository: LearningRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PhysicalPracticeViewModel(profile, repository) as T
    }
}
