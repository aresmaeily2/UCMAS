package ir.abacus.kids.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import ir.abacus.kids.ui.design.UcmasDimens
import ir.abacus.kids.ui.video.VideoIcons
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.StatChip
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasEmptyState
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasIconButton
import ir.abacus.kids.ui.design.UcmasProgressTrack
import ir.abacus.kids.ui.design.BadgeChip
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.progress.ProgressSummary
import ir.abacus.kids.domain.progress.ProgressSummaryBuilder
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * صفحه خانه کودک — منوی اصلی بازطراحی‌شده (دستور مالک b4826a3d بند ۱ و ۶):
 *  ۱) سربرگ خوش‌آمد (هانا، تنظیمات، والدین)،
 *  ۲) «با کدام چرتکه تمرین می‌کنی؟» — انتخاب روشن چرتکهٔ مجازی/فیزیکی؛ هر کارت دکمهٔ شروع خودش را دارد
 *     و انتخاب کودک روی گوشی ذخیره و برجسته می‌شود،
 *  ۳) «همهٔ بخش‌ها» — شبکهٔ شش‌تایی: درس‌ها (مسیر ماجراجویی)، فیلم‌های آموزشی، استودیوی چرتکه، پیشرفت من،
 *     تنظیمات و بخش والدین؛ هر کاشی یک دکمهٔ واقعی با هدف لمسی ≥ ۴۸dp است،
 *  ۴) آمار واقعی جلسات (Room). هیچ داده یا دکمهٔ ساختگی وجود ندارد.
 */
@Composable
fun HomeScreen(
    profile: ChildProfileEntity,
    repository: LearningRepository,
    onStartLesson: () -> Unit,
    onStartPhysicalPractice: () -> Unit,
    onOpenJourney: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenParentSection: () -> Unit,
    onOpenStudio: () -> Unit = {},
    onOpenFilms: () -> Unit = {},
    onOpenProgress: () -> Unit = {},
) {
    val spec = LocalUcmasSpec.current
    val context = LocalContext.current
    var summary by remember { mutableStateOf<ProgressSummary?>(null) }
    // G33: خطای خواندن خلاصه دیگر بی‌صدا نیست؛ کارت خطا با «تلاش دوباره» (CTA درس همیشه فعال می‌ماند)
    var summaryFailed by remember { mutableStateOf(false) }
    var summaryAttempt by remember { mutableIntStateOf(0) }
    var abacusMode by remember { mutableStateOf(AbacusModePrefs.get(context)) }
    fun choose(mode: AbacusMode) {
        abacusMode = mode
        AbacusModePrefs.set(context, mode)
    }

    LaunchedEffect(profile.id, profile.updatedAtEpochMs, summaryAttempt) {
        val result = withContext(Dispatchers.IO) {
            ir.abacus.kids.ui.design.loadCatching {
                val attempts = repository.getAllAttempts(profile.id)
                val masteries = repository.getMasteries(profile.id)
                ProgressSummaryBuilder.build(attempts, masteries, System.currentTimeMillis())
            }
        }
        when (result) {
            is ir.abacus.kids.ui.design.LoadState.Success -> {
                summary = result.value
                summaryFailed = false
            }
            is ir.abacus.kids.ui.design.LoadState.Failure -> {
                android.util.Log.e("HomeScreen", "summary load failed", result.cause)
                summaryFailed = true
            }
            ir.abacus.kids.ui.design.LoadState.Loading -> Unit
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
        // ── سربرخوش‌آمد با ماسکات ──
        Row(verticalAlignment = Alignment.CenterVertically) {
            // WS4 (G22): هانا با لبخند خوش‌آمد می‌گوید؛ با استریک ≥۳ روز حالت تشویق
            ir.abacus.kids.ui.design.HanaAvatar(
                expression = if ((summary?.currentStreakDays ?: 0) >= 3) {
                    ir.abacus.kids.ui.design.HanaExpression.ENCOURAGING
                } else {
                    ir.abacus.kids.ui.design.HanaExpression.HAPPY
                },
                size = 64.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_greeting, profile.nickname),
                    style = MaterialTheme.typography.headlineMedium,
                    color = spec.textPrimary,
                )
                val skillTitle = SkillId.entries.firstOrNull { it.code == profile.currentSkillId }?.titleFa
                Text(
                    text = if (skillTitle != null) {
                        stringResource(R.string.home_current_skill, skillTitle)
                    } else {
                        stringResource(R.string.home_fallback_subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.textSecondary,
                )
            }
            // PHASE 2: ناوبری سریع هدر — تنظیمات/والد با هدف لمس ۴۸dp همیشه در دسترس
            UcmasIconButton(
                icon = UcmasIcons.Settings,
                contentDescription = stringResource(R.string.home_open_settings_cd),
                onClick = onOpenSettings,
                tint = spec.textSecondary,
            )
            UcmasIconButton(
                icon = UcmasIcons.Shield,
                contentDescription = stringResource(R.string.home_open_parent_cd),
                onClick = onOpenParentSection,
                tint = spec.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (summaryFailed) {
            ir.abacus.kids.ui.design.UcmasErrorState(
                message = stringResource(R.string.state_home_summary_error),
                onRetry = { summaryAttempt += 1 },
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // ── انتخاب چرتکه: مجازی یا فیزیکی (بند ۶) ──
        Text(
            text = stringResource(R.string.home_mode_title),
            style = MaterialTheme.typography.titleLarge,
            color = spec.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.home_mode_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = spec.textSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        AbacusModeCard(
            selected = abacusMode == AbacusMode.VIRTUAL,
            title = stringResource(R.string.home_mode_virtual_title),
            description = stringResource(R.string.home_mode_virtual_line),
            detail = stringResource(R.string.home_mode_virtual_desc),
            buttonText = stringResource(R.string.home_start_lesson),
            onSelect = { choose(AbacusMode.VIRTUAL) },
            onStart = {
                choose(AbacusMode.VIRTUAL)
                onStartLesson()
            },
            leading = { UcmasIconTile(icon = UcmasIcons.Abacus) },
            testTag = HOME_MODE_VIRTUAL_TAG,
        )
        Spacer(modifier = Modifier.height(12.dp))
        AbacusModeCard(
            selected = abacusMode == AbacusMode.PHYSICAL,
            title = stringResource(R.string.home_mode_physical_title),
            description = stringResource(R.string.physical_entry_title),
            detail = stringResource(R.string.physical_entry_subtitle),
            buttonText = stringResource(R.string.physical_start_button),
            onSelect = { choose(AbacusMode.PHYSICAL) },
            onStart = {
                choose(AbacusMode.PHYSICAL)
                onStartPhysicalPractice()
            },
            leading = { MohrehMascot(mood = MascotMood.CHEER, size = 44.dp) },
            testTag = HOME_MODE_PHYSICAL_TAG,
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ── منوی همهٔ بخش‌ها (بند ۱) ──
        Text(
            text = stringResource(R.string.home_menu_title),
            style = MaterialTheme.typography.titleLarge,
            color = spec.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeMenuTile(
                icon = UcmasIcons.Book,
                title = stringResource(R.string.journey_open_button),
                subtitle = stringResource(R.string.home_menu_lessons_sub),
                onClick = onOpenJourney,
                modifier = Modifier.weight(1f).testTag(HOME_MENU_LESSONS_TAG),
            )
            HomeMenuTile(
                icon = VideoIcons.Play,
                title = stringResource(R.string.films_title),
                subtitle = stringResource(R.string.home_menu_films_sub),
                onClick = onOpenFilms,
                modifier = Modifier.weight(1f).testTag(HOME_MENU_FILMS_TAG),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeMenuTile(
                icon = UcmasIcons.Abacus,
                title = stringResource(R.string.studio_open_button),
                subtitle = stringResource(R.string.home_menu_studio_sub),
                onClick = onOpenStudio,
                modifier = Modifier.weight(1f).testTag("home_open_studio"),
            )
            HomeMenuTile(
                icon = UcmasIcons.Chart,
                title = stringResource(R.string.progress_title),
                subtitle = stringResource(R.string.home_menu_progress_sub),
                onClick = onOpenProgress,
                modifier = Modifier.weight(1f).testTag(HOME_MENU_PROGRESS_TAG),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeMenuTile(
                icon = UcmasIcons.Settings,
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.home_menu_settings_sub),
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f).testTag(HOME_MENU_SETTINGS_TAG),
            )
            HomeMenuTile(
                icon = UcmasIcons.Shield,
                title = stringResource(R.string.parent_gate_title),
                subtitle = stringResource(R.string.home_menu_parent_sub),
                onClick = onOpenParentSection,
                modifier = Modifier.weight(1f).testTag(HOME_MENU_PARENT_TAG),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // ── آمار واقعی جلسات ──
        if (summary != null && summary!!.totalAttempts > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip(
                    icon = UcmasIcons.Book,
                    value = (summary!!.totalAttempts).toPersianDigits(),
                    label = stringResource(R.string.home_stat_attempts),
                    modifier = Modifier.weight(1f),
                    fontScale = profile.fontScale,
                )
                StatChip(
                    icon = UcmasIcons.Check,
                    value = (summary!!.correctAttempts).toPersianDigits(),
                    label = stringResource(R.string.home_stat_correct),
                    modifier = Modifier.weight(1f),
                    fontScale = profile.fontScale,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip(
                    icon = UcmasIcons.Flame,
                    value = (summary!!.currentStreakDays).toPersianDigits(),
                    label = stringResource(R.string.home_stat_streak),
                    modifier = Modifier.weight(1f),
                    tint = spec.secondary,
                    fontScale = profile.fontScale,
                )
                StatChip(
                    icon = UcmasIcons.Calendar,
                    value = (summary!!.activeDaysLast7).toPersianDigits(),
                    label = stringResource(R.string.home_stat_days7),
                    modifier = Modifier.weight(1f),
                    tint = spec.secondary,
                    fontScale = profile.fontScale,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ── نشان‌های واقعی (از Room؛ همان‌ها در «پیشرفت من» هم هست) ──
        if (summary != null && summary!!.earnedBadges.isNotEmpty()) {
            Text(
                text = stringResource(R.string.home_badges_title),
                style = MaterialTheme.typography.titleMedium,
                color = spec.textPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowChips(badges = summary!!.earnedBadges)
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = stringResource(R.string.home_version_footer, "0.1.0-mvp".toPersianDigits()),
            style = MaterialTheme.typography.bodySmall,
            color = spec.textFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

const val HOME_MODE_VIRTUAL_TAG = "home_mode_virtual"
const val HOME_MODE_PHYSICAL_TAG = "home_mode_physical"
const val HOME_MENU_LESSONS_TAG = "home_menu_lessons"
const val HOME_MENU_FILMS_TAG = "home_menu_films"
const val HOME_MENU_PROGRESS_TAG = "home_menu_progress"
const val HOME_MENU_SETTINGS_TAG = "home_menu_settings"
const val HOME_MENU_PARENT_TAG = "home_menu_parent"

/** آیکون در مربع نرم — هم‌خانوادهٔ سربرگ کارت‌ها */
@Composable
private fun UcmasIconTile(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val spec = LocalUcmasSpec.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(spec.primarySoft, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = spec.primary,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * کارت انتخاب چرتکه: لمس کارت = انتخاب (حالت «انتخاب‌شده» برای TalkBack اعلام می‌شود)،
 * دکمهٔ داخل کارت = انتخاب و شروع تمرین با همان چرتکه.
 */
@Composable
private fun AbacusModeCard(
    selected: Boolean,
    title: String,
    description: String,
    detail: String,
    buttonText: String,
    onSelect: () -> Unit,
    onStart: () -> Unit,
    leading: @Composable () -> Unit,
    testTag: String,
) {
    val spec = LocalUcmasSpec.current
    val selectedLabel = stringResource(R.string.home_mode_selected)
    UcmasCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        borderColor = if (selected) spec.primary else null,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = UcmasDimens.touchTargetMin)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                    .semantics(mergeDescendants = true) {
                        if (selected) stateDescription = selectedLabel
                    },
            ) {
                leading()
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = spec.textPrimary,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textPrimary,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.textSecondary,
                    )
                }
                if (selected) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(spec.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = UcmasIcons.Check,
                            contentDescription = null,
                            tint = spec.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            UcmasGradientButton(
                text = buttonText,
                onClick = onStart,
                fontSizeSp = 18,
            )
        }
    }
}

/** کاشی منوی اصلی: یک دکمهٔ واقعی (نقش Button) با آیکون، عنوان و توضیح کوتاه؛ حداقل ارتفاع ۹۶dp. */
@Composable
private fun HomeMenuTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    UcmasCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(12.dp),
        ) {
            UcmasIconTile(icon = icon)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = spec.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = spec.textSecondary,
            )
        }
    }
}

/** کارت مسیر رشد: وضعیت واقعی هر مهارت با درصد تسلط مستند به داده (در صفحهٔ «پیشرفت من») */
@Composable
internal fun GrowthPathCard(summary: ProgressSummary?) {
    val spec = LocalUcmasSpec.current
    UcmasCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(
                    imageVector = UcmasIcons.Chart,
                    contentDescription = null,
                    tint = spec.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.home_progress_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = spec.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.home_progress_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.textSecondary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (summary == null || summary.totalAttempts == 0) {
                // P0.2 (§8 defect gate): حالت خالی به جزء استاندارد سیستم طراحی مهاجرت کرد
                UcmasEmptyState(
                    message = stringResource(R.string.home_no_data_yet),
                    hint = stringResource(R.string.state_empty_hint),
                    icon = UcmasIcons.Abacus,
                )
            } else {
                // درصد تسلط واقعی: نسبت مهارت‌های مسلط/درحال‌یادگیری به کل مهارت‌های برنامه.
                // بدون داده واقعی، هیچ نوار پیشرفت نمایش داده نمی‌شود (صداقت داده).
                val touched = summary.masteredSkillCount + summary.learningSkillCount
                if (touched > 0) {
                    val masteryFraction =
                        ((summary.masteredSkillCount + 0.5f * summary.learningSkillCount) / SkillId.entries.size)
                            .coerceIn(0.02f, 1f)
                    UcmasProgressTrack(fraction = masteryFraction)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MasteryLegend(
                        color = spec.success,
                        label = stringResource(R.string.home_skill_mastered),
                        count = summary.masteredSkillCount,
                    )
                    MasteryLegend(
                        color = spec.secondary,
                        label = stringResource(R.string.home_skill_learning),
                        count = summary.learningSkillCount,
                    )
                }
            }
        }
    }
}

@Composable
private fun MasteryLegend(color: androidx.compose.ui.graphics.Color, label: String, count: Int) {
    val spec = LocalUcmasSpec.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        ir.abacus.kids.ui.design.StatusDot(color = color)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label: ${count.toPersianDigits()}",
            style = MaterialTheme.typography.bodySmall,
            color = spec.textSecondary,
        )
    }
}

/** چیدمان آزاد نشان‌ها (چندتایی در هر ردیف) بدون اسکرول افقی — سازگار RTL */
@Composable
internal fun FlowChips(badges: List<ir.abacus.kids.domain.progress.BadgeId>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        badges.chunked(2).forEach { rowBadges ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowBadges.forEach { badge ->
                    BadgeChip(title = badge.titleFa, earned = true, modifier = Modifier.weight(1f))
                }
                // پرکردن ردیف ناقص برای هم‌ترازی RTL
                repeat(2 - rowBadges.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
