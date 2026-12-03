package tr.osymtakvim.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Hedef sınav modu için çalışma istatistikleri. Kayıtlar: gün -> dakika. */
object StudyStats {

    fun weekStart(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Pazartesiden itibaren bu haftanın toplam dakikası. */
    fun weekMinutes(log: Map<LocalDate, Int>, today: LocalDate): Int {
        val start = weekStart(today)
        return log.filterKeys { !it.isBefore(start) && !it.isAfter(today) }.values.sum()
    }

    /** Son 7 gün (eskiden yeniye) dakikaları. */
    fun lastSevenDays(log: Map<LocalDate, Int>, today: LocalDate): List<Pair<LocalDate, Int>> =
        (6 downTo 0).map { today.minusDays(it.toLong()).let { d -> d to (log[d] ?: 0) } }

    /** Art arda çalışılan gün sayısı (bugün çalışılmadıysa dünden geriye sayar). */
    fun streak(log: Map<LocalDate, Int>, today: LocalDate): Int {
        var day = if ((log[today] ?: 0) > 0) today else today.minusDays(1)
        var count = 0
        while ((log[day] ?: 0) > 0) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    fun formatMinutes(minutes: Int): String = when {
        minutes < 60 -> "$minutes dk"
        minutes % 60 == 0 -> "${minutes / 60} sa"
        else -> "${minutes / 60} sa ${minutes % 60} dk"
    }
}
