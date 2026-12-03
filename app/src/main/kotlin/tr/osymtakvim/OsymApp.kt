package tr.osymtakvim

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import tr.osymtakvim.work.CountdownNotification
import tr.osymtakvim.work.DailyWorker

class OsymApp : Application() {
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
