package ir.abacus.kids.ui.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.CurriculumProvider
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.abacus.BeadMoveResult
import ir.abacus.kids.domain.adaptive.AdaptiveEngine
import ir.abacus.kids.domain.adaptive.ErrorClassifier
import ir.abacus.kids.domain.curriculum.DiagnosticItem
import ir.abacus.kids.domain.curriculum.Exercise
import ir.abacus.kids.domain.curriculum.Lesson
import ir.abacus.kids.domain.model.AdaptiveDecision
import ir.abacus.kids.domain.model.AttemptRecord
import ir.abacus.kids.domain.model.ErrorType
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.NextActionType
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * وضعیت اجرای درس/تمرین. هیچ داده ساختگی ندارد؛ همه‌چیز از Room و محتوای
 * اعتبارسنجی‌شده assets می‌آید (FR-03 تا FR-08).
 */
sealed interface LessonPhase {
    data object Idle : LessonPhase
    data class Diagnostic(val item: DiagnosticItem, val index: Int, val total: Int) : LessonPhase
    data class Exercising(val exercise: Exercise, val index: Int, val total: Int, val guided: Boolean) : LessonPhase
    data object SessionSummary : LessonPhase
}

data class LessonFeedback(
    val isCorrect: Boolean,
    val headlineFa: String,
    val detailFa: String,
    val errorType: ErrorType,
)

data class LessonUiState(
    val phase: LessonPhase = LessonPhase.Idle,
    val abacusState: AbacusState = AbacusState(),
    val expectedNumber: Long = 0L,
    val promptFa: String = "",
    val skillTitleFa: String = "",
    val objectiveFa: String = "",
    val workedExampleTitleFa: String? = null,
    val workedExampleStepsFa: List<String> = emptyList(),
    val feedback: LessonFeedback? = null,
    val guidedSteps: List<String> = emptyList(),
    val hintsUsed: Int = 0,
    val lastDecision: AdaptiveDecision? = null,
    val sessionAttempts: Int = 0,
    val sessionCorrect: Int = 0,
    val isLoading: Boolean = true,
    val errorMessageFa: String? = null,
    /** G33: بارگذاری محتوای درس شکست خورده و صفحه باید حالت خطا با «تلاش دوباره» نشان دهد. */
    val loadFailed: Boolean = false,
    val infoMessageFa: String? = null,
    /** شناسهٔ درس جاری در curriculum (مثلاً lesson_l0_v1)؛ در فاز تشخیصی خالی است (WS4: کلید ویدئوی درس). */
    val lessonId: String = "",
)

/** پارامترهای عملیاتی یک سؤال (تمرین یا تشخیصی) */
private data class QuestionParams(
    val itemId: String,
    val skillId: String,
    val promptType: String,
    val startNumber: Long,
    val operand: Long,
    val operationSymbol: String,
    val requiresComplement: Boolean,
)

private fun DiagnosticItem.params() = QuestionParams(
    itemId = itemId,
    skillId = skillId,
    promptType = "DIAGNOSTIC",
    startNumber = startNumber,
    operand = operand,
    operationSymbol = operationSymbol,
    requiresComplement = false,
)

private fun Exercise.params() = QuestionParams(
    itemId = itemId,
    skillId = "", // از درس پر می‌شود
    promptType = promptType,
    startNumber = if (operationSymbol == "BUILD" || operationSymbol == "READ") 0L else startNumber,
    operand = operand,
    operationSymbol = operationSymbol,
    requiresComplement = requiresComplement,
)

class LessonViewModel(
    private val profile: ChildProfileEntity,
    private val repository: LearningRepository,
    private val curriculumProvider: CurriculumProvider,
) : ViewModel() {

    private val adaptiveEngine = AdaptiveEngine()
    private var sessionId: String = UUID.randomUUID().toString()

    private val _state = MutableStateFlow(LessonUiState())
    val state: StateFlow<LessonUiState> = _state.asStateFlow()

    private var currentLesson: Lesson? = null
    private var currentLessonSkillId: String = ""
    private var exerciseIndex = 0
    private var diagnostics: List<DiagnosticItem> = emptyList()
    private var diagnosticIndex = 0
    private var exerciseStartedAtMs = 0L
    private var currentSkillId: String = profile.currentSkillId
    private var startJob: Job? = null

    init {
        beginFreshSession()
    }

    /**
     * شروع نشست کاملاً تازه (P0-R2 بند ۲ دستور — وضعیت اولیه قابل‌پیش‌بینی):
     * هر ورود به صفحه درس این متد را صدا می‌زند؛ حتی اگر ViewModel بین ورودها
     * دوباره استفاده شده باشد (Activity-scoped با key = child.id)، شناسه نشست،
     * اندیس تمرین، وضعیت چرتکه و فاز همه از صفر بازسازی می‌شود و هیچ حالتی
     * از نشست قبلی به سناریوی بعدی نمی‌برد.
     */
    fun beginFreshSession() {
        startJob?.cancel()
        sessionId = UUID.randomUUID().toString()
        currentLesson = null
        currentLessonSkillId = ""
        exerciseIndex = 0
        diagnostics = emptyList()
        diagnosticIndex = 0
        _state.value = LessonUiState(isLoading = true)
        startJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val curriculum = curriculumProvider.load()
                diagnostics = curriculum.diagnosticItems
                startFromProfilePosition()
            } catch (e: kotlinx.coroutines.CancellationException) {
                // WS4 (شواهد run #308، اسکرین‌شات 04): init و ورود به درس هر دو beginFreshSession را صدا
                // می‌زنند؛ لغو کار قبلی خطای «محتوا» نیست و نباید به‌صورت بنر «StandaloneCoroutine was
                // cancelled» به کودک نشان داده شود — لغو صادقانه منتشر می‌شود و نشست تازه ادامه می‌دهد.
                throw e
            } catch (e: Exception) {
                // G33: متن خام استثنا دیگر به کودک نشان داده نمی‌شود؛ فقط در Logcat ثبت می‌شود.
                android.util.Log.e("LessonViewModel", "lesson content load failed", e)
                _state.value = _state.value.copy(
                    isLoading = false,
                    loadFailed = true,
                )
            }
        }
    }

    private suspend fun startFromProfilePosition() {
        // DIAG-02: اگر کودک هیچ تمرینی نکرده، آزمون تشخیصی کوتاه شروع می‌شود.
        val attemptCount = repository.countAttempts(profile.id)
        if (attemptCount == 0 && diagnostics.isNotEmpty()) {
            diagnosticIndex = 0
            beginDiagnostic(0)
        } else {
            openLessonForSkill(currentSkillId)
        }
    }

    private fun beginDiagnostic(index: Int) {
        if (index >= diagnostics.size) {
            viewModelScope.launch(Dispatchers.IO) { finishDiagnosticsAndPickSkill() }
            return
        }
        val item = diagnostics[index]
        _state.value = _state.value.copy(
            isLoading = false,
            phase = LessonPhase.Diagnostic(item, index, diagnostics.size),
            abacusState = AbacusEngine.reset(),
            expectedNumber = item.expectedNumber,
            promptFa = item.promptFa,
            skillTitleFa = "آزمون تشخیصی کوتاه",
            objectiveFa = "با این چند سؤال کوتاه، نقطه شروع مناسب تو پیدا می‌شود. نگران اشتباه نباش!",
            feedback = null,
            guidedSteps = emptyList(),
            hintsUsed = 0,
            errorMessageFa = null,
            infoMessageFa = null,
        )
        exerciseStartedAtMs = System.currentTimeMillis()
    }

    private suspend fun finishDiagnosticsAndPickSkill() {
        val attempts = repository.getAllAttempts(profile.id)
        val diagResults = attempts.filter { it.itemId.startsWith("diag_") }
        val allCorrect = diagResults.size == diagnostics.size && diagResults.all { it.isCorrect }
        val startingSkill = if (allCorrect) "L3" else "L0"
        openLessonForSkill(startingSkill)
    }

    private suspend fun openLessonForSkill(skillId: String) {
        currentSkillId = skillId
        currentLessonSkillId = skillId
        val lesson = curriculumProvider.lessonForSkill(skillId)
        if (lesson == null) {
            // L6 و L7 در MVP محتوا ندارند؛ صادقانه اعلام می‌شود (بدون دکمه ساختگی).
            _state.value = _state.value.copy(
                isLoading = false,
                phase = LessonPhase.SessionSummary,
                skillTitleFa = SkillId.entries.firstOrNull { it.code == skillId }?.titleFa ?: skillId,
                infoMessageFa = "محتوای این مرحله در نسخه اولیه هنوز منتشر نشده است؛ تمرین‌های مرحله فعلی برای تثبیت ادامه دارد.",
                feedback = null,
                lessonId = "",
            )
            return
        }
        currentLesson = lesson
        exerciseIndex = 0
        beginExercise(lesson)
    }

    private fun beginExercise(lesson: Lesson) {
        if (exerciseIndex >= lesson.exercises.size) {
            _state.value = _state.value.copy(
                isLoading = false,
                phase = LessonPhase.SessionSummary,
                infoMessageFa = null,
            )
            return
        }
        val exercise = lesson.exercises[exerciseIndex]
        val skill = SkillId.entries.firstOrNull { it.code == lesson.skillId }
        _state.value = _state.value.copy(
            isLoading = false,
            phase = LessonPhase.Exercising(exercise, exerciseIndex, lesson.exercises.size, exercise.guided),
            abacusState = AbacusState.fromNumber(exercise.params().startNumber),
            expectedNumber = exercise.expectedNumber,
            promptFa = exercise.promptFa,
            skillTitleFa = skill?.titleFa ?: lesson.skillId,
            lessonId = lesson.id,
            objectiveFa = lesson.objectiveFa,
            workedExampleTitleFa = if (exerciseIndex == 0) lesson.workedExample.titleFa else null,
            workedExampleStepsFa = if (exerciseIndex == 0) lesson.workedExample.stepsFa else emptyList(),
            feedback = null,
            guidedSteps = emptyList(),
            hintsUsed = 0,
            errorMessageFa = null,
            infoMessageFa = null,
        )
        exerciseStartedAtMs = System.currentTimeMillis()
    }

    /** لمس مهره‌ها همیشه از طریق موتور خالص اعتبارسنجی می‌شود (FR-03). */
    fun onToggleHeavenBead(rodIndex: Int, activate: Boolean) {
        applyBeadMove(AbacusEngine.toggleHeavenBead(_state.value.abacusState, rodIndex, activate))
    }

    fun onSetEarthBeads(rodIndex: Int, activeCount: Int) {
        applyBeadMove(AbacusEngine.setEarthBeads(_state.value.abacusState, rodIndex, activeCount))
    }

    private fun applyBeadMove(result: BeadMoveResult) {
        when (result) {
            is BeadMoveResult.Success ->
                _state.value = _state.value.copy(abacusState = result.newState, errorMessageFa = null)
            is BeadMoveResult.InvalidMove ->
                _state.value = _state.value.copy(errorMessageFa = result.userMessageFa)
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(errorMessageFa = null)
    }

    /** راهنمای گام‌به‌گام: تولید توضیح قطعی توسط موتور چرتکه (FR-06 / LESS-02). */
    fun requestHint() {
        val s = _state.value
        val params: QuestionParams = when (val phase = s.phase) {
            is LessonPhase.Exercising -> phase.exercise.params().copy(skillId = currentLessonSkillId)
            is LessonPhase.Diagnostic -> phase.item.params()
            else -> return
        }
        val startState = AbacusState.fromNumber(params.startNumber)
        val isAddition = params.operationSymbol != "-"
        val steps = try {
            AbacusEngine.explainOperationSteps(startState, params.operand, isAddition)
        } catch (e: IllegalArgumentException) {
            emptyList()
        }
        _state.value = s.copy(
            guidedSteps = steps.map { it.explanationFa },
            hintsUsed = s.hintsUsed + 1,
        )
    }

    /** بررسی پاسخ کودک: طبقه‌بندی خطا + ثبت تلاش + تصمیم تطبیقی (FR-05 / FR-07). */
    fun submitAnswer() {
        val s = _state.value
        val params: QuestionParams = when (val phase = s.phase) {
            is LessonPhase.Exercising -> phase.exercise.params().copy(skillId = currentLessonSkillId)
            is LessonPhase.Diagnostic -> phase.item.params()
            else -> return
        }
        val expected = s.expectedNumber
        val submitted = s.abacusState
        val submittedNumber = submitted.toNumber()
        val isCorrect = submittedNumber == expected
        val responseTimeMs = System.currentTimeMillis() - exerciseStartedAtMs

        val errorType = ErrorClassifier.classifyAttempt(
            expectedNumber = expected,
            submittedState = submitted,
            startNumber = params.startNumber,
            operand = params.operand,
            operationSymbol = params.operationSymbol,
            requiresComplement = params.requiresComplement,
            hintsUsedCount = s.hintsUsed,
        )

        viewModelScope.launch(Dispatchers.IO) {
            val record = AttemptRecord(
                id = UUID.randomUUID().toString(),
                profileId = profile.id,
                skillId = params.skillId,
                itemId = params.itemId,
                sessionId = sessionId,
                promptType = params.promptType,
                expectedNumber = expected,
                submittedNumber = submittedNumber,
                startNumber = params.startNumber,
                operand = params.operand,
                operationSymbol = params.operationSymbol,
                isCorrect = isCorrect,
                errorType = errorType,
                hintsUsedCount = s.hintsUsed,
                responseTimeMs = responseTimeMs,
                isDelayedReview = false,
                occurredAtEpochMs = System.currentTimeMillis(),
            )
            repository.recordAttempt(record)

            // در جلسه تشخیصی، موتور تطبیقی برای مهارت جاری ارزیابی نمی‌شود؛
            // تصمیم شروع پس از پایان آزمون گرفته می‌شود (DIAG-02).
            val decision = if (s.phase is LessonPhase.Exercising) {
                evaluateAdaptiveStep()
            } else {
                null
            }

            val feedback = LessonFeedback(
                isCorrect = isCorrect,
                headlineFa = if (isCorrect) "آفرین! درست بود" else "اشکالی ندارد، بیا با هم نگاه کنیم",
                detailFa = errorType.pedagogicalFeedbackFa,
                errorType = errorType,
            )
            _state.value = _state.value.copy(
                feedback = feedback,
                lastDecision = decision,
                sessionAttempts = _state.value.sessionAttempts + 1,
                sessionCorrect = _state.value.sessionCorrect + if (isCorrect) 1 else 0,
            )
        }
    }

    private suspend fun evaluateAdaptiveStep(): AdaptiveDecision {
        val skill = SkillId.entries.firstOrNull { it.code == currentSkillId } ?: return holdDecision()
        val mastery = repository.getMasteries(profile.id).firstOrNull { it.skillId == currentSkillId }
            ?: SkillMasteryState(
                profileId = profile.id,
                skillId = currentSkillId,
                status = MasteryStatus.NEW,
                independentSuccessCount = 0,
                totalAttemptCount = 0,
                distinctSessionsCount = 1,
                reviewStageIndex = 0,
                lastEvidenceAtEpochMs = null,
                nextReviewDueAtEpochMs = null,
            )
        val attempts = repository.getAttemptsForSkill(profile.id, currentSkillId)
        val allMasteries = repository.getMasteries(profile.id)
        val now = System.currentTimeMillis()
        val decision = adaptiveEngine.evaluateNextStep(
            currentSkill = skill,
            currentMastery = mastery,
            recentAttemptsForSkill = attempts,
            prerequisiteMasteries = allMasteries.associate { it.skillId to it },
            allSkillsDueForReview = allMasteries,
            nowEpochMs = now,
        )
        repository.saveMastery(decision.updatedMastery)
        if (decision.actionType == NextActionType.ADVANCE_NEXT_SKILL) {
            repository.getProfile(profile.id)?.let {
                repository.updateProfileSettings(it.copy(currentSkillId = decision.targetSkillId), now)
            }
        }
        return decision
    }

    private fun holdDecision(): AdaptiveDecision = AdaptiveDecision(
        targetSkillId = currentSkillId,
        actionType = NextActionType.INDEPENDENT_PRACTICE,
        reasonCode = ir.abacus.kids.domain.model.AdaptiveReasonCode.INSUFFICIENT_DATA_HOLD,
        updatedMastery = SkillMasteryState(
            profileId = profile.id,
            skillId = currentSkillId,
            status = MasteryStatus.LEARNING,
            independentSuccessCount = 0,
            totalAttemptCount = 0,
            distinctSessionsCount = 1,
            reviewStageIndex = 0,
            lastEvidenceAtEpochMs = null,
            nextReviewDueAtEpochMs = null,
        ),
    )

    /** رفتن به تمرین بعدی؛ اگر موتور تطبیقی گفته بود، مسیر جدید باز می‌شود. */
    fun onNext() {
        viewModelScope.launch(Dispatchers.IO) {
            val decision = _state.value.lastDecision
            if (decision?.actionType == NextActionType.ADVANCE_NEXT_SKILL && decision.targetSkillId != currentSkillId) {
                openLessonForSkill(decision.targetSkillId)
                return@launch
            }
            when (_state.value.phase) {
                is LessonPhase.Diagnostic -> {
                    diagnosticIndex++
                    beginDiagnostic(diagnosticIndex)
                }
                is LessonPhase.Exercising -> {
                    val lesson = currentLesson ?: return@launch
                    exerciseIndex++
                    beginExercise(lesson)
                }
                is LessonPhase.SessionSummary, LessonPhase.Idle -> Unit
            }
        }
    }

    /** تلاش دوباره همان تمرین پس از بازخورد */
    fun onRetry() {
        viewModelScope.launch(Dispatchers.IO) {
            when (val phase = _state.value.phase) {
                is LessonPhase.Exercising -> {
                    exerciseIndex = phase.index
                    currentLesson?.let { beginExercise(it) }
                }
                is LessonPhase.Diagnostic -> beginDiagnostic(phase.index)
                else -> Unit
            }
        }
    }

    /** ادامه تمرین از خلاصه جلسه (بازگشایی درس مرحله فعلی) */
    fun onContinueFromSummary() {
        viewModelScope.launch(Dispatchers.IO) {
            openLessonForSkill(currentSkillId)
        }
    }

    class Factory(
        private val profile: ChildProfileEntity,
        private val repository: LearningRepository,
        private val curriculumProvider: CurriculumProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LessonViewModel(profile, repository, curriculumProvider) as T
    }
}
