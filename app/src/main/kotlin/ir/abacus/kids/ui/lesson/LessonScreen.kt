package ir.abacus.kids.ui.lesson

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import ir.abacus.kids.ui.design.HanaAvatar
import ir.abacus.kids.ui.design.HanaExpression
import ir.abacus.kids.ui.design.HanaPortrait
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasDialog
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasDimens
import ir.abacus.kids.ui.design.UcmasProgressTrack
import ir.abacus.kids.ui.abacus.AbacusFitArea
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
    videoResolver: (suspend (String) -> ir.abacus.kids.media.VideoResolution)? = null,
) {
    val spec = LocalUcmasSpec.current
    val state by viewModel.state.collectAsState()
    // WS4 (G35): ویدئوی آموزشی درس به‌صورت لایهٔ تمام‌صفحه روی درس باز می‌شود تا نشست درس
    // (ViewModel/پیشرفت) دست‌نخورده بماند؛ Back/بستن به همان تمرین برمی‌گردد.
    var showVideo by remember { mutableStateOf(false) }

    // WS4 (G15): وضعیت گوینده فارسی؛ اگر در دسترس نباشد پیام ملایم + متن جایگزین دیده می‌شود
    val noAudioStatus = remember { kotlinx.coroutines.flow.MutableStateFlow(ir.abacus.kids.audio.VoiceStatus.DISABLED) }
    val voiceStatus by (audio?.voiceStatus ?: noAudioStatus).collectAsState()
    LaunchedEffect(audio) { audio?.prepare() }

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
    // P1-BLOCK-01: با کف لمس ۴۸dp مهره‌ها، در نمایشگرهای خیلی کوچک حالت «فشرده»
    // فعال می‌شود: برچسب پیشرفت داخل چیپ سربرگ می‌رود، ناحیه جزئیات جمع‌تر می‌شود
    // و چرتکه حالت فشرده می‌گیرد — تا سؤال + مقدار فعلی + چرتکه هم‌زمان کامل در
    // دید بمانند و کف ۴۸dp همهٔ مهره‌ها برقرار بماند (A-7 ماتریس پذیرش).
    // P0.2 §8 (U4): خروج ناخواسته از درس بی‌تأیید نیست — دکمهٔ «پایان جلسه» و Back
    // هر دو دیالوگ تأیید می‌آورند (UcmasDialog)؛ نتیجه تا همین‌جا ذخیره می‌شود.
    var showExitConfirm by remember { mutableStateOf(false) }
    BackHandler { showExitConfirm = true }

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // P1-BLOCK-01 (ریشه‌یابی RAW #231/#243 — شکست t02 در small): آستانهٔ ۵۰۰dp ناحیهٔ
        // مرزیِ سرریز می‌ساخت: در ~۶۰۰dp ارتفاع (۷۲۰×۱۲۸۰@۳۲۰)، ناحیهٔ وزنی چرتکه ‎≈۳۵۰dp
        // بود و محتوای کف‌دار ‎≈۳۷۴dp — گارد «فقط-کوچک‌کننده» در AbacusFitArea با توقف
        // زودهنگام ‎~۲۴dp سرریز باقی می‌گذاشت و مهره ۴ (پایین‌ترین اسلات) زیر ناحیهٔ جزئیات
        // پوشیده و کلیکش مرده می‌شد (۵ کلیک بی‌اثر پشت‌سرهم — شواهد t02 در #231/#243).
        // آستانهٔ ۶۴۰dp چنین نمایشگرهایی را وارد تطبیق مستند A-4 می‌کند (چیپ سنجاق‌شده +
        // ناحیه چرتکه اسکرول‌پذیر — همهٔ هدف‌ها reachable)؛ مبنا در ۸۰۰dp و بالاتر غیرفشرده
        // می‌ماند (ناحیه ‎≈۵۳۰dp ≥ محتوای ‎~۴۲۰dp — بدون سرریز، شواهد VERDICT #231/#243).
        val lessonCompact = maxHeight < 640.dp
        val detailsHeightDp = if (lessonCompact) {
            // P1-BLOCK-01 (run #209 تطبیق A-4): ۵۶→۴۴dp — کف‌های ۴۸dp مهره‌ها ارتفاع حداقلی
            // چرتکه ساختند که با ۵۶dp جزئیات، مهره ۴ در ۴۸۰×۸۰۰ زیر فولد می‌رفت؛ ناحیه جزئیات
            // اسکرول‌پذیر است و دکمه‌ها با اسکرول قطعی در دسترس می‌مانند
            44.dp
        } else {
            (maxHeight.value * 0.16f).dp.coerceIn(80.dp, 150.dp)
        }
        Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading -> LessonLoading(fontScale)
            state.loadFailed -> Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ir.abacus.kids.ui.design.UcmasErrorState(
                    message = stringResource(R.string.lesson_load_error),
                    onRetry = viewModel::beginFreshSession,
                )
                UcmasGhostButton(
                    text = stringResource(R.string.lesson_end_session),
                    onClick = onExit,
                    height = 48.dp,
                )
            }
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = if (lessonCompact) 6.dp else 10.dp),
            ) {
                // ── سربرگ ثابت (خارج از اسکرول): «پایان جلسه» همیشه در دسترس است ──
                // (P1-BLOCK-01: برچسب پیشرفت در حالت فشرده داخل چیپ مهارت می‌آید)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // CI run #303 (tiny 480×800@240 = 320dp): چیپ ۲۱۰dp + دکمهٔ خروج ۴۸dp عرضی بیش از
                    // ۲۸۸dp می‌خواست؛ Row دکمه را به ~۵۴dp فشرد، متن «پایان جلسه» حرف‌به‌حرف عمودی
                    // شکست و سربرگ ~۲۰۰dp بلند شد — ناحیهٔ چرتکه به ~۱۵dp رسید (A-4 unreachable).
                    // چیپ عنوان جای خالی را می‌گیرد (weight بدون fill) و با ellipsis کوتاه می‌شود؛
                    // دکمهٔ خروج همیشه اندازهٔ طبیعی و یک‌خطی خود را دارد.
                    Surface(
                        modifier = Modifier.weight(1f, fill = false),
                        color = spec.primarySoft,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (lessonCompact && progressLabel != null) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Text(
                                    text = state.skillTitleFa,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = spec.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 210.dp),
                                )
                                Text(
                                    text = progressLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = spec.textSecondary,
                                )
                            }
                        } else {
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
                    }
                    // P0.2 §8 (U1): هدف لمس ≥48dp + (U4) تأیید خروج با UcmasDialog
                    Surface(
                        onClick = { showExitConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(1.4.dp, spec.textFaint.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .heightIn(min = 48.dp),
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = UcmasIcons.Close,
                                contentDescription = null,
                                tint = spec.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.lesson_end_session),
                                style = MaterialTheme.typography.labelMedium,
                                color = spec.textSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                // ── نوار پیشرفت درون درس (فشرده، همیشه دیده می‌شود) ──
                // در حالت فشردهٔ P1-BLOCK-01 برچسب پیشرفت به سربرگ منتقل شده است.
                if (progressLabel != null && !lessonCompact) {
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
                // P1-BLOCK-01 تطبیق A-4: در compact ماسکات تزئینی مخفی و پدینگ کم می‌شود
                // (ماسکات CD ندارد؛ سؤال و چرتکه باید هم‌زمان در دید بمانند)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (lessonCompact) 6.dp else 10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    if (!lessonCompact) {
                        // WS4 (G22): هانا با حالت چهرهٔ متناسب — معرفی درس (تمرین اول): کنجکاو؛
                        // پاسخ درست: تشویق؛ پاسخ نادرست: همدل؛ در انتظار پاسخ: فکور.
                        // اندازه همان ۵۲dp ماسکات پیشین است تا چیدمان/آزمون‌های هم‌دیدی تغییر نکند.
                        HanaAvatar(
                            expression = lessonHanaExpression(state),
                            size = 52.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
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

                // ── چیپ مقدار سنجاق‌شده (فقط compact): CD قرارداد «مقدار فعلی چرتکه…» همیشه در دید —
                // تطبیق A-4 (run #213/#215): در پنجرهٔ ‎≈۳۸۹dp هندسهٔ «سؤال + چرتکهٔ کامل با کف ۴۸dp + جزئیات»
                // امکان‌ناپذیر است؛ مقدار سنجاق می‌شود و ناحیه چرتکه اسکرول‌پذیر می‌گردد (هر هدف ≥۴۸dp
                // و کاملاً reachable — آزمون t01 reachability را اثبات می‌کند)
                if (lessonCompact) {
                    val chipValue = state.abacusState.toNumber().toPersianDigits()
                    val chipCd = stringResource(R.string.abacus_value_cd, chipValue)
                    Surface(
                        color = spec.secondary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .semantics { contentDescription = chipCd },
                    ) {
                        Text(
                            text = stringResource(R.string.abacus_value_label, chipValue),
                            style = MaterialTheme.typography.labelMedium,
                            color = spec.primary,
                            fontFamily = Lalezar,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                }

                // ── چرتکه: فضای باقی‌مانده را می‌گیرد و در نمایشگر کوچک جمع می‌شود (بخش C) ──
                // P0-R2-fix7 (ریشه‌یابی run #157): مقیاس با اندازه‌گیریِ «ذاتیِ بی‌سقف»
                // در همان پاس چیدمان (AbacusFitArea) حل می‌شود؛ سازوکار پیشین
                // (onSizeChanged + fitScale) ارتفاعِ پس از clamp والد را می‌دید، در
                // صفحه‌های خیلی کوچک فعال نمی‌شد و هدف‌های لمسی مهره‌ها با ارتفاع صفر
                // فرومی‌پاشیدند (b01: مقدار روی «۰» قفل شد). قرارداد semantics و
                // رفتار مهره‌ها دقیقاً حفظ شده است.
                // دستور 5d15f8ba: انتخاب چرتکهٔ روی صفحه / چرتکهٔ خودم در هر تمرین
                AbacusChoiceRow(
                    physical = state.physicalMode,
                    onChoose = viewModel::setPhysicalMode,
                )
                val abacusContent: @Composable (Float) -> Unit = { abacusScale ->
                    if (state.physicalMode) PhysicalAnswerPad(
                        typed = state.typedAnswer,
                        scale = abacusScale,
                        onDigit = viewModel::onPhysicalDigit,
                        onBackspace = viewModel::onPhysicalBackspace,
                    ) else InteractiveAbacusComposable(
                        state = state.abacusState,
                        reduceMotion = reduceMotion,
                        fontScale = fontScale,
                        scale = abacusScale,
                        compact = lessonCompact,
                        showValueDisplay = !lessonCompact,
                        onToggleHeavenBead = viewModel::onToggleHeavenBead,
                        onSetEarthBeads = viewModel::onSetEarthBeads,
                    )
                }
                if (lessonCompact) {
                    // تطبیق A-4: ناحیه چرتکه در compact اسکرول‌پذیر است (سقف مقیاس ۰٫۶) تا
                    // همهٔ هدف‌های ≥۴۸dp کامل reachable بمانند؛ سؤال و چیپ مقدار سنجاق‌اند
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        AbacusFitArea(modifier = Modifier.fillMaxWidth(), maxScale = 0.6f) { abacusContent(it) }
                    }
                } else {
                    AbacusFitArea(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) { abacusContent(it) }
                }

                // ── ناحیه جزئیات پایین (قابل اسکرول): هدف درس، مثال، بازخورد، راهنما + اقدام‌ها ──
                LessonDetailsArea(
                    state = state,
                    fontScale = fontScale,
                    viewModel = viewModel,
                    detailsHeight = detailsHeightDp,
                    reduceMotion = reduceMotion,
                    voiceUnavailable = voiceStatus == ir.abacus.kids.audio.VoiceStatus.UNAVAILABLE,
                    onOpenVideo = if (videoResolver != null && state.lessonId.isNotBlank()) {
                        { showVideo = true }
                    } else {
                        null
                    },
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

        // P0.2 §8 (U4): تأیید خروج — اجزای استاندارد سیستم طراحی + رشته‌های موجود
        if (showExitConfirm) {
            UcmasDialog(
                title = stringResource(R.string.lesson_end_session),
                body = stringResource(R.string.physical_exit_confirm),
                onConfirm = onExit,
                onDismiss = { showExitConfirm = false },
                confirmText = stringResource(R.string.physical_exit_yes),
                dismissText = stringResource(R.string.physical_exit_no),
                icon = UcmasIcons.Close,
                isDestructive = true,
            )
        }

        // WS4 (G35): لایهٔ ویدئوی درس — بالاتر از همهٔ محتوای درس
        if (showVideo && videoResolver != null && state.lessonId.isNotBlank()) {
            ir.abacus.kids.ui.video.LessonVideoScreen(
                lessonId = state.lessonId,
                lessonTitleFa = state.skillTitleFa,
                resolve = videoResolver,
                onClose = { showVideo = false },
                emptyStateIllustration = {
                    HanaPortrait(expression = HanaExpression.THINKING, height = 170.dp)
                },
            )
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
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    onOpenVideo: (() -> Unit)? = null,
    voiceUnavailable: Boolean = false,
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
                reduceMotion = reduceMotion,
            )
        }

        // G22: کارت راهنمای هانا (نردبان چهارپله‌ای بر اساس نوع خطا)
        val hint = state.hanaHint
        if (hint != null || state.guidedSteps.isNotEmpty()) {
            SoftCard(
                color = spec.successSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("hana_hint_card"),
            ) {
                Column(
                    modifier = Modifier
                        .padding(12.dp)
                        .semantics(mergeDescendants = false) { liveRegion = LiveRegionMode.Polite },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(
                            imageVector = UcmasIcons.Sparkle,
                            contentDescription = null,
                            tint = spec.success,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            hint?.titleFa ?: stringResource(R.string.lesson_steps_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = spec.textPrimary,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    hint?.let {
                        Text(
                            text = it.bodyFa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = spec.textSecondary,
                            modifier = Modifier.padding(top = 4.dp),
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
                    if (hint?.similarPromptFa != null) {
                        UcmasGhostButton(
                            text = stringResource(R.string.lesson_similar_button),
                            onClick = viewModel::startSimilarItem,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .testTag("hana_similar_button"),
                            fontSizeSp = (15 * fontScale).toInt().coerceAtLeast(15),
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
                // PHASE 3 (P0-VISUAL-TRANSFORMATION — B-07): نوع یادگیریِ این پاسخ
                // ساختارمند نمایش داده می‌شود؛ دامنه از قبل نوع خطا را طبقه‌بندی
                // می‌کند (AdaptiveReasonCode) — UI آن را به‌صورت پنل شفاف کودک‌دوست
                // نشان می‌دهد تا «چه اتفاقی افتاده و چرا» واضح باشد.
                // P0.2 §8 (U2): این پنل «نوع خطا» است — فقط پس از پاسخ نادرست معنا
                // دارد؛ پس از پاسخ درست نمایش داده نمی‌شد تا پیام آموزشی قاطی نشود.
                if (state.feedback?.isCorrect != true) {
                Surface(
                    color = spec.primarySoft,
                    shape = RoundedCornerShape(UcmasDimens.radiusMd),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(
                                imageVector = UcmasIcons.Sparkle,
                                contentDescription = null,
                                tint = spec.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.feedback_error_type_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = spec.primary,
                            )
                        }
                        Text(
                            text = decision.reasonCode.explanationFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.textSecondary,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
                }
            }
        }

        // WS4 (G35): ورود به ویدئوی آموزشی همین درس — پس از نوار اقدام تا جای دکمه‌های
        // «بررسی پاسخ/تلاش دوباره» تغییر نکند؛ هدف لمس ≥۴۸dp و CD فارسی
        if (onOpenVideo != null) {
            val videoCd = stringResource(R.string.lesson_video_open_cd)
            UcmasGhostButton(
                text = stringResource(R.string.lesson_video_open),
                onClick = onOpenVideo,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .semantics { contentDescription = videoCd },
                fontSizeSp = (15 * fontScale).toInt().coerceAtLeast(15),
            )
        }

        // WS4 (G15): گوینده فارسی در دسترس نیست — پیام ملایم + متن جایگزین (سؤال بالای صفحه
        // همیشه نوشتاری است). پایین ناحیه جزئیات قرار می‌گیرد تا جای دکمه‌های اقدام جابه‌جا نشود.
        if (voiceUnavailable) {
            ir.abacus.kids.ui.design.VoiceFallbackNotice(
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        // G23: سه گام لمس ← تصویر ← نماد (بسته تا کودک «شروع سه گام» را بزند؛ انتهای ناحیهٔ جزئیات تا جای دکمه‌ها و بازخورد جابه‌جا نشود)
        if (state.phase is LessonPhase.Exercising && state.cpaConcepts.isNotEmpty()) {
            CpaLessonCard(
                lessonId = state.lessonId,
                concepts = state.cpaConcepts,
                reduceMotion = reduceMotion,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

/** WS4 (G22): نگاشت وضعیت درس به حالت چهرهٔ هانا (Character Bible). */
internal fun lessonHanaExpression(state: LessonUiState): HanaExpression {
    val feedback = state.feedback
    val phase = state.phase
    return when {
        feedback?.isCorrect == true -> HanaExpression.ENCOURAGING
        feedback != null -> HanaExpression.EMPATHETIC
        phase is LessonPhase.Exercising && phase.index == 0 -> HanaExpression.CURIOUS
        else -> HanaExpression.THINKING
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
                // WS4 (G22): هانا — درست: تشویق (شست بالا)، نادرست: همدل (دست روی قلب).
                // تصویر ایستاست (بدون حرکت)، پس با «کاهش حرکت» هم نمایش داده می‌شود.
                HanaAvatar(
                    expression = if (isCorrect) HanaExpression.ENCOURAGING else HanaExpression.EMPATHETIC,
                    size = 44.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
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
                HanaAvatar(
                    expression = if (state.sessionCorrect > 0) HanaExpression.HAPPY else HanaExpression.ENCOURAGING,
                    size = 92.dp,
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


/** دو گزینهٔ هم‌اندازه: «چرتکهٔ روی صفحه» و «چرتکهٔ خودم» (هر گزینه ≥۴۸dp). */
@Composable
private fun AbacusChoiceRow(physical: Boolean, onChoose: (Boolean) -> Unit) {
    val spec = ir.abacus.kids.ui.theme.LocalUcmasSpec.current
    val title = stringResource(R.string.abacus_choice_title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .semantics { contentDescription = title },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for ((isPhysical, label) in listOf(
            false to stringResource(R.string.abacus_choice_virtual),
            true to stringResource(R.string.abacus_choice_physical),
        )) {
            val selected = physical == isPhysical
            Surface(
                color = if (selected) spec.primary else spec.surface,
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, spec.primary.copy(alpha = if (selected) 1f else 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = selected,
                        role = androidx.compose.ui.semantics.Role.RadioButton,
                        onClick = { onChoose(isPhysical) },
                    ),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else spec.primary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/** صفحه‌کلید عددی برای وارد کردن جواب ساخته‌شده روی چرتکهٔ واقعی کودک. */
@Composable
private fun PhysicalAnswerPad(
    typed: String,
    scale: Float,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
) {
    val spec = ir.abacus.kids.ui.theme.LocalUcmasSpec.current
    val shown = if (typed.isEmpty()) "–" else typed.toLong().toPersianDigits()
    val valueCd = stringResource(R.string.physical_pad_value_cd, shown)
    val key = (64f * scale.coerceIn(0.75f, 1f)).dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(8.dp),
    ) {
        Text(
            text = stringResource(R.string.physical_pad_hint),
            color = spec.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
        )
        Surface(
            color = spec.surface,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, spec.primary.copy(alpha = 0.4f)),
            modifier = Modifier
                .padding(vertical = 8.dp)
                .semantics { contentDescription = valueCd },
        ) {
            Text(
                text = shown,
                fontFamily = Lalezar,
                color = spec.primary,
                fontSize = 34.sp,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 4.dp),
            )
        }
        val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9), listOf(-1, 0, -2))
        for (row in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                for (k in row) {
                    if (k == -1) {
                        Spacer(modifier = Modifier.size(key))
                        continue
                    }
                    val cd = if (k == -2) stringResource(R.string.physical_pad_backspace_cd)
                    else stringResource(R.string.physical_pad_digit_cd, k.toPersianDigits())
                    Surface(
                        color = if (k == -2) spec.surface else spec.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .size(key)
                            .semantics(mergeDescendants = true) { contentDescription = cd }
                            .clickable { if (k == -2) onBackspace() else onDigit(k) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (k == -2) "⌫" else k.toPersianDigits(),
                                fontFamily = Lalezar,
                                color = spec.primary,
                                fontSize = 26.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
