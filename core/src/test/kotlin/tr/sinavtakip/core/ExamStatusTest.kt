package tr.sinavtakip.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class ExamStatusTest {

    private fun d(s: String): LocalDate = LocalDate.parse(s)

    private val yds = Exam(
        id = "yds", name = "2027-YDS/1",
        examDates = listOf(d("2027-03-28")),
        applicationStart = d("2027-02-03"), applicationEnd = d("2027-02-11"),
        lateStart = d("2027-02-18"), lateEnd = d("2027-02-18"),
        result = d("2027-04-21"), note = null, tags = setOf("yds"),
    )

    @Test fun phases() {
        assertEquals(Phase.APPLICATION_SOON, ExamStatus.phase(yds, d("2027-01-01")))
        assertEquals(Phase.APPLICATION_OPEN, ExamStatus.phase(yds, d("2027-02-03")))
        assertEquals(Phase.APPLICATION_OPEN, ExamStatus.phase(yds, d("2027-02-11")))
        assertEquals(Phase.WAITING_LATE, ExamStatus.phase(yds, d("2027-02-12")))
        assertEquals(Phase.LATE_APPLICATION, ExamStatus.phase(yds, d("2027-02-18")))
        assertEquals(Phase.WAITING_EXAM, ExamStatus.phase(yds, d("2027-02-19")))
        assertEquals(Phase.EXAM_DAY, ExamStatus.phase(yds, d("2027-03-28")))
        assertEquals(Phase.WAITING_RESULT, ExamStatus.phase(yds, d("2027-03-29")))
        assertEquals(Phase.DONE, ExamStatus.phase(yds, d("2027-04-21")))
    }

    @Test fun nextEvent() {
        val e = ExamStatus.nextEvent(yds, d("2027-02-05"))!!
        assertEquals("Başvuru bitiyor", e.label)
        assertEquals(6, e.daysLeft)
        assertEquals("Sınav", ExamStatus.nextEvent(yds, d("2027-03-28"))!!.label)
        assertNull(ExamStatus.nextEvent(yds, d("2027-05-01")))
    }

    @Test fun reminders() {
        assertEquals(1, Reminders.forDay(listOf(yds), d("2027-02-09")).size) // 2 gün kala
        assertEquals(1, Reminders.forDay(listOf(yds), d("2027-03-27")).size) // sınav yarın
        assertTrue(Reminders.forDay(listOf(yds), d("2027-03-01")).isEmpty())
    }

    @Test fun bundledCatalogParsesAndIsConsistent() {
        val catalog = CatalogParser.parse(File("../app/src/main/assets/sinav-takvimi.json").readText())
        assertTrue(catalog.exams.size >= 30)
        assertEquals(catalog.exams.size, catalog.exams.map { it.id }.toSet().size)
        catalog.exams.forEach { e ->
            val s = e.applicationStart; val end = e.applicationEnd
            if (s != null && end != null) {
                assertTrue("${e.id}: başvuru sırası", !s.isAfter(end))
                assertTrue("${e.id}: başvuru sınavdan önce", end.isBefore(e.firstExamDate))
            }
            e.result?.let { assertTrue("${e.id}: sonuç sınavdan sonra", !it.isBefore(e.lastExamDate)) }
        }
    }

    @Test fun timelineStepsAndLinks() {
        assertEquals(0, ExamStatus.phase(yds, d("2027-02-05")).step())
        assertEquals(1, ExamStatus.phase(yds, d("2027-03-01")).step())
        assertEquals(2, ExamStatus.phase(yds, d("2027-04-01")).step())
        assertEquals(3, ExamStatus.phase(yds, d("2027-05-01")).step())
        assertEquals("https://www.osym.gov.tr/SinavGrubu/Index/7", Links.examPage(yds))
        fun page(id: String) = Links.examPage(yds.copy(id = id))
        assertEquals("https://www.osym.gov.tr/SinavGrubu/Index/5", page("2027-ales-1"))
        assertEquals("https://www.osym.gov.tr/SinavGrubu/Index/7", page("2027-e-yds-3"))
        assertEquals("https://www.osym.gov.tr/SinavGrubu/Index/10", page("2027-ydus"))
        assertEquals("https://www.osym.gov.tr/SinavGrubu/Index/9", page("2027-dus"))
        assertEquals("https://www.osym.gov.tr/SinavGrubu/Index/12", page("2027-e-yokdil-ing-sos"))
        assertEquals("https://www.osym.gov.tr/SinavGrubu/Index/47", page("2027-dib-mbsts"))
        assertEquals("https://www.osym.gov.tr/SinavGrubu/Index/3", page("2027-kpss-a"))
        assertEquals(Links.OFFICIAL_HOME, page("2027-dguy"))
    }

    @Test fun turkishDateFormatting() {
        assertEquals("Mart 2027", d("2027-03-28").monthYear())
        assertEquals("28 Mart 2027", d("2027-03-28").tr())
    }
}
