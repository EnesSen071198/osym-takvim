package tr.sinavtakip.core

/** Bir testin (bölümün) adı ve soru sayısı. */
data class Section(val name: String, val questions: Int)

/** Hesaplayıcının girdilere göre ürettiği bir sonuç satırı. */
data class ScoreLine(val label: String, val value: String, val exact: Boolean)

/**
 * Bir sınav için puan hesaplayıcı tanımı.
 * @param wrongPenalty kaç yanlışın bir doğruyu götürdüğü (null: yanlış doğruyu götürmez)
 */
data class ScoreSpec(
    val id: String,
    val name: String,
    val category: Category,
    val sections: List<Section>,
    val wrongPenalty: Int?,
    val note: String,
    val score: (nets: List<Double>, corrects: List<Int>) -> List<ScoreLine> = { _, _ -> emptyList() },
) {
    fun net(correct: Int, wrong: Int): Double =
        if (wrongPenalty == null) correct.toDouble() else correct - wrong.toDouble() / wrongPenalty
}

private fun Double.f2() = String.format(java.util.Locale.forLanguageTag("tr-TR"), "%.2f", this)

private const val STANDARD_NOTE =
    "Resmi puan, o oturuma girenlerin ortalaması ve standart sapmasıyla hesaplanır. Bu yüzden burada yalnızca net hesaplanır; netini önceki yılların puan-net tablolarıyla karşılaştırabilirsin."

private val YDS_LIKE: (List<Double>, List<Int>) -> List<ScoreLine> = { _, c ->
    val score = c[0] * 100.0 / 80
    listOf(
        ScoreLine("Puan", score.f2(), exact = true),
        ScoreLine("Seviye", ScoreCalculator.ydsLevel(score), exact = true),
    )
}

/** HMGS / İYÖS: yanlış götürmez, eşik 70. */
private val LAW_SCORE: (List<Double>, List<Int>) -> List<ScoreLine> = { _, c ->
    val total = c.sum()
    listOf(
        ScoreLine("Toplam doğru", "$total / 120", exact = true),
        ScoreLine("Eski kurala göre puan (doğru ÷ 120 × 100)", (total * 100.0 / 120).f2(), exact = false),
    )
}

private fun aleslike(base: Triple<Double, Double, Double>, say: Triple<Double, Double, Double>, soz: Triple<Double, Double, Double>):
    (List<Double>, List<Int>) -> List<ScoreLine> = { n, _ ->
    val s = n[0]
    val v = n[1]
    listOf(
        ScoreLine("Sayısal (SAY)", (base.first + say.first * s + soz.first * v).coerceIn(0.0, 100.0).f2(), exact = false),
        ScoreLine("Sözel (SÖZ)", (base.second + say.second * s + soz.second * v).coerceIn(0.0, 100.0).f2(), exact = false),
        ScoreLine("Eşit Ağırlık (EA)", (base.third + say.third * s + soz.third * v).coerceIn(0.0, 100.0).f2(), exact = false),
    )
}

private val KPSS_P3: (List<Double>, List<Int>) -> List<ScoreLine> = { n, _ ->
    val est = ScoreCalculator.kpssP3(n.sum())
    val text = when {
        est.low <= 0.0 -> "< ${est.high.toInt()}"
        est.high >= 100.0 -> "${est.low.toInt()}+"
        else -> "${est.low.toInt()} – ${est.high.toInt()}"
    }
    listOf(ScoreLine("Yaklaşık P3", text, exact = false))
}

/** EKPSS için önceki yıllara dayanan kaba net → puan aralıkları (60 soru üzerinden). */
private val EKPSS_TABLE = listOf(
    30.0 to (60.0 to 70.0),
    42.5 to (75.0 to 85.0),
    50.0 to (88.0 to 95.0),
    60.0 to (97.0 to 100.0),
)

internal fun ekpssEstimate(net: Double): Pair<Double, Double>? {
    if (net < EKPSS_TABLE.first().first) return null
    val i = EKPSS_TABLE.indexOfLast { it.first <= net }.coerceAtMost(EKPSS_TABLE.lastIndex - 1)
    val (x0, r0) = EKPSS_TABLE[i]
    val (x1, r1) = EKPSS_TABLE[i + 1]
    val t = ((net - x0) / (x1 - x0)).coerceIn(0.0, 1.0)
    return (r0.first + t * (r1.first - r0.first)) to (r0.second + t * (r1.second - r0.second))
}

private val EKPSS_SCORE: (List<Double>, List<Int>) -> List<ScoreLine> = { n, _ ->
    val gy = n[0] + n[1]
    val total = n.sum()
    val est = ekpssEstimate(total)
    listOf(
        ScoreLine("Genel Yetenek neti", "${gy.f2()} / 30", exact = true),
        ScoreLine("Genel Kültür neti", "${n[2].f2()} / 30", exact = true),
        ScoreLine(
            "Kaba puan tahmini",
            if (est == null) "< 60" else "${est.first.toInt()} – ${est.second.toInt()}",
            exact = false,
        ),
    )
}

object ScoreSpecs {
    val all: List<ScoreSpec> = listOf(
        ScoreSpec(
            "kpss-lisans", "KPSS Lisans (P3)", Category.KPSS,
            listOf(Section("Genel Yetenek", 60), Section("Genel Kültür", 60)), 4,
            "Aralık son yılların ortalamasına dayanan yaklaşık bir tahmindir. Resmi net-puan tablosu yayımlanmaz.",
            KPSS_P3,
        ),
        ScoreSpec(
            "kpss-onlisans", "KPSS Ön Lisans (P93)", Category.KPSS,
            listOf(Section("Genel Yetenek", 60), Section("Genel Kültür", 60)), 4, STANDARD_NOTE,
        ),
        ScoreSpec(
            "kpss-ortaogretim", "KPSS Ortaöğretim (P94)", Category.KPSS,
            listOf(Section("Genel Yetenek", 60), Section("Genel Kültür", 60)), 4, STANDARD_NOTE,
        ),
        ScoreSpec(
            "kpss-a", "KPSS A Grubu (alan testleri)", Category.KPSS,
            listOf(
                Section("Hukuk", 40), Section("İktisat", 40), Section("Maliye", 40), Section("Muhasebe", 40),
                Section("İşletme", 40), Section("Çalışma Ekonomisi", 40), Section("İstatistik", 40), Section("Kamu Yönetimi", 40),
                Section("Uluslararası İlişkiler", 40),
            ), 4, STANDARD_NOTE + " Girmediğin testleri boş bırak.",
        ),
        ScoreSpec(
            "ekpss", "EKPSS", Category.EKPSS,
            listOf(Section("Türkçe", 15), Section("Matematik", 15), Section("Genel Kültür", 30)), 4,
            "EKPSS'de 60 soru var: Genel Yetenek 30 (Türkçe 15, Matematik 15), Genel Kültür 30 (Tarih 10, Vatandaşlık 6, Coğrafya 5, Türk Kültürü 3, Güncel 6). 4 yanlış 1 doğruyu götürür. P1 (ortaöğretim), P2 (önlisans) ve P3 (lisans) aynı sınavdan, adayların ortalamasına göre hesaplanır; buradaki puan önceki yıllara dayanan kaba bir tahmindir.",
            EKPSS_SCORE,
        ),
        ScoreSpec(
            "tyt", "YKS – TYT", Category.YKS,
            listOf(Section("Türkçe", 40), Section("Sosyal Bilimler", 20), Section("Temel Matematik", 40), Section("Fen Bilimleri", 20)),
            4, STANDARD_NOTE,
        ),
        ScoreSpec(
            "ayt-say", "YKS – AYT Sayısal", Category.YKS,
            listOf(Section("Matematik", 40), Section("Fizik", 14), Section("Kimya", 13), Section("Biyoloji", 13)), 4, STANDARD_NOTE,
        ),
        ScoreSpec(
            "ayt-ea", "YKS – AYT Eşit Ağırlık", Category.YKS,
            listOf(Section("Matematik", 40), Section("Edebiyat", 24), Section("Tarih-1", 10), Section("Coğrafya-1", 6)), 4, STANDARD_NOTE,
        ),
        ScoreSpec(
            "ayt-soz", "YKS – AYT Sözel", Category.YKS,
            listOf(
                Section("Edebiyat", 24), Section("Tarih-1", 10), Section("Coğrafya-1", 6), Section("Tarih-2", 11),
                Section("Coğrafya-2", 11), Section("Felsefe Grubu", 12), Section("Din Kültürü", 6),
            ), 4, STANDARD_NOTE,
        ),
        ScoreSpec("ydt", "YKS – YDT (Dil)", Category.YKS, listOf(Section("Yabancı Dil", 80)), 4, STANDARD_NOTE),
        ScoreSpec(
            "ales", "ALES", Category.ALES,
            listOf(Section("Sayısal", 50), Section("Sözel", 50)), 4,
            "Yaklaşık puan, yaygın kullanılan katsayılarla hesaplanır (± birkaç puan sapabilir). Resmi puan oturumun istatistiklerine göre belirlenir.",
            aleslike(Triple(47.433, 40.910, 45.408), Triple(0.775, 0.270, 0.518), Triple(0.325, 0.775, 0.652)),
        ),
        ScoreSpec("dgs", "DGS", Category.DGS, listOf(Section("Sayısal", 50), Section("Sözel", 50)), 4, STANDARD_NOTE + " Yerleştirme puanına ÖBP de eklenir."),
        ScoreSpec("yds", "YDS", Category.YDS, listOf(Section("Yabancı Dil", 80)), null, "80 soru, her doğru 1,25 puan; yanlış doğruyu götürmez. Hesap kesindir.", YDS_LIKE),
        ScoreSpec("e-yds", "e-YDS", Category.E_YDS, listOf(Section("Yabancı Dil", 80)), null, "80 soru, her doğru 1,25 puan; yanlış doğruyu götürmez. Hesap kesindir.", YDS_LIKE),
        ScoreSpec("yokdil", "YÖKDİL / e-YÖKDİL", Category.YOKDIL, listOf(Section("Yabancı Dil", 80)), null, "80 soru, her doğru 1,25 puan; yanlış doğruyu götürmez. Hesap kesindir.", YDS_LIKE),
        ScoreSpec(
            "ags", "MEB-AGS", Category.MEB,
            listOf(
                Section("Sözel Yetenek", 15), Section("Sayısal Yetenek", 15), Section("Tarih", 6), Section("Türkiye Coğrafyası", 6),
                Section("Eğitimin Temelleri", 30), Section("Mevzuat", 8),
            ), 4, STANDARD_NOTE + " Herhangi bir testte net 0 olursa puan hesaplanmaz.",
        ),
        ScoreSpec("oabt", "ÖABT (Alan Bilgisi)", Category.MEB, listOf(Section("Alan Bilgisi ve Alan Eğitimi", 50)), 4, STANDARD_NOTE),
        ScoreSpec(
            "msu", "MSÜ", Category.MSU,
            listOf(Section("Türkçe", 40), Section("Sosyal Bilimler", 20), Section("Temel Matematik", 40), Section("Fen Bilimleri", 20)),
            4, STANDARD_NOTE,
        ),
        ScoreSpec("tus", "TUS", Category.HEALTH, listOf(Section("Temel Tıp Bilimleri", 120), Section("Klinik Tıp Bilimleri", 120)), 4, STANDARD_NOTE),
        ScoreSpec("dus", "DUS", Category.HEALTH, listOf(Section("Temel Bilimler", 40), Section("Klinik Bilimler", 80)), 4, STANDARD_NOTE),
        ScoreSpec(
            "hmgs", "HMGS (Hukuk Mesleklerine Giriş)", Category.LAW, listOf(Section("Tüm testler", 120)), null,
            "Yanlış doğruyu götürmez, geçme puanı 70. 2026/2'den itibaren puan oturumun ortalamasına göre hesaplanıyor; eski kurala göre 84 doğru 70 puan ederdi.",
            LAW_SCORE,
        ),
        ScoreSpec(
            "iyos", "İYÖS (İdari Yargı Ön Sınavı)", Category.LAW, listOf(Section("Tüm testler", 120)), null,
            "Yanlış doğruyu götürmez, geçme puanı 70. Puan oturumun ortalamasına göre hesaplanıyor; eski kurala göre 84 doğru 70 puan ederdi.",
            LAW_SCORE,
        ),
    )

    fun byCategory(category: Category) = all.filter { it.category == category }
}
