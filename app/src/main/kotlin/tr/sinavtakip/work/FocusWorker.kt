package tr.sinavtakip.work

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import tr.sinavtakip.MainActivity
import tr.sinavtakip.R
import tr.sinavtakip.SinavTakipApp
import tr.sinavtakip.data.FocusStore

/** Odak seansı bitince: süreyi kaydeder ve bildirim gösterir. */
class FocusWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val session = FocusStore.current(ctx).session ?: return Result.success()
        if (System.currentTimeMillis() < session.endAt - 5_000) return Result.success()
        val done = FocusStore.complete(ctx) ?: return Result.success()
        notify(
            ctx,
            if (done.isBreak) "Mola bitti ☕" else "Odak seansı tamam 🎯",
            if (done.isBreak) "Hazırsan yeni bir odak seansı başlat." else "${done.minutes} dakika çalışma kaydedildi. Şimdi kısa bir mola ver.",
        )
        return Result.success()
    }

    private fun notify(ctx: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            ctx, 7,
            Intent(ctx, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, 4),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, SinavTakipApp.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(4242, n)
    }
}
