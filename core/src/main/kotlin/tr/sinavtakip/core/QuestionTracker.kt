package tr.sinavtakip.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Bir günde bir derste çözülen sorular. */
data class QuestionEntry(
    val date: LocalDate,
    val subject: String,
    val correct: Int,
    val wrong: Int,
    val blank: Int = 0,
    /** Widget'tan doğru/yanlış ayrımı yapılmadan eklenen soru sayısı. */
    val quick: Int = 0,
) {
    val solved: Int get() = correct + wrong + blank + quick
    /** Doğru/yanlış/boş olarak işaretlenmiş soru sayısı (doğru oranının paydası). */
    val marked: Int get() = correct + wrong + blank
}

/** Ders bazında toplam. */
data class SubjectStat(
    val subject: String,
    val solved: Int,
    val correct: Int,
    val wrong: Int,
    val lastDay: LocalDate?,
    val marked: Int = solved,
) {
    /** Doğru oranı (0..1); işaretli soru yoksa null. */
    val accuracy: Double? get() = if (marked == 0) null else correct.toDouble() / marked
}

/** Bir günün özeti. */
data class DaySummary(
    val date: LocalDate,
    val solved: Int,
    val correct: Int,
    val wrong: Int,
    val subjects: Map<String, Int>,
    val marked: Int = solved,
) {
    val accuracy: Double? get() = if (marked == 0) null else correct.toDouble() / marked
}

/** Koçun tek bir önerisi. */
data class CoachTip(val emoji: String, val title: String, val text: String)

/** Hedef sınava göre ders listesi. */
object Subjects {
    fun forCategory(category: Category?): List<String> = when (category) {
        Category.KPSS -> listOf("Türkçe", "Matematik", "Tarih", "Coğrafya", "Vatandaşlık", "Güncel", "Eğitim Bilimleri", "Alan Bilgisi")
        Category.EKPSS -> listOf("Türkçe", "Matematik", "Tarih", "Coğrafya", "Vatandaşlık", "Güncel")
        Category.YKS, Category.MSU -> listOf(
            "Türkçe", "Matematik", "Geometri", "Fizik", "Kimya", "Biyoloji",
            "Edebiyat", "Tarih", "Coğrafya", "Felsefe", "Din Kültürü", "Yabancı Dil",
        )
        Category.ALES, Category.DGS -> listOf("Sayısal", "Sözel", "Geometri")
        Category.YDS, Category.E_YDS, Category.YOKDIL -> listOf("Kelime", "Gramer", "Cloze Test", "Cümle Tamamlama", "Çeviri", "Okuma", "Diyalog", "Paragraf")
        Category.MEB -> listOf("Türkçe", "Matematik", "Tarih", "Coğrafya", "Eğitim Bilimleri", "Mevzuat", "Alan Bilgisi")
        Category.HEALTH -> listOf("Temel Bilimler", "Klinik Bilimler", "Dahiliye", "Pediatri", "Cerrahi", "Kadın Doğum")
        Category.LAW -> listOf("Anayasa", "İdare", "Medeni", "Borçlar", "Ticaret", "Ceza", "Usul", "İş Hukuku")
        else -> listOf("Türkçe", "Matematik", "Genel Kültür", "Yabancı Dil")
    }
}

object QuestionTracker {

    fun day(entries: List<QuestionEntry>, date: LocalDate): DaySummary {
        val list = entries.filter { it.date == date }
        return DaySummary(
            date = date,
            solved = list.sumOf { it.solved },
            correct = list.sumOf { it.correct },
            wrong = list.sumOf { it.wrong },
            subjects = list.groupBy { it.subject }.mapValues { (_, v) -> v.sumOf { it.solved } },
            marked = list.sumOf { it.marked },
        )
    }

    /** Son [days] gün, eskiden yeniye. */
    fun lastDays(entries: List<QuestionEntry>, today: LocalDate, days: Int): List<DaySummary> =
        (days - 1 downTo 0).map { day(entries, today.minusDays(it.toLong())) }

    /** Soru çözülen günler, yeniden eskiye. */
    fun history(entries: List<QuestionEntry>): List<DaySummary> =
        entries.map { it.date }.distinct().sortedDescending().map { day(entries, it) }

    /** Ders bazında toplamlar; [since] verilirse o günden sonrası. */
    fun bySubject(entries: List<QuestionEntry>, subjects: List<String>, since: LocalDate? = null): List<SubjectStat> {
        val filtered = if (since == null) entries else entries.filter { !it.date.isBefore(since) }
        val names = (subjects + filtered.map { it.subject }).distinct()
        return names.map { name ->
            val list = filtered.filter { it.subject == name }
            SubjectStat(
                subject = name,
                solved = list.sumOf { it.solved },
                correct = list.sumOf { it.correct },
                wrong = list.sumOf { it.wrong },
                lastDay = entries.filter { it.subject == name }.maxOfOrNull { it.date },
                marked = list.sumOf { it.marked },
            )
        }
    }

    /** Art arda soru çözülen gün sayısı (bugün çözülmediyse dünden geriye). */
    fun streak(entries: List<QuestionEntry>, today: LocalDate): Int {
        val days = entries.filter { it.solved > 0 }.map { it.date }.toSet()
        var d = if (today in days) today else today.minusDays(1)
        var n = 0
        while (d in days) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    /**
     * Koç önerileri: bugünkü hedef, zayıf ders, ihmal edilen ders, seri ve sınava kalan süre.
     * @param daysLeft hedef sınava kalan gün (hedef yoksa null)
     */
    fun coach(
        entries: List<QuestionEntry>,
        subjects: List<String>,
        today: LocalDate,
        dailyGoal: Int,
        daysLeft: Long?,
    ): List<CoachTip> {
        val tips = mutableListOf<CoachTip>()
        val todaySum = day(entries, today)
        val week = bySubject(entries, subjects, since = today.minusDays(6))
        val streak = streak(entries, today)

        // 1) Bugünkü hedef
        val left = dailyGoal - todaySum.solved
        tips += when {
            todaySum.solved == 0 -> CoachTip("🎯", "Bugün henüz başlamadın", "Günlük hedefin $dailyGoal soru. Küçük bir blokla başla: 20 soru, sonra mola.")
            left > 0 -> CoachTip("💪", "Hedefe $left soru kaldı", "Bugün ${todaySum.solved} soru çözdün. Biraz daha devam et, hedefin $dailyGoal.")
            else -> CoachTip("🏆", "Bugünkü hedef tamam", "${todaySum.solved} soru çözdün. Yanlışlarını not alıp tekrar etmeyi unutma.")
        }

        // 2) En zayıf ders (son 7 günde en az 20 soru çözülenler arasında)
        val weakest = week.filter { it.marked >= 20 }.minByOrNull { it.accuracy ?: 1.0 }
        if (weakest != null && (weakest.accuracy ?: 1.0) < 0.7) {
            val pct = ((weakest.accuracy ?: 0.0) * 100).roundToInt()
            tips += CoachTip(
                "📉",
                "${weakest.subject} biraz zayıf (%$pct doğru)",
                "Bu hafta ${weakest.subject} için önce konu tekrarı yap, sonra 20 soruluk kısa testlerle devam et.",
            )
        }

        // 3) İhmal edilen ders
        val neglected = subjects
            .map { s -> s to entries.filter { it.subject == s }.maxOfOrNull { it.date } }
            .filter { (_, last) -> last == null || ChronoUnit.DAYS.between(last, today) >= 4 }
        if (entries.isNotEmpty() && neglected.isNotEmpty()) {
            val (name, last) = neglected.first()
            tips += CoachTip(
                "🔁",
                "$name derse ara verme",
                if (last == null) "$name için henüz soru girmedin. Bugün 15–20 soru ekle."
                else "$name için son soru ${ChronoUnit.DAYS.between(last, today)} gün önce. Bugün kısa bir tekrar yap.",
            )
        }

        // 4) Seri
        if (streak >= 3) {
            tips += CoachTip("🔥", "$streak gündür ara vermedin", "Bu ritmi koru. Düzenli çalışmak, bir günde çok çalışmaktan daha etkili.")
        } else if (streak == 0 && entries.isNotEmpty()) {
            tips += CoachTip("⏰", "Seri bozuldu", "Dün soru girmedin. Bugün az da olsa çöz, seriyi yeniden başlat.")
        }

        // 5) Sınava kalan süre
        if (daysLeft != null && daysLeft >= 0) {
            val avg = lastDays(entries, today, 7).sumOf { it.solved } / 7
            tips += when {
                daysLeft <= 7 -> CoachTip("🧘", "Sınava $daysLeft gün kaldı", "Yeni konu yerine deneme çöz ve yanlışlarını tekrar et. Uykuna dikkat et.")
                daysLeft <= 30 -> CoachTip("📝", "Son 30 gün", "Haftada en az 2 deneme çöz. Son 7 günde ortalaman günde $avg soru.")
                else -> CoachTip("📅", "Sınava $daysLeft gün var", "Son 7 günde ortalaman günde $avg soru. Bu tempoyla sınava kadar yaklaşık ${avg * daysLeft} soru çözersin.")
            }
        }
        return tips
    }

    // ---- Kayıt biçimi: tarih|ders|doğru|yanlış|boş ; ... ----

    fun encode(entries: List<QuestionEntry>): String =
        entries.joinToString(";") { "${it.date}|${it.subject.replace('|', '/').replace(';', ',')}|${it.correct}|${it.wrong}|${it.blank}|${it.quick}" }

    fun decode(text: String): List<QuestionEntry> =
        text.split(';').mapNotNull { row ->
            val p = row.split('|')
            if (p.size !in 5..6) return@mapNotNull null
            runCatching {
                QuestionEntry(LocalDate.parse(p[0]), p[1], p[2].toInt(), p[3].toInt(), p[4].toInt(), p.getOrNull(5)?.toInt() ?: 0)
            }.getOrNull()
        }
}
