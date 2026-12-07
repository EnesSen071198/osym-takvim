package tr.sinavtakip

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import tr.sinavtakip.data.StudyStore
import tr.sinavtakip.widget.refreshStudyWidgets
import tr.sinavtakip.work.CountdownNotification
import tr.sinavtakip.work.DailyWorker

class SinavTakipApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        CountdownNotification.createChannel(this)
        DailyWorker.schedule(this)
        StudyStore.onChanged = { ctx -> appScope.launch { refreshStudyWidgets(ctx) } }
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    companion object {
        const val CHANNEL_ID = "sinav-hatirlatma"
    }
}
