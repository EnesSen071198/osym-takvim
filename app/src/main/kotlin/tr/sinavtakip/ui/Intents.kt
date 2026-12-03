package tr.sinavtakip.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import java.time.LocalDate
import java.time.ZoneOffset

fun Context.openUrl(url: String) = safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

/** Telefonun takvim uygulamasında tüm gün sürecek bir etkinlik taslağı açar. */
fun Context.addToCalendar(title: String, date: LocalDate, description: String) {
    // Tüm gün etkinlikleri UTC gece yarısı ile verilmeli.
    val start = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    val end = date.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, title)
        .putExtra(CalendarContract.Events.DESCRIPTION, description)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
    safeStart(intent)
}

private fun Context.safeStart(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, "Bunu açacak uygulama bulunamadı", Toast.LENGTH_SHORT).show()
    }
}
