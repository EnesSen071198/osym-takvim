package tr.sinavtakip.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import tr.sinavtakip.MainActivity
import tr.sinavtakip.R
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.tr
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import tr.sinavtakip.data.StudyStore
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Kilit ekranında ve bildirim panelinde sabit duran "X gün kaldı" bildirimi.
 * Hedef sınav varsa onu, yoksa en yakın takip edilen sınavı gösterir.
 */
object CountdownNotification {
    const val CHANNEL_ID = "kalan-gun"
    private const val ID = 4242

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Kalan gün (kilit ekranı)", NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun refresh(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        val state = StudyStore.current(context)
        if (!state.lockScreen) {
            manager.cancel(ID)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val today = LocalDate.now()
        val (exam, date) = pick(context, state.targetId, today) ?: run {
            manager.cancel(ID)
            return
        }
        val days = ChronoUnit.DAYS.between(today, date)
        val title = if (days == 0L) "${exam.name}: bugün!" else "${exam.name}: $days gün kaldı"
        val open = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("Sınav: ${date.tr()}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .build()
        manager.notify(ID, notification)
    }

    private fun pick(context: Context, targetId: String?, today: LocalDate): Pair<Exam, LocalDate>? {
        val exams = ExamRepository.catalog(context).exams
        fun nextExamDate(e: Exam) = e.examDates.firstOrNull { !it.isBefore(today) }
        exams.firstOrNull { it.id == targetId }?.let { e -> nextExamDate(e)?.let { return e to it } }
        val favorites = Favorites.ids(context)
        return exams.filter { it.id in favorites }
            .mapNotNull { e -> nextExamDate(e)?.let { e to it } }
            .minByOrNull { it.second }
    }
}
