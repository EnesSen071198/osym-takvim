package tr.sinavtakip.core

/** Puan hesaplayıcı. YDS kesin; KPSS yalnızca yaklaşık tahmindir. */
object ScoreCalculator {

    const val YDS_QUESTIONS = 80

    /** YDS / e-YDS / YÖKDİL: 80 soru, her doğru 1,25 puan; yanlış doğruyu götürmez. */
    fun yds(correct: Int): Double {
        require(correct in 0..YDS_QUESTIONS) { "Doğru sayısı 0-80 arası olmalı" }
        return correct * 100.0 / YDS_QUESTIONS
    }

    /** YDS puanına göre seviye (kamu yabancı dil tazminatı ve akademik eşiklerde kullanılan bantlar). */
    fun ydsLevel(score: Double): String = when {
        score >= 90 -> "A"
        score >= 80 -> "B"
        score >= 70 -> "C"
        score >= 60 -> "D"
        score >= 50 -> "E"
        else -> "-"
    }

    /** KPSS net: 4 yanlış 1 doğruyu götürür. */
    fun kpssNet(correct: Int, wrong: Int, questions: Int = 60): Double {
        require(correct >= 0 && wrong >= 0 && correct + wrong <= questions) { "Doğru + yanlış en fazla $questions olabilir" }
        return correct - wrong / 4.0
    }

    data class Estimate(val low: Double, val high: Double, val note: String?)

    /**
     * GY + GK toplam netinden yaklaşık KPSS P3. Resmi bir net-puan tablosu yayımlanmaz; puan,
     * o yılın ortalama ve standart sapmasına göre hesaplanır. Bu tablo son yılların
     * ortalamasından derlenmiş yaklaşık değerlerdir (20-60 net arası).
     */
    private val P3_TABLE = listOf(
        20.0 to (57.0 to 63.0),
        30.0 to (63.0 to 69.0),
        40.0 to (69.0 to 75.0),
        50.0 to (75.0 to 81.0),
        60.0 to (80.0 to 86.0),
    )

    fun kpssP3(totalNet: Double): Estimate {
        val first = P3_TABLE.first()
        val last = P3_TABLE.last()
        return when {
            totalNet < first.first -> Estimate(0.0, first.second.first, "20 netin altı için güvenilir veri yok")
            totalNet > last.first -> Estimate(last.second.first, 100.0, "60 netin üstü için güvenilir veri yok")
            else -> {
                val i = P3_TABLE.indexOfLast { it.first <= totalNet }.coerceAtMost(P3_TABLE.lastIndex - 1)
                val (x0, r0) = P3_TABLE[i]
                val (x1, r1) = P3_TABLE[i + 1]
                val t = (totalNet - x0) / (x1 - x0)
                Estimate(r0.first + t * (r1.first - r0.first), r0.second + t * (r1.second - r0.second), null)
            }
        }
    }
}
