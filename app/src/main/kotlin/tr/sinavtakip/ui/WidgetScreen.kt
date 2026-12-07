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
                subtitle = "İstediğin sınavı seç, widget'ı tek dokunuşla ana ekranına ekle.",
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
                title = "Başvurusu açık",
                description = "Başvurusu şu an açık olan sınavları son güne göre sıralar.",
                accent = Brand.teal,
                preview = { ListPreview(listOf("e-YDS 3" to "son 4 gün", "DGS" to "son 9 gün")) },
                primary = "Ana ekrana ekle" to { pin(WidgetPinner.Kind.OPEN, null) },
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
        ExamPickerDialog(
            title = if (single) "Geri sayım için sınav" else "Widget'taki sınavlar",
            exams = exams,
            favorites = Favorites.ids(context),
            single = single,
            confirmText = "Widget'ı ekle",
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
