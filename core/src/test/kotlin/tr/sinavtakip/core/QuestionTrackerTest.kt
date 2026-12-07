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

    @Test fun encodeDecode() {
        assertEquals(entries, QuestionTracker.decode(QuestionTracker.encode(entries)))
        assertEquals(emptyList<QuestionEntry>(), QuestionTracker.decode(""))
    }
}
