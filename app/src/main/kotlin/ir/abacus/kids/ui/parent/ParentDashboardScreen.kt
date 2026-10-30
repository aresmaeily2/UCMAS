package ir.abacus.kids.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.domain.report.ParentProgressReportUiModel
import ir.abacus.kids.domain.report.ParentReportBuilder
import ir.abacus.kids.ui.abacus.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * داشبورد والد (PARENT-01 / FR-11 / FR-12):
 * گزارش شفاف شاخص‌ها، اعلام صادقانه کمبود داده، خروجی JSON و حذف کامل پروفایل.
 * هیچ داده ساختگی نمایش داده نمی‌شود.
 */
@Composable
fun ParentDashboardScreen(
    profile: ChildProfileEntity,
    repository: LearningRepository,
    onBack: () -> Unit,
    onProfileDeleted: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<ParentProgressReportUiModel?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }

    LaunchedEffect(profile.id) {
        val attempts = repository.getAllAttempts(profile.id)
        val masteries = repository.getMasteries(profile.id)
        report = ParentReportBuilder.buildReport(profile.nickname, attempts, masteries, System.currentTimeMillis())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text("گزارش پیشرفت کودک", style = MaterialTheme.typography.headlineMedium, fontSize = 24.sp)
        Text(
            "نمایش داده واقعی ثبت‌شده روی این دستگاه؛ هیچ داده نمونه نمایش داده نمی‌شود.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))

        report?.let { r ->
            if (!r.hasSufficientData) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("داده کافی نیست", fontWeight = FontWeight.Bold)
                        Text(r.insufficientDataNoteFa ?: "", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            } else {
                ReportRow(label = "روزهای فعال در ۷ روز گذشته", value = r.activePracticeDaysLast7Days.toPersianDigits())
                ReportRow(label = "دقت کلی", value = "${r.overallAccuracyPercent.toPersianDigits()}٪")
                ReportRow(label = "نرخ حل مستقل (بدون راهنما)", value = "${r.independentSolveRatePercent.toPersianDigits()}٪")
                SkillListCard("احتمالاً مسلط", r.skillsLikelyMastered)
                SkillListCard("در حال یادگیری", r.skillsInProgress)
                SkillListCard("نیازمند مرور", r.skillsDueForReview)
                r.topRecurringErrorExplanationFa?.let {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.padding(top = 10.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("خطای پرتکرار", fontWeight = FontWeight.Bold)
                            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
            Text(
                r.recommendedNextStepFa,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("مدیریت داده", style = MaterialTheme.typography.titleMedium, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                scope.launch {
                    try {
                        val json = repository.exportChildData(profile.id)
                        val dir = File(context.filesDir, "exports").apply { mkdirs() }
                        val file = File(dir, "ucmas_export_${profile.id.take(8)}.json")
                        withContext(Dispatchers.IO) { file.writeText(json) }
                        exportMessage = "خروجی کامل JSON ذخیره شد در:\n${file.absolutePath}"
                    } catch (e: Exception) {
                        exportMessage = "خروجی ناموفق بود: ${e.message}"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("خروجی کامل داده (JSON)") }

        exportMessage?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) { Text("حذف کامل پروفایل و داده کودک") }

        Text(
            "طبق FR-12، حذف شامل همه تمرین‌ها، وضعیت تسلط و رضایت‌های این پروفایل است و بازگشت‌پذیر نیست. درخواست حذف در صف محلی نگه داشته می‌شود تا هنگام اتصال سرور (در حال حاضر سرور متصل نیست)، حذف آنجا هم اعمال شود.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 6.dp),
        )

        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("بازگشت") }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("تأیید حذف کامل") },
            text = {
                Column {
                    Text("برای تأیید، عبارت «حذف» را بنویسید. این عمل بازگشت‌پذیر نیست.")
                    androidx.compose.material3.OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it },
                        label = { Text("تایپ کنید: حذف") },
                        modifier = Modifier.padding(top = 8.dp),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = deleteConfirmText.trim() == "حذف",
                    onClick = {
                        scope.launch {
                            repository.deleteEntireProfile(profile.id)
                            showDeleteDialog = false
                            onProfileDeleted()
                        }
                    },
                ) { Text("حذف کامل", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun ReportRow(label: String, value: String) {
    Card(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
private fun SkillListCard(title: String, skills: List<String>) {
    Card(modifier = Modifier.padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (skills.isEmpty()) {
                Text("— فعلاً موردی ثبت نشده —", style = MaterialTheme.typography.bodyMedium)
            } else {
                skills.forEach {
                    Text("• $it", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
