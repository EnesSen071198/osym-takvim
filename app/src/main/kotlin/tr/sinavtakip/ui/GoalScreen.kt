package tr.sinavtakip.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.ExamStatus
import tr.sinavtakip.core.QuestionEntry
import tr.sinavtakip.core.QuestionTracker
import tr.sinavtakip.core.StudyStats
import tr.sinavtakip.core.Subjects
import tr.sinavtakip.core.category
import tr.sinavtakip.core.tr
import tr.sinavtakip.core.monthAbbr
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import tr.sinavtakip.data.StudyState
import tr.sinavtakip.data.StudyStore
import tr.sinavtakip.work.CountdownNotification
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

private val TR_LOCALE = Locale.forLanguageTag("tr-TR")

private enum class GoalTab(val label: String) { TODAY("Bugün"), STATS("Analiz"), TIMER("Sayaç"), WIDGETS("Widget") }

@Composable
fun GoalScreen(onOpenCalendar: () -> Unit) {
    val context = LocalContext.current
    val state by StudyStore.flow(context).collectAsStateWithLifecycle()
    val s = state ?: StudyState()
    val today = remember { LocalDate.now() }
    val exams = remember { ExamRepository.catalog(context).exams }
    val target = exams.firstOrNull { it.id == s.targetId }
    val subjects = remember(target?.id) { Subjects.forCategory(target?.category) }
    var picking by remember { mutableStateOf(false) }
    val widgetHost = rememberWidgetHost()
    var tabName by rememberSaveable { mutableStateOf(GoalTab.TODAY.name) }
    val tab = GoalTab.valueOf(tabName)

    // Kilit ekranı bildirimi hedefle birlikte güncel kalsın.
    LaunchedEffect(s.targetId, s.lockScreen) { CountdownNotification.refresh(context) }

    val examDate = target?.let { t -> t.examDates.firstOrNull { !it.isBefore(today) } ?: t.lastExamDate }
    val daysLeft = examDate?.let { ChronoUnit.DAYS.between(today, it).coerceAtLeast(0) }
    val todaySum = QuestionTracker.day(s.questions, today)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Hero(
                target = target,
                examDate = examDate,
                daysLeft = daysLeft,
                solvedToday = todaySum.solved,
                goal = s.dailyQuestionGoal,
                streak = QuestionTracker.streak(s.questions, today),
                minutesToday = s.log[today] ?: 0,
                onChange = { picking = true },
            )
        }
        item {
            Row(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(4.dp),
            ) {
                GoalTab.entries.forEach { t ->
                    val on = t == tab
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (on) MaterialTheme.colorScheme.surface else Color.Transparent)
                            .clickable { tabName = t.name }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            t.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        when (tab) {
            GoalTab.TODAY -> {
                item { CoachCard(QuestionTracker.coach(s.questions, subjects, today, s.dailyQuestionGoal, daysLeft)) }
                item { AddQuestionsCard(subjects) }
                item { TodayEntries(s.questions.filter { it.date == today }) }
                item { DailyGoalCard(s.dailyQuestionGoal, todaySum.solved) }
            }
            GoalTab.STATS -> {
                item { WeekQuestionsChart(s.questions, today) }
                item { SubjectStatsCard(s.questions, subjects, today) }
                item { HistoryCard(s.questions) }
            }
            GoalTab.TIMER -> {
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
            }
            GoalTab.WIDGETS -> widgetItems(widgetHost)
        }
    }

    if (picking) {
        ExamPickerDialog(
            title = "Hedef sınavın",
            exams = exams.filterNot { ExamStatus.isPast(it, today) },
            favorites = Favorites.ids(context),
            single = true,
            onDismiss = { picking = false },
            onConfirm = { ids ->
                StudyStore.setTarget(context, ids.first())
                picking = false
            },
        )
    }
}

// ---------------------------------------------------------------------------
// Üst kısım
// ---------------------------------------------------------------------------

@Composable
private fun Hero(
    target: Exam?,
    examDate: LocalDate?,
    daysLeft: Long?,
    solvedToday: Int,
    goal: Int,
    streak: Int,
    minutesToday: Int,
    onChange: () -> Unit,
) {
    val accent = target?.category?.color() ?: Brand.indigo
    ScreenHeader(
        title = "Çalışmalarım",
        subtitle = target?.name ?: "Hazırlandığın sınavı seç, koçun ona göre plan yapsın.",
        colors = listOf(accent, Brand.violet),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { (solvedToday.toFloat() / goal).coerceIn(0f, 1f) },
                    modifier = Modifier.size(96.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    strokeWidth = 8.dp,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$solvedToday", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black, lineHeight = 26.sp)
                    Text("/ $goal soru", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                if (daysLeft != null && examDate != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$daysLeft", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Black, lineHeight = 40.sp)
                        Text(" gün kaldı", color = Color.White, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Text(examDate.tr(), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassChip("🔥 $streak gün")
                    GlassChip("⏱ ${StudyStats.formatMinutes(minutesToday)}")
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            if (target == null) "＋ Hedef sınav seç" else "Hedefi değiştir",
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.2f))
                .clickable(onClick = onChange)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun GlassChip(text: String) {
    Text(
        text,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) { Column(Modifier.padding(18.dp)) { content() } }
}

@Composable
private fun CardTitle(text: String, trailing: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Spacer(Modifier.height(10.dp))
}

// ---------------------------------------------------------------------------
// Bugün
// ---------------------------------------------------------------------------

@Composable
private fun CoachCard(tips: List<tr.sinavtakip.core.CoachTip>) {
    Card {
        CardTitle("🧑‍🏫 Koçun diyor ki")
        tips.forEachIndexed { i, tip ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Row {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) { Text(tip.emoji, fontSize = 18.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tip.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(tip.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AddQuestionsCard(subjects: List<String>) {
    val context = LocalContext.current
    var subject by rememberSaveable(subjects) { mutableStateOf(subjects.first()) }
    var correct by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf("") }
    var blank by rememberSaveable { mutableStateOf("") }
    val c = correct.toIntOrNull() ?: 0
    val w = wrong.toIntOrNull() ?: 0
    val b = blank.toIntOrNull() ?: 0

    Card {
        CardTitle("✍️ Soru ekle", "${c + w + b} soru")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(subjects) { name ->
                val on = name == subject
                Text(
                    name,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (on) Brand.indigo else MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable { subject = name }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    color = if (on) Color.White else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallNumber("Doğru", correct, { correct = it }, Modifier.weight(1f))
            SmallNumber("Yanlış", wrong, { wrong = it }, Modifier.weight(1f))
            SmallNumber("Boş", blank, { blank = it }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                StudyStore.addQuestions(context, subject, c, w, b)
                correct = ""; wrong = ""; blank = ""
            },
            enabled = c + w + b > 0,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.indigo),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text("$subject için kaydet") }
    }
}

@Composable
private fun SmallNumber(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(3)) },
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun TodayEntries(entries: List<QuestionEntry>) {
    if (entries.isEmpty()) return
    val context = LocalContext.current
    Card {
        CardTitle("📋 Bugün çözdüklerin", "${entries.sumOf { it.solved }} soru")
        entries.forEachIndexed { i, e ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.subject, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (e.marked == 0) "${e.quick} soru · widget'tan hızlı kayıt"
                        else "${e.correct} D · ${e.wrong} Y · ${e.blank} B" + (if (e.quick > 0) " · +${e.quick}" else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AccuracyPill(if (e.marked == 0) null else e.correct.toDouble() / e.marked)
                Spacer(Modifier.width(8.dp))
                Text(
                    "✕",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { StudyStore.removeQuestions(context, e) }
                        .padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun AccuracyPill(accuracy: Double?) {
    val pct = accuracy?.let { (it * 100).roundToInt() }
    val color = when {
        pct == null -> MaterialTheme.colorScheme.onSurfaceVariant
        pct >= 75 -> StatusColors.open
        pct >= 50 -> StatusColors.star
        else -> StatusColors.exam
    }
    Text(
        if (pct == null) "—" else "%$pct",
        color = color,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun DailyGoalCard(goal: Int, solved: Int) {
    val context = LocalContext.current
    Card {
        CardTitle("🎯 Günlük soru hedefi", "$solved / $goal")
        LinearProgressIndicator(
            progress = { (solved.toFloat() / goal).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
            color = Brand.indigo,
            trackColor = Brand.indigo.copy(alpha = 0.12f),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StepButton("−10") { StudyStore.setDailyQuestionGoal(context, goal - 10) }
            Text("$goal soru", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            StepButton("+10") { StudyStore.setDailyQuestionGoal(context, goal + 10) }
        }
    }
}

@Composable
private fun StepButton(text: String, onClick: () -> Unit) {
    Text(
        text,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

// ---------------------------------------------------------------------------
// Analiz
// ---------------------------------------------------------------------------

@Composable
private fun WeekQuestionsChart(entries: List<QuestionEntry>, today: LocalDate) {
    val days = QuestionTracker.lastDays(entries, today, 7)
    val max = (days.maxOfOrNull { it.solved } ?: 0).coerceAtLeast(20)
    Card {
        CardTitle("📊 Son 7 gün", "${days.sumOf { it.solved }} soru")
        Row(
            Modifier.fillMaxWidth().height(130.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { d ->
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (d.solved > 0) Text("${d.solved}", style = MaterialTheme.typography.labelSmall)
                    Box(
                        Modifier
                            .width(22.dp)
                            .height((90f * d.solved / max).coerceAtLeast(4f).dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (d.date == today) Brand.indigo else Brand.indigo.copy(alpha = 0.4f)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, TR_LOCALE), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun SubjectStatsCard(entries: List<QuestionEntry>, subjects: List<String>, today: LocalDate) {
    var allTime by rememberSaveable { mutableStateOf(false) }
    val stats = QuestionTracker.bySubject(entries, subjects, since = if (allTime) null else today.minusDays(6))
    val max = (stats.maxOfOrNull { it.solved } ?: 0).coerceAtLeast(1)
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📚 Ders ders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(
                if (allTime) "Tümü" else "Son 7 gün",
                style = MaterialTheme.typography.labelLarge,
                color = Brand.indigo,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { allTime = !allTime }.padding(8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        stats.forEachIndexed { i, st ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(st.subject, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text("${st.solved} soru", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                AccuracyPill(st.accuracy)
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(st.solved.toFloat() / max)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brand.violet),
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(entries: List<QuestionEntry>) {
    val history = QuestionTracker.history(entries).take(30)
    Card {
        CardTitle("🗓️ Gün gün")
        if (history.isEmpty()) {
            Text(
                "Henüz kayıt yok. \"Bugün\" sekmesinden çözdüğün soruları ekledikçe burada gün gün görünür.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        history.forEachIndexed { i, d ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.width(52.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("${d.date.dayOfMonth}", fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text(d.date.monthAbbr(), style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${d.solved} soru · ${d.correct} doğru", style = MaterialTheme.typography.titleSmall)
                    Text(
                        d.subjects.entries.joinToString(" · ") { "${it.key} ${it.value}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
                AccuracyPill(d.accuracy)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sayaç
// ---------------------------------------------------------------------------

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

    Card {
        CardTitle("⏱ Çalışma sayacı", "Bugün ${StudyStats.formatMinutes(todayMinutes)}")
        Text(
            "%02d:%02d:%02d".format(elapsed / 3600, (elapsed % 3600) / 60, elapsed % 60),
            fontSize = 48.sp,
            fontWeight = FontWeight.Black,
            color = if (running) Brand.indigo else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { if (running) StudyStore.stop(context) else StudyStore.start(context) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (running) StatusColors.urgent else Brand.indigo),
        ) { Text(if (running) "Durdur ve kaydet" else "Çalışmaya başla", fontSize = 16.sp) }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 60).forEach { m ->
                Box(Modifier.weight(1f)) { StepButton("+$m dk") { StudyStore.addMinutes(context, m) } }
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

    Card {
        CardTitle("📈 Bu hafta", "${StudyStats.formatMinutes(week)} / ${StudyStats.formatMinutes(goal)}")
        LinearProgressIndicator(
            progress = { (week.toFloat() / goal).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
            color = Brand.violet,
            trackColor = Brand.violet.copy(alpha = 0.12f),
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
                            .background(if (day == today) Brand.violet else Brand.violet.copy(alpha = 0.4f)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, TR_LOCALE), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Haftalık hedef", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            StepButton("−1 sa") { StudyStore.setWeeklyGoal(context, goal - 60) }
            StepButton("+1 sa") { StudyStore.setWeeklyGoal(context, goal + 60) }
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
