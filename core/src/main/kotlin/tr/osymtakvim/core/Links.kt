package tr.osymtakvim.core

object Links {
    const val OSYM_HOME = "https://www.osym.gov.tr/"
    /** ÖSYM Aday İşlemleri Sistemi: başvurular buradan yapılır. */
    const val AIS = "https://ais.osym.gov.tr/"

    fun examPage(exam: Exam): String = exam.link ?: OSYM_HOME
}
