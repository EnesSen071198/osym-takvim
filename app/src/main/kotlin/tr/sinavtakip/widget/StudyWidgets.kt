package tr.sinavtakip.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import tr.sinavtakip.MainActivity
import tr.sinavtakip.core.QuestionTracker
import tr.sinavtakip.core.StudyStats
import tr.sinavtakip.core.Subjects
import tr.sinavtakip.core.category
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.StudyStore
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

// ---------------------------------------------------------------------------
// Çalışma Odam widget'ları: soru hedefi, hızlı soru ekleme, sayaç, haftalık ilerleme
// ---------------------------------------------------------------------------

private val INDIGO = ColorProvider(Color(0xFF4F46E5))
private val VIOLET = ColorProvider(Color(0xFF7C3AED))
private val WHITE = ColorProvider(Color.White)
private val WHITE_SOFT = ColorProvider(Color(0xCCFFFFFF))
private val WHITE_GLASS = ColorProvider(Color(0x33FFFFFF))
private val TR = Locale.forLanguageTag("tr-TR")

private val STUDY_SMALL = DpSize(110.dp, 110.dp)
private val STUDY_WIDE = DpSize(250.dp, 110.dp)

/** Uygulamayı Hedef sekmesinde açar. */
private fun openGoal(context: Context) = actionStartActivity(
    Intent(context, MainActivity::class.java)
        .putExtra(MainActivity.EXTRA_TAB, 2)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
)

private fun subjectsFor(context: Context): List<String> {
    val target = StudyStore.current(context).targetId
    val exam = ExamRepository.catalog(context).exams.firstOrNull { it.id == target }
    return Subjects.forCategory(exam?.category)
}

@Composable
private fun GradientBox(context: Context, color: ColorProvider, content: @Composable () -> Unit) {
    Box(
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(color)
            .padding(12.dp)
            .clickable(openGoal(context)),
    ) { content() }
}

@Composable
private fun WhiteText(text: String, size: Int, bold: Boolean = false, soft: Boolean = false, maxLines: Int = 1) {
    Text(
        text,
        maxLines = maxLines,
        style = TextStyle(
            color = if (soft) WHITE_SOFT else WHITE,
            fontSize = size.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        ),
    )
}

// ---------------------------------------------------------------------------
// 1) Bugünkü soru hedefi
// ---------------------------------------------------------------------------

class DailyGoalWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(STUDY_SMALL, STUDY_WIDE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            currentState(WidgetData.VERSION)
            val s = StudyStore.current(context)
            val today = LocalDate.now()
            val solved = QuestionTracker.day(s.questions, today).solved
            val goal = s.dailyQuestionGoal
            val streak = QuestionTracker.streak(s.questions, today)
            val wide = LocalSize.current.width >= 200.dp
            val tip = if (wide) {
                val target = ExamRepository.catalog(context).exams.firstOrNull { it.id == s.targetId }
                val daysLeft = target?.examDates?.firstOrNull { !it.isBefore(today) }
                    ?.let { java.time.temporal.ChronoUnit.DAYS.between(today, it) }
                QuestionTracker.coach(s.questions, subjectsFor(context), today, goal, daysLeft).firstOrNull()
            } else {
                null
            }
            GlanceTheme {
                GradientBox(context, INDIGO) {
                    Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Column(GlanceModifier.defaultWeight()) {
                            WhiteText("🎯 Bugün", 12, soft = true)
                            Row(verticalAlignment = Alignment.Bottom) {
                                WhiteText("$solved", 34, bold = true)
                                WhiteText(" / $goal", 13, soft = true)
                            }
                            LinearProgressIndicator(
                                progress = (solved.toFloat() / goal).coerceIn(0f, 1f),
                                modifier = GlanceModifier.fillMaxWidth().height(8.dp),
                                color = WHITE,
                                backgroundColor = WHITE_GLASS,
                            )
                            Spacer(GlanceModifier.height(6.dp))
                            WhiteText(if (streak > 0) "🔥 $streak gün seri" else "Seriye bugün başla", 11, soft = true)
                        }
                        if (tip != null) {
                            Spacer(GlanceModifier.width(12.dp))
                            Column(
                                GlanceModifier.defaultWeight().cornerRadius(16.dp).background(WHITE_GLASS).padding(10.dp),
                            ) {
                                WhiteText("${tip.emoji} ${tip.title}", 12, bold = true, maxLines = 2)
                                WhiteText(tip.text, 10, soft = true, maxLines = 3)
                            }
                        }
                    }
                }
            }
        }
    }
}

class DailyGoalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyGoalWidget()
}

// ---------------------------------------------------------------------------
// 2) Hızlı soru ekleme
// ---------------------------------------------------------------------------

internal val SUBJECT_KEY = stringPreferencesKey("ders")
private val AMOUNT = ActionParameters.Key<Int>("adet")
private val STEP = ActionParameters.Key<Int>("adim")

class QuickAddWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            currentState(WidgetData.VERSION)
            val subjects = subjectsFor(context)
            val subject = currentState(SUBJECT_KEY)?.takeIf { it in subjects } ?: subjects.first()
            val s = StudyStore.current(context)
            val today = QuestionTracker.day(s.questions, LocalDate.now())
            GlanceTheme {
                Column(
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                        .background(GlanceTheme.colors.widgetBackground)
                        .padding(12.dp),
                ) {
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "✍️ Hızlı soru",
                            modifier = GlanceModifier.defaultWeight().clickable(openGoal(context)),
                            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                        )
                        Text(
                            "Bugün ${today.solved}",
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                        )
                    }
                    Spacer(GlanceModifier.height(8.dp))
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Pill("◀", GlanceTheme.colors.secondaryContainer, GlanceTheme.colors.onSecondaryContainer,
                            actionRunCallback<CycleSubjectAction>(actionParametersOf(STEP to -1)))
                        Text(
                            "$subject · ${today.subjects[subject] ?: 0}",
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight(),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                            ),
                        )
                        Pill("▶", GlanceTheme.colors.secondaryContainer, GlanceTheme.colors.onSecondaryContainer,
                            actionRunCallback<CycleSubjectAction>(actionParametersOf(STEP to 1)))
                    }
                    Spacer(GlanceModifier.height(8.dp))
                    Row(GlanceModifier.fillMaxWidth()) {
                        listOf(5, 10, 20, 40).forEachIndexed { i, n ->
                            if (i > 0) Spacer(GlanceModifier.width(6.dp))
                            Box(
                                GlanceModifier
                                    .defaultWeight()
                                    .cornerRadius(14.dp)
                                    .background(INDIGO)
                                    .padding(vertical = 10.dp)
                                    .clickable(actionRunCallback<AddQuickAction>(actionParametersOf(AMOUNT to n))),
                                contentAlignment = Alignment.Center,
                            ) { WhiteText("+$n", 14, bold = true) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Pill(text: String, bg: ColorProvider, fg: ColorProvider, action: androidx.glance.action.Action) {
    Box(
        GlanceModifier.cornerRadius(14.dp).background(bg).padding(horizontal = 12.dp, vertical = 8.dp).clickable(action),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = TextStyle(color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)) }
}

class CycleSubjectAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val step = parameters[STEP] ?: 1
        val subjects = subjectsFor(context)
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[SUBJECT_KEY]?.let { subjects.indexOf(it) }?.takeIf { it >= 0 } ?: 0
            prefs[SUBJECT_KEY] = subjects[(current + step + subjects.size) % subjects.size]
        }
        QuickAddWidget().update(context, glanceId)
    }
}

class AddQuickAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val n = parameters[AMOUNT] ?: return
        val subjects = subjectsFor(context)
        var subject = subjects.first()
        updateAppWidgetState(context, glanceId) { prefs ->
            subject = prefs[SUBJECT_KEY]?.takeIf { it in subjects } ?: subjects.first()
        }
        // StudyStore değişince tüm Çalışma Odam widget'ları yenilenir.
        StudyStore.addQuick(context, subject, n)
        refreshStudyWidgets(context)
    }
}

class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()
}

// ---------------------------------------------------------------------------
// 3) Çalışma sayacı
// ---------------------------------------------------------------------------

class TimerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            currentState(WidgetData.VERSION)
            val s = StudyStore.current(context)
            val running = s.runningSince
            val todayMin = s.log[LocalDate.now()] ?: 0
            val since = running?.let {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm"))
            }
            GlanceTheme {
                GradientBox(context, if (running != null) ColorProvider(Color(0xFFEA580C)) else VIOLET) {
                    Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        WhiteText("⏱ Çalışma", 12, soft = true)
                        WhiteText(if (since != null) "$since'ten beri" else StudyStats.formatMinutes(todayMin), 20, bold = true)
                        WhiteText(if (since != null) "Bugün ${StudyStats.formatMinutes(todayMin)} kayıtlı" else "bugün", 11, soft = true)
                        Spacer(GlanceModifier.height(8.dp))
                        Box(
                            GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(14.dp)
                                .background(WHITE)
                                .padding(vertical = 8.dp)
                                .clickable(actionRunCallback<ToggleTimerAction>()),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (running != null) "■ Durdur" else "▶ Başla",
                                style = TextStyle(
                                    color = if (running != null) ColorProvider(Color(0xFFEA580C)) else VIOLET,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

class ToggleTimerAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        if (StudyStore.current(context).runningSince != null) StudyStore.stop(context) else StudyStore.start(context)
        refreshStudyWidgets(context)
    }
}

class TimerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TimerWidget()
}

// ---------------------------------------------------------------------------
// 4) Haftalık ilerleme
// ---------------------------------------------------------------------------

class WeeklyWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            currentState(WidgetData.VERSION)
            val s = StudyStore.current(context)
            val today = LocalDate.now()
            val days = QuestionTracker.lastDays(s.questions, today, 7)
            val max = (days.maxOfOrNull { it.solved } ?: 0).coerceAtLeast(20)
            val barMax = (LocalSize.current.height.value - 70f).coerceIn(24f, 120f)
            GlanceTheme {
                Column(
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                        .background(GlanceTheme.colors.widgetBackground)
                        .padding(12.dp)
                        .clickable(openGoal(context)),
                ) {
                    Row(GlanceModifier.fillMaxWidth()) {
                        Text(
                            "📊 Son 7 gün",
                            modifier = GlanceModifier.defaultWeight(),
                            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                        )
                        Text(
                            "${days.sumOf { it.solved }} soru",
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                        )
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.Bottom) {
                        days.forEach { d ->
                            Column(
                                GlanceModifier.defaultWeight().fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                if (d.solved > 0) {
                                    Text("${d.solved}", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 9.sp))
                                }
                                Box(
                                    GlanceModifier
                                        .width(14.dp)
                                        .height((barMax * d.solved / max).coerceAtLeast(3f).dp)
                                        .cornerRadius(6.dp)
                                        .background(if (d.date == today) INDIGO else ColorProvider(Color(0x804F46E5))),
                                ) {}
                                Text(
                                    d.date.dayOfWeek.getDisplayName(JTextStyle.NARROW, TR),
                                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class WeeklyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeeklyWidget()
}
