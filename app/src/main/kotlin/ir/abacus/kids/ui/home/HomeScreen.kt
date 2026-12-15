package ir.abacus.kids.ui.home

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
 * صفحه خانه کودک (بازطراحی P0): قلب محصول؛ با داده‌های واقعی کودک زنده می‌شود —
 * مأموریت امروز، آمار جلسات، مسیر رشد مهارت‌ها و نشان‌های کسب‌شده.
 * همه اعداد از Room محاسبه می‌شوند (ProgressSummaryBuilder)؛ هیچ داده ساختگی نیست.
 * همه دکمه‌ها به جریان واقعی وصل‌اند.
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
) {
    val spec = LocalUcmasSpec.current
    var summary by remember { mutableStateOf<ProgressSummary?>(null) }
    // G33: خطای خواندن خلاصه دیگر بی‌صدا نیست؛ کارت خطا با «تلاش دوباره» (CTA درس همیشه فعال می‌ماند)
    var summaryFailed by remember { mutableStateOf(false) }
    var summaryAttempt by remember { mutableStateOf(0) }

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
            Column {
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
            Spacer(modifier = Modifier.weight(1f))
            // PHASE 2 (P0-VISUAL-TRANSFORMATION): ناوبری سریع هدر — تنظیمات/والد با هدف
            // لمس ۴۸dp همیشه در دسترس (علاوه بر دکمه‌های Ghost پایین صفحه)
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

        // ── کارت مأموریت امروز (CTA اصلی) ──
        UcmasCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(spec.primarySoft, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = UcmasIcons.Sparkle,
                            contentDescription = null,
                            tint = spec.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_today_mission),
                        style = MaterialTheme.typography.titleMedium,
                        color = spec.textSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.home_start_cta_hint),
                    style = MaterialTheme.typography.headlineSmall,
                    color = spec.textPrimary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                UcmasGradientButton(
                    text = stringResource(R.string.home_start_lesson),
                    onClick = onStartLesson,
                    fontSizeSp = 19,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── تمرین با چرتکه واقعی (P0-R2 بخش B): حالت مستقل با میز کار فیزیکی ──
        UcmasCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MohrehMascot(mood = MascotMood.CHEER, size = 44.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.physical_entry_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = spec.textPrimary,
                        )
                        Text(
                            text = stringResource(R.string.physical_entry_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.textSecondary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                UcmasGradientButton(
                    text = stringResource(R.string.physical_start_button),
                    onClick = onStartPhysicalPractice,
                    fontSizeSp = 17,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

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
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── مسیر رشد: مهارت‌های واقعی کودک ──
        GrowthPathCard(summary)

        Spacer(modifier = Modifier.height(14.dp))

        // ── نشان‌های واقعی ──
        if (summary != null && summary!!.earnedBadges.isNotEmpty()) {
            Text(
                text = stringResource(R.string.home_badges_title),
                style = MaterialTheme.typography.titleMedium,
                color = spec.textPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowChips(
                badges = summary!!.earnedBadges,
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── ناوبری ثانویه ──
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UcmasGhostButton(
                text = stringResource(R.string.journey_open_button),
                onClick = onOpenJourney,
                modifier = Modifier.weight(1f),
            )
            UcmasGhostButton(
                text = stringResource(R.string.studio_open_button),
                onClick = onOpenStudio,
                modifier = Modifier.weight(1f).testTag("home_open_studio"),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UcmasGhostButton(
                text = stringResource(R.string.settings_title),
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f),
            )
            UcmasGhostButton(
                text = stringResource(R.string.parent_gate_title),
                onClick = onOpenParentSection,
                modifier = Modifier.weight(1f),
                contentColor = spec.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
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

/** کارت مسیر رشد: وضعیت واقعی هر مهارت با درصد تسلط مستند به داده */
@Composable
private fun GrowthPathCard(summary: ProgressSummary?) {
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
private fun FlowChips(badges: List<ir.abacus.kids.domain.progress.BadgeId>) {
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
