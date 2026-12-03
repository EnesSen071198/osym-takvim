package tr.osymtakvim.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Takip edilen (⭐) sınavlar. İlk açılışta KPSS ve YDS etiketli sınavlar
 * varsayılan olarak takibe alınır.
 */
object Favorites {
    private const val PREFS = "favoriler"
    private const val KEY_IDS = "ids"
    private const val KEY_INIT = "ilk-kurulum"
    private val DEFAULT_TAGS = setOf("kpss", "yds")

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
        if (!p.getBoolean(KEY_INIT, false)) {
            val defaults = ExamRepository.catalog(context).exams
                .filter { exam -> exam.tags.any { it in DEFAULT_TAGS } }
                .map { it.id }
                .toSet()
            p.edit().putStringSet(KEY_IDS, defaults).putBoolean(KEY_INIT, true).apply()
            return defaults
        }
        return p.getStringSet(KEY_IDS, emptySet())!!.toSet()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
