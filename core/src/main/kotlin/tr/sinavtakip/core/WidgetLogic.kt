package tr.sinavtakip.core

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Aylık takvimde bir günün işaretleri. */
enum class DayMark { EXAM, APPLICATION, RESULT }

object MonthCalendar {
    /** Ayın günleri için işaretler. */
    fun marks(exams: List<Exam>, month: YearMonth): Map<LocalDate, Set<DayMark>> {
        val out = mutableMapOf<LocalDate, MutableSet<DayMark>>()
        fun add(d: LocalDate, m: DayMark) {
            if (YearMonth.from(d) == month) out.getOrPut(d) { mutableSetOf() } += m
        }
        exams.forEach { e ->
            e.examDates.forEach { add(it, DayMark.EXAM) }
            e.result?.let { add(it, DayMark.RESULT) }
            listOf(e.applicationStart to e.applicationEnd, e.lateStart to e.lateEnd).forEach { (a, b) ->
                if (a != null && b != null) {
                    var d = maxOf(a, month.atDay(1))
                    val end = minOf(b, month.atEndOfMonth())
                    while (!d.isAfter(end)) {
                        add(d, DayMark.APPLICATION)
                        d = d.plusDays(1)
                    }
                }
            }
        }
        return out
    }

    /** Takvim ızgarası: haftalar (Pazartesi başlar), ay dışı günler null. */
    fun grid(month: YearMonth): List<List<LocalDate?>> {
        val first = month.atDay(1)
        val lead = first.dayOfWeek.value - 1
        val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
        return cells.chunked(7).map { week -> week + List(7 - week.size) { null } }
    }
}

/** Başvuru alarmı: takip edilen bir sınavın başvuru durumu. */
data class ApplicationAlert(val exam: Exam, val level: Level, val text: String, val days: Long) {
    enum class Level { URGENT, OPEN, SOON, NONE }
}

object ApplicationAlarm {
    fun of(exam: Exam, today: LocalDate): ApplicationAlert {
        val periods = listOf(exam.applicationStart to exam.applicationEnd, exam.lateStart to exam.lateEnd)
            .filter { it.first != null && it.second != null }
            .map { it.first!! to it.second!! }
        periods.firstOrNull { (a, b) -> !today.isBefore(a) && !today.isAfter(b) }?.let { (_, end) ->
            val left = ChronoUnit.DAYS.between(today, end)
            val level = if (left <= 3) ApplicationAlert.Level.URGENT else ApplicationAlert.Level.OPEN
            return ApplicationAlert(exam, level, if (left == 0L) "Başvuru bugün bitiyor" else "Başvuru açık · son $left gün", left)
        }
        periods.map { it.first }.filter { it.isAfter(today) }.minOrNull()?.let { start ->
            val d = ChronoUnit.DAYS.between(today, start)
            return ApplicationAlert(exam, ApplicationAlert.Level.SOON, "Başvuru $d gün sonra açılıyor", d)
        }
        return ApplicationAlert(exam, ApplicationAlert.Level.NONE, "Başvuru dönemi yok", Long.MAX_VALUE)
    }

    /** Önce acil, sonra açık, sonra yaklaşan; kendi içinde güne göre. */
    fun sorted(exams: List<Exam>, today: LocalDate): List<ApplicationAlert> =
        exams.filterNot { ExamStatus.isPast(it, today) }
            .map { of(it, today) }
            .sortedWith(compareBy({ it.level.ordinal }, { it.days }))
}
