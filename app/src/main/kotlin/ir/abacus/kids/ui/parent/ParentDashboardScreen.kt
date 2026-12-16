package ir.abacus.kids.ui.parent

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.SectionHeader
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.StatusDot
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasDialog
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.domain.report.ParentProgressReportUiModel
import ir.abacus.kids.domain.report.ParentReportBuilder
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.theme.Lalezar
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * داشبورد والد (PARENT-01 / FR-11 / FR-12):
 * گزارش شفاف شاخص‌ها با کارت‌های KPI، اعلام صادقانه کمبود داده، خروجی JSON و
 * حذف کامل پروفایل. هیچ داده ساختگی نمایش داده نمی‌شود.
 * بازطراحی P0: سلسله‌مراتب بصری با اعداد نمایشی، نقطه رنگی وضعیت مهارت و
 * بخش مدیریت داده با آیکون — قرارداد متن‌های آزمون حفظ شده است.
 */
@Composable
fun ParentDashboardScreen(
    profile: ChildProfileEntity,
    repository: LearningRepository,
    onBack: () -> Unit,
    onProfileDeleted: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<ParentProgressReportUiModel?>(null) }
    // G33: خطای Room پیش‌تر در LaunchedEffect بدون catch به crash اپ می‌رسید
    var reportFailed by remember { mutableStateOf(false) }
    var reportAttempt by remember { mutableIntStateOf(0) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var exportOk by remember { mutableStateOf(false) }
    // B2b (G27): آخرین فایل خروجی موفق — برای دکمهٔ «اشتراک» (برگهٔ اشتراک سیستم)
    var exportedFile by remember { mutableStateOf<File?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }
    val deleteKeyword = stringResource(R.string.dashboard_delete_keyword)

    LaunchedEffect(profile.id, reportAttempt) {
        reportFailed = false
        val result = withContext(Dispatchers.IO) {
            ir.abacus.kids.ui.design.loadCatching {
                val attempts = repository.getAllAttempts(profile.id)
                val masteries = repository.getMasteries(profile.id)
                ParentReportBuilder.buildReport(profile.nickname, attempts, masteries, System.currentTimeMillis())
            }
        }
        when (result) {
            is ir.abacus.kids.ui.design.LoadState.Success -> report = result.value
            is ir.abacus.kids.ui.design.LoadState.Failure -> {
                android.util.Log.e("ParentDashboard", "report load failed", result.cause)
                reportFailed = true
            }
            ir.abacus.kids.ui.design.LoadState.Loading -> Unit
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(spec.primarySoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = UcmasIcons.Shield,
                    contentDescription = null,
                    tint = spec.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    stringResource(R.string.dashboard_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = spec.textPrimary,
                )
                Text(
                    stringResource(R.string.dashboard_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.textSecondary,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (report == null) {
            if (reportFailed) {
                ir.abacus.kids.ui.design.UcmasErrorState(
                    message = stringResource(R.string.state_dashboard_load_error),
                    onRetry = { reportAttempt += 1 },
                )
            } else {
                ir.abacus.kids.ui.design.UcmasLoadingState(
                    message = stringResource(R.string.state_dashboard_loading),
                    reduceMotion = profile.reduceMotion,
                )
            }
        }

        report?.let { r ->
            if (!r.hasSufficientData) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            stringResource(R.string.dashboard_insufficient),
                            style = MaterialTheme.typography.titleSmall,
                            color = spec.textPrimary,
                        )
                        Text(
                            r.insufficientDataNoteFa ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = spec.textSecondary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            } else {
                // ── کارت‌های KPI با عدد نمایشی ──
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard(
                        icon = UcmasIcons.Calendar,
                        value = r.activePracticeDaysLast7Days.toPersianDigits(),
                        label = stringResource(R.string.dashboard_kpi_active_days),
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        icon = UcmasIcons.Chart,
                        value = stringResource(R.string.dashboard_percent_value, r.overallAccuracyPercent.toPersianDigits()),
                        label = stringResource(R.string.dashboard_kpi_accuracy),
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        icon = UcmasIcons.Check,
                        value = stringResource(R.string.dashboard_percent_value, r.independentSolveRatePercent.toPersianDigits()),
                        label = stringResource(R.string.dashboard_kpi_independent),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                SkillListCard(stringResource(R.string.dashboard_mastered), r.skillsLikelyMastered, spec.success)
                SkillListCard(stringResource(R.string.dashboard_learning), r.skillsInProgress, spec.secondary)
                SkillListCard(stringResource(R.string.dashboard_review), r.skillsDueForReview, spec.warning)
                r.topRecurringErrorExplanationFa?.let {
                    SoftCard(
                        color = spec.warningSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                stringResource(R.string.dashboard_top_error),
                                style = MaterialTheme.typography.titleSmall,
                                color = spec.textPrimary,
                            )
                            Text(
                                it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = spec.textSecondary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
            // گام پیشنهادی بعدی با ماسکات
            SoftCard(
                color = spec.primarySoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    MohrehMascot(mood = MascotMood.CHEER, size = 44.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        r.recommendedNextStepFa,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = spec.textPrimary,
                    )
                }
            }
        }

        // G27: گزارش هفتگی و ماهانه از دادهٔ واقعی
        Spacer(modifier = Modifier.height(20.dp))
        PeriodReportSection(profile = profile, repository = repository)

        // FR-14: یادآور روزانه (فقط والد)
        Spacer(modifier = Modifier.height(20.dp))
        ReminderSettingsSection()

        // دسترس‌پذیری: حالت کنتراست بالا (فقط والد)
        Spacer(modifier = Modifier.height(20.dp))
        HighContrastSection()

        Spacer(modifier = Modifier.height(20.dp))
        SectionHeader(icon = UcmasIcons.Download, title = stringResource(R.string.dashboard_data_management))
        // FR-10: وضعیت واقعی همگام‌سازی — فقط محلی؛ هیچ داده‌ای از گوشی خارج نمی‌شود
        Text(
            stringResource(R.string.sync_local_only_note),
            style = MaterialTheme.typography.bodySmall,
            color = spec.textSecondary,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))

        UcmasGradientButton(
            text = stringResource(R.string.dashboard_export_button),
            onClick = {
                scope.launch {
                    try {
                        val json = repository.exportChildData(profile.id)
                        val dir = ExportShare.exportDir(context).apply { mkdirs() }
                        val file = File(dir, "ucmas_export_${profile.id.take(8)}.json")
                        withContext(Dispatchers.IO) { file.writeText(json) }
                        exportMessage = context.getString(R.string.dashboard_export_success, file.absolutePath)
                        exportOk = true
                        exportedFile = file
                    } catch (e: Exception) {
                        exportMessage = context.getString(R.string.dashboard_export_failed, e.message ?: "")
                        exportOk = false
                        exportedFile = null
                    }
                }
            },
        )

        exportMessage?.let {
            Surface(
                color = if (exportOk) spec.successSoft else spec.errorSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(
                        imageVector = if (exportOk) UcmasIcons.Check else UcmasIcons.Close,
                        contentDescription = null,
                        tint = if (exportOk) spec.success else spec.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textPrimary,
                    )
                }
            }
        }

        exportedFile?.takeIf { exportOk }?.let { file ->
            val shareTitle = stringResource(R.string.dashboard_export_share_title)
            Spacer(modifier = Modifier.height(8.dp))
            UcmasGhostButton(
                text = stringResource(R.string.dashboard_export_share_button),
                onClick = {
                    try {
                        context.startActivity(ExportShare.chooser(context, file, shareTitle))
                    } catch (e: android.content.ActivityNotFoundException) {
                        exportMessage = context.getString(R.string.dashboard_export_share_unavailable)
                        exportOk = false
                    } catch (e: IllegalArgumentException) {
                        exportMessage = context.getString(R.string.dashboard_export_failed, e.message ?: "")
                        exportOk = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        UcmasGhostButton(
            text = stringResource(R.string.dashboard_delete_button),
            onClick = { showDeleteDialog = true },
            modifier = Modifier.fillMaxWidth(),
            contentColor = spec.error,
        )

        Text(
            stringResource(R.string.dashboard_delete_note),
            style = MaterialTheme.typography.bodySmall,
            color = spec.textFaint,
            modifier = Modifier.padding(top = 6.dp),
        )

        Spacer(modifier = Modifier.height(16.dp))
        UcmasGhostButton(
            text = stringResource(R.string.common_back),
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            contentColor = spec.textSecondary,
        )
    }

    if (showDeleteDialog) {
        // P0.2 (§8 defect gate): دیالوگ حذف به جزء استاندارد سیستم طراحی مهاجرت کرد
        // (UcmasDialog) — همان رفتار (کلیدواژهٔ تأیید، دکمهٔ غیرفعال تا تطبیق)، ظاهر یکدست.
        UcmasDialog(
            title = stringResource(R.string.dashboard_delete_dialog_title),
            onConfirm = {
                scope.launch {
                    repository.deleteEntireProfile(profile.id)
                    showDeleteDialog = false
                    onProfileDeleted()
                }
            },
            onDismiss = {
                showDeleteDialog = false
                // بستن دیالوگ (بک/لمس بیرون/ESC) باید متن تأیید نیمه‌تمام را پاک کند
                deleteConfirmText = ""
            },
            confirmText = stringResource(R.string.dashboard_delete_confirm),
            dismissText = stringResource(R.string.common_cancel),
            icon = UcmasIcons.Trash,
            isDestructive = true,
            confirmEnabled = deleteConfirmText.trim() == deleteKeyword,
            content = {
                Text(stringResource(R.string.dashboard_delete_dialog_text))
                OutlinedTextField(
                    value = deleteConfirmText,
                    onValueChange = { deleteConfirmText = it },
                    label = { Text(stringResource(R.string.dashboard_delete_dialog_label)) },
                    modifier = Modifier.padding(top = 8.dp),
                    singleLine = true,
                )
            },
        )
    }
}

/** کارت شاخص کلیدی با عدد نمایشی Lalezar */
@Composable
private fun KpiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val spec = LocalUcmasSpec.current
    UcmasCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = spec.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                value,
                fontFamily = Lalezar,
                fontSize = 26.sp,
                color = spec.textPrimary,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = spec.textSecondary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** لیست مهارت‌ها با نقطه رنگی وضعیت — تفکیک بصری سه وضعیت */
@Composable
private fun SkillListCard(title: String, skills: List<String>, statusColor: androidx.compose.ui.graphics.Color) {
    val spec = LocalUcmasSpec.current
    UcmasCard(modifier = Modifier.padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(color = statusColor)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = spec.textPrimary,
                )
            }
            if (skills.isEmpty()) {
                Text(
                    stringResource(R.string.dashboard_empty_list),
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.textFaint,
                    modifier = Modifier.padding(top = 6.dp, start = 18.dp),
                )
            } else {
                skills.forEach {
                    Text(
                        "• $it",
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textSecondary,
                        modifier = Modifier.padding(top = 4.dp, start = 18.dp),
                    )
                }
            }
        }
    }
}
