package tr.sinavtakip.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.sinavtakip.core.MockExams
import tr.sinavtakip.core.MockResult
import tr.sinavtakip.core.trShort
import tr.sinavtakip.data.MockStore
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

private fun Double.n1() = String.format(Locale.forLanguageTag("tr-TR"), "%.2f", this).trimEnd('0').trimEnd(',')

/** Deneme sınavı netlerinin takibi. */
@Composable
fun MockScreen() {
    val context = LocalContext.current
    val all by MockStore.flow(context).collectAsStateWithLifecycle()
    val results = all.orEmpty()
    val usedTypes = results.map { it.exam }.distinct()
    val types = (usedTypes + MockExams.presets.map { it.first }).distinct()
    var exam by rememberSaveable { mutableStateOf(usedTypes.lastOrNull() ?: MockExams.presets.first().first) }
    val list = MockExams.forExam(results, exam)
    val stats = MockExams.stats(list)
    val accent = Brand.orange

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(
                title = "Denemeler",
                subtitle = "Deneme netlerini kaydet, gelişimini grafikte izle.",
                colors = listOf(Brand.orange, Brand.pink),
            ) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBubble("Son", stats.last?.n1() ?: "–", Modifier.weight(1f))
                    StatBubble("En iyi", stats.best?.n1() ?: "–", Modifier.weight(1f))
                    StatBubble("Ortalama", stats.average?.n1() ?: "–", Modifier.weight(1f))
                    StatBubble("Deneme", "${stats.count}", Modifier.weight(1f))
                }
            }
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(types) { t ->
                    val on = t == exam
                    val count = results.count { it.exam == t }
                    Text(
                        if (count > 0) "$t · $count" else t,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (on) accent else MaterialTheme.colorScheme.surfaceContainer)
                            .clickable { exam = t }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        color = if (on) Color.White else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        item {
            MockCard {
                Text("🧑‍🏫 ${MockExams.comment(list)}", style = MaterialTheme.typography.bodyMedium)
                if (stats.change != null) {
                    Spacer(Modifier.height(6.dp))
                    val up = stats.change!! >= 0
                    Text(
                        (if (up) "▲ " else "▼ ") + "${kotlin.math.abs(stats.change!!).n1()} net (öncekilerin ortalamasına göre)",
                        color = if (up) StatusColors.open else StatusColors.exam,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        if (list.size >= 2) item { TrendChart(list, accent) }
        item { AddMockCard(exam) }
        if (list.isNotEmpty()) {
            item {
                Text(
                    "Geçmiş denemeler",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
                )
            }
            items(list.reversed()) { r -> MockRow(r, accent) }
        }
    }
}

@Composable
private fun StatBubble(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.18f)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp, maxLines = 1)
        Text(label, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MockCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) { Column(Modifier.padding(18.dp)) { content() } }
}

@Composable
private fun TrendChart(list: List<MockResult>, accent: Color) {
    val nets = list.takeLast(12).map { it.net.toFloat() }
    val max = list.first().questions.toFloat().coerceAtLeast(nets.max())
    val lo = (nets.min() - 5f).coerceAtLeast(0f)
    val hi = (nets.max() + 5f).coerceAtMost(max)
    val grid = MaterialTheme.colorScheme.outlineVariant
    MockCard {
        Text("📈 Net grafiği", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val stepX = if (nets.size > 1) size.width / (nets.size - 1) else 0f
            fun y(v: Float) = size.height - (v - lo) / (hi - lo).coerceAtLeast(1f) * size.height
            for (i in 0..3) {
                val gy = size.height * i / 3f
                drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            }
            val path = Path()
            nets.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(i * stepX, y(v)) }
            drawPath(path, accent, style = Stroke(width = 6f, cap = StrokeCap.Round))
            nets.forEachIndexed { i, v ->
                drawCircle(Color.White, radius = 9f, center = Offset(i * stepX, y(v)))
                drawCircle(accent, radius = 6f, center = Offset(i * stepX, y(v)))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(list.takeLast(12).first().date.trShort(), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            Text(list.last().date.trShort(), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun AddMockCard(exam: String) {
    val context = LocalContext.current
    val preset = MockExams.presets.firstOrNull { it.first == exam }?.second ?: 100
    var net by rememberSaveable(exam) { mutableStateOf("") }
    var questions by rememberSaveable(exam) { mutableStateOf(preset.toString()) }
    var note by rememberSaveable(exam) { mutableStateOf("") }
    val netValue = net.replace(',', '.').toDoubleOrNull()
    val q = questions.toIntOrNull() ?: 0
    val valid = netValue != null && q > 0 && netValue in -q.toDouble()..q.toDouble()

    MockCard {
        Text("➕ $exam denemesi ekle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = net,
                onValueChange = { v -> net = v.filter { it.isDigit() || it == ',' || it == '.' || it == '-' }.take(6) },
                label = { Text("Net") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = questions,
                onValueChange = { v -> questions = v.filter(Char::isDigit).take(3) },
                label = { Text("Soru") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(60) },
            label = { Text("Not (yayın, kurum…)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                MockStore.add(context, MockResult(LocalDate.now(), exam, netValue!!, q, note.trim()))
                net = ""; note = ""
            },
            enabled = valid,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.orange),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text("Kaydet") }
    }
}

@Composable
private fun MockRow(r: MockResult, accent: Color) {
    val context = LocalContext.current
    val pct = if (r.questions > 0) (r.net / r.questions * 100).roundToInt().coerceIn(0, 100) else 0
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(56.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.15f)).padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Text(r.net.n1(), color = accent, fontWeight = FontWeight.Black, fontSize = 18.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${r.date.trShort()} · ${r.questions} soruda %$pct", style = MaterialTheme.typography.titleSmall)
            if (r.note.isNotBlank()) {
                Text(r.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            "✕",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clip(CircleShape).clickable { MockStore.remove(context, r) }.padding(8.dp),
        )
    }
}
