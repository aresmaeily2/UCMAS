package ir.abacus.kids.ui.parent

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.domain.reminder.ReminderSettings
import ir.abacus.kids.domain.report.PeriodReport
import ir.abacus.kids.domain.report.PeriodReportBuilder
import ir.abacus.kids.domain.report.ReportPeriod
import ir.abacus.kids.reminder.PracticeReminder
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.design.SectionHeader
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasSwitchRow
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone

/**
 * G27 — گزارش هفتگی/ماهانهٔ والد از دادهٔ واقعی Room، با خروجی متنی قابل اشتراک
 * (فقط نام مستعار کودک؛ ارسال فقط با انتخاب خود والد در برگهٔ اشتراک سیستم).
 */
@Composable
fun PeriodReportSection(profile: ChildProfileEntity, repository: LearningRepository) {
    val spec = LocalUcmasSpec.current
    val context = LocalContext.current
    var period by rememberSaveable { mutableStateOf(ReportPeriod.WEEKLY) }
    var report by remember { mutableStateOf<PeriodReport?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(profile.id, period, attempt) {
        failed = false
        report = null
        val result = withContext(Dispatchers.IO) {
            ir.abacus.kids.ui.design.loadCatching {
                val now = System.currentTimeMillis()
                PeriodReportBuilder.build(
                    period,
                    repository.getAllAttempts(profile.id),
                    repository.getMasteries(profile.id),
                    now,
                    TimeZone.getDefault().getOffset(now).toLong(),
                )
            }
        }
        when (result) {
            is ir.abacus.kids.ui.design.LoadState.Success -> report = result.value
            is ir.abacus.kids.ui.design.LoadState.Failure -> {
                android.util.Log.e("ParentPeriodReport", "period report failed", result.cause)
                failed = true
            }
            ir.abacus.kids.ui.design.LoadState.Loading -> Unit
        }
    }

    SectionHeader(icon = UcmasIcons.Chart, title = stringResource(R.string.period_report_title))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        for (p in ReportPeriod.entries) {
            val label = stringResource(if (p == ReportPeriod.WEEKLY) R.string.period_weekly else R.string.period_monthly)
            if (p == period) {
                UcmasGradientButton(text = label, onClick = { period = p }, modifier = Modifier.weight(1f).testTag("period_${p.name}"), fontSizeSp = 15)
            } else {
                UcmasGhostButton(text = label, onClick = { period = p }, modifier = Modifier.weight(1f).testTag("period_${p.name}"))
            }
        }
    }
    when {
        failed -> ir.abacus.kids.ui.design.UcmasErrorState(
            message = stringResource(R.string.state_dashboard_load_error),
            onRetry = { attempt += 1 },
        )
        report == null -> ir.abacus.kids.ui.design.UcmasLoadingState(
            message = stringResource(R.string.state_dashboard_loading),
            reduceMotion = profile.reduceMotion,
        )
        else -> {
            val r = report!!
            UcmasCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("period_report_card")) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(r.period.titleFa, style = MaterialTheme.typography.titleMedium, color = spec.textPrimary)
                    if (!r.hasData) {
                        Text(
                            stringResource(R.string.period_no_data),
                            style = MaterialTheme.typography.bodyMedium,
                            color = spec.textSecondary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    } else {
                        ReportLine(stringResource(R.string.period_minutes), stringResource(R.string.period_minutes_value, r.learningMinutes.toPersianDigits()))
                        ReportLine(stringResource(R.string.period_sessions), r.sessions.toPersianDigits())
                        ReportLine(stringResource(R.string.period_active_days), r.activeDays.toPersianDigits())
                        ReportLine(stringResource(R.string.period_streak), stringResource(R.string.period_days_value, r.currentStreakDays.toPersianDigits()))
                        ReportLine(stringResource(R.string.period_attempts), r.attempts.toPersianDigits())
                        ReportLine(stringResource(R.string.period_accuracy), stringResource(R.string.dashboard_percent_value, r.accuracyPercent.toPersianDigits()))
                        ReportLine(stringResource(R.string.period_independent), stringResource(R.string.dashboard_percent_value, r.independentPercent.toPersianDigits()))
                        r.accuracyDeltaVsPrevious?.let { d ->
                            val sign = if (d >= 0) "+" else "−"
                            ReportLine(stringResource(R.string.period_delta), sign + stringResource(R.string.dashboard_percent_value, kotlin.math.abs(d).toPersianDigits()))
                        }
                        if (r.skills.isNotEmpty()) {
                            Text(
                                stringResource(R.string.period_skills),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = spec.textPrimary,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                            r.skills.forEach { s ->
                                Text(
                                    stringResource(
                                        R.string.period_skill_row,
                                        s.titleFa,
                                        s.attempts.toPersianDigits(),
                                        s.accuracyPercent.toPersianDigits(),
                                        s.masteryLabelFa,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = spec.textSecondary,
                                    modifier = Modifier.padding(top = 3.dp),
                                )
                            }
                        }
                        if (r.strengthsFa.isNotEmpty()) {
                            ReportLine(stringResource(R.string.period_strengths), r.strengthsFa.joinToString("، "))
                        }
                        if (r.needsPracticeFa.isNotEmpty()) {
                            ReportLine(stringResource(R.string.period_needs_practice), r.needsPracticeFa.joinToString("، "))
                        }
                    }
                    val shareTitle = stringResource(R.string.period_share)
                    UcmasGhostButton(
                        text = shareTitle,
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, PeriodReportBuilder.shareTextFa(profile.nickname, r))
                            }
                            context.startActivity(Intent.createChooser(send, shareTitle))
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).testTag("period_share"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportLine(label: String, value: String) {
    val spec = LocalUcmasSpec.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = spec.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = spec.textPrimary)
    }
}

/** کنتراست بالا (۲۰۲۶-۱۲-۱۴) — فقط در داشبورد والد؛ بر تم انتخابی کودک در همهٔ صفحه‌ها مقدم است. */
@Composable
fun HighContrastSection() {
    val context = LocalContext.current
    val on = ir.abacus.kids.ui.theme.HighContrastMode.enabled.value
    SectionHeader(icon = UcmasIcons.Palette, title = stringResource(R.string.high_contrast_title))
    UcmasSwitchRow(
        icon = UcmasIcons.Palette,
        title = stringResource(R.string.high_contrast_switch),
        subtitle = stringResource(R.string.high_contrast_switch_desc),
        checked = on,
        onCheckedChange = { ir.abacus.kids.ui.theme.HighContrastMode.set(context, it) },
        modifier = Modifier.testTag("high_contrast_switch"),
    )
}

/** FR-14 — کارت یادآور روزانه (فقط در داشبورد والد، پشت PIN). */
@Composable
fun ReminderSettingsSection() {
    val spec = LocalUcmasSpec.current
    val context = LocalContext.current
    var settings by remember { mutableStateOf(PracticeReminder.load(context)) }
    var message by remember { mutableStateOf<String?>(null) }
    val deniedMsg = stringResource(R.string.reminder_permission_denied)
    val savedMsg = stringResource(R.string.reminder_saved)
    val offMsg = stringResource(R.string.reminder_off)

    fun applySettings(new: ReminderSettings) {
        settings = new
        PracticeReminder.save(context, new)
        message = if (new.enabled) savedMsg.format(new.labelFa()) else offMsg
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) applySettings(settings.copy(enabled = true)) else {
            applySettings(settings.copy(enabled = false))
            message = deniedMsg
        }
    }

    SectionHeader(icon = UcmasIcons.Calendar, title = stringResource(R.string.reminder_title))
    UcmasSwitchRow(
        icon = UcmasIcons.Calendar,
        title = stringResource(R.string.reminder_switch),
        subtitle = stringResource(R.string.reminder_switch_desc),
        checked = settings.enabled,
        onCheckedChange = { on ->
            if (on && Build.VERSION.SDK_INT >= 33 && !PracticeReminder.canPostNotifications(context)) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                applySettings(settings.copy(enabled = on))
            }
        },
        modifier = Modifier.testTag("reminder_switch"),
    )
    if (settings.enabled) {
        val timeCd = stringResource(R.string.reminder_time_cd, settings.labelFa())
        SoftCard(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    stringResource(R.string.reminder_time_label, settings.labelFa()),
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.textPrimary,
                    modifier = Modifier.semantics { contentDescription = timeCd }.testTag("reminder_time"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    UcmasGhostButton(
                        text = stringResource(R.string.reminder_earlier),
                        onClick = { applySettings(shift(settings, -30)) },
                        modifier = Modifier.weight(1f),
                    )
                    UcmasGhostButton(
                        text = stringResource(R.string.reminder_later),
                        onClick = { applySettings(shift(settings, 30)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    stringResource(R.string.reminder_window_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
    message?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = spec.textSecondary, modifier = Modifier.padding(top = 6.dp).testTag("reminder_message"))
    }
}

/** جابه‌جایی ۳۰ دقیقه‌ای، محدود به بازهٔ مناسب کودک (۰۷:۰۰ تا ۲۰:۳۰). */
internal fun shift(s: ReminderSettings, deltaMinutes: Int): ReminderSettings = ReminderSettings.shifted(s, deltaMinutes)
