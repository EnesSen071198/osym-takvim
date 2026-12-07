package tr.sinavtakip.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import tr.sinavtakip.data.WidgetSelections

/** Uygulamanın içinden widget'ı doğrudan ana ekrana ekler. */
object WidgetPinner {

    enum class Kind(val receiver: Class<*>, val factory: () -> GlanceAppWidget) {
        COUNTDOWN(CountdownWidgetReceiver::class.java, ::CountdownWidget),
        UPCOMING(UpcomingWidgetReceiver::class.java, ::UpcomingWidget),
        OPEN(OpenApplicationsWidgetReceiver::class.java, ::OpenApplicationsWidget),
        MULTI(MultiCountdownWidgetReceiver::class.java, ::MultiCountdownWidget),
        ALARM(AlarmWidgetReceiver::class.java, ::AlarmWidget),
        CALENDAR(CalendarWidgetReceiver::class.java, ::CalendarWidget),
        GOAL(DailyGoalWidgetReceiver::class.java, ::DailyGoalWidget),
        QUICK(QuickAddWidgetReceiver::class.java, ::QuickAddWidget),
        TIMER(TimerWidgetReceiver::class.java, ::TimerWidget),
        WEEKLY(WeeklyWidgetReceiver::class.java, ::WeeklyWidget);

        companion object {
            fun ofProvider(className: String): Kind? = entries.firstOrNull { it.receiver.name == className }
        }
    }

    fun isSupported(context: Context): Boolean =
        AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    /**
     * @param examIds widget'ta gösterilecek sınavlar; null ise ★ takip edilenler.
     * @return başlatma isteği gönderildiyse true (başlatıcı desteklemiyorsa false).
     */
    fun pin(context: Context, kind: Kind, examIds: Set<String>?): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        WidgetSelections.setPending(context, examIds)
        val callback = Intent(context, PinnedReceiver::class.java)
            .putExtra(EXTRA_KIND, kind.name)
            .putExtra(EXTRA_IDS, examIds?.toTypedArray() ?: emptyArray())
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        val pending = PendingIntent.getBroadcast(context, kind.ordinal, callback, flags)
        return manager.requestPinAppWidget(ComponentName(context, kind.receiver), null, pending)
    }

    internal const val EXTRA_KIND = "kind"
    internal const val EXTRA_IDS = "exam-ids"
}

/** Widget ana ekrana yerleşince çağrılır; seçimi o widget'a bağlar. */
class PinnedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val ids = intent.getStringArrayExtra(WidgetPinner.EXTRA_IDS)?.toSet().orEmpty()
        val kind = runCatching { WidgetPinner.Kind.valueOf(intent.getStringExtra(WidgetPinner.EXTRA_KIND).orEmpty()) }
            .getOrNull() ?: return
        // Yapılandırma ekranı seçimi zaten kaydettiyse üzerine yazma.
        if (WidgetSelections.get(context, id) == null) {
            WidgetSelections.set(context, id, ids.takeIf { it.isNotEmpty() })
        }
        WidgetSelections.takePending(context)
        val result = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                WidgetData.refresh(context, id, kind.factory())
            } catch (_: Exception) {
                // Widget henüz hazır değilse bir sonraki güncellemede seçim uygulanır.
            } finally {
                result.finish()
            }
        }
    }
}
