package tr.sinavtakip.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class QuestionTrackerTest {
    private val today = LocalDate.of(2027, 3, 10)
    private fun e(daysAgo: Long, s: String, c: Int, w: Int, b: Int = 0) = QuestionEntry(today.minusDays(daysAgo), s, c, w, b)

    private val entries = listOf(
        e(0, "Matematik", 30, 10, 5),
        e(0, "Türkçe", 18, 2),
        e(1, "Matematik", 10, 20),
        e(2, "Türkçe", 20, 0),
        e(5, "Tarih", 5, 5),
    )

    @Test fun daySummary() {
        val d = QuestionTracker.day(entries, today)
        assertEquals(65, d.solved)
        assertEquals(48, d.correct)
        assertEquals(mapOf("Matematik" to 45, "Türkçe" to 20), d.subjects)
    }

    @Test fun streakAndHistory() {
        assertEquals(3, QuestionTracker.streak(entries, today))
        assertEquals(4, QuestionTracker.history(entries).size)
        assertEquals(7, QuestionTracker.lastDays(entries, today, 7).size)
    }

    @Test fun bySubject() {
        val stats = QuestionTracker.bySubject(entries, listOf("Türkçe", "Matematik", "Coğrafya"))
        val mat = stats.first { it.subject == "Matematik" }
        assertEquals(75, mat.solved)
        assertEquals(40.0 / 75, mat.accuracy!!, 0.0001)
        assertEquals(null, stats.first { it.subject == "Coğrafya" }.accuracy)
        assertTrue(stats.any { it.subject == "Tarih" })
    }

    @Test fun coachFindsWeakAndNeglected() {
        val tips = QuestionTracker.coach(entries, listOf("Türkçe", "Matematik", "Coğrafya"), today, dailyGoal = 100, daysLeft = 40)
        assertTrue(tips.first().title.contains("35"))
        assertTrue(tips.any { it.title.startsWith("Matematik") })
        assertTrue(tips.any { it.title.startsWith("Coğrafya") })
        assertTrue(tips.any { it.title.contains("3 gündür") })
    }

    @Test fun quickEntriesCountButDoNotChangeAccuracy() {
        val list = entries + QuestionEntry(today, "Matematik", 0, 0, 0, quick = 25)
        assertEquals(90, QuestionTracker.day(list, today).solved)
        val mat = QuestionTracker.bySubject(list, listOf("Matematik")).first { it.subject == "Matematik" }
        assertEquals(100, mat.solved)
        assertEquals(40.0 / 75, mat.accuracy!!, 0.0001)
        assertEquals(list, QuestionTracker.decode(QuestionTracker.encode(list)))
        // Eski 5 alanlı kayıtlar da okunur.
        assertEquals(listOf(QuestionEntry(today, "Tarih", 1, 2, 3)), QuestionTracker.decode("$today|Tarih|1|2|3"))
    }

    @Test fun encodeDecode() {
        assertEquals(entries, QuestionTracker.decode(QuestionTracker.encode(entries)))
        assertEquals(emptyList<QuestionEntry>(), QuestionTracker.decode(""))
    }
}

class WidgetLogicTest {
    private val exam = Exam(
        id = "x", name = "Deneme", examDates = listOf(LocalDate.of(2027, 3, 20)),
        applicationStart = LocalDate.of(2027, 2, 25), applicationEnd = LocalDate.of(2027, 3, 3),
        lateStart = null, lateEnd = null, result = LocalDate.of(2027, 4, 10), note = null, tags = emptySet(),
    )

    @Test fun calendar() {
        val m = MonthCalendar.marks(listOf(exam), java.time.YearMonth.of(2027, 3))
        assertEquals(setOf(DayMark.APPLICATION), m[LocalDate.of(2027, 3, 1)])
        assertEquals(setOf(DayMark.EXAM), m[LocalDate.of(2027, 3, 20)])
        assertEquals(null, m[LocalDate.of(2027, 3, 4)])
        val grid = MonthCalendar.grid(java.time.YearMonth.of(2027, 3))
        assertEquals(LocalDate.of(2027, 3, 1), grid[0][0]) // 1 Mart 2027 Pazartesi
        assertTrue(grid.all { it.size == 7 })
    }

    @Test fun alarm() {
        assertEquals(ApplicationAlert.Level.URGENT, ApplicationAlarm.of(exam, LocalDate.of(2027, 3, 1)).level)
        assertEquals(ApplicationAlert.Level.OPEN, ApplicationAlarm.of(exam, LocalDate.of(2027, 2, 25)).level)
        assertEquals(ApplicationAlert.Level.SOON, ApplicationAlarm.of(exam, LocalDate.of(2027, 2, 1)).level)
        assertEquals(ApplicationAlert.Level.NONE, ApplicationAlarm.of(exam, LocalDate.of(2027, 3, 10)).level)
    }
}
