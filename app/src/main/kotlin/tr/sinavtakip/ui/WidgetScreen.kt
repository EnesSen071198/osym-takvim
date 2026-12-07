package tr.sinavtakip.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tr.sinavtakip.core.ExamStatus
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import tr.sinavtakip.widget.WidgetPinner
import java.time.LocalDate

/** Widget çeşitleri ve uygulamanın içinden ana ekrana ekleme. */
@Composable
fun WidgetScreen() {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val exams = remember { ExamRepository.catalog(context).exams.filterNot { ExamStatus.isPast(it, today) } }
    val supported = remember { WidgetPinner.isSupported(context) }
    var picker by remember { mutableStateOf<WidgetPinner.Kind?>(null) }

    fun pin(kind: WidgetPinner.Kind, ids: Set<String>?) {
        val ok = WidgetPinner.pin(context, kind, ids)
        Toast.makeText(
            context,
            if (ok) "Açılan pencerede \"Ekle\"ye bas, widget ana ekrana yerleşir." else MANUAL_HINT,
            Toast.LENGTH_LONG,
        ).show()
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(
                title = "Widget'lar",
                subtitle = "Çalışma Odam ve sınav widget'larını tek dokunuşla ana ekranına ekle.",
                colors = listOf(Brand.teal, Brand.indigo),
            )
        }
        if (!supported) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.padding(16.dp),
                ) { Text("ℹ️ $MANUAL_HINT", Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall) }
            }
        }
        item { SectionTitle("🏠 Çalışma Odam", "Her gün baktığın çalışma widget'ları") }
        item {
            WidgetCard(
                title = "Bugünkü soru hedefi",
                description = "Bugün kaç soru çözdüğün, serin ve koçun önerisi. Dokununca Hedef ekranı açılır.",
                accent = Brand.indigo,
                preview = { GoalPreview() },
                primary = "Ana ekrana ekle" to { pin(WidgetPinner.Kind.GOAL, null) },
                secondary = null,
                enabled = supported,
            )
        }
        item {
            WidgetCard(
                title = "Hızlı soru ekle",
                description = "Ders seç, +5 / +10 / +20 / +40 ile uygulamayı açmadan soru ekle.",
                accent = Brand.indigo,
                preview = { QuickPreview() },
                primary = "Ana ekrana ekle" to { pin(WidgetPinner.Kind.QUICK, null) },
                secondary = null,
                enabled = supported,
            )
        }
        item {
            WidgetCard(
                title = "Çalışma sayacı",
                description = "Tek dokunuşla başlat ve durdur. Süre Hedef ekranına kaydedilir.",
                accent = Brand.violet,
                preview = { TimerPreview() },
                primary = "Ana ekrana ekle" to { pin(WidgetPinner.Kind.TIMER, null) },
                secondary = null,
                enabled = supported,
            )
        }
        item {
            WidgetCard(
                title = "Haftalık ilerleme",
                description = "Son 7 günde çözdüğün soruların grafiği.",
                accent = Brand.indigo,
                preview = { WeeklyPreview() },
                primary = "Ana ekrana ekle" to { pin(WidgetPinner.Kind.WEEKLY, null) },
                secondary = null,
                enabled = supported,
            )
        }
        item { SectionTitle("📅 Sınav widget'ları", "Seçtiğin sınavlar ve tarihler") }
        item {
            WidgetCard(
                title = "Geri sayım",
                description = "Tek bir sınava kalan günü büyük olarak gösterir. 2×2 boyutunda.",
                accent = Brand.indigo,
                preview = { CountdownPreview() },
                primary = "Sınav seç ve ekle" to { picker = WidgetPinner.Kind.COUNTDOWN },
                secondary = "★ En yakın takip ettiğim" to { pin(WidgetPinner.Kind.COUNTDOWN, null) },
                enabled = supported,
            )
        }
        item {
            WidgetCard(
                title = "Çoklu geri sayım",
                description = "3 sınava kadar yan yana, her biri kendi kategori renginde.",
                accent = Brand.pink,
                preview = { MultiPreview() },
                primary = "Sınavları seç ve ekle" to { picker = WidgetPinner.Kind.MULTI },
                secondary = "★ Takip ettiklerim" to { pin(WidgetPinner.Kind.MULTI, null) },
                enabled = supported,
            )
        }
        item {
            WidgetCard(
                title = "Sınav listesi",
                description = "Seçtiğin sınavları tarih sırasıyla, kalan günleriyle listeler. 3×2 boyutunda.",
                accent = Brand.violet,
                preview = { ListPreview(listOf("KPSS A Grubu" to "41 gün", "YDS 1" to "68 gün", "ALES 2" to "112 gün")) },
                primary = "Sınavları seç ve ekle" to { picker = WidgetPinner.Kind.UPCOMING },
                secondary = "★ Takip ettiklerim" to { pin(WidgetPinner.Kind.UPCOMING, null) },
                enabled = supported,
            )
        }
        item {
            WidgetCard(
                title = "Başvuru alarmı",
                description = "Takip ettiğin sınavların başvurusu açılınca yeşil, son 3 gün kalınca kırmızı olur.",
                accent = Color(0xFFDC2626),
                preview = { AlarmPreview() },
                primary = "Ana ekrana ekle" to { pin(WidgetPinner.Kind.ALARM, null) },
                secondary = null,
                enabled = supported,
            )
        }
        item {
            WidgetCard(
                title = "Başvurusu açık",
                description = "Başvurusu şu an açık olan tüm sınavları son güne göre sıralar.",
                accent = Brand.teal,
                preview = { ListPreview(listOf("e-YDS 3" to "son 4 gün", "DGS" to "son 9 gün")) },
                primary = "Ana ekrana ekle" to { pin(WidgetPinner.Kind.OPEN, null) },
                secondary = null,
                enabled = supported,
            )
        }
        item {
            WidgetCard(
                title = "Aylık takvim",
                description = "Sınav (kırmızı), başvuru (yeşil) ve sonuç (mavi) günleri ay görünümünde. ◀ ▶ ile ay değiştir.",
                accent = Brand.orange,
                preview = { CalendarPreview() },
                primary = "Ana ekrana ekle" to { pin(WidgetPinner.Kind.CALENDAR, null) },
                secondary = null,
                enabled = supported,
            )
        }
        item {
            Text(
                "Eklediğin widget'a ana ekranda uzun basıp \"Ayarla\" diyerek sınav seçimini sonradan da değiştirebilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    }

    picker?.let { kind ->
        val single = kind == WidgetPinner.Kind.COUNTDOWN
        val multi = kind == WidgetPinner.Kind.MULTI
        ExamPickerDialog(
            title = when {
                single -> "Geri sayım için sınav"
                multi -> "En fazla 3 sınav seç"
                else -> "Widget'taki sınavlar"
            },
            exams = exams,
            favorites = Favorites.ids(context),
            single = single,
            confirmText = "Widget'ı ekle",
            max = if (multi) 3 else Int.MAX_VALUE,
            onDismiss = { picker = null },
            onConfirm = { ids ->
                picker = null
                pin(kind, ids)
            },
        )
    }
}

private const val MANUAL_HINT =
    "Başlatıcın doğrudan eklemeyi desteklemiyor. Ana ekranda boş bir yere uzun bas > Widget'lar > Sınav Takip."

@Composable
private fun WidgetCard(
    title: String,
    description: String,
    accent: Color,
    preview: @Composable () -> Unit,
    primary: Pair<String, () -> Unit>,
    secondary: Pair<String, () -> Unit>?,
    enabled: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.25f), accent.copy(alpha = 0.06f)))),
                contentAlignment = Alignment.Center,
            ) { preview() }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = primary.second,
                    enabled = enabled,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.weight(1f),
                ) { Text(primary.first, maxLines = 1) }
                if (secondary != null) {
                    OutlinedButton(
                        onClick = secondary.second,
                        enabled = enabled,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text(secondary.first, maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun CountdownPreview() {
    Column(
        Modifier
            .size(120.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("KPSS A", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("41", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Brand.indigo, lineHeight = 42.sp)
        Text("gün kaldı", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ListPreview(rows: List<Pair<String, String>>) {
    Column(
        Modifier
            .width(230.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rows.forEach { (name, days) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Brand.violet))
                Spacer(Modifier.width(8.dp))
                Text(name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1)
                Text(days, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniTile(bg: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(bg).padding(12.dp),
        verticalArrangement = Arrangement.Center,
    ) { content() }
}

@Composable
private fun GoalPreview() {
    MiniTile(Brand.indigo, Modifier.width(230.dp)) {
        Text("🎯 Bugün", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.Bottom) {
            Text("65", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text(" / 100", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 5.dp))
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f))) {
            Box(Modifier.fillMaxWidth(0.65f).height(6.dp).clip(CircleShape).background(Color.White))
        }
        Spacer(Modifier.height(6.dp))
        Text("🔥 4 gün seri", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun QuickPreview() {
    MiniTile(MaterialTheme.colorScheme.surface, Modifier.width(240.dp)) {
        Text("✍️ Hızlı soru", color = Brand.indigo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("◀   Matematik · 30   ▶", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(5, 10, 20, 40).forEach {
                Text(
                    "+$it",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Brand.indigo).padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun TimerPreview() {
    MiniTile(Brand.violet, Modifier.width(130.dp)) {
        Text("⏱ Çalışma", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
        Text("1 sa 20 dk", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "▶ Başla",
            color = Brand.violet,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White).padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun WeeklyPreview() {
    MiniTile(MaterialTheme.colorScheme.surface, Modifier.width(230.dp)) {
        Text("📊 Son 7 gün · 420 soru", color = Brand.indigo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.height(60.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(0.3f, 0.6f, 0.45f, 0.9f, 0.2f, 0.7f, 1f).forEachIndexed { i, f ->
                Box(
                    Modifier.width(16.dp).height((60 * f).dp).clip(RoundedCornerShape(6.dp))
                        .background(if (i == 6) Brand.indigo else Brand.indigo.copy(alpha = 0.45f)),
                )
            }
        }
    }
}

@Composable
private fun MultiPreview() {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(Triple("KPSS", "41", Color(0xFF4F46E5)), Triple("YDS", "68", Color(0xFF0D9488)), Triple("ALES", "112", Color(0xFFEA580C)))
            .forEach { (n, d, c) ->
                MiniTile(c, Modifier.width(80.dp)) {
                    Text(n, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth())
                    Text(d, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("gün", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                }
            }
    }
}

@Composable
private fun AlarmPreview() {
    MiniTile(Color(0xFFFEE2E2), Modifier.width(230.dp)) {
        Text("🚨 Başvuru alarmı", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        listOf("ALES 1" to "Başvuru açık · son 2 gün", "YDS 1" to "Başvuru 12 gün sonra").forEachIndexed { i, (n, t) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                Box(Modifier.width(5.dp).height(26.dp).clip(CircleShape).background(if (i == 0) Color(0xFFDC2626) else Color(0xFF6B7280)))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(n, color = Color(0xFF111827), style = MaterialTheme.typography.labelLarge)
                    Text(t, color = if (i == 0) Color(0xFFDC2626) else Color(0xFF6B7280), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun CalendarPreview() {
    MiniTile(MaterialTheme.colorScheme.surface, Modifier.width(210.dp)) {
        Text("◀   Mart 2027   ▶", color = Brand.indigo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(4.dp))
        (0 until 3).forEach { w ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                (1..7).forEach { d ->
                    val day = w * 7 + d
                    val bg = when (day) {
                        in 3..8 -> Color(0x5516A34A)
                        13 -> Color(0xFFDC2626)
                        18 -> Color(0xFF2563EB)
                        else -> Color.Transparent
                    }
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(bg), contentAlignment = Alignment.Center) {
                        Text("$day", fontSize = 10.sp, color = if (day == 13 || day == 18) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
        }
    }
}
