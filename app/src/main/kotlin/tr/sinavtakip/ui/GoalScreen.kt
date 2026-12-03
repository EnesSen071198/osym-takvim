package tr.sinavtakip.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.ExamStatus
import tr.sinavtakip.core.StudyStats
import tr.sinavtakip.core.tr
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import tr.sinavtakip.data.StudyState
import tr.sinavtakip.data.StudyStore
import tr.sinavtakip.work.CountdownNotification
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalScreen(onOpenCalendar: () -> Unit) {
    val context = LocalContext.current
    val state by StudyStore.flow(context).collectAsStateWithLifecycle()
    val s = state ?: StudyState()
    val today = remember { LocalDate.now() }
    val exams = remember { ExamRepository.catalog(context).exams }
    val target = exams.firstOrNull { it.id == s.targetId }
    var picking by remember { mutableStateOf(false) }

    // Kilit ekranı bildirimi hedefle birlikte güncel kalsın.
    LaunchedEffect(s.targetId, s.lockScreen) { CountdownNotification.refresh(context) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Hedef sınavım") }) },
        contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
    ) { padding ->
        if (target == null || picking) {
            TargetPicker(
                exams = exams.filterNot { ExamStatus.isPast(it, today) },
                favorites = Favorites.ids(context),
                modifier = Modifier.padding(padding),
                onPick = {
                    StudyStore.setTarget(context, it.id)
                    picking = false
                },
                onCancel = if (target != null) ({ picking = false }) else null,
            )
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { TargetHero(target, today, onChange = { picking = true }) }
            item { TimerCard(s) }
            item { WeekCard(s, today) }
            item {
                SettingRow(
                    title = "Kilit ekranında kalan günü göster",
                    subtitle = "Bildirim panelinde sessiz, sabit bir bildirim olarak durur",
                    checked = s.lockScreen,
                    onChange = { StudyStore.setLockScreen(context, it) },
                )
            }
            item {
                TextButton(onClick = onOpenCalendar) { Text("Takvime dön") }
            }
        }
    }
}

@Composable
private fun TargetHero(exam: Exam, today: LocalDate, onChange: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val examDate = exam.examDates.firstOrNull { !it.isBefore(today) } ?: exam.lastExamDate
    val days = ChronoUnit.DAYS.between(today, examDate).coerceAtLeast(0)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(colors.primary, colors.tertiary)))
            .padding(20.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "HEDEF",
                    color = colors.onPrimary.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Değiştir",
                    color = colors.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onChange).padding(8.dp),
                )
            }
            Text(exam.name, color = colors.onPrimary, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(days.toString(), color = colors.onPrimary, fontSize = 56.sp, fontWeight = FontWeight.Black, lineHeight = 56.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "gün kaldı\n${examDate.tr()}",
                    color = colors.onPrimary.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun TimerCard(s: StudyState) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val running = s.runningSince != null
    LaunchedEffect(running) {
        while (running) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val elapsed = if (running) ((now - s.runningSince!!) / 1000).coerceAtLeast(0) else 0L
    val todayMinutes = s.log[LocalDate.now()] ?: 0

    ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Çalışma sayacı", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text(
                "%02d:%02d:%02d".format(elapsed / 3600, (elapsed % 3600) / 60, elapsed % 60),
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Bugün: ${StudyStats.formatMinutes(todayMinutes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { if (running) StudyStore.stop(context) else StudyStore.start(context) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = if (running) ButtonDefaults.buttonColors(containerColor = StatusColors.urgent) else ButtonDefaults.buttonColors(),
            ) { Text(if (running) "Durdur ve kaydet" else "Çalışmaya başla", fontSize = 16.sp) }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60).forEach { m ->
                    OutlinedButton(onClick = { StudyStore.addMinutes(context, m) }) { Text("+$m dk") }
                }
            }
        }
    }
}

@Composable
private fun WeekCard(s: StudyState, today: LocalDate) {
    val context = LocalContext.current
    val week = StudyStats.weekMinutes(s.log, today)
    val goal = s.weeklyGoalMinutes
    val days = StudyStats.lastSevenDays(s.log, today)
    val maxMin = (days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(60)
    val streak = StudyStats.streak(s.log, today)

    ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bu hafta", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (streak > 0) {
                    Text(
                        "🔥 $streak gün seri",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusColors.urgent,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${StudyStats.formatMinutes(week)} / ${StudyStats.formatMinutes(goal)}",
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (week.toFloat() / goal).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
            )
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().height(90.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                days.forEach { (day, minutes) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            Modifier
                                .width(18.dp)
                                .height((60f * minutes / maxMin).coerceAtLeast(3f).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (day == today) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("tr-TR")),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Haftalık hedef", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { StudyStore.setWeeklyGoal(context, goal - 60) }) { Text("−1 sa") }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = { StudyStore.setWeeklyGoal(context, goal + 60) }) { Text("+1 sa") }
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun TargetPicker(
    exams: List<Exam>,
    favorites: Set<String>,
    modifier: Modifier,
    onPick: (Exam) -> Unit,
    onCancel: (() -> Unit)?,
) {
    val sorted = exams.sortedWith(compareBy({ it.id !in favorites }, { it.firstExamDate }))
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                "Hangi sınava hazırlanıyorsun? Seçtiğin sınav için geri sayım, çalışma sayacı ve haftalık ilerleme tutulur.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onCancel != null) TextButton(onClick = onCancel) { Text("Vazgeç") }
        }
        items(sorted, key = { it.id }) { exam ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().clickable { onPick(exam) },
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text((if (exam.id in favorites) "★ " else "") + exam.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Sınav: ${exam.firstExamDate.tr()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
