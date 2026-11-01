package ir.abacus.kids.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
 * صفحه درس کودک (بازطراحی P0 + P0-R2 بخش C).
 *
 * چیدمان پین‌شده: سؤال و چرتکه همیشه هم‌زمان قابل مشاهده‌اند — کودک در هیچ
 * اندازه نمایشگری مجبور به جابه‌جایی بین «صفحه سؤال» و «صفحه چرتکه» نیست:
 *  ۱) سربرگ ثابت: عنوان مهارت + نوار پیشرفت + «پایان جلسه» (همیشه در دسترس)
 *  ۲) سؤال پین‌شده با حباب ماسکات «مهره»
 *  ۳) چرتکه در فضای باقی‌مانده؛ در نمایشگر کوچک جمع می‌شود (scale ≥ 0.55)
 *  ۴) ناحیه جزئیات پایین (قابل اسکرول): مثال حل‌شده/بازخورد/گام‌های راهنما +
 *     نوار اقدام (راهنما/بررسی پاسخ و تلاش دوباره/بعدی)
 *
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

    // P0-R2 بند ۵: ارتفاع صفحه برای سازگاری ناحیه جزئیات در گوشی‌های خیلی کوچک —
    // ناحیه جزئیات در نمایشگر کوچک جمع می‌شود تا چرتکه همیشه کامل و قابل لمس بماند.
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val detailsHeightDp = (maxHeight.value * 0.16f).dp.coerceIn(80.dp, 150.dp)
        Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading -> LessonLoading(fontScale)
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 210.dp)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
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

                // ── نوار پیشرفت درون درس (فشرده، همیشه دیده می‌شود) ──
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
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

                // ── سؤال پین‌شده با حباب ماسکات «مهره» (هرگز از دید خارج نمی‌شود) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    MohrehMascot(
                        mood = when {
                            state.feedback?.isCorrect == true -> MascotMood.CELEBRATE
                            state.feedback != null -> MascotMood.GENTLE
                            else -> MascotMood.THINKING
                        },
                        size = 52.dp,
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
                        Text(
                            text = state.promptFa,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = spec.textPrimary,
                            fontSize = (17 * fontScale).toInt().coerceAtLeast(17).sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                // ── چرتکه: فضای باقی‌مانده را می‌گیرد و در نمایشگر کوچک جمع می‌شود (بخش C) ──
                // P0-R2 (درس run #147..#155): مقیاس با «اندازه‌گیری واقعی» همگرا می‌شود،
                // نه فرمول ثابت — محتوا با scale=1 اندازه‌گیری می‌شود و نسبت فضای موجود
                // به ارتفاع واقعی، مقیاس بعدی می‌شود؛ تا وقتی تغییر بیش از ۲٪ باشد
                // بازترکیب ادامه می‌گیرد (۱-۲ گام) و در نقطه ثابت می‌ایستد. این روش
                // کف‌های کوچک فونت و هر تغییر آینده چیدمان را خودکار دربر می‌گیرد.
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val boxHeightPx = constraints.maxHeight
                    var fitScale by remember { mutableStateOf<Float?>(null) }
                    val abacusScale = fitScale ?: 1f
                    InteractiveAbacusComposable(
                        state = state.abacusState,
                        reduceMotion = reduceMotion,
                        fontScale = fontScale,
                        scale = abacusScale,
                        onToggleHeavenBead = viewModel::onToggleHeavenBead,
                        onSetEarthBeads = viewModel::onSetEarthBeads,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .onSizeChanged { size ->
                                if (size.height > 0 && boxHeightPx > 0) {
                                    val want = (boxHeightPx.toFloat() / size.height).coerceIn(0.15f, 1f)
                                    val current = fitScale
                                    if (current == null || kotlin.math.abs(want - current) > 0.02f) {
                                        fitScale = want
                                    }
                                }
                            },
                    )
                }

                // ── ناحیه جزئیات پایین (قابل اسکرول): هدف درس، مثال، بازخورد، راهنما + اقدام‌ها ──
                LessonDetailsArea(
                    state = state,
                    fontScale = fontScale,
                    viewModel = viewModel,
                    detailsHeight = detailsHeightDp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.32f, fill = false),
                )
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
}

/**
 * ناحیه جزئیات پایین صفحه درس: همیشه یک ظرف اسکرول‌پذیر است (قرارداد آزمون
 * hasScrollAction) و نوار اقدام را در دسترس نگه می‌دارد.
 */
@Composable
private fun LessonDetailsArea(
    state: LessonUiState,
    fontScale: Float,
    viewModel: LessonViewModel,
    detailsHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    Column(
        modifier = modifier
            .height(detailsHeight)
            .verticalScroll(rememberScrollState()),
    ) {
        if (state.objectiveFa.isNotBlank()) {
            Text(
                text = state.objectiveFa,
                style = MaterialTheme.typography.bodySmall,
                color = spec.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        state.workedExampleTitleFa?.let { title ->
            SoftCard(
                color = spec.warningSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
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

        state.errorMessageFa?.let { msg ->
            ErrorBanner(messageFa = msg, onDismiss = viewModel::clearMessages)
        }

        state.feedback?.let { feedback ->
            FeedbackCard(
                isCorrect = feedback.isCorrect,
                headlineFa = feedback.headlineFa,
                detailFa = feedback.detailFa,
                fontScale = fontScale,
                reduceMotion = false,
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

        Spacer(modifier = Modifier.height(10.dp))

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
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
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
                        size = 44.dp,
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        text = detailFa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                        fontSize = (15 * fontScale).toInt().coerceAtLeast(15).sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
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
