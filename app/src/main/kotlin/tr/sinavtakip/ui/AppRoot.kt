package tr.sinavtakip.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.sinavtakip.core.ExamStatus
import tr.sinavtakip.core.QuestionTracker
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.FocusStore
import tr.sinavtakip.data.StudyStore
import java.time.LocalDate

private data class Tab(val label: String, val emoji: String, val color: Color)

/** Sekme sırası: 0 Takvim, 1 Denemeler, 2 Çalışmalarım (orta), 3 Puan, 4 Odak. */
private val TABS = listOf(
    Tab("Takvim", "📅", Brand.indigo),
    Tab("Denemeler", "📝", Brand.orange),
    Tab("Çalışmalarım", "🎯", Brand.violet),
    Tab("Puan", "🧮", Brand.pink),
    Tab("Odak", "⏳", Brand.teal),
)

const val TAB_STUDY = 2

/** Menünün içerikle çakışan yüksekliği (çubuk + alt boşluk). */
private val BAR_HEIGHT = 70.dp

@Composable
fun AppRoot(initialTab: Int = 0) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, TABS.lastIndex)) }
    // İçerik menünün arkasına kadar uzanır; menü üstte yüzer, arada boşluk kalmaz.
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Box(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = BAR_HEIGHT),
        ) {
            when (tab) {
                0 -> ExamListScreen(onMakeTarget = { tab = TAB_STUDY })
                1 -> MockScreen()
                2 -> GoalScreen(onOpenCalendar = { tab = 0 })
                3 -> ScoreScreen()
                else -> FocusScreen()
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            BottomBar(selected = tab, onSelect = { tab = it })
        }
    }
}

/**
 * Yüzen alt menü: renkli emoji sekmeler, açık başvuru rozeti, çalışan odak seansı için nabız
 * ve ortada günlük soru hedefini halka olarak gösteren büyük "Çalışmalarım" düğmesi.
 */
@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val openCount = remember {
        ExamRepository.catalog(context).exams.count { ExamStatus.isApplicationOpen(it, today) }
    }
    val study by StudyStore.flow(context).collectAsStateWithLifecycle()
    val focus by FocusStore.flow(context).collectAsStateWithLifecycle()
    val solved = study?.let { QuestionTracker.day(it.questions, today).solved } ?: 0
    val goal = study?.dailyQuestionGoal ?: 100
    val focusing = focus?.session != null

    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 30.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), clip = false),
        ) {
            Box {
                // İnce renkli üst şerit
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Brush.horizontalGradient(listOf(Brand.indigo, Brand.orange, Brand.violet, Brand.pink, Brand.teal))),
                )
                Row(
                    // Menü sistem gezinme çubuğunun arkasına kadar uzanır, altta boşluk kalmaz.
                    Modifier.navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp).height(58.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BarItem(TABS[0], selected == 0, badge = openCount.takeIf { it > 0 }?.toString(), modifier = Modifier.weight(1f)) { onSelect(0) }
                    BarItem(TABS[1], selected == 1, modifier = Modifier.weight(1f)) { onSelect(1) }
                    Spacer(Modifier.width(84.dp))
                    BarItem(TABS[3], selected == 3, modifier = Modifier.weight(1f)) { onSelect(3) }
                    BarItem(TABS[4], selected == 4, pulse = focusing, modifier = Modifier.weight(1f)) { onSelect(4) }
                }
            }
        }
        CenterButton(
            tab = TABS[TAB_STUDY],
            selected = selected == TAB_STUDY,
            progress = (solved.toFloat() / goal).coerceIn(0f, 1f),
            solved = solved,
            modifier = Modifier.align(Alignment.TopCenter),
        ) { onSelect(TAB_STUDY) }
    }
}

@Composable
private fun BarItem(
    tab: Tab,
    selected: Boolean,
    modifier: Modifier,
    badge: String? = null,
    pulse: Boolean = false,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (selected) tab.color.copy(alpha = 0.16f) else Color.Transparent, label = "bg")
    val scale by animateFloatAsState(if (selected) 1.18f else 1f, label = "scale")
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(width = 48.dp, height = 32.dp).clip(RoundedCornerShape(16.dp)).background(bg),
                contentAlignment = Alignment.Center,
            ) { Text(tab.emoji, fontSize = 18.sp, modifier = Modifier.scale(scale)) }
            if (badge != null) {
                Text(
                    badge,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(StatusColors.exam)
                        .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            if (pulse) PulseDot(Modifier.align(Alignment.TopEnd).offset(x = 2.dp), tab.color)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            tab.label,
            fontSize = 11.sp,
            maxLines = 1,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) tab.color else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(width = if (selected) 16.dp else 0.dp, height = 3.dp)
                .clip(CircleShape)
                .background(tab.color),
        )
    }
}

@Composable
private fun PulseDot(modifier: Modifier, color: Color) {
    val t = rememberInfiniteTransition(label = "pulse")
    val a by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    Box(modifier.size(9.dp).clip(CircleShape).background(color.copy(alpha = a)))
}

@Composable
private fun CenterButton(
    tab: Tab,
    selected: Boolean,
    progress: Float,
    solved: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(if (selected) 1.06f else 1f, label = "scale")
    val ringTrack = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(
        modifier
            .offset(y = (-26).dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(74.dp).scale(scale), contentAlignment = Alignment.Center) {
            // Günlük soru hedefi halkası
            Canvas(Modifier.fillMaxSize()) {
                val w = 5.dp.toPx()
                val arcSize = Size(size.width - w, size.height - w)
                drawArc(ringTrack, 0f, 360f, false, Offset(w / 2, w / 2), arcSize, style = Stroke(w))
                drawArc(
                    Brush.sweepGradient(listOf(Brand.orange, Brand.pink, Brand.violet, Brand.orange)),
                    -90f, 360f * progress, false, Offset(w / 2, w / 2), arcSize,
                    style = Stroke(w, cap = StrokeCap.Round),
                )
            }
            Box(
                Modifier
                    .size(58.dp)
                    .shadow(12.dp, CircleShape, spotColor = Brand.violet)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Brand.indigo, Brand.violet, Brand.pink))),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tab.emoji, fontSize = 22.sp)
                    if (solved > 0) {
                        Text("$solved", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, lineHeight = 10.sp)
                    }
                }
            }
        }
        Text(
            tab.label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            color = if (selected) tab.color else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
