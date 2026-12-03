package tr.sinavtakip.data

import android.content.Context

/** Sınav günü kontrol listesinde işaretlenen maddeler (sınav başına). */
object ChecklistStore {
    private const val PREFS = "kontrol-listesi"

    fun checked(context: Context, examId: String): Set<Int> =
        prefs(context).getStringSet(examId, emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()

    fun toggle(context: Context, examId: String, index: Int): Set<Int> {
        val current = checked(context, examId)
        val next = if (index in current) current - index else current + index
        prefs(context).edit().putStringSet(examId, next.map { it.toString() }.toSet()).apply()
        return next
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
