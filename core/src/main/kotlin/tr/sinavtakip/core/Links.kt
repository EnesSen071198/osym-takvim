package tr.sinavtakip.core

object Links {
    const val OFFICIAL_HOME = "https://www.osym.gov.tr/"
    /** Resmi aday işlemleri sistemi: başvurular buradan yapılır. */
    const val AIS = "https://ais.osym.gov.tr/"

    fun examPage(exam: Exam): String = exam.link ?: OFFICIAL_HOME
}
