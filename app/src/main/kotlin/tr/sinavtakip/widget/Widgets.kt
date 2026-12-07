package tr.sinavtakip.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import tr.sinavtakip.MainActivity
import tr.sinavtakip.data.WidgetSelections
import java.time.LocalDate

private val SMALL = DpSize(110.dp, 60.dp)
private val MEDIUM = DpSize(200.dp, 110.dp)
private val TALL = DpSize(200.dp, 220.dp)

/** Satır sayısını widget yüksekliğine göre seç. */
private fun rowsFor(height: Float): Int = ((height - 40f) / 48f).toInt().coerceIn(1, 5)

// ---------------------------------------------------------------------------
// 1) Yaklaşanlar: takip edilen sınavlarda sıradaki olaylar
// ---------------------------------------------------------------------------

class UpcomingWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            // Veriyi kompozisyonun içinde oku: seçim değişince widget yeniden çizilsin.
            currentState(WidgetData.VERSION)
            val selected = WidgetSelections.get(context, appWidgetId)
            val all = WidgetData.upcoming(context, LocalDate.now(), limit = 5, selected = selected)
            GlanceTheme {
                val size = LocalSize.current
                val rows = all.take(rowsFor(size.height.value))
                WidgetFrame(title = if (selected == null) "★ Takip ettiklerim" else "Seçtiğin sınavlar") {
                    if (rows.isEmpty()) EmptyText("Yaklaşan sınav yok")
                    rows.forEach { RowItem(it, compact = size.width < 180.dp) }
                }
            }
        }
    }
}

class UpcomingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UpcomingWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        WidgetSelections.remove(context, appWidgetIds)
    }
}

// ---------------------------------------------------------------------------
// 2) Geri sayım: en yakın takip edilen sınava büyük sayaç
// ---------------------------------------------------------------------------

class CountdownWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            currentState(WidgetData.VERSION)
            val c = WidgetData.countdown(context, LocalDate.now(), WidgetSelections.get(context, appWidgetId))
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                        .background(GlanceTheme.colors.primary)
                        .padding(12.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                    contentAlignment = Alignment.Center,
                ) {
                    if (c == null) {
                        Text(
                            "Yaklaşan sınav yok",
                            style = TextStyle(color = GlanceTheme.colors.onPrimary, fontSize = 13.sp, textAlign = TextAlign.Center),
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                c.name,
                                maxLines = 1,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                            Text(
                                if (c.days == 0L) "BUGÜN" else c.days.toString(),
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimary,
                                    fontSize = if (c.days == 0L) 28.sp else 44.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                            Text(
                                if (c.days == 0L) "Başarılar!" else "gün kaldı · ${c.date}",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimary,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

class CountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CountdownWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        WidgetSelections.remove(context, appWidgetIds)
    }
}

// ---------------------------------------------------------------------------
// 3) Başvurusu açık: son güne göre sıralı
// ---------------------------------------------------------------------------

class OpenApplicationsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            currentState(WidgetData.VERSION)
            val today = LocalDate.now()
            val all = WidgetData.openApplications(context, today, limit = 5)
            val next = WidgetData.nextOpening(context, today)
            GlanceTheme {
                val size = LocalSize.current
                val rows = all.take(rowsFor(size.height.value))
                WidgetFrame(title = "Başvurusu açık") {
                    if (rows.isEmpty()) {
                        EmptyText("Şu an açık başvuru yok")
                        next?.let { EmptyText(it) }
                    }
                    rows.forEach { RowItem(it, compact = size.width < 180.dp) }
                }
            }
        }
    }
}

class OpenApplicationsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OpenApplicationsWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        WidgetSelections.remove(context, appWidgetIds)
    }
}

// ---------------------------------------------------------------------------
// Ortak parçalar
// ---------------------------------------------------------------------------

@Composable
internal fun WidgetFrame(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Text(
            title,
            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp),
        )
        Spacer(GlanceModifier.height(6.dp))
        content()
    }
}

@Composable
internal fun RowItem(row: WidgetRow, compact: Boolean) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(14.dp)
                .background(GlanceTheme.colors.secondaryContainer)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    row.name,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                    ),
                )
                if (!compact) {
                    Text(
                        row.detail,
                        maxLines = 1,
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                    )
                }
            }
            Spacer(GlanceModifier.width(6.dp))
            Text(
                row.days,
                style = TextStyle(
                    color = if (row.urgent) GlanceTheme.colors.error else GlanceTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                ),
            )
        }
    }
}

@Composable
internal fun EmptyText(text: String) {
    Text(text, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp))
}
