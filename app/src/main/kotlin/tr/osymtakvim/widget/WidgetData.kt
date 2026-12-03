package tr.osymtakvim.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import tr.osymtakvim.core.Exam
import tr.osymtakvim.core.ExamStatus
import tr.osymtakvim.core.NextEvent
import tr.osymtakvim.core.daysText
import tr.osymtakvim.core.trShort
import tr.osymtakvim.data.ExamRepository
import tr.osymtakvim.data.Favorites
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class WidgetRow(val name: String, val detail: String, val days: String, val urgent: Boolean)

data class Countdown(val name: String, val label: String, val days: Long, val date: String)

/** Widget'ların ortak verisi. Takip edilen sınav yoksa tüm sınavlar kullanılır. */
object WidgetData {

    private fun shortName(exam: Exam): String = exam.name.replace(Regex("^\\d{4}-"), "")

    private fun pool(context: Context): List<Exam> {
        val favorites = Favorites.ids(context)
        val exams = ExamRepository.catalog(context).exams
        return exams.filter { it.id in favorites }.ifEmpty { exams }
    }

    /** Sıradaki olayı en yakın takip edilen sınavlar. */
    fun upcoming(context: Context, today: LocalDate, limit: Int): List<WidgetRow> =
        pool(context)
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
    fun countdown(context: Context, today: LocalDate): Countdown? =
        pool(context)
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

suspend fun refreshAllWidgets(context: Context) {
    UpcomingWidget().updateAll(context)
    CountdownWidget().updateAll(context)
    OpenApplicationsWidget().updateAll(context)
}
