package ir.abacus.kids.ui.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.abacus.toPersianDigits

/**
 * صفحه درس کودک: دستور سؤال، چرتکه تعاملی، بازخورد خطامحور و راهنمای گام‌به‌گام.
 * همه دکمه‌ها عملکرد واقعی دارند؛ هیچ دکمه ساختگی وجود ندارد.
 */
@Composable
fun LessonScreen(
    viewModel: LessonViewModel,
    onExit: () -> Unit,
    fontScale: Float = 1.0f,
    audio: LessonAudio? = null,
) {
    val state by viewModel.state.collectAsState()

    // FR-13: پخش خودکار سؤال تازه و بازخورد با گوینده سیستم؛ فقط وقتی audio فعال باشد
    // (گیت واقعی داخل LessonAudio با audioEnabled والد است) و TTS آماده باشد.
    LaunchedEffect(state.promptFa) {
        audio?.speakQuestion(state.promptFa)
    }
    LaunchedEffect(state.feedback) {
        state.feedback?.let { audio?.speakFeedback(it.isCorrect, it.headlineFa, it.detailFa) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text(stringResource(R.string.lesson_loading), fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp)
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.skillTitleFa,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = (18 * fontScale).toInt().coerceAtLeast(18).sp,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = onExit) {
                        Text(stringResource(R.string.lesson_end_session), fontSize = (14 * fontScale).toInt().coerceAtLeast(14).sp)
                    }
                }

                if (state.objectiveFa.isNotBlank()) {
                    Text(
                        text = state.objectiveFa,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                state.workedExampleTitleFa?.let { title ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(title, fontWeight = FontWeight.Bold, fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp)
                            state.workedExampleStepsFa.forEachIndexed { i, step ->
                                Text(
                                    text = "${(i + 1).toPersianDigits()}. $step",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                val questionCd = stringResource(R.string.lesson_question_cd, state.promptFa)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                ) {
                    Text(
                        text = state.promptFa,
                        color = Color(0xFFF8FAFC),
                        fontSize = (19 * fontScale).toInt().coerceAtLeast(19).sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(16.dp)
                            .semantics { contentDescription = questionCd },
                    )
                }

                // نشانگر پیشرفت درون درس
                val phase = state.phase
                if (phase is LessonPhase.Exercising) {
                    Text(
                        text = stringResource(
                            R.string.lesson_progress_exercise,
                            (phase.index + 1).toPersianDigits(),
                            phase.total.toPersianDigits(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = (14 * fontScale).toInt().coerceAtLeast(14).sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else if (phase is LessonPhase.Diagnostic) {
                    Text(
                        text = stringResource(
                            R.string.lesson_progress_diagnostic,
                            (phase.index + 1).toPersianDigits(),
                            phase.total.toPersianDigits(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = (14 * fontScale).toInt().coerceAtLeast(14).sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                InteractiveAbacusComposable(
                    state = state.abacusState,
                    reduceMotion = false,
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
                    )
                }

                if (state.guidedSteps.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                stringResource(R.string.lesson_steps_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp,
                            )
                            state.guidedSteps.forEachIndexed { i, step ->
                                Text(
                                    text = stringResource(R.string.lesson_step_item, (i + 1).toPersianDigits(), step),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // نوار اقدام: پیش از بررسی -> راهنما + بررسی؛ پس از بررسی -> تلاش دوباره / بعدی
                if (state.feedback == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = viewModel::requestHint,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.lesson_hint_button), fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp)
                        }
                        Button(
                            onClick = viewModel::submitAnswer,
                            modifier = Modifier.weight(2f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        ) {
                            Text(stringResource(R.string.lesson_check_answer), fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = viewModel::onRetry,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.lesson_retry), fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp)
                        }
                        Button(
                            onClick = viewModel::onNext,
                            modifier = Modifier.weight(2f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        ) {
                            Text(
                                if (state.feedback?.isCorrect == true) stringResource(R.string.lesson_continue) else stringResource(R.string.lesson_next_exercise),
                                fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp,
                            )
                        }
                    }
                    state.lastDecision?.let { decision ->
                        Text(
                            text = stringResource(R.string.lesson_next_step_reason, decision.reasonCode.explanationFa),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = (14 * fontScale).toInt().coerceAtLeast(14).sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        // فاز خلاصه جلسه به صورت لایه روی محتوا
        if (state.phase is LessonPhase.SessionSummary) {
            SessionSummaryOverlay(
                state = state,
                fontScale = fontScale,
                onContinue = viewModel::onContinueFromSummary,
                onExit = onExit,
            )
        }
    }
}

@Composable
private fun FeedbackCard(isCorrect: Boolean, headlineFa: String, detailFa: String, fontScale: Float) {
    Surface(
        color = if (isCorrect) Color(0xFFECFDF5) else Color(0xFFFFF7ED),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            2.dp,
            if (isCorrect) Color(0xFF10B981) else Color(0xFFF59E0B),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .semantics {
                contentDescription = "$headlineFa. $detailFa"
            },
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = headlineFa,
                fontWeight = FontWeight.Bold,
                color = if (isCorrect) Color(0xFF065F46) else Color(0xFF92400E),
                fontSize = (17 * fontScale).toInt().coerceAtLeast(17).sp,
            )
            Text(
                text = detailFa,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isCorrect) Color(0xFF065F46) else Color(0xFF92400E),
                fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ErrorBanner(messageFa: String, onDismiss: () -> Unit) {
    Surface(
        color = Color(0xFFFEF2F2),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = messageFa,
                color = Color(0xFFB91C1C),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.lesson_error_dismiss)) }
        }
    }
}

@Composable
private fun SessionSummaryOverlay(
    state: LessonUiState,
    fontScale: Float,
    onContinue: () -> Unit,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.lesson_summary_title),
                    style = MaterialTheme.typography.titleLarge,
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
                    fontSize = (16 * fontScale).toInt().coerceAtLeast(16).sp,
                )
                state.infoMessageFa?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onExit, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.lesson_end_session), fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp)
                    }
                    Button(onClick = onContinue, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.lesson_summary_continue), fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp)
                    }
                }
            }
        }
    }
}
