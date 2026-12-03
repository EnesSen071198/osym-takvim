package tr.sinavtakip.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class FeaturesTest {

    @Test fun ydsScore() {
        assertEquals(100.0, ScoreCalculator.yds(80), 0.001)
        assertEquals(75.0, ScoreCalculator.yds(60), 0.001)
        assertEquals("C", ScoreCalculator.ydsLevel(75.0))
        assertEquals("-", ScoreCalculator.ydsLevel(49.0))
    }

    @Test fun kpssNetAndEstimate() {
        assertEquals(37.5, ScoreCalculator.kpssNet(40, 10), 0.001)
        val mid = ScoreCalculator.kpssP3(35.0)
        assertEquals(66.0, mid.low, 0.001)
        assertEquals(72.0, mid.high, 0.001)
        assertTrue(ScoreCalculator.kpssP3(10.0).note != null)
        assertTrue(ScoreCalculator.kpssP3(90.0).note != null)
        assertEquals(80.0, ScoreCalculator.kpssP3(60.0).low, 0.001)
    }

    @Test fun studyStats() {
        val today = LocalDate.parse("2027-01-13") // Çarşamba
        val log = mapOf(
            LocalDate.parse("2027-01-10") to 30, // önceki hafta
            LocalDate.parse("2027-01-11") to 60,
            LocalDate.parse("2027-01-12") to 45,
            LocalDate.parse("2027-01-13") to 20,
        )
        assertEquals(125, StudyStats.weekMinutes(log, today))
        assertEquals(4, StudyStats.streak(log, today))
        assertEquals(7, StudyStats.lastSevenDays(log, today).size)
        assertEquals("2 sa 5 dk", StudyStats.formatMinutes(125))
    }

    @Test fun historyParsed() {
        val catalog = CatalogParser.parse(File("../app/src/main/assets/sinav-takvimi.json").readText())
        assertNotNull(catalog.exams.first { it.id == "2027-yks" }.history.firstOrNull())
    }
}
