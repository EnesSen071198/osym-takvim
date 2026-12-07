package tr.sinavtakip.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MockExamsTest {
    private val d = LocalDate.of(2027, 3, 1)
    private val list = listOf(
        MockResult(d, "TYT", 60.0, 120),
        MockResult(d.plusDays(7), "TYT", 70.0, 120),
        MockResult(d.plusDays(14), "TYT", 74.5, 120, "iyi"),
        MockResult(d.plusDays(3), "ALES", 50.0, 100),
    )

    @Test fun stats() {
        val s = MockExams.stats(MockExams.forExam(list, "TYT"))
        assertEquals(3, s.count)
        assertEquals(74.5, s.last!!, 0.001)
        assertEquals(74.5, s.best!!, 0.001)
        assertEquals(9.5, s.change!!, 0.001)
        assertTrue(MockExams.comment(MockExams.forExam(list, "TYT")).contains("10 net"))
        assertEquals(0, MockExams.stats(emptyList()).count)
    }

    @Test fun encodeDecode() {
        assertEquals(list, MockExams.decode(MockExams.encode(list)))
    }

    @Test fun focus() {
        assertEquals(90, FocusMath.remainingSeconds(100_000, 10_000))
        assertEquals(0, FocusMath.remainingSeconds(100, 10_000))
        assertEquals(12, FocusMath.workedMinutes(0, 12 * 60_000L + 5, 25))
        assertEquals(25, FocusMath.workedMinutes(0, 99 * 60_000L, 25))
        assertEquals("05:07", FocusMath.format(307))
    }
}
