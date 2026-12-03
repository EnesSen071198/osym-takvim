package tr.osymtakvim.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Phase(val label: String) {
    APPLICATION_SOON("Başvuru yakında"),
    APPLICATION_OPEN("Başvuru açık"),
    LATE_APPLICATION("Geç başvuru"),
    WAITING_LATE("Geç başvuru bekleniyor"),
    WAITING_EXAM("Sınav bekleniyor"),
    EXAM_DAY("Sınav günü"),
    WAITING_RESULT("Sonuç bekleniyor"),
    DONE("Tamamlandı"),
}

/** Bir sınav için sıradaki önemli olay: ne, hangi gün, kaç gün kaldı. */
data class NextEvent(val label: String, val date: LocalDate, val daysLeft: Long)

object ExamStatus {

    fun phase(exam: Exam, today: LocalDate): Phase {
        val appStart = exam.applicationStart
        val appEnd = exam.applicationEnd
        val lateStart = exam.lateStart
        val lateEnd = exam.lateEnd
        return when {
            today in exam.examDates -> Phase.EXAM_DAY
            today.isAfter(exam.lastExamDate) ->
                if (exam.result != null && today.isBefore(exam.result)) Phase.WAITING_RESULT else Phase.DONE
            appStart != null && today.isBefore(appStart) -> Phase.APPLICATION_SOON
            appStart != null && appEnd != null && !today.isAfter(appEnd) -> Phase.APPLICATION_OPEN
            lateStart != null && lateEnd != null && today.isBefore(lateStart) -> Phase.WAITING_LATE
            lateStart != null && lateEnd != null && !today.isAfter(lateEnd) -> Phase.LATE_APPLICATION
            else -> Phase.WAITING_EXAM
        }
    }

    fun isApplicationOpen(exam: Exam, today: LocalDate): Boolean =
        phase(exam, today).let { it == Phase.APPLICATION_OPEN || it == Phase.LATE_APPLICATION }

    fun nextEvent(exam: Exam, today: LocalDate): NextEvent? {
        val candidates = buildList {
            exam.applicationStart?.let { add("Başvuru başlıyor" to it) }
            exam.applicationEnd?.let { add("Başvuru bitiyor" to it) }
            exam.lateStart?.let { add("Geç başvuru başlıyor" to it) }
            exam.lateEnd?.let { add("Geç başvuru bitiyor" to it) }
            exam.examDates.forEach { add("Sınav" to it) }
            exam.result?.let { add("Sonuç" to it) }
        }
        return candidates
            .filter { !it.second.isBefore(today) }
            .minWithOrNull(compareBy<Pair<String, LocalDate>> { it.second }.thenBy { priority(it.first) })
            ?.let { (label, date) -> NextEvent(label, date, ChronoUnit.DAYS.between(today, date)) }
    }

    /** Aynı güne denk gelen olaylarda öncelik: sınav > bitiş > başlangıç > sonuç. */
    private fun priority(label: String): Int = when (label) {
        "Sınav" -> 0
        "Başvuru bitiyor", "Geç başvuru bitiyor" -> 1
        "Sonuç" -> 3
        else -> 2
    }

    fun isPast(exam: Exam, today: LocalDate): Boolean = phase(exam, today) == Phase.DONE
}

/** Zaman çizelgesinde aktif adım: 0 Başvuru, 1 Sınav, 2 Sonuç, 3 hepsi bitti. */
fun Phase.step(): Int = when (this) {
    Phase.APPLICATION_SOON, Phase.APPLICATION_OPEN, Phase.LATE_APPLICATION, Phase.WAITING_LATE -> 0
    Phase.WAITING_EXAM, Phase.EXAM_DAY -> 1
    Phase.WAITING_RESULT -> 2
    Phase.DONE -> 3
}
