package tr.osymtakvim.data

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

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
