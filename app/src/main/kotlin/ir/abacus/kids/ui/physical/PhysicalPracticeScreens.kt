package ir.abacus.kids.ui.physical

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.audio.LessonAudio
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.exercises.ExerciseFormat
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.practice.PhysicalPracticeEngine
import ir.abacus.kids.domain.practice.PracticeCheckResult
import ir.abacus.kids.domain.practice.PracticeMode
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasDialog
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasProgressTrack
import ir.abacus.kids.ui.theme.Lalezar
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlinx.coroutines.delay

/**
 * صفحه‌های «تمرین با چرتکه فیزیکی» (P0-R2 بخش B):
 *  ۱) آماده‌سازی: انتخاب شیوه (هدایت‌شده/آزاد/زنجیره‌ای/زمان‌دار)، موضوع، طول/زمان
 *  ۲) جلسه فعال: سؤال بزرگ + میز کار چرتکه + ورودی عددی فارسی + بازخورد آموزشی
 *  ۳) جمع‌بندی: آمار واقعی جلسه + نکته آموزشی خطای پرتکرار + تأیید ذخیره
 *
 * الزامات مأموریت: سؤال بزرگ و واضح، فضای کافی برای چرتکه واقعی کودک،
 * بررسی پاسخ با بازخورد آموزشی، پشتیبانی چهار شیوه تمرین، ثبت سابقه پاسخ‌ها.
 */

/** موضوع‌های قابل انتخاب تمرین فیزیکی (بانک دارد) */
private val PRACTICE_SKILLS = listOf("L0", "L1", "L2", "L3", "L4", "L5", "L6", "L7")

@Composable
fun PhysicalPracticeRoute(
    viewModel: PhysicalPracticeViewModel,
    onExit: () -> Unit,
    audio: LessonAudio? = null,
    reduceMotion: Boolean = false,
) {
    val state by viewModel.state.collectAsState()
    // B2a (GAP G38/P2-10): دکمهٔ «بازگشت» سیستم در همهٔ مرحله‌های تمرین فیزیکی رفتار معنادار دارد.
    // آماده‌سازی ← خانه؛ جمع‌بندی ← خانه (مثل «بازگشت به خانه»)؛ جلسهٔ فعال ← دیالوگ تأیید خروج
    // تا لمس تصادفی کودک جلسه را قطع نکند (نتیجه تا همین‌جا ذخیره می‌شود — همان مسیر دکمهٔ «خروج»).
    var showBackExitConfirm by rememberSaveable { mutableStateOf(false) }
    BackHandler {
        when (state.phase) {
            PhysicalPhase.Setup -> onExit()
            is PhysicalPhase.Active -> showBackExitConfirm = true
            PhysicalPhase.Summary -> {
                viewModel.resetToSetup()
                onExit()
            }
        }
    }
    if (showBackExitConfirm && state.phase is PhysicalPhase.Active) {
        UcmasDialog(
            title = stringResource(R.string.physical_exit_button),
            body = stringResource(R.string.physical_exit_confirm),
            onConfirm = {
                showBackExitConfirm = false
                viewModel.finishSession(reasonFa = "خروج زودهنگام")
            },
            onDismiss = { showBackExitConfirm = false },
            confirmText = stringResource(R.string.physical_exit_yes),
            dismissText = stringResource(R.string.physical_exit_no),
            icon = UcmasIcons.Close,
            isDestructive = true,
        )
    }
    when (val phase = state.phase) {
        PhysicalPhase.Setup -> PhysicalPracticeSetupScreen(
            state = state,
            onStart = viewModel::startSession,
            onSelectMode = viewModel::selectMode,
            onSelectSkill = viewModel::selectSkill,
            onSelectLength = viewModel::selectLength,
            onSelectBudget = viewModel::selectBudget,
            onBack = onExit,
        )
        is PhysicalPhase.Active -> PhysicalPracticeActiveScreen(
            state = state,
            phase = phase,
            audio = audio,
            reduceMotion = reduceMotion,
            onDigit = viewModel::appendDigit,
            onClear = viewModel::clearAnswer,
            onCheck = { viewModel.submitTypedAnswer(state.typedAnswer.toLongOrNull() ?: return@PhysicalPracticeActiveScreen) },
            onDetectAnswer = viewModel::submitDetectAnswer,
            onHint = viewModel::requestHint,
            onNext = viewModel::onNext,
            onFinish = { viewModel.finishSession(reasonFa = null) },
            onExit = {
                viewModel.finishSession(reasonFa = "خروج زودهنگام")
            },
            onPause = viewModel::pauseSession,
            onResume = viewModel::resumeSession,
            onRetry = viewModel::retrySameQuestion,
            onVisualizeElapsed = viewModel::onVisualizeElapsed,
        )
        PhysicalPhase.Summary -> PhysicalPracticeSummaryScreen(
            state = state,
            onBackHome = {
                viewModel.resetToSetup()
                onExit()
            },
            onAgain = viewModel::resetToSetup,
        )
    }
}

// ─────────────────────────── ۱) آماده‌سازی ───────────────────────────

@Composable
private fun PhysicalPracticeSetupScreen(
    state: PhysicalPracticeUiState,
    onStart: () -> Unit,
    onSelectMode: (PracticeMode) -> Unit,
    onSelectSkill: (String) -> Unit,
    onSelectLength: (Int) -> Unit,
    onSelectBudget: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MohrehMascot(mood = MascotMood.CHEER, size = 56.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.physical_setup_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = spec.textPrimary,
                )
                Text(
                    text = stringResource(R.string.physical_entry_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.physical_mode_label),
            style = MaterialTheme.typography.titleMedium,
            color = spec.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        for (rowModes in PracticeMode.entries.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (mode in rowModes) {
                    SelectableCard(
                        title = mode.titleFa,
                        subtitle = mode.descriptionFa,
                        selected = state.mode == mode,
                        onClick = { onSelectMode(mode) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(2 - rowModes.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.physical_skill_label),
            style = MaterialTheme.typography.titleMedium,
            color = spec.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        for (rowSkills in PRACTICE_SKILLS.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (skillId in rowSkills) {
                    val title = SkillId.entries.firstOrNull { it.code == skillId }?.titleFa ?: skillId
                    val suffix = if (skillId == "L6") " (مرور ترکیبی)" else if (skillId == "L7") " (ذهنی)" else ""
                    val mastery = state.masteryStatuses[skillId]
                    SelectableCard(
                        title = "مرحله ${skillId.removePrefix("L").toPersianDigits()}$suffix",
                        subtitle = title + (mastery?.let { " — ${it.labelFa}" } ?: ""),
                        selected = state.skillId == skillId,
                        onClick = { onSelectSkill(skillId) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(2 - rowSkills.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (state.mode == PracticeMode.TIMED) {
            Text(
                text = stringResource(R.string.physical_budget_label),
                style = MaterialTheme.typography.titleMedium,
                color = spec.textPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (budget in PhysicalPracticeEngine.suggestedBudgetsMs()) {
                    SelectableChip(
                        label = "${(budget / 1000).toPersianDigits()} ثانیه",
                        selected = state.timedBudgetMs == budget,
                        onClick = { onSelectBudget(budget) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.physical_length_label),
                style = MaterialTheme.typography.titleMedium,
                color = spec.textPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (len in PhysicalPracticeEngine.suggestedLengths(state.mode ?: PracticeMode.FREE)) {
                    SelectableChip(
                        label = "${len.toPersianDigits()} سؤال",
                        selected = state.plannedQuestions == len,
                        onClick = { onSelectLength(len) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        val canStart = state.mode != null && state.skillId != null
        UcmasGradientButton(
            text = stringResource(R.string.physical_start_button),
            onClick = onStart,
            enabled = canStart,
            fontSizeSp = 18,
        )
        Spacer(modifier = Modifier.height(10.dp))
        UcmasGhostButton(
            text = stringResource(R.string.lesson_end_session),
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ─────────────────────────── ۲) جلسه فعال ───────────────────────────

@Composable
private fun PhysicalPracticeActiveScreen(
    state: PhysicalPracticeUiState,
    phase: PhysicalPhase.Active,
    audio: LessonAudio?,
    reduceMotion: Boolean,
    onDigit: (Int) -> Unit,
    onClear: () -> Unit,
    onCheck: () -> Unit,
    onDetectAnswer: (Boolean) -> Unit,
    onHint: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    onExit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onVisualizeElapsed: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    val question = phase.question
    // WS4 (G15): وضعیت گوینده فارسی برای تمرین شنیداری (بدون صدا → صورت نوشتاری)
    val noAudioStatus = androidx.compose.runtime.remember {
        kotlinx.coroutines.flow.MutableStateFlow(ir.abacus.kids.audio.VoiceStatus.DISABLED)
    }
    val voiceStatus = (audio?.voiceStatus ?: noAudioStatus).collectAsState().value
    LaunchedEffect(audio) { audio?.prepare() }

    // تمرین تصویرسازی: نمایش کوتاه چرتکه سپس پنهان‌کردن (از حافظه)
    if (question.visualizeDisplayMs > 0) {
        LaunchedEffect(question.id, state.showVisualize) {
            if (state.showVisualize) {
                delay(question.visualizeDisplayMs)
                onVisualizeElapsed()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // ── سربرگ: شیوه + پیشرفت/زمان + توقف + پایان ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(color = spec.primarySoft, shape = RoundedCornerShape(14.dp)) {
                Text(
                    text = state.mode?.titleFa ?: "",
                    style = MaterialTheme.typography.labelLarge,
                    color = spec.textPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            if (state.mode == PracticeMode.TIMED && state.remainingMs != null) {
                Text(
                    text = stringResource(R.string.physical_time_left, (state.remainingMs / 1000).toPersianDigits()),
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.warning,
                    fontFamily = Lalezar,
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.physical_progress,
                        (phase.index + 1).toPersianDigits(),
                        phase.total.toPersianDigits(),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = spec.textSecondary,
                )
            }
            // P0-R2 بند ۴: توقف جلسه — کودک می‌تواند استراحت کند و بعد ادامه بدهد
            if (state.pausedAtMs == null) {
                Surface(
                    onClick = onPause,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, spec.secondary.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = stringResource(R.string.physical_pause_button),
                        style = MaterialTheme.typography.labelMedium,
                        color = spec.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            Surface(
                onClick = onExit,
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.2.dp, spec.textFaint.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = stringResource(R.string.physical_exit_button),
                    style = MaterialTheme.typography.labelMedium,
                    color = spec.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val progressFraction = if (state.mode == PracticeMode.TIMED && state.timedBudgetMs != null) {
            (state.remainingMs?.toFloat() ?: 0f) / state.timedBudgetMs
        } else {
            (phase.index + 1f) / phase.total.coerceAtLeast(1)
        }
        UcmasProgressTrack(fraction = progressFraction.coerceIn(0f, 1f), height = 6.dp)

        // ── سؤال بزرگ و واضح (الزام مأموریت) ──
        val questionCd = stringResource(R.string.physical_cd_question, question.promptFa)
        Surface(
            color = spec.surface,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 3.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, spec.surfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .semantics { contentDescription = questionCd },
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MohrehMascot(
                        mood = when {
                            state.feedback?.isCorrect == true -> MascotMood.CELEBRATE
                            state.feedback != null -> MascotMood.GENTLE
                            else -> MascotMood.THINKING
                        },
                        size = 40.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Surface(color = spec.secondary.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = question.format.titleFa + if (question.isReviewInterleave) " • مرور" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = spec.textSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = question.promptFa,
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = Lalezar,
                            color = spec.textPrimary,
                            fontSize = (26 * 1.0f).sp,
                            lineHeight = 34.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                if (question.instructionFa.isNotBlank()) {
                    Text(
                        text = question.instructionFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.textSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        // ── میز کار چرتکه: فضای تمرین با چرتکه واقعی + ابزارهای فرمت ویژه ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // ابزارهای فرمت ویژه
                when {
                    question.format == ExerciseFormat.LISTENING && state.feedback == null -> {
                        UcmasGradientButton(
                            text = stringResource(R.string.physical_listen_button),
                            onClick = { audio?.speakQuestion(question.voiceFa ?: question.promptFa) },
                            modifier = Modifier.fillMaxWidth(),
                            fontSizeSp = 17,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        // WS4 (G15): «سکوت نامرئی ممنوع» — بدون صدای فارسی (یا با صدای خاموش)
                        // صورت نوشتاری آنچه باید شنیده می‌شد، همراه پیام ملایم نمایش داده می‌شود
                        if (voiceStatus == ir.abacus.kids.audio.VoiceStatus.UNAVAILABLE ||
                            voiceStatus == ir.abacus.kids.audio.VoiceStatus.DISABLED
                        ) {
                            ir.abacus.kids.ui.design.VoiceFallbackNotice(
                                writtenText = question.voiceFa ?: question.promptFa,
                                voiceDisabled = voiceStatus == ir.abacus.kids.audio.VoiceStatus.DISABLED,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                    question.format == ExerciseFormat.VISUALIZE -> {
                        if (state.showVisualize && state.feedback == null) {
                            SoftCard(color = spec.secondary.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.physical_show_visualize),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = spec.textSecondary,
                                    )
                                    // نمایش وضعیت واقعی هدف — کودک باید عدد را به حافظه بسپارد
                                    // P1-BLOCK-01 (A-8): نمایش غیرتعاملی — بدون هدف لمسی مرده
                                    InteractiveAbacusComposable(
                                        state = AbacusState.fromNumber(question.expectedNumber),
                                        reduceMotion = true,
                                        scale = 0.55f,
                                        interactive = false,
                                    )
                                }
                            }
                        } else if (state.feedback == null) {
                            Text(
                                text = stringResource(R.string.physical_hide_visualize),
                                style = MaterialTheme.typography.titleMedium,
                                color = spec.warning,
                                fontFamily = Lalezar,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    question.chainSteps.isNotEmpty() -> {
                        SoftCard(color = spec.secondary.copy(alpha = 0.10f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                question.chainSteps.forEachIndexed { i, step ->
                                    Text(
                                        text = stringResource(
                                            R.string.physical_chain_progress,
                                            (i + 1).toPersianDigits(),
                                            question.chainSteps.size.toPersianDigits(),
                                        ) + " — " + step.resultNumber.toPersianDigits(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = spec.textSecondary,
                                        modifier = Modifier.padding(vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                // میز کار: قاب نرم با راهنمای چرتکه واقعی
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    color = spec.secondary.copy(alpha = 0.07f),
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        2.dp,
                        spec.secondary.copy(alpha = 0.35f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        MohrehMascot(mood = MascotMood.HAPPY, size = 64.dp, gentleFloat = !reduceMotion)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.physical_workbench_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = spec.textPrimary,
                            fontFamily = Lalezar,
                        )
                        Text(
                            text = stringResource(R.string.physical_workbench_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }

                // بازخورد آموزشی پس از بررسی
                state.feedback?.let { feedback ->
                    Spacer(modifier = Modifier.height(8.dp))
                    PhysicalFeedbackCard(feedback = feedback)
                }

                state.hintStepsFa.forEachIndexed { i, step ->
                    Text(
                        text = stringResource(R.string.lesson_step_item, (i + 1).toPersianDigits(), step),
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.textSecondary,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // ── ورودی پاسخ ──
        Spacer(modifier = Modifier.height(6.dp))
        if (question.format == ExerciseFormat.ERROR_DETECT && state.feedback == null) {
            // تمرین تشخیص خطا: دکمه‌های قضاوت بزرگ
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UcmasGradientButton(
                    text = stringResource(R.string.physical_true_button),
                    onClick = { onDetectAnswer(true) },
                    modifier = Modifier.weight(1f),
                    fontSizeSp = 17,
                )
                UcmasGradientButton(
                    text = stringResource(R.string.physical_false_button),
                    onClick = { onDetectAnswer(false) },
                    modifier = Modifier.weight(1f),
                    fontSizeSp = 17,
                )
            }
        } else {
            PersianAnswerPad(
                typedAnswer = state.typedAnswer,
                enabled = state.feedback == null,
                onDigit = onDigit,
                onClear = onClear,
            )
        }

        // ── نوار اقدام ──
        Spacer(modifier = Modifier.height(6.dp))
        if (state.feedback == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UcmasGhostButton(
                    text = stringResource(R.string.physical_hint_button),
                    onClick = onHint,
                    modifier = Modifier.weight(1f),
                    fontSizeSp = 15,
                )
                if (question.format != ExerciseFormat.ERROR_DETECT) {
                    UcmasGradientButton(
                        text = stringResource(R.string.physical_check_button),
                        onClick = onCheck,
                        modifier = Modifier.weight(1.8f),
                        fontSizeSp = 16,
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.feedback?.isCorrect == true) {
                    // پس از پاسخ درست: پایان جلسه + سؤال بعدی (همان چیدمان پیشین)
                    if (state.mode != PracticeMode.TIMED) {
                        UcmasGhostButton(
                            text = stringResource(R.string.physical_finish_button),
                            onClick = onFinish,
                            modifier = Modifier.weight(1f),
                            fontSizeSp = 15,
                        )
                    }
                    UcmasGradientButton(
                        text = stringResource(R.string.physical_next_button),
                        onClick = onNext,
                        modifier = Modifier.weight(1.8f),
                        fontSizeSp = 16,
                    )
                } else {
                    // P0-R2 بند ۴: پس از پاسخ نادرست، تلاش دوباره‌ی همان سؤال در دسترس است
                    // (تلاش نادرست در سابقه می‌ماند؛ سؤال عوض نمی‌شود)
                    UcmasGhostButton(
                        text = stringResource(R.string.physical_retry_button),
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        fontSizeSp = 15,
                    )
                    UcmasGradientButton(
                        text = stringResource(R.string.physical_next_button),
                        onClick = onNext,
                        modifier = Modifier.weight(1.8f),
                        fontSizeSp = 16,
                    )
                }
            }
        }
    }

    // ── لایه توقف: کل صفحه را می‌پوشاند؛ زمان‌سنج ایستاده و سؤال حفظ می‌شود ──
    if (state.pausedAtMs != null) {
        val pausedCd = stringResource(R.string.physical_cd_paused_overlay)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(spec.textPrimary.copy(alpha = 0.35f))
                .semantics { contentDescription = pausedCd },
            contentAlignment = Alignment.Center,
        ) {
            UcmasCard(modifier = Modifier.padding(24.dp), elevation = 10.dp) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MohrehMascot(mood = MascotMood.GENTLE, size = 88.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.physical_paused_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = spec.textPrimary,
                        fontFamily = Lalezar,
                    )
                    Text(
                        text = stringResource(R.string.physical_paused_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    UcmasGradientButton(
                        text = stringResource(R.string.physical_resume_button),
                        onClick = onResume,
                        modifier = Modifier.fillMaxWidth(),
                        fontSizeSp = 17,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    UcmasGhostButton(
                        text = stringResource(R.string.physical_finish_button),
                        onClick = onFinish,
                        modifier = Modifier.fillMaxWidth(),
                        fontSizeSp = 15,
                    )
                }
            }
        }
    }
    }
}

/** کارت بازخورد آموزشی تمرین فیزیکی — همان قرارداد بازخورد درس مجازی */
@Composable
private fun PhysicalFeedbackCard(feedback: PracticeCheckResult) {
    val spec = LocalUcmasSpec.current
    Surface(
        color = if (feedback.isCorrect) spec.successSoft else spec.warningSoft,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, if (feedback.isCorrect) spec.success else spec.warning),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MohrehMascot(mood = if (feedback.isCorrect) MascotMood.CELEBRATE else MascotMood.GENTLE, size = 40.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = feedback.feedbackHeadlineFa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (feedback.isCorrect) spec.success else spec.warning,
                )
                Text(
                    text = feedback.feedbackDetailFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textPrimary,
                )
                Text(
                    text = feedback.explanationFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textSecondary,
                    maxLines = 2,
                )
            }
        }
    }
}

/** کی‌پد عددی فارسی بزرگ (هدف لمسی ≥ ۴۸dp) با نمایشگر پاسخ */
@Composable
private fun PersianAnswerPad(
    typedAnswer: String,
    enabled: Boolean,
    onDigit: (Int) -> Unit,
    onClear: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    val answerCd = stringResource(R.string.physical_cd_answer_input)
    Surface(
        color = spec.surface,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, spec.surfaceBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.physical_answer_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = spec.textSecondary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    color = spec.primarySoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = answerCd },
                ) {
                    Text(
                        text = typedAnswer.ifEmpty { stringResource(R.string.physical_answer_placeholder) }
                            .toPersianDigits(),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = Lalezar,
                        color = if (typedAnswer.isEmpty()) spec.textFaint else spec.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            val rows = listOf(
                listOf(1, 2, 3),
                listOf(4, 5, 6),
                listOf(7, 8, 9),
            )
            for (row in rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for (d in row) {
                        KeyPadButton(
                            label = d.toString().toPersianDigits(),
                            enabled = enabled,
                            onClick = { onDigit(d) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KeyPadButton(
                    label = stringResource(R.string.physical_clear_button),
                    enabled = enabled,
                    onClick = onClear,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                )
                KeyPadButton(
                    label = "۰",
                    enabled = enabled,
                    onClick = { onDigit(0) },
                    modifier = Modifier
                        .weight(2.4f)
                        .height(46.dp),
                )
            }
        }
    }
}

@Composable
private fun KeyPadButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = spec.secondary.copy(alpha = 0.12f),
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = Lalezar,
                color = spec.textPrimary,
                fontSize = 20.sp,
            )
        }
    }
}

// ─────────────────────────── ۳) جمع‌بندی ───────────────────────────

@Composable
private fun PhysicalPracticeSummaryScreen(
    state: PhysicalPracticeUiState,
    onBackHome: () -> Unit,
    onAgain: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    val summary = state.summary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        UcmasCard(modifier = Modifier.fillMaxWidth(), elevation = 8.dp) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MohrehMascot(
                    mood = if ((summary?.accuracyPercent ?: 0) >= 60) MascotMood.CELEBRATE else MascotMood.CHEER,
                    size = 92.dp,
                    gentleFloat = true,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.physical_summary_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = spec.textPrimary,
                )
                if (summary != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(
                            R.string.physical_summary_stats,
                            summary.answeredCount.toPersianDigits(),
                            summary.correctCount.toPersianDigits(),
                            summary.accuracyPercent.toPersianDigits(),
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = spec.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(
                            R.string.physical_summary_time,
                            (summary.totalDurationMs / 1000).toPersianDigits(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = summary.topErrorFa ?: stringResource(R.string.physical_summary_no_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    summary.adaptiveReasonFa?.let { reason ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.lesson_next_step_reason, reason),
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.textFaint,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.physical_saved_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = spec.success,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UcmasGhostButton(
                        text = stringResource(R.string.physical_back_home),
                        onClick = onBackHome,
                        modifier = Modifier.weight(1f),
                    )
                    UcmasGradientButton(
                        text = stringResource(R.string.lesson_summary_continue),
                        onClick = onAgain,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ─────────────────────────── اجزای مشترک ───────────────────────────

@Composable
private fun SelectableCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) spec.primarySoft else spec.surface,
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 2.2.dp else 1.2.dp,
            if (selected) spec.primary else spec.surfaceBorder,
        ),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(spec.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = UcmasIcons.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = spec.textPrimary,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = spec.textSecondary,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) spec.primarySoft else spec.surface,
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) spec.primary else spec.surfaceBorder,
        ),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = spec.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
        )
    }
}
