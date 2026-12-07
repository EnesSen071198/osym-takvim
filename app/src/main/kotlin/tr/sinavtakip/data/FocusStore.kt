package tr.sinavtakip.data

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tr.sinavtakip.core.FocusMath
import tr.sinavtakip.work.FocusWorker
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Çalışan bir odak seansı. Mola seansları çalışma süresine eklenmez. */
data class FocusSession(val startAt: Long, val endAt: Long, val minutes: Int, val isBreak: Boolean)

data class FocusState(
    val session: FocusSession? = null,
    /** Bugün tamamlanan odak seansı sayısı. */
    val doneToday: Int = 0,
)

object FocusStore {
    private const val PREFS = "odak"
    private const val WORK = "odak-seansi"
    private val state = MutableStateFlow<FocusState?>(null)

    fun flow(context: Context): StateFlow<FocusState?> {
        if (state.value == null) state.value = load(context)
        return state.asStateFlow()
    }

    fun start(context: Context, minutes: Int, isBreak: Boolean, now: Long = System.currentTimeMillis()) {
        val s = FocusSession(now, now + minutes * 60_000L, minutes, isBreak)
        save(context, s)
        val request = OneTimeWorkRequestBuilder<FocusWorker>()
            .setInitialDelay(minutes.toLong(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, request)
    }

    /** Erken durdur: çalışılan dakikayı kaydeder. */
    fun stop(context: Context, now: Long = System.currentTimeMillis()) {
        val s = current(context).session ?: return
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
        if (!s.isBreak) StudyStore.addMinutes(context, FocusMath.workedMinutes(s.startAt, now, s.minutes))
        save(context, null)
    }

    /** Süre dolunca (ekrandan ya da arka plan işinden) bir kez çağrılır. */
    fun complete(context: Context): FocusSession? {
        val s = current(context).session ?: return null
        if (!s.isBreak) {
            StudyStore.addMinutes(context, s.minutes)
            val p = prefs(context)
            val today = LocalDate.now().toString()
            val done = if (p.getString("gun", null) == today) p.getInt("tamam", 0) else 0
            p.edit().putString("gun", today).putInt("tamam", done + 1).apply()
        }
        save(context, null)
        return s
    }

    fun current(context: Context): FocusState = state.value ?: load(context).also { state.value = it }

    private fun save(context: Context, s: FocusSession?) {
        val e = prefs(context).edit()
        if (s == null) {
            e.remove("bas").remove("bit").remove("dk").remove("mola")
        } else {
            e.putLong("bas", s.startAt).putLong("bit", s.endAt).putInt("dk", s.minutes).putBoolean("mola", s.isBreak)
        }
        e.apply()
        state.value = load(context, s, useGiven = true)
    }

    private fun load(context: Context, given: FocusSession? = null, useGiven: Boolean = false): FocusState {
        val p = prefs(context)
        val session = if (useGiven) given else p.getLong("bit", 0L).takeIf { it > 0 }?.let {
            FocusSession(p.getLong("bas", 0L), it, p.getInt("dk", 25), p.getBoolean("mola", false))
        }
        val today = LocalDate.now().toString()
        val done = if (p.getString("gun", null) == today) p.getInt("tamam", 0) else 0
        return FocusState(session, done)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
