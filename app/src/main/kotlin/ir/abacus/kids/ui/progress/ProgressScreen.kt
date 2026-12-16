package ir.abacus.kids.ui.progress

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.domain.progress.ProgressSummary
import ir.abacus.kids.domain.progress.ProgressSummaryBuilder
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.design.LoadState
import ir.abacus.kids.ui.design.StatChip
import ir.abacus.kids.ui.design.UcmasErrorState
import ir.abacus.kids.ui.design.UcmasIconButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasLoadingState
import ir.abacus.kids.ui.design.loadCatching
import ir.abacus.kids.ui.home.FlowChips
import ir.abacus.kids.ui.home.GrowthPathCard
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * «پیشرفت من» (دستور مالک b4826a3d بند ۱): بخش مستقل پیشرفت کودک در منوی اصلی — آمار جلسات،
 * مسیر رشد مهارت‌ها و نشان‌ها، همه از دادهٔ واقعی Room (ProgressSummaryBuilder). بدون داده = حالت خالی صادقانه.
 */
@Composable
fun ProgressScreen(
    profile: ChildProfileEntity,
    repository: LearningRepository,
    onBack: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    var state by remember { mutableStateOf<LoadState<ProgressSummary>>(LoadState.Loading) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(profile.id, attempt) {
        state = LoadState.Loading
        state = withContext(Dispatchers.IO) {
            loadCatching {
                ProgressSummaryBuilder.build(
                    repository.getAllAttempts(profile.id),
                    repository.getMasteries(profile.id),
                    System.currentTimeMillis(),
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.progress_title),
                style = MaterialTheme.typography.headlineSmall,
                color = spec.textPrimary,
                modifier = Modifier.weight(1f),
            )
            UcmasIconButton(
                icon = UcmasIcons.Close,
                contentDescription = stringResource(R.string.progress_back_cd),
                onClick = onBack,
                tint = spec.textSecondary,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        when (val s = state) {
            LoadState.Loading -> UcmasLoadingState(
                message = stringResource(R.string.progress_loading),
                reduceMotion = profile.reduceMotion,
            )
            is LoadState.Failure -> UcmasErrorState(
                message = stringResource(R.string.state_home_summary_error),
                onRetry = { attempt += 1 },
            )
            is LoadState.Success -> {
                val summary = s.value
                if (summary.totalAttempts > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatChip(
                            icon = UcmasIcons.Book,
                            value = summary.totalAttempts.toPersianDigits(),
                            label = stringResource(R.string.home_stat_attempts),
                            modifier = Modifier.weight(1f),
                            fontScale = profile.fontScale,
                        )
                        StatChip(
                            icon = UcmasIcons.Check,
                            value = summary.correctAttempts.toPersianDigits(),
                            label = stringResource(R.string.home_stat_correct),
                            modifier = Modifier.weight(1f),
                            fontScale = profile.fontScale,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
                GrowthPathCard(summary)
                if (summary.earnedBadges.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.home_badges_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = spec.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowChips(badges = summary.earnedBadges)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
