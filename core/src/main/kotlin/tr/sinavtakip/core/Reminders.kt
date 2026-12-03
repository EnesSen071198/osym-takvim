package tr.sinavtakip.core

import java.time.LocalDate

data class Reminder(val examId: String, val title: String, val text: String)

/** Belirli bir gün için takip edilen sınavlardan çıkan hatırlatmalar. */
object Reminders {
    const val DAYS_BEFORE_DEADLINE = 2L

    fun forDay(exams: List<Exam>, today: LocalDate): List<Reminder> = exams.flatMap { exam ->
        buildList {
            if (exam.applicationStart == today) {
                add(Reminder(exam.id, exam.name, "Başvurular bugün başladı (son gün ${exam.applicationEnd?.tr() ?: "-"})."))
            }
            if (exam.applicationEnd == today.plusDays(DAYS_BEFORE_DEADLINE)) {
                add(Reminder(exam.id, exam.name, "Başvurunun bitmesine $DAYS_BEFORE_DEADLINE gün kaldı (${exam.applicationEnd.tr()})."))
            }
            if (exam.applicationEnd == today) {
                add(Reminder(exam.id, exam.name, "Başvuru için bugün son gün!"))
            }
            if (exam.lateEnd == today) {
                add(Reminder(exam.id, exam.name, "Geç başvuru için bugün son gün!"))
            }
            if (exam.examDates.contains(today.plusDays(1))) {
                add(Reminder(exam.id, exam.name, "Sınav yarın. Uygulamadaki sınav günü kontrol listesine göz at."))
            }
            if (exam.result == today) {
                add(Reminder(exam.id, exam.name, "Sonuçlar bugün açıklanıyor."))
            }
        }
    }
}
