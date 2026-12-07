package tr.sinavtakip.core

object Links {
    /** Resmi sınav takvimi sayfası (kök adres zaman zaman duyuru sayfası gösterdiği için bunu kullanıyoruz). */
    const val OFFICIAL_HOME = "https://www.osym.gov.tr/Sayfa/SinavTakvimi/tr-TR"
    /** Resmi aday işlemleri sistemi: başvurular buradan yapılır. */
    const val AIS = "https://ais.osym.gov.tr/"

    private const val GROUP = "https://www.osym.gov.tr/SinavGrubu/Index/"

    /** Sınav kimliğindeki anahtar → resmi sınav grubu sayfa numarası. Daha uzun anahtarlar önce denenir. */
    private val GROUPS = listOf(
        "dib-mbsts" to 47,
        "meb-ekys" to 25,
        "meb-ags" to 15,
        "oabt" to 15,
        "e-yokdil" to 12,
        "yokdil" to 12,
        "e-yds" to 7,
        "ydus" to 10,
        "yds" to 7,
        "tr-yos" to 13,
        "ozyes" to 17,
        "iyos" to 18,
        "ekpss" to 3,
        "kpss" to 3,
        "ales" to 5,
        "dgs" to 8,
        "yks" to 2,
        "tus" to 6,
        "dus" to 9,
        "eus" to 11,
        "msu" to 27,
        "hmgs" to 19,
    )

    /** Sınavın kendi resmi sayfası; bilinmiyorsa resmi sınav takvimi. */
    fun examPage(exam: Exam): String {
        exam.link?.let { return it }
        val parts = exam.id.lowercase().split('-').filter { p -> p.isNotEmpty() && p.any { !it.isDigit() } }
        val key = parts.joinToString("-")
        for ((name, n) in GROUPS) {
            val tokens = name.split('-')
            if (parts.windowed(tokens.size).any { it == tokens } || key == name) return GROUP + n
        }
        return OFFICIAL_HOME
    }
}
