package tr.osymtakvim.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tr.osymtakvim.core.ScoreCalculator
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreScreen() {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        topBar = { TopAppBar(title = { Text("Puan hesaplayıcı") }) },
        contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("YDS / e-YDS / YÖKDİL") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("KPSS P3") })
            }
            if (mode == 0) YdsCalculator() else KpssCalculator()
        }
    }
}

private fun Double.fmt(): String = String.format(Locale.forLanguageTag("tr-TR"), "%.2f", this)

@Composable
private fun YdsCalculator() {
    var correct by rememberSaveable { mutableFloatStateOf(60f) }
    val c = correct.toInt()
    val score = ScoreCalculator.yds(c)
    ResultCard(
        big = score.fmt(),
        caption = "Seviye: ${ScoreCalculator.ydsLevel(score)}",
        note = "YDS'de 80 soru var ve her doğru 1,25 puan. Yanlışlar doğruyu götürmez, bu yüzden hesap kesindir.",
    )
    ElevatedCard(shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(20.dp)) {
            Text("Doğru sayısı: $c / 80", style = MaterialTheme.typography.titleMedium)
            Slider(value = correct, onValueChange = { correct = it }, valueRange = 0f..80f, steps = 79)
            Text(
                "Seviyeler: A 90-100 · B 80-89 · C 70-79 · D 60-69 · E 50-59",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun KpssCalculator() {
    var gyD by rememberSaveable { mutableStateOf("") }
    var gyY by rememberSaveable { mutableStateOf("") }
    var gkD by rememberSaveable { mutableStateOf("") }
    var gkY by rememberSaveable { mutableStateOf("") }

    val gy = runCatching { ScoreCalculator.kpssNet(gyD.toIntOrNull() ?: 0, gyY.toIntOrNull() ?: 0) }
    val gk = runCatching { ScoreCalculator.kpssNet(gkD.toIntOrNull() ?: 0, gkY.toIntOrNull() ?: 0) }
    val error = gy.exceptionOrNull() ?: gk.exceptionOrNull()

    if (error != null) {
        ResultCard(big = "—", caption = "Doğru + yanlış her testte en fazla 60 olabilir", note = null)
    } else {
        val total = gy.getOrThrow() + gk.getOrThrow()
        val est = ScoreCalculator.kpssP3(total)
        ResultCard(
            big = if (est.low <= 0.0) "< ${est.high.toInt()}" else if (est.high >= 100.0) "${est.low.toInt()}+" else "${est.low.toInt()} – ${est.high.toInt()}",
            caption = "GY ${gy.getOrThrow().fmt()} + GK ${gk.getOrThrow().fmt()} = ${total.fmt()} net",
            note = (est.note?.let { "$it. " } ?: "") +
                "Bu yalnızca yaklaşık bir tahmin. ÖSYM puanı o yılın ortalama ve standart sapmasına göre hesaplar ve resmi bir net-puan tablosu yayımlamaz. Aralık, son yılların ortalamasına dayanıyor.",
        )
    }
    ElevatedCard(shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Genel Yetenek (60 soru)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Doğru", gyD, { gyD = it }, Modifier.weight(1f))
                NumberField("Yanlış", gyY, { gyY = it }, Modifier.weight(1f))
            }
            Text("Genel Kültür (60 soru)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Doğru", gkD, { gkD = it }, Modifier.weight(1f))
                NumberField("Yanlış", gkY, { gkY = it }, Modifier.weight(1f))
            }
            Text(
                "Net = Doğru − Yanlış ÷ 4",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(2)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    )
}

@Composable
private fun ResultCard(big: String, caption: String, note: String?) {
    ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("Tahmini puan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(big, fontSize = 44.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            Text(caption, style = MaterialTheme.typography.bodyMedium)
            if (note != null) {
                Spacer(Modifier.height(8.dp))
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
