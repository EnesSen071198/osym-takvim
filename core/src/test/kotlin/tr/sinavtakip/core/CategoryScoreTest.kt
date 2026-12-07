package tr.sinavtakip.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CategoryScoreTest {

    @Test fun categoriesFromIds() {
        assertEquals(Category.KPSS, Category.of("2027-kpss-a"))
        assertEquals(Category.EKPSS, Category.of("2028-ekpss"))
        assertEquals(Category.E_YDS, Category.of("2027-e-yds-3"))
        assertEquals(Category.YDS, Category.of("2027-yds-1"))
        assertEquals(Category.YOKDIL, Category.of("2027-e-yokdil-ing-sos"))
        assertEquals(Category.HEALTH, Category.of("2027-ydus"))
        assertEquals(Category.HEALTH, Category.of("2027-tus-1"))
        assertEquals(Category.HEALTH, Category.of("2027-dus"))
        assertEquals(Category.MEB, Category.of("2027-oabt"))
        assertEquals(Category.LAW, Category.of("2027-iyos"))
        assertEquals(Category.YOS, Category.of("2027-tr-yos-1"))
        assertEquals(Category.OTHER, Category.of("2027-dguy"))
    }

    @Test fun everyCatalogExamHasKnownCategoryOrOther() {
        val catalog = CatalogParser.parse(File("../app/src/main/assets/sinav-takvimi.json").readText())
        val other = catalog.exams.filter { it.category == Category.OTHER }.map { it.id }
        assertEquals(setOf("2027-dguy", "2027-dib-mbsts", "2027-ozyes"), other.toSet())
    }

    @Test fun scoreSpecs() {
        val yds = ScoreSpecs.all.first { it.id == "yds" }
        assertEquals("75,00", yds.score(listOf(60.0), listOf(60))[0].value)
        val ales = ScoreSpecs.all.first { it.id == "ales" }
        assertEquals(3, ales.score(listOf(30.0, 30.0), listOf(30, 30)).size)
        val tyt = ScoreSpecs.all.first { it.id == "tyt" }
        assertEquals(37.5, tyt.net(40, 10), 0.001)
        val hmgs = ScoreSpecs.all.first { it.id == "hmgs" }
        assertEquals(84.0, hmgs.net(84, 30), 0.001)
        assertTrue(ScoreSpecs.all.map { it.id }.toSet().size == ScoreSpecs.all.size)
    }

    @Test fun ekpssHas60Questions() {
        val ekpss = ScoreSpecs.all.first { it.id == "ekpss" }
        assertEquals(60, ekpss.sections.sumOf { it.questions })
        assertEquals(47.5, ekpss.net(50, 10), 0.001)
        val lines = ekpss.score(listOf(12.0, 10.0, 20.0), listOf(12, 10, 20))
        assertEquals("22,00 / 30", lines[0].value)
        assertEquals("< 60", ekpss.score(listOf(5.0, 5.0, 5.0), listOf(5, 5, 5))[2].value)
        assertEquals(60.0, ekpssEstimate(30.0)!!.first, 0.001)
    }
}
