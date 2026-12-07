package tr.sinavtakip.data

import android.content.Context

/**
 * Her widget için kullanıcının seçtiği sınavlar.
 * Seçim yoksa (null) widget ★ ile takip edilen sınavları gösterir.
 */
object WidgetSelections {
    private const val PREFS = "widget-secimleri"

    private fun key(appWidgetId: Int) = "w-$appWidgetId"

    fun get(context: Context, appWidgetId: Int): Set<String>? =
        prefs(context).getStringSet(key(appWidgetId), null)?.toSet()?.takeIf { it.isNotEmpty() }

    fun set(context: Context, appWidgetId: Int, examIds: Set<String>?) {
        val edit = prefs(context).edit()
        if (examIds.isNullOrEmpty()) edit.remove(key(appWidgetId)) else edit.putStringSet(key(appWidgetId), examIds)
        edit.apply()
    }

    fun remove(context: Context, appWidgetIds: IntArray) {
        val edit = prefs(context).edit()
        appWidgetIds.forEach { edit.remove(key(it)) }
        edit.apply()
    }

    // Uygulama içinden "Ana ekrana ekle" denince seçim, widget id'si belli olana kadar burada bekler.
    private const val PENDING = "pending-ids"
    private const val PENDING_AT = "pending-at"

    fun setPending(context: Context, examIds: Set<String>?) {
        prefs(context).edit()
            .putStringSet(PENDING, examIds.orEmpty())
            .putLong(PENDING_AT, System.currentTimeMillis())
            .apply()
    }

    /** Son 2 dakikada bekleyen bir seçim varsa onu döndürür ve siler. Boş küme: ★ otomatik. */
    fun takePending(context: Context): Set<String>? {
        val p = prefs(context)
        if (!p.contains(PENDING_AT)) return null
        val fresh = System.currentTimeMillis() - p.getLong(PENDING_AT, 0) < 2 * 60_000
        val ids = p.getStringSet(PENDING, emptySet())?.toSet().orEmpty()
        p.edit().remove(PENDING).remove(PENDING_AT).apply()
        return if (fresh) ids else null
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
