package tr.sinavtakip.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/** Ham JSON kaydı (assets/sinav-takvimi.json). Tarihler ISO formatında: yyyy-MM-dd. */
@Serializable
data class ExamDto(
    val id: String,
    val ad: String,
    val sinav: List<String>,
    val basvuruBas: String? = null,
    val basvuruBit: String? = null,
    val gecBasvuruBas: String? = null,
    val gecBasvuruBit: String? = null,
    val sonuc: String? = null,
    val not: String? = null,
    val etiket: List<String> = emptyList(),
    val link: String? = null,
    val gecmis: List<String> = emptyList(),
)

@Serializable
data class CatalogDto(
    val kaynak: String,
    val kaynakUrl: String? = null,
    val guncelleme: String,
    val sinavlar: List<ExamDto>,
)

/** Uygulama içinde kullanılan, tarihleri çözülmüş sınav. */
data class Exam(
    val id: String,
    val name: String,
    val examDates: List<LocalDate>,
    val applicationStart: LocalDate?,
    val applicationEnd: LocalDate?,
    val lateStart: LocalDate?,
    val lateEnd: LocalDate?,
    val result: LocalDate?,
    val note: String?,
    val tags: Set<String>,
    /** Sınava özel resmi sayfa; yoksa resmi ana sayfa kullanılır. */
    val link: String? = null,
    /** Geçmiş yıl bilgileri (ör. "2026: 2.425.560 başvuru"). */
    val history: List<String> = emptyList(),
) {
    val firstExamDate: LocalDate get() = examDates.min()
    val lastExamDate: LocalDate get() = examDates.max()
}

data class Catalog(
    val source: String,
    val sourceUrl: String?,
    val updated: LocalDate,
    val exams: List<Exam>,
)

object CatalogParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): Catalog {
        val dto = json.decodeFromString(CatalogDto.serializer(), text)
        return Catalog(
            source = dto.kaynak,
            sourceUrl = dto.kaynakUrl,
            updated = LocalDate.parse(dto.guncelleme),
            exams = dto.sinavlar.map { it.toExam() }.sortedBy { it.firstExamDate },
        )
    }

    private fun String?.date(): LocalDate? = this?.let(LocalDate::parse)

    private fun ExamDto.toExam(): Exam {
        require(sinav.isNotEmpty()) { "$id: sınav tarihi yok" }
        return Exam(
            id = id,
            name = ad,
            examDates = sinav.map(LocalDate::parse).sorted(),
            applicationStart = basvuruBas.date(),
            applicationEnd = basvuruBit.date(),
            lateStart = gecBasvuruBas.date(),
            lateEnd = (gecBasvuruBit ?: gecBasvuruBas).date(),
            result = sonuc.date(),
            note = not,
            tags = etiket.toSet(),
            link = link,
            history = gecmis,
        )
    }
}
