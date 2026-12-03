package tr.sinavtakip

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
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
    }

    companion object {
        const val CHANNEL_ID = "sinav-hatirlatma"
    }
}
