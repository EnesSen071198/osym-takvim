package tr.sinavtakip.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tr.sinavtakip.core.MockExams
import tr.sinavtakip.core.MockResult

/** Deneme sınavı sonuçları (yalnızca cihazda). */
object MockStore {
    private const val PREFS = "denemeler"
    private const val K_LIST = "liste"
    private val state = MutableStateFlow<List<MockResult>?>(null)

    fun flow(context: Context): StateFlow<List<MockResult>?> {
        if (state.value == null) state.value = load(context)
        return state.asStateFlow()
    }

    fun add(context: Context, result: MockResult) = update(context) { it + result }

    fun remove(context: Context, result: MockResult) = update(context) { list ->
        val i = list.lastIndexOf(result)
        if (i < 0) list else list.toMutableList().also { it.removeAt(i) }
    }

    private fun update(context: Context, change: (List<MockResult>) -> List<MockResult>) {
        val next = change(state.value ?: load(context))
        prefs(context).edit().putString(K_LIST, MockExams.encode(next)).apply()
        state.value = next
    }

    private fun load(context: Context) = MockExams.decode(prefs(context).getString(K_LIST, "").orEmpty())

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
