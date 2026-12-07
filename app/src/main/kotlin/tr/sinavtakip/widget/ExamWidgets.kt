package tr.sinavtakip.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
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
import tr.sinavtakip.core.ApplicationAlarm
import tr.sinavtakip.core.ApplicationAlert
import tr.sinavtakip.core.DayMark
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.MonthCalendar
import tr.sinavtakip.core.category
import tr.sinavtakip.core.monthYear
import tr.sinavtakip.core.trShort
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import tr.sinavtakip.data.WidgetSelections
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private val RED = Color(0xFFDC2626)
private val GREEN = Color(0xFF16A34A)
private val BLUE = Color(0xFF2563EB)
private val GREY = Color(0xFF6B7280)

private fun shortName(exam: Exam) = exam.name.replace(Regex("^\\d{4}-"), "")

/** ★ takip edilenler; hiç yoksa tüm sınavlar. */
private fun trackedOrAll(context: Context): List<Exam> {
    val exams = ExamRepository.catalog(context).exams
    val fav = Favorites.ids(context)
    return exams.filter { it.id in fav }.ifEmpty { exams }
}

// ---------------------------------------------------------------------------
// 5) Çoklu geri sayım: 3 sınava kadar yan yana
// ---------------------------------------------------------------------------

class MultiCountdownWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            currentState(WidgetData.VERSION)
            val today = LocalDate.now()
            val selected = WidgetSelections.get(context, appWidgetId)
            val pool = ExamRepository.catalog(context).exams.let { all ->
                if (selected != null) all.filter { it.id in selected }.ifEmpty { trackedOrAll(context) } else trackedOrAll(context)
            }
            val items = pool
                .mapNotNull { e -> e.examDates.firstOrNull { !it.isBefore(today) }?.let { e to it } }
                .sortedBy { it.second }
                .take(if (LocalSize.current.width < 220.dp) 2 else 3)
            GlanceTheme {
                Row(
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                        .background(GlanceTheme.colors.widgetBackground)
                        .padding(8.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (items.isEmpty()) EmptyText("Yaklaşan sınav yok")
                    items.forEachIndexed { i, (exam, date) ->
                        if (i > 0) Spacer(GlanceModifier.width(6.dp))
                        val days = ChronoUnit.DAYS.between(today, date)
                        Column(
                            GlanceModifier
                                .defaultWeight()
                                .fillMaxHeight()
                                .cornerRadius(18.dp)
                                .background(ColorProvider(Color(exam.category.colorHex)))
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${exam.category.emoji} ${shortName(exam)}",
                                maxLines = 1,
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, textAlign = TextAlign.Center),
                            )
                            Text(
                                if (days == 0L) "BUGÜN" else "$days",
                                style = TextStyle(
                                    color = ColorProvider(Color.White),
                                    fontSize = if (days == 0L) 18.sp else 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                            Text(
                                if (days == 0L) "Başarılar!" else "gün · ${date.trShort()}",
                                maxLines = 1,
                                style = TextStyle(color = ColorProvider(Color(0xDDFFFFFF)), fontSize = 10.sp, textAlign = TextAlign.Center),
                            )
                        }
                    }
                }
            }
        }
    }
}

class MultiCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MultiCountdownWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        WidgetSelections.remove(context, appWidgetIds)
    }
}

// ---------------------------------------------------------------------------
// 6) Başvuru alarmı: takip edilen sınavların başvuru durumu
// ---------------------------------------------------------------------------

class AlarmWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            currentState(WidgetData.VERSION)
            val today = LocalDate.now()
            val rows = ((LocalSize.current.height.value - 40f) / 44f).toInt().coerceIn(1, 5)
            val alerts = ApplicationAlarm.sorted(trackedOrAll(context), today)
                .filter { it.level != ApplicationAlert.Level.NONE }
                .take(rows)
            val urgent = alerts.any { it.level == ApplicationAlert.Level.URGENT }
            GlanceTheme {
                Column(
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                        .background(if (urgent) ColorProvider(Color(0xFFFEE2E2)) else GlanceTheme.colors.widgetBackground)
                        .padding(12.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                ) {
                    Text(
                        if (urgent) "🚨 Başvuru alarmı" else "🔔 Başvurular",
                        style = TextStyle(
                            color = if (urgent) ColorProvider(RED) else GlanceTheme.colors.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        ),
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    if (alerts.isEmpty()) EmptyText("Takip ettiğin sınavlarda yakın başvuru yok")
                    alerts.forEach { a ->
                        val color = when (a.level) {
                            ApplicationAlert.Level.URGENT -> RED
                            ApplicationAlert.Level.OPEN -> GREEN
                            else -> GREY
                        }
                        Row(
                            GlanceModifier.fillMaxWidth().padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(GlanceModifier.width(6.dp).height(30.dp).cornerRadius(3.dp).background(ColorProvider(color))) {}
                            Spacer(GlanceModifier.width(8.dp))
                            Column(GlanceModifier.defaultWeight()) {
                                Text(
                                    shortName(a.exam),
                                    maxLines = 1,
                                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 13.sp),
                                )
                                Text(a.text, maxLines = 1, style = TextStyle(color = ColorProvider(color), fontSize = 11.sp))
                            }
                        }
                    }
                }
            }
        }
    }
}

class AlarmWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmWidget()
}

// ---------------------------------------------------------------------------
// 7) Aylık takvim
// ---------------------------------------------------------------------------

private val MONTH_OFFSET = intPreferencesKey("ay")
private val SHIFT = ActionParameters.Key<Int>("kaydir")
private val WEEK_DAYS = listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")

class CalendarWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            currentState(WidgetData.VERSION)
            val today = LocalDate.now()
            val month = YearMonth.from(today).plusMonths((currentState(MONTH_OFFSET) ?: 0).toLong())
            val marks = MonthCalendar.marks(trackedOrAll(context), month)
            val grid = MonthCalendar.grid(month)
            val cellH = ((LocalSize.current.height.value - 64f) / grid.size).coerceIn(14f, 40f)
            GlanceTheme {
                Column(
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                        .background(GlanceTheme.colors.widgetBackground)
                        .padding(10.dp),
                ) {
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        NavText("◀", actionRunCallback<ShiftMonthAction>(actionParametersOf(SHIFT to -1)))
                        Text(
                            month.atDay(1).monthYear(),
                            modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity<MainActivity>()),
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                            ),
                        )
                        NavText("▶", actionRunCallback<ShiftMonthAction>(actionParametersOf(SHIFT to 1)))
                    }
                    Row(GlanceModifier.fillMaxWidth()) {
                        WEEK_DAYS.forEach {
                            Text(
                                it,
                                modifier = GlanceModifier.defaultWeight(),
                                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp, textAlign = TextAlign.Center),
                            )
                        }
                    }
                    grid.forEach { week ->
                        Row(GlanceModifier.fillMaxWidth()) {
                            week.forEach { day ->
                                val m = day?.let { marks[it] }.orEmpty()
                                val bg = when {
                                    day == today -> GlanceTheme.colors.primary
                                    DayMark.EXAM in m -> ColorProvider(RED)
                                    DayMark.RESULT in m -> ColorProvider(BLUE)
                                    DayMark.APPLICATION in m -> ColorProvider(Color(0x5516A34A))
                                    else -> ColorProvider(Color.Transparent)
                                }
                                val fg = when {
                                    day == today -> GlanceTheme.colors.onPrimary
                                    DayMark.EXAM in m || DayMark.RESULT in m -> ColorProvider(Color.White)
                                    else -> GlanceTheme.colors.onSurface
                                }
                                Box(
                                    GlanceModifier.defaultWeight().height(cellH.dp).padding(1.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        GlanceModifier.fillMaxSize().cornerRadius(10.dp).background(bg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            day?.dayOfMonth?.toString().orEmpty(),
                                            style = TextStyle(color = fg, fontSize = 11.sp, textAlign = TextAlign.Center),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun NavText(text: String, action: androidx.glance.action.Action) {
    Text(
        text,
        modifier = GlanceModifier.padding(horizontal = 10.dp, vertical = 4.dp).clickable(action),
        style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    )
}

class ShiftMonthAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val shift = parameters[SHIFT] ?: 0
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[MONTH_OFFSET] = ((prefs[MONTH_OFFSET] ?: 0) + shift).coerceIn(-12, 24)
        }
        CalendarWidget().update(context, glanceId)
    }
}

class CalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarWidget()
}
