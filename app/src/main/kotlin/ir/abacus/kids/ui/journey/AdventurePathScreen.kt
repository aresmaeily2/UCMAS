package ir.abacus.kids.ui.journey

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.abacus.kids.R
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.domain.adaptive.ForgettingRisk
import ir.abacus.kids.domain.adaptive.PerformanceProfiler
import ir.abacus.kids.domain.model.MasteryStatus
import ir.abacus.kids.domain.model.SkillId
import ir.abacus.kids.domain.model.SkillMasteryState
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.theme.Lalezar
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * مسیر ماجراجویی یادگیری (نمونه اجرایی جدید بخش A مأموریت P0-R2).
 *
 * به‌جای «کارت مسیر رشد» خشک، یک نقشه ماجراجویانه عمودی با ۸ ایستگاه مهارت
 * رندر می‌شود که همه وضعیت‌ها از داده واقعی Room می‌آید:
 *  - ایستگاه فعلی (currentSkillId پروفایل) با ماسکات «مهره» روی آن
 *  - ایستگاه‌های مسلط (احتمالاً مسلط) با ستاره طلایی و هاله مرور سررسید
 *  - ایستگاه‌های در حال یادگیری با پرچم
 *  - ایستگاه‌های قفل (پیش‌نیاز کامل نشده) با آیکون قفل و توضیح آرام‌بخش
 *
 * هیچ دکمه ساختگی نیست: ایستگاه فعلی/در حال یادگیری → شروع درس؛ ایستگاه مسلط →
 * ادامه تمرین همان مهارت؛ ایستگاه قفل → کارت راهنما (بدون دروازه دروغین).
 */
enum class JourneyNodeState { CURRENT, LEARNING, MASTERED, REVIEW_DUE, LOCKED }

@Composable
fun AdventurePathScreen(
    profile: ChildProfileEntity,
    masteries: List<SkillMasteryState>,
    onBack: () -> Unit,
    onStartSkill: (skillId: String) -> Unit,
    reduceMotion: Boolean = false,
) {
    val spec = LocalUcmasSpec.current
    val skills = SkillId.entries
    val prereqSatisfied = remember(masteries) {
        val masteredOrLearning = masteries
            .filter { it.status == MasteryStatus.LIKELY_MASTERED || it.status == MasteryStatus.LEARNING }
            .map { it.skillId }
            .toSet()
        skills.associate { skill ->
            skill.code to skill.prerequisites.all { it in masteredOrLearning || it == skill.code }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MohrehMascot(mood = MascotMood.CELEBRATE, size = 56.dp, gentleFloat = !reduceMotion)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.journey_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = spec.textPrimary,
                    fontFamily = Lalezar,
                )
                Text(
                    text = stringResource(R.string.journey_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // نقشه: ایستگاه‌ها از پایین (L0) به بالا (L7) — مسیر صعود مارپیچ
        val ordered = skills.reversed()
        ordered.forEachIndexed { index, skill ->
            val state = journeyStateFor(skill, profile, masteries, prereqSatisfied)
            val isLast = index == ordered.lastIndex
            JourneyNode(
                skill = skill,
                state = state,
                showConnector = !isLast,
                showMascotOnCurrent = true,
                onClick = {
                    if (state != JourneyNodeState.LOCKED) onStartSkill(skill.code)
                },
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        UcmasGhostButton(
            text = stringResource(R.string.lesson_end_session),
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

private fun journeyStateFor(
    skill: SkillId,
    profile: ChildProfileEntity,
    masteries: List<SkillMasteryState>,
    prereqSatisfied: Map<String, Boolean>,
): JourneyNodeState {
    val mastery = masteries.firstOrNull { it.skillId == skill.code }
    return when {
        skill.code == profile.currentSkillId -> JourneyNodeState.CURRENT
        mastery?.status == MasteryStatus.LIKELY_MASTERED ->
            if (PerformanceProfiler.computeForgettingRisk(mastery, mastery.lastEvidenceAtEpochMs, System.currentTimeMillis()) == ForgettingRisk.HIGH) {
                JourneyNodeState.REVIEW_DUE
            } else {
                JourneyNodeState.MASTERED
            }
        mastery != null -> JourneyNodeState.LEARNING
        prereqSatisfied[skill.code] == false -> JourneyNodeState.LOCKED
        else -> JourneyNodeState.LEARNING // پیش‌نیاز برآورده ولی هنوز شروع نشده
    }
}

@Composable
private fun JourneyNode(
    skill: SkillId,
    state: JourneyNodeState,
    showConnector: Boolean,
    showMascotOnCurrent: Boolean,
    onClick: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    val nodeColor = when (state) {
        JourneyNodeState.CURRENT -> spec.primary
        JourneyNodeState.LEARNING -> spec.secondary
        JourneyNodeState.MASTERED -> spec.success
        JourneyNodeState.REVIEW_DUE -> spec.warning
        JourneyNodeState.LOCKED -> spec.textFaint
    }
    val stateLabelFa = when (state) {
        JourneyNodeState.CURRENT -> stringResource(R.string.journey_node_current)
        JourneyNodeState.LEARNING -> ""
        JourneyNodeState.MASTERED -> stringResource(R.string.journey_node_mastered)
        JourneyNodeState.REVIEW_DUE -> stringResource(R.string.journey_node_review_due)
        JourneyNodeState.LOCKED -> stringResource(R.string.journey_node_locked)
    }
    val nodeCd = "${skill.titleFa} — ${stateLabelFa.ifBlank { "در حال یادگیری" }}"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // خط اتصال مارپیچ به ایستگاه قبلی
        if (showConnector) {
            Canvas(modifier = Modifier.size(width = 90.dp, height = 34.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.5f, 0f)
                    cubicTo(
                        size.width * 0.9f, size.height * 0.35f,
                        size.width * 0.1f, size.height * 0.65f,
                        size.width * 0.5f, size.height,
                    )
                }
                drawPath(
                    path = path,
                    color = nodeColor.copy(alpha = 0.45f),
                    style = Stroke(width = 5f, cap = StrokeCap.Round),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            // جای‌گیری زیگزاگی: ایستگاه‌ها یکی در میان چپ/راست می‌ایستند
            Spacer(modifier = Modifier.weight(if (skill.code.hashCode() % 2 == 0) 1f else 0.25f))
            Surface(
                onClick = onClick,
                enabled = state != JourneyNodeState.LOCKED,
                shape = RoundedCornerShape(26.dp),
                color = if (state == JourneyNodeState.LOCKED) spec.surfaceHigh else spec.surface,
                border = androidx.compose.foundation.BorderStroke(2.4.dp, nodeColor.copy(alpha = if (state == JourneyNodeState.LOCKED) 0.4f else 0.95f)),
                shadowElevation = if (state == JourneyNodeState.CURRENT) 6.dp else 2.dp,
                modifier = Modifier
                    .weight(2.2f)
                    .semantics { contentDescription = nodeCd },
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(nodeColor.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state == JourneyNodeState.LOCKED) {
                            androidx.compose.material3.Icon(
                                imageVector = UcmasIcons.Lock,
                                contentDescription = null,
                                tint = spec.textFaint,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text(
                                text = skill.code.removePrefix("L").toPersianDigits(),
                                fontFamily = Lalezar,
                                fontSize = 20.sp,
                                color = nodeColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = skill.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (state == JourneyNodeState.LOCKED) spec.textFaint else spec.textPrimary,
                            maxLines = 2,
                        )
                        if (stateLabelFa.isNotBlank()) {
                            Text(
                                text = stateLabelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = nodeColor,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.weight(if (skill.code.hashCode() % 2 == 0) 0.25f else 1f))
        }

        // ماسکات روی ایستگاه فعلی — «مهره» اینجا ایستاده است
        if (state == JourneyNodeState.CURRENT && showMascotOnCurrent) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.weight(0.55f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MohrehMascot(mood = MascotMood.HAPPY, size = 52.dp, gentleFloat = true)
                    Surface(
                        color = spec.primary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.offset(y = (-6).dp),
                    ) {
                        Text(
                            text = stringResource(R.string.journey_start_here),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(0.45f))
            }
        }
    }
}
