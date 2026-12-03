package tr.sinavtakip.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/** Hedef sınav modu: hedef sınav, haftalık hedef, çalışma kayıtları ve sayaç. */
data class StudyState(
    val targetId: String? = null,
    val weeklyGoalMinutes: Int = 600,
    val log: Map<LocalDate, Int> = emptyMap(),
    /** Sayaç çalışıyorsa başladığı an (epoch ms). */
    val runningSince: Long? = null,
    val lockScreen: Boolean = false,
)

object StudyStore {
    private const val PREFS = "hedef-modu"
    private const val K_TARGET = "hedef"
    private const val K_GOAL = "haftalik-hedef"
    private const val K_LOG = "kayitlar"
    private const val K_RUNNING = "sayac"
    private const val K_LOCK = "kilit-ekrani"

    private val state = MutableStateFlow<StudyState?>(null)

    fun flow(context: Context): StateFlow<StudyState?> {
        if (state.value == null) state.value = load(context)
        return state.asStateFlow()
    }

    fun current(context: Context): StudyState = state.value ?: load(context).also { state.value = it }

    fun setTarget(context: Context, id: String?) = update(context) { it.copy(targetId = id) }

    fun setWeeklyGoal(context: Context, minutes: Int) =
        update(context) { it.copy(weeklyGoalMinutes = minutes.coerceIn(60, 60 * 60)) }

    fun setLockScreen(context: Context, enabled: Boolean) = update(context) { it.copy(lockScreen = enabled) }

    fun start(context: Context, now: Long = System.currentTimeMillis()) =
        update(context) { if (it.runningSince == null) it.copy(runningSince = now) else it }

    fun stop(context: Context, now: Long = System.currentTimeMillis()) = update(context) { s ->
        val since = s.runningSince ?: return@update s
        val minutes = ((now - since) / 60_000L).toInt()
        s.copy(runningSince = null, log = s.log.plusMinutes(LocalDate.now(), minutes))
    }

    fun addMinutes(context: Context, minutes: Int) =
        update(context) { it.copy(log = it.log.plusMinutes(LocalDate.now(), minutes)) }

    private fun Map<LocalDate, Int>.plusMinutes(day: LocalDate, minutes: Int): Map<LocalDate, Int> {
        if (minutes <= 0) return this
        return this + (day to ((this[day] ?: 0) + minutes))
    }

    private fun update(context: Context, change: (StudyState) -> StudyState) {
        val next = change(current(context))
        save(context, next)
        state.value = next
    }

    private fun load(context: Context): StudyState {
        val p = prefs(context)
        val log = p.getString(K_LOG, "").orEmpty()
            .split(';')
            .mapNotNull { entry ->
                val parts = entry.split('=')
                if (parts.size != 2) return@mapNotNull null
                runCatching { LocalDate.parse(parts[0]) to parts[1].toInt() }.getOrNull()
            }
            .toMap()
        return StudyState(
            targetId = p.getString(K_TARGET, null),
            weeklyGoalMinutes = p.getInt(K_GOAL, 600),
            log = log,
            runningSince = p.getLong(K_RUNNING, 0L).takeIf { it > 0L },
            lockScreen = p.getBoolean(K_LOCK, false),
        )
    }

    private fun save(context: Context, s: StudyState) {
        prefs(context).edit()
            .putString(K_TARGET, s.targetId)
            .putInt(K_GOAL, s.weeklyGoalMinutes)
            .putString(K_LOG, s.log.entries.joinToString(";") { "${it.key}=${it.value}" })
            .putLong(K_RUNNING, s.runningSince ?: 0L)
            .putBoolean(K_LOCK, s.lockScreen)
            .apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
