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
import tr.sinavtakip.widget.refreshAllWidgets
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import tr.sinavtakip.MainActivity
import tr.sinavtakip.SinavTakipApp
import tr.sinavtakip.R
import tr.sinavtakip.core.Reminders
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** Her sabah 09:00 civarı: widget'ı yeniler, takip edilen sınavlar için bildirim atar. */
class DailyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        refreshAllWidgets(ctx)
        CountdownNotification.refresh(ctx)

        val today = LocalDate.now()
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_DAY, null) == today.toString()) return Result.success()

        val favorites = Favorites.ids(ctx)
        val exams = ExamRepository.catalog(ctx).exams.filter { it.id in favorites }
        Reminders.forDay(exams, today).forEachIndexed { i, r -> notify(ctx, i, r.title, r.text) }
        prefs.edit().putString(KEY_LAST_DAY, today.toString()).apply()
        return Result.success()
    }

    private fun notify(ctx: Context, index: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, SinavTakipApp.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify((title + LocalDate.now()).hashCode() + index, n)
    }

    companion object {
        private const val PREFS = "hatirlatma"
        private const val KEY_LAST_DAY = "son-gun"
        private const val WORK_NAME = "gunluk-kontrol"

        fun schedule(context: Context) {
            val now = LocalDateTime.now()
            var next = now.toLocalDate().atTime(LocalTime.of(9, 0))
            if (!next.isAfter(now)) next = next.plusDays(1)
            val request = PeriodicWorkRequestBuilder<DailyWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
