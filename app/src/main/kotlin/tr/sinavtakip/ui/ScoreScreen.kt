package tr.sinavtakip.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tr.sinavtakip.core.Category
import tr.sinavtakip.core.ScoreSpec
import tr.sinavtakip.core.ScoreSpecs
import java.util.Locale

private fun Double.fmt(): String = String.format(Locale.forLanguageTag("tr-TR"), "%.2f", this)

@Composable
fun ScoreScreen() {
    val categories = remember { Category.entries.filter { ScoreSpecs.byCategory(it).isNotEmpty() } }
    var categoryName by rememberSaveable { mutableStateOf(categories.first().name) }
    val category = Category.valueOf(categoryName)
    val specs = remember(category) { ScoreSpecs.byCategory(category) }
    var specId by rememberSaveable(categoryName) { mutableStateOf(specs.first().id) }
    val spec = specs.firstOrNull { it.id == specId } ?: specs.first()
    val accent = category.color()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFFDB2777))))
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 22.dp),
            ) {
                Column {
                    Text("Puan hesapla", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                    Text(
                        "Sınavını seç, doğru ve yanlışlarını yaz. Netin ve tahmini puanın anında çıkar.",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(categories, key = { it.name }) { c ->
                    val selected = c == category
                    Column(
                        Modifier
                            .width(84.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) c.color() else c.color().copy(alpha = 0.12f))
                            .clickable { categoryName = c.name }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(c.emoji, fontSize = 24.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            c.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (specs.size > 1) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(specs, key = { it.id }) { s ->
                        val selected = s.id == spec.id
                        Text(
                            s.name,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) accent else MaterialTheme.colorScheme.surfaceContainer)
                                .clickable { specId = s.id }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        item(key = spec.id) { Calculator(spec, accent) }
    }
}

@Composable
private fun Calculator(spec: ScoreSpec, accent: Color) {
    val corrects = remember(spec.id) { mutableStateListOf(*Array(spec.sections.size) { 0 }) }
    val wrongs = remember(spec.id) { mutableStateListOf(*Array(spec.sections.size) { 0 }) }
    val nets = spec.sections.indices.map { spec.net(corrects[it], wrongs[it]) }
    val lines = spec.score(nets, corrects.toList())
    val totalQuestions = spec.sections.sumOf { it.questions }

    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Sonuç kartı
        Surface(shape = RoundedCornerShape(28.dp), color = accent) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(spec.name, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(nets.sum().fmt(), color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Black)
                    Text(
                        "  net / $totalQuestions",
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                lines.forEach { line ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(line.label, color = Color.White, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            (if (line.exact) "" else "≈ ") + line.value,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    when (spec.wrongPenalty) {
                        null -> "Yanlışlar doğruyu götürmez."
                        else -> "${spec.wrongPenalty} yanlış 1 doğruyu götürür."
                    },
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        spec.sections.forEachIndexed { i, section ->
            SectionCard(
                name = section.name,
                questions = section.questions,
                correct = corrects[i],
                wrong = wrongs[i],
                net = nets[i],
                accent = accent,
                penalty = spec.wrongPenalty != null,
                onCorrect = { v ->
                    corrects[i] = v.coerceIn(0, section.questions)
                    wrongs[i] = wrongs[i].coerceAtMost(section.questions - corrects[i])
                },
                onWrong = { v -> wrongs[i] = v.coerceIn(0, section.questions - corrects[i]) },
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                for (i in corrects.indices) { corrects[i] = 0; wrongs[i] = 0 }
            }) { Text("Sıfırla") }
        }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Text(
                "ℹ️ " + spec.note,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionCard(
    name: String,
    questions: Int,
    correct: Int,
    wrong: Int,
    net: Double,
    accent: Color,
    penalty: Boolean,
    onCorrect: (Int) -> Unit,
    onWrong: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("$questions soru · boş ${questions - correct - wrong}", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
            Text(
                "${net.fmt()} net",
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField("Doğru", correct, onCorrect, Modifier.weight(1f))
            NumberField("Yanlış", wrong, onWrong, Modifier.weight(1f), enabled = true)
        }
        if (!penalty && wrong > 0) {
            Text(
                "Bu sınavda yanlışlar neti düşürmez.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (correct.toFloat() / questions).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
            color = accent,
            trackColor = accent.copy(alpha = 0.12f),
        )
    }
}

@Composable
private fun NumberField(label: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier, enabled: Boolean = true) {
    OutlinedTextField(
        value = if (value == 0) "" else value.toString(),
        onValueChange = { text -> onChange(text.filter(Char::isDigit).take(3).toIntOrNull() ?: 0) },
        label = { Text(label) },
        placeholder = { Text("0") },
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
