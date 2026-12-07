package tr.sinavtakip.core

import java.time.LocalDate
import kotlin.math.roundToInt

/** Bir deneme sınavı sonucu. */
data class MockResult(
    val date: LocalDate,
    /** Sınav türü (ör. "KPSS Lisans (P3)", "TYT"). */
    val exam: String,
    val net: Double,
    /** O denemedeki soru sayısı. */
    val questions: Int,
    val note: String = "",
)

data class MockStats(
    val count: Int,
    val last: Double?,
    val best: Double?,
    val average: Double?,
    /** Son deneme, öncekilerin ortalamasına göre farkı. */
    val change: Double?,
)

object MockExams {
    /** Sık kullanılan deneme türleri ve soru sayıları. */
    val presets: List<Pair<String, Int>> = listOf(
        "KPSS GY-GK" to 120,
        "KPSS Eğitim Bilimleri" to 80,
        "KPSS A Grubu (alan)" to 40,
        "EKPSS" to 60,
        "TYT" to 120,
        "AYT" to 80,
        "YDT" to 80,
        "ALES" to 100,
        "DGS" to 100,
        "YDS / e-YDS" to 80,
        "YÖKDİL" to 80,
        "AGS" to 80,
        "ÖABT" to 50,
        "TUS" to 240,
        "HMGS" to 120,
    )

    fun forExam(results: List<MockResult>, exam: String): List<MockResult> =
        results.filter { it.exam == exam }.sortedBy { it.date }

    fun stats(results: List<MockResult>): MockStats {
        if (results.isEmpty()) return MockStats(0, null, null, null, null)
        val sorted = results.sortedBy { it.date }
        val last = sorted.last().net
        val previous = sorted.dropLast(1)
        return MockStats(
            count = sorted.size,
            last = last,
            best = sorted.maxOf { it.net },
            average = sorted.map { it.net }.average(),
            change = if (previous.isEmpty()) null else last - previous.map { it.net }.average(),
        )
    }

    /** Koçun deneme yorumu. */
    fun comment(results: List<MockResult>): String {
        val s = stats(results)
        if (s.count == 0) return "İlk denemeni ekle, gelişimini birlikte takip edelim."
        if (s.count == 1) return "Güzel başlangıç. Haftada en az bir deneme çözersen gelişimin netleşir."
        val change = s.change ?: 0.0
        return when {
            change >= 3 -> "Son denemen ortalamanın ${change.roundToInt()} net üstünde. Bu tempo çok iyi, devam!"
            change > 0 -> "Yükseliştesin. Yanlış yaptığın konuları tekrar edip bir sonraki denemede farkı aç."
            change > -3 -> "Netlerin yerinde sayıyor. Zayıf derslerine biraz daha soru ayır."
            else -> "Son deneme ortalamanın altında kaldı. Moral bozma; yanlışlarını analiz et, dinlen ve yeniden dene."
        }
    }

    // ---- Kayıt biçimi: tarih|tür|net|soru|not ; ... ----
    fun encode(results: List<MockResult>): String = results.joinToString(";") {
        listOf(it.date, clean(it.exam), it.net, it.questions, clean(it.note)).joinToString("|")
    }

    fun decode(text: String): List<MockResult> = text.split(';').mapNotNull { row ->
        val p = row.split('|')
        if (p.size != 5) return@mapNotNull null
        runCatching { MockResult(LocalDate.parse(p[0]), p[1], p[2].toDouble(), p[3].toInt(), p[4]) }.getOrNull()
    }

    private fun clean(s: String) = s.replace('|', '/').replace(';', ',')
}

/** Odak (pomodoro) zamanlayıcısının saf hesapları. */
object FocusMath {
    /** Kalan saniye; bitmişse 0. */
    fun remainingSeconds(endAtMillis: Long, nowMillis: Long): Long = ((endAtMillis - nowMillis) / 1000).coerceAtLeast(0)

    /** Erken durdurulan seansta çalışılan dakika. */
    fun workedMinutes(startMillis: Long, nowMillis: Long, plannedMinutes: Int): Int =
        ((nowMillis - startMillis) / 60_000L).toInt().coerceIn(0, plannedMinutes)

    fun format(seconds: Long): String = "%02d:%02d".format(seconds / 60, seconds % 60)
}
