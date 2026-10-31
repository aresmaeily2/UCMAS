package ir.abacus.kids.ui.lesson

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.audio.LessonAudio
import ir.abacus.kids.ui.design.CelebrationOverlay
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasProgressTrack
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.theme.Lalezar
import ir.abacus.kids.ui.theme.LocalUcmasSpec

/**
 * صفحه درس کودک (بازطراحی P0): سؤال با حباب ماسکات «مهره»، چرتکه تعاملی،
 * جشن موفقیت با بارش ستاره و بازخورد خطای آرام‌بخش و تشویق‌کننده.
 * همه دکمه‌ها عملکرد واقعی دارند؛ هیچ دکمه ساختگی وجود ندارد؛
 * قراردادهای semantics آزمون‌ها (سؤال/بررسی پاسخ/تلاش دوباره/پایان جلسه) حفظ شده است.
 */
@Composable
fun LessonScreen(
    viewModel: LessonViewModel,
    onExit: () -> Unit,
    fontScale: Float = 1.0f,
    audio: LessonAudio? = null,
    reduceMotion: Boolean = false,
) {
    val spec = LocalUcmasSpec.current
    val state by viewModel.state.collectAsState()

    // FR-13: پخش خودکار سؤال تازه و بازخورد با گوینده سیستم؛ فقط وقتی audio فعال باشد
    // (گیت واقعی داخل LessonAudio با audioEnabled والد است) و TTS آماده باشد.
    LaunchedEffect(state.promptFa) {
        audio?.speakQuestion(state.promptFa)
    }
    LaunchedEffect(state.feedback) {
        state.feedback?.let { feedback ->
            audio?.speakFeedback(feedback.isCorrect, feedback.headlineFa, feedback.detailFa)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading -> LessonLoading(fontScale)
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                // ── سربرگ ثابت (خارج از اسکرول): «پایان جلسه» همیشه در دسترس است ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = spec.primarySoft,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = state.skillTitleFa,
                            style = MaterialTheme.typography.labelLarge,
                            color = spec.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                    Surface(
                        onClick = onExit,
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(1.4.dp, spec.textFaint.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = UcmasIcons.Close,
                                contentDescription = null,
                                tint = spec.textSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.lesson_end_session),
                                style = MaterialTheme.typography.labelMedium,
                                color = spec.textSecondary,
                            )
                        }
                    }
                }

                // ── محتوای اسکرول‌شونده درس ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                if (state.objectiveFa.isNotBlank()) {
                    Text(
                        text = state.objectiveFa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                // ── نوار پیشرفت درون درس (بجای متن خشک) ──
                val phase = state.phase
                val progressLabel = when (phase) {
                    is LessonPhase.Exercising -> stringResource(
                        R.string.lesson_progress_exercise,
                        (phase.index + 1).toPersianDigits(),
                        phase.total.toPersianDigits(),
                    )
                    is LessonPhase.Diagnostic -> stringResource(
                        R.string.lesson_progress_diagnostic,
                        (phase.index + 1).toPersianDigits(),
                        phase.total.toPersianDigits(),
                    )
                    else -> null
                }
                if (progressLabel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        Text(
                            text = progressLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = spec.textSecondary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        val fraction = when (phase) {
                            is LessonPhase.Exercising -> (phase.index + 1f) / phase.total.coerceAtLeast(1)
                            is LessonPhase.Diagnostic -> (phase.index + 1f) / phase.total.coerceAtLeast(1)
                            else -> 0f
                        }
                        UcmasProgressTrack(
                            fraction = fraction,
                            height = 8.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // ── حباب سؤال با ماسکات «مهره» ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    MohrehMascot(
                        mood = when {
                            state.feedback?.isCorrect == true -> MascotMood.CELEBRATE
                            state.feedback != null -> MascotMood.GENTLE
                            else -> MascotMood.THINKING
                        },
                        size = 56.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val questionCd = stringResource(R.string.lesson_question_cd, state.promptFa)
                    Surface(
                        color = spec.surface,
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 3.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, spec.surfaceBorder),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = questionCd },
                    ) {
                        Box {
                            // دم حباب (چپ‌چین به ماسکات)
                            Text(
                                text = state.promptFa,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = spec.textPrimary,
                                fontSize = (17 * fontScale).toInt().coerceAtLeast(17).sp,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }

                state.workedExampleTitleFa?.let { title ->
                    SoftCard(
                        color = spec.warningSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleSmall,
                                color = spec.textPrimary,
                            )
                            state.workedExampleStepsFa.forEachIndexed { i, step ->
                                Text(
                                    text = "${(i + 1).toPersianDigits()}. $step",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = spec.textSecondary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                InteractiveAbacusComposable(
                    state = state.abacusState,
                    reduceMotion = reduceMotion,
                    fontScale = fontScale,
                    onToggleHeavenBead = viewModel::onToggleHeavenBead,
                    onSetEarthBeads = viewModel::onSetEarthBeads,
                )

                state.errorMessageFa?.let { msg ->
                    ErrorBanner(messageFa = msg, onDismiss = viewModel::clearMessages)
                }

                state.feedback?.let { feedback ->
                    FeedbackCard(
                        isCorrect = feedback.isCorrect,
                        headlineFa = feedback.headlineFa,
                        detailFa = feedback.detailFa,
                        fontScale = fontScale,
                        reduceMotion = reduceMotion,
                    )
                }

                if (state.guidedSteps.isNotEmpty()) {
                    SoftCard(
                        color = spec.successSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Icon(
                                    imageVector = UcmasIcons.Sparkle,
                                    contentDescription = null,
                                    tint = spec.success,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.lesson_steps_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = spec.textPrimary,
                                )
                            }
                            state.guidedSteps.forEachIndexed { i, step ->
                                Text(
                                    text = stringResource(R.string.lesson_step_item, (i + 1).toPersianDigits(), step),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = spec.textSecondary,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // نوار اقدام: پیش از بررسی -> راهنما + بررسی؛ پس از بررسی -> تلاش دوباره / بعدی
                if (state.feedback == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UcmasGhostButton(
                            text = stringResource(R.string.lesson_hint_button),
                            onClick = viewModel::requestHint,
                            modifier = Modifier.weight(1f),
                            fontSizeSp = (15 * fontScale).toInt().coerceAtLeast(15),
                        )
                        UcmasGradientButton(
                            text = stringResource(R.string.lesson_check_answer),
                            onClick = viewModel::submitAnswer,
                            modifier = Modifier.weight(1.8f),
                            fontSizeSp = (16 * fontScale).toInt().coerceAtLeast(16),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UcmasGhostButton(
                            text = stringResource(R.string.lesson_retry),
                            onClick = viewModel::onRetry,
                            modifier = Modifier.weight(1f),
                            fontSizeSp = (15 * fontScale).toInt().coerceAtLeast(15),
                        )
                        UcmasGradientButton(
                            text = if (state.feedback?.isCorrect == true) {
                                stringResource(R.string.lesson_continue)
                            } else {
                                stringResource(R.string.lesson_next_exercise)
                            },
                            onClick = viewModel::onNext,
                            modifier = Modifier.weight(1.8f),
                            fontSizeSp = (16 * fontScale).toInt().coerceAtLeast(16),
                        )
                    }
                    state.lastDecision?.let { decision ->
                        Text(
                            text = stringResource(R.string.lesson_next_step_reason, decision.reasonCode.explanationFa),
                            style = MaterialTheme.typography.bodyMedium,
                            color = spec.textSecondary,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        // جشن ستاره‌ای موفقیت در سطح صفحه (کوتاه و آرام؛ با کاهش حرکت خاموش)
        if (state.feedback?.isCorrect == true && !reduceMotion) {
            CelebrationOverlay(
                trigger = state.feedback.hashCode(),
                reduceMotion = reduceMotion,
            )
        }

        // فاز خلاصه جلسه به صورت لایه روی محتوا
        if (state.phase is LessonPhase.SessionSummary) {
            SessionSummaryOverlay(
                state = state,
                fontScale = fontScale,
                reduceMotion = reduceMotion,
                onContinue = viewModel::onContinueFromSummary,
                onExit = onExit,
            )
        }
    }
}

/** حالت بارگذاری برندشده: ماسکات فکور + متن */
@Composable
private fun LessonLoading(fontScale: Float) {
    val spec = LocalUcmasSpec.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MohrehMascot(mood = MascotMood.THINKING, size = 96.dp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            stringResource(R.string.lesson_loading),
            style = MaterialTheme.typography.bodyLarge,
            color = spec.textSecondary,
            fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp,
        )
    }
}

@Composable
private fun FeedbackCard(
    isCorrect: Boolean,
    headlineFa: String,
    detailFa: String,
    fontScale: Float,
    reduceMotion: Boolean,
) {
    val spec = LocalUcmasSpec.current
    val headline = if (isCorrect) stringResource(R.string.lesson_correct_celebration) else stringResource(R.string.lesson_keep_going)
    Surface(
            color = if (isCorrect) spec.successSoft else spec.warningSoft,
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(
                2.dp,
                if (isCorrect) spec.success else spec.warning,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .semantics {
                    contentDescription = "$headlineFa. $detailFa"
                },
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!reduceMotion) {
                    MohrehMascot(
                        mood = if (isCorrect) MascotMood.CELEBRATE else MascotMood.GENTLE,
                        size = 52.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCorrect) spec.success else spec.warning,
                        fontSize = (17 * fontScale).toInt().coerceAtLeast(17).sp,
                    )
                    Text(
                        text = headlineFa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textPrimary,
                        fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        text = detailFa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                        fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
}

@Composable
private fun ErrorBanner(messageFa: String, onDismiss: () -> Unit) {
    val spec = LocalUcmasSpec.current
    Surface(
        color = spec.errorSoft,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(
                imageVector = UcmasIcons.Sparkle,
                contentDescription = null,
                tint = spec.error,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = messageFa,
                color = spec.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            UcmasGhostButton(
                text = stringResource(R.string.lesson_error_dismiss),
                onClick = onDismiss,
                height = 38.dp,
                fontSizeSp = 13,
            )
        }
    }
}

@Composable
private fun SessionSummaryOverlay(
    state: LessonUiState,
    fontScale: Float,
    reduceMotion: Boolean,
    onContinue: () -> Unit,
    onExit: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        // جشن تمام‌صفحه برای پایان جلسه
        CelebrationOverlay(
            trigger = state.sessionCorrect,
            reduceMotion = reduceMotion,
        )
        UcmasCard(modifier = Modifier.fillMaxWidth(), elevation = 8.dp) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MohrehMascot(
                    mood = if (state.sessionCorrect > 0) MascotMood.CELEBRATE else MascotMood.CHEER,
                    size = 92.dp,
                    gentleFloat = !reduceMotion,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource(R.string.lesson_summary_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = spec.textPrimary,
                    fontSize = (22 * fontScale).toInt().coerceAtLeast(22).sp,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        R.string.lesson_summary_stats,
                        state.sessionAttempts.toPersianDigits(),
                        state.sessionCorrect.toPersianDigits(),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = spec.textSecondary,
                    fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp,
                )
                state.infoMessageFa?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                        fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UcmasGhostButton(
                        text = stringResource(R.string.lesson_end_session),
                        onClick = onExit,
                        modifier = Modifier.weight(1f),
                        fontSizeSp = (15 * fontScale).toInt().coerceAtLeast(15),
                    )
                    UcmasGradientButton(
                        text = stringResource(R.string.lesson_summary_continue),
                        onClick = onContinue,
                        modifier = Modifier.weight(1f),
                        fontSizeSp = (15 * fontScale).toInt().coerceAtLeast(15),
                    )
                }
            }
        }
    }
}
