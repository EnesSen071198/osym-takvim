package tr.sinavtakip.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Takip edilen (⭐) sınavlar. Başta boştur; kullanıcı kendisi ekler. */
object Favorites {
    private const val PREFS = "favoriler"
    private const val KEY_IDS = "ids"

    private val state = MutableStateFlow<Set<String>?>(null)

    fun flow(context: Context): StateFlow<Set<String>?> {
        if (state.value == null) state.value = load(context)
        return state.asStateFlow()
    }

    fun ids(context: Context): Set<String> = state.value ?: load(context).also { state.value = it }

    fun toggle(context: Context, id: String) {
        val current = ids(context)
        val next = if (id in current) current - id else current + id
        prefs(context).edit().putStringSet(KEY_IDS, next).apply()
        state.value = next
    }

    private fun load(context: Context): Set<String> {
        val p = prefs(context)
        return p.getStringSet(KEY_IDS, emptySet())!!.toSet()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
