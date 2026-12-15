package ir.abacus.kids.ui.lesson

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.domain.abacus.AbacusEngine
import ir.abacus.kids.domain.abacus.AbacusState
import ir.abacus.kids.domain.abacus.BeadMoveResult
import ir.abacus.kids.domain.curriculum.CpaConcept
import ir.abacus.kids.domain.curriculum.CpaPictorial
import ir.abacus.kids.domain.curriculum.CpaRules
import ir.abacus.kids.domain.curriculum.CpaSession
import ir.abacus.kids.domain.curriculum.CpaStage
import ir.abacus.kids.ui.abacus.InteractiveAbacusComposable
import ir.abacus.kids.ui.design.SoftCard
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasGhostButton
import ir.abacus.kids.ui.design.UcmasGradientButton
import ir.abacus.kids.ui.theme.LocalUcmasSpec

/**
 * G23 — کارت سه‌مرحله‌ای «لمس ← تصویر ← نماد» برای مفاهیم هر درس (schemaVersion 2).
 * - پیش‌فرض بسته است و با «شروع سه گام» باز می‌شود (تمرین‌های درس مسدود نمی‌شوند).
 * - مرحلهٔ عینی: کودک عدد را روی یک چرتکهٔ مستقل می‌سازد (حرکت‌ها از AbacusEngine).
 * - مرحلهٔ تصویری: مدل دیداری Canvas (بدون دارایی جدید) + پرسش گزینه‌ای.
 * - مرحلهٔ نمادین: رابطهٔ ریاضی با «؟»؛ جواب هیچ‌جا پیش از پاسخ کودک نوشته نمی‌شود.
 * - منطق گذر در CpaSession (core-domain) است و این‌جا فقط نمایش داده می‌شود.
 */
@Composable
fun CpaLessonCard(
    lessonId: String,
    concepts: List<CpaConcept>,
    reduceMotion: Boolean,
    startExpanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (concepts.isEmpty()) return
    val spec = LocalUcmasSpec.current
    var expanded by rememberSaveable(lessonId) { mutableStateOf(startExpanded) }
    val session = remember(lessonId, concepts) { CpaSession(concepts) }
    var tick by remember(lessonId) { mutableIntStateOf(0) }
    var abacus by remember(lessonId) { mutableStateOf(AbacusState()) }

    UcmasCard(modifier = modifier.fillMaxWidth().padding(top = 8.dp).testTag("cpa_card")) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            @Suppress("UNUSED_VARIABLE") val t = tick // خواندن tick: بازترکیب پس از هر تغییر وضعیت session
            Text(stringResource(R.string.cpa_title), style = MaterialTheme.typography.titleMedium, color = spec.textPrimary)
            // نوار سه مرحله: کودک گذر را می‌بیند
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().testTag("cpa_stages")) {
                for (st in listOf(CpaStage.CONCRETE, CpaStage.PICTORIAL, CpaStage.ABSTRACT)) {
                    val active = session.stage == st
                    val done = session.isDone || session.stage.ordinal > st.ordinal
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (active) spec.primary else if (done) spec.successSoft else spec.surfaceHigh, RoundedCornerShape(10.dp))
                            .border(1.dp, spec.surfaceBorder, RoundedCornerShape(10.dp))
                            .padding(vertical = 6.dp)
                            .semantics { contentDescription = st.badgeFa + if (active) "، مرحلهٔ جاری" else if (done) "، انجام شد" else "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (if (done) "✓ " else "") + st.badgeFa,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) spec.onPrimary else spec.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            if (!expanded) {
                UcmasGradientButton(
                    text = stringResource(R.string.cpa_start),
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth().testTag("cpa_start"),
                    fontSizeSp = 15,
                )
                return@Column
            }
            val c = session.current
            if (session.isDone || c == null) {
                Text(stringResource(R.string.cpa_done), style = MaterialTheme.typography.bodyLarge, color = spec.success, modifier = Modifier.testTag("cpa_done"))
                return@Column
            }
            Text(
                stringResource(R.string.cpa_concept_label, CpaRules.fa((session.conceptIndex + 1).toLong()), CpaRules.fa(concepts.size.toLong()), c.titleFa),
                style = MaterialTheme.typography.titleSmall,
                color = spec.textPrimary,
                modifier = Modifier.testTag("cpa_concept"),
            )
            when (session.stage) {
                CpaStage.CONCRETE -> {
                    Text(c.concrete.promptFa, style = MaterialTheme.typography.bodyLarge, color = spec.textPrimary, modifier = Modifier.testTag("cpa_prompt"))
                    InteractiveAbacusComposable(
                        state = abacus,
                        reduceMotion = reduceMotion,
                        compact = true,
                        interactive = true,
                        onToggleHeavenBead = { rod, on ->
                            (AbacusEngine.toggleHeavenBead(abacus, rod, on) as? BeadMoveResult.Success)?.let { abacus = it.newState }
                        },
                        onSetEarthBeads = { rod, n ->
                            (AbacusEngine.setEarthBeads(abacus, rod, n) as? BeadMoveResult.Success)?.let { abacus = it.newState }
                        },
                        modifier = Modifier.testTag("cpa_abacus"),
                    )
                    UcmasGradientButton(
                        text = stringResource(R.string.cpa_check),
                        onClick = {
                            if (session.submitConcrete(abacus)) abacus = AbacusState()
                            tick++
                        },
                        modifier = Modifier.fillMaxWidth().testTag("cpa_check"),
                        fontSizeSp = 15,
                    )
                }
                CpaStage.PICTORIAL -> {
                    CpaPictorialModel(c.pictorial, modifier = Modifier.fillMaxWidth().testTag("cpa_picture"))
                    Text(c.pictorial.questionFa, style = MaterialTheme.typography.bodyLarge, color = spec.textPrimary, modifier = Modifier.testTag("cpa_prompt"))
                    CpaOptions(c.pictorial.options) { v -> session.submitOption(v); tick++ }
                }
                CpaStage.ABSTRACT -> {
                    Text(
                        CpaRules.equationFa(c.abstractStage),
                        style = MaterialTheme.typography.headlineMedium,
                        color = spec.textPrimary,
                        modifier = Modifier.fillMaxWidth().testTag("cpa_equation"),
                        textAlign = TextAlign.Center,
                    )
                    Text(c.abstractStage.questionFa, style = MaterialTheme.typography.bodyLarge, color = spec.textPrimary, modifier = Modifier.testTag("cpa_prompt"))
                    CpaOptions(c.abstractStage.options) { v -> session.submitOption(v); tick++ }
                }
                CpaStage.DONE -> Unit
            }
            session.feedbackFa?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = spec.textSecondary, modifier = Modifier.testTag("cpa_feedback"))
            }
            session.helpFa?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = spec.textPrimary, modifier = Modifier.testTag("cpa_help"))
            }
            if (session.canSkip) {
                UcmasGhostButton(text = stringResource(R.string.cpa_skip), onClick = { session.skip(); tick++ }, modifier = Modifier.fillMaxWidth().testTag("cpa_skip"))
            }
        }
    }
}

@Composable
private fun CpaOptions(options: List<Long>, onPick: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        for (v in options) {
            UcmasGhostButton(
                text = CpaRules.fa(v),
                onClick = { onPick(v) },
                modifier = Modifier.weight(1f).testTag("cpa_option_$v"),
                fontSizeSp = 20,
            )
        }
    }
}

/** مدل‌های تصویری؛ توضیح TalkBack مدل را توصیف می‌کند ولی جواب را نمی‌گوید. */
@Composable
fun CpaPictorialModel(p: CpaPictorial, modifier: Modifier = Modifier) {
    val spec = LocalUcmasSpec.current
    val unit = 26.dp
    val describe = when (p.model) {
        "BEAD_VALUE" -> (if (p.a >= 5) "یک بلوک بزرگ پنج‌تایی و " else "") + "${CpaRules.fa(p.a % 5)} مربع کوچک یکی"
        "PLACE_VALUE" -> "${CpaRules.fa(p.a / 10)} میلهٔ ده‌تایی و ${CpaRules.fa(p.a % 10)} نقطهٔ یکی"
        "FIVE_FRIENDS" -> "نوار پنج خانه‌ای که ${CpaRules.fa(p.a)} خانه‌اش رنگی است"
        "TEN_FRIENDS" -> "قاب ده‌تایی که ${CpaRules.fa(p.a)} خانه‌اش پر است"
        "NUMBER_JUMP" -> "محور اعداد؛ پرش از ${CpaRules.fa(p.a)} به اندازهٔ ${CpaRules.fa(p.b)} ${if (p.op == "+") "به جلو" else "به عقب"}"
        else -> ""
    }
    SoftCard(modifier = modifier.semantics { contentDescription = describe }) {
        Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
            when (p.model) {
                "BEAD_VALUE" -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (p.a >= 5) {
                        Box(
                            modifier = Modifier.size(unit * 2).background(spec.heavenBeadActive, RoundedCornerShape(10.dp)).border(2.dp, spec.surfaceBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Text("۵", style = MaterialTheme.typography.headlineSmall, color = spec.textPrimary) }
                    }
                    repeat((p.a % 5).toInt()) { Box(Modifier.size(unit).background(spec.earthBeadActive, RoundedCornerShape(6.dp)).border(2.dp, spec.surfaceBorder, RoundedCornerShape(6.dp))) }
                }
                "PLACE_VALUE" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    repeat((p.a / 10).toInt()) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            repeat(10) { Box(Modifier.width(unit * 0.7f).height(9.dp).background(spec.primary)) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat((p.a % 10).toInt()) { Box(Modifier.size(14.dp).background(spec.secondary, RoundedCornerShape(7.dp))) }
                    }
                }
                "FIVE_FRIENDS" -> Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(5) { i ->
                        Box(Modifier.size(unit * 1.3f).background(if (i < p.a) spec.secondary else spec.surface).border(2.dp, spec.surfaceBorder))
                    }
                }
                "TEN_FRIENDS" -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (r in 0 until 2) Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (col in 0 until 5) {
                            val i = r * 5 + col
                            Box(Modifier.size(unit * 1.2f).background(if (i < p.a) spec.primary else spec.surface).border(2.dp, spec.surfaceBorder))
                        }
                    }
                }
                "NUMBER_JUMP" -> NumberJump(p)
            }
        }
    }
}

@Composable
private fun NumberJump(p: CpaPictorial) {
    val spec = LocalUcmasSpec.current
    val result = CpaRules.pictorialAnswer(p) ?: return
    val lo = minOf(p.a, result)
    val hi = maxOf(p.a, result)
    val count = (hi - lo).toInt()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.fillMaxWidth().height(70.dp)) {
            val step = size.width / (count + 2)
            val y = size.height * 0.8f
            drawLine(spec.textPrimary, Offset(0f, y), Offset(size.width, y), strokeWidth = 4f)
            for (i in 0..count) {
                val x = step * (i + 1)
                drawLine(spec.textPrimary, Offset(x, y - 10f), Offset(x, y + 10f), strokeWidth = 3f)
            }
            // پرش از نقطهٔ شروع تا مقصد (محور در RTL هم چپ‌به‌راست کمتر←بیشتر است)
            val start = step * ((p.a - lo).toInt() + 1)
            val end = step * ((result - lo).toInt() + 1)
            val left = minOf(start, end)
            drawArc(
                color = spec.secondary,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(left, y - (end - start).let { kotlin.math.abs(it) } / 2f),
                size = Size(kotlin.math.abs(end - start), kotlin.math.abs(end - start)),
                style = Stroke(width = 5f),
            )
            drawCircle(spec.primary, radius = 9f, center = Offset(start, y))
        }
        // فقط عدد شروع نوشته می‌شود؛ مقصد را کودک پیدا می‌کند
        Text("شروع: ${CpaRules.fa(p.a)}", style = MaterialTheme.typography.bodyMedium, color = spec.textPrimary)
    }
}
