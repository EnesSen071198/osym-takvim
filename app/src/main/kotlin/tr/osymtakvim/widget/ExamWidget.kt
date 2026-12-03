package tr.osymtakvim.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import tr.osymtakvim.MainActivity
import tr.osymtakvim.core.ExamStatus
import tr.osymtakvim.core.daysText
import tr.osymtakvim.core.trShort
import tr.osymtakvim.data.ExamRepository
import tr.osymtakvim.data.Favorites
import java.time.LocalDate

data class WidgetRow(val name: String, val event: String, val days: String)

class ExamWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val rows = rows(context, LocalDate.now())
        provideContent {
            GlanceTheme { Content(rows) }
        }
    }

    /** Takip edilen sınavlardan sıradaki olayı en yakın olan 3 tanesi. */
    private fun rows(context: Context, today: LocalDate): List<WidgetRow> {
        val favorites = Favorites.ids(context)
        val exams = ExamRepository.catalog(context).exams
        val pool = exams.filter { it.id in favorites }.ifEmpty { exams }
        return pool
            .mapNotNull { exam -> ExamStatus.nextEvent(exam, today)?.let { exam to it } }
            .sortedBy { it.second.date }
            .take(MAX_ROWS)
            .map { (exam, ev) ->
                WidgetRow(
                    name = exam.name.removePrefix("${today.year}-").removePrefix("${today.year + 1}-"),
                    event = "${ev.label} · ${ev.date.trShort()}",
                    days = daysText(ev.daysLeft),
                )
            }
    }

    companion object {
        private const val MAX_ROWS = 3
    }
}

@Composable
private fun Content(rows: List<WidgetRow>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Text(
            text = "ÖSYM Takvim",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            ),
        )
        Spacer(GlanceModifier.height(6.dp))
        if (rows.isEmpty()) {
            Text(
                text = "Yaklaşan sınav yok",
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp),
            )
        }
        rows.forEach { row ->
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = row.name,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                        ),
                    )
                    Text(
                        text = row.event,
                        maxLines = 1,
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                    )
                }
                Text(
                    text = row.days,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    ),
                )
            }
        }
    }
}

class ExamWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ExamWidget()
}
