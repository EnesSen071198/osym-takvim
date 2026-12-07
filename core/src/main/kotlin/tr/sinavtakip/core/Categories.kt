package tr.sinavtakip.core

/** Sınav kategorileri. Kategori, sınav kimliğinden (id) çıkarılır. */
enum class Category(val label: String, val emoji: String, val colorHex: Long) {
    KPSS("KPSS", "🏛️", 0xFF2563EB),
    EKPSS("EKPSS", "♿", 0xFF0891B2),
    YKS("YKS", "🎓", 0xFFDB2777),
    ALES("ALES", "📊", 0xFF7C3AED),
    DGS("DGS", "🔁", 0xFF9333EA),
    YDS("YDS", "🌍", 0xFF059669),
    E_YDS("e-YDS", "💻", 0xFF0D9488),
    YOKDIL("YÖKDİL", "📘", 0xFF16A34A),
    MEB("AGS / ÖABT", "🍎", 0xFFEA580C),
    MSU("MSÜ", "🎖️", 0xFF4D7C0F),
    HEALTH("Sağlık", "🩺", 0xFFDC2626),
    LAW("Hukuk", "⚖️", 0xFF92400E),
    YOS("YÖS", "🌐", 0xFF0284C7),
    OTHER("Diğer", "📌", 0xFF64748B);

    companion object {
        fun of(examId: String): Category {
            val id = examId.lowercase()
            return when {
                "ekpss" in id -> EKPSS
                "kpss" in id -> KPSS
                "yks" in id -> YKS
                "ales" in id -> ALES
                "dgs" in id -> DGS
                "e-yds" in id -> E_YDS
                "yokdil" in id -> YOKDIL
                "yds" in id && "ydus" !in id -> YDS
                "meb-ags" in id || "oabt" in id || "meb-ekys" in id -> MEB
                "msu" in id -> MSU
                listOf("tus", "dus", "ydus", "eus").any { Regex("(^|-)$it(-|$)").containsMatchIn(id) } -> HEALTH
                "hmgs" in id || "iyos" in id -> LAW
                "yos" in id -> YOS
                else -> OTHER
            }
        }
    }
}

val Exam.category: Category get() = Category.of(id)
