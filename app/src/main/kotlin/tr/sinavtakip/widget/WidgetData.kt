package tr.sinavtakip.widget

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.ExamStatus
import tr.sinavtakip.core.NextEvent
import tr.sinavtakip.core.daysText
import tr.sinavtakip.core.trShort
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class WidgetRow(val name: String, val detail: String, val days: String, val urgent: Boolean)

data class Countdown(val name: String, val label: String, val days: Long, val date: String)

/**
 * Widget'ların ortak verisi. Öncelik sırası:
 * 1) Widget eklenirken seçilen sınavlar, 2) ★ ile takip edilenler, 3) tüm sınavlar.
 */
object WidgetData {

    /** Widget durumundaki sürüm anahtarı; her değişince widget yeniden çizilir. */
    val VERSION = longPreferencesKey("surum")

    /** Widget'ı güncel verilerle (seçim, ★) yeniden çizer. Oturum açıkken de çalışır. */
    suspend fun refresh(context: Context, glanceId: GlanceId, widget: GlanceAppWidget) {
        updateAppWidgetState(context, glanceId) { it[VERSION] = System.nanoTime() }
        widget.update(context, glanceId)
    }

    suspend fun refresh(context: Context, appWidgetId: Int, widget: GlanceAppWidget) =
        refresh(context, GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId), widget)

    private fun shortName(exam: Exam): String = exam.name.replace(Regex("^\\d{4}-"), "")

    private fun pool(context: Context, selected: Set<String>?): List<Exam> {
        val exams = ExamRepository.catalog(context).exams
        if (!selected.isNullOrEmpty()) {
            exams.filter { it.id in selected }.takeIf { it.isNotEmpty() }?.let { return it }
        }
        val favorites = Favorites.ids(context)
        return exams.filter { it.id in favorites }.ifEmpty { exams }
    }

    /** Sıradaki olayı en yakın takip edilen sınavlar. */
    fun upcoming(context: Context, today: LocalDate, limit: Int, selected: Set<String>?): List<WidgetRow> =
        pool(context, selected)
            .mapNotNull { exam -> ExamStatus.nextEvent(exam, today)?.let { exam to it } }
            .sortedBy { it.second.date }
            .take(limit)
            .map { (exam, ev) -> row(exam, ev) }

    private fun row(exam: Exam, ev: NextEvent) = WidgetRow(
        name = shortName(exam),
        detail = "${ev.label} · ${ev.date.trShort()}",
        days = daysText(ev.daysLeft),
        urgent = ev.daysLeft <= 3,
    )

    /** En yakın takip edilen sınavın sınav gününe geri sayım. */
    fun countdown(context: Context, today: LocalDate, selected: Set<String>?): Countdown? =
        pool(context, selected)
            .mapNotNull { exam -> exam.examDates.firstOrNull { !it.isBefore(today) }?.let { exam to it } }
            .minByOrNull { it.second }
            ?.let { (exam, date) ->
                Countdown(
                    name = shortName(exam),
                    label = "sınava",
                    days = ChronoUnit.DAYS.between(today, date),
                    date = date.trShort(),
                )
            }

    /** Başvurusu açık tüm sınavlar (takip edilenler önce), son güne göre sıralı. */
    fun openApplications(context: Context, today: LocalDate, limit: Int): List<WidgetRow> {
        val favorites = Favorites.ids(context)
        return ExamRepository.catalog(context).exams
            .filter { ExamStatus.isApplicationOpen(it, today) }
            .mapNotNull { exam ->
                val deadline = listOfNotNull(exam.applicationEnd, exam.lateEnd).firstOrNull { !it.isBefore(today) }
                deadline?.let { exam to it }
            }
            .sortedWith(compareBy({ it.first.id !in favorites }, { it.second }))
            .take(limit)
            .map { (exam, deadline) ->
                val days = ChronoUnit.DAYS.between(today, deadline)
                WidgetRow(
                    name = shortName(exam),
                    detail = "Son gün ${deadline.trShort()}",
                    days = daysText(days),
                    urgent = days <= 3,
                )
            }
    }

    /** Açık başvuru yoksa: başvurusu en yakın açılacak sınav. */
    fun nextOpening(context: Context, today: LocalDate): String? =
        ExamRepository.catalog(context).exams
            .mapNotNull { exam -> exam.applicationStart?.takeIf { it.isAfter(today) }?.let { exam to it } }
            .minByOrNull { it.second }
            ?.let { (exam, start) -> "Sıradaki: ${shortName(exam)} · ${start.trShort()}" }
}

suspend fun refreshAllWidgets(context: Context) = refreshWidgets(context, WidgetPinner.Kind.entries)

/** Çalışma Odam widget'larını yeniler (soru, sayaç değişince). */
suspend fun refreshStudyWidgets(context: Context) = refreshWidgets(
    context,
    listOf(WidgetPinner.Kind.GOAL, WidgetPinner.Kind.QUICK, WidgetPinner.Kind.TIMER, WidgetPinner.Kind.WEEKLY),
)

private suspend fun refreshWidgets(context: Context, kinds: List<WidgetPinner.Kind>) {
    val manager = GlanceAppWidgetManager(context)
    kinds.forEach { kind ->
        val widget = kind.factory()
        manager.getGlanceIds(widget::class.java).forEach { id ->
            runCatching { WidgetData.refresh(context, id, widget) }
        }
    }
}
