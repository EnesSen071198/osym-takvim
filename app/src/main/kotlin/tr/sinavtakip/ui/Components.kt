package tr.sinavtakip.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.category
import tr.sinavtakip.core.tr

/** Uygulamanın ortak marka renkleri. */
object Brand {
    val indigo = Color(0xFF4F46E5)
    val violet = Color(0xFF7C3AED)
    val pink = Color(0xFFDB2777)
    val teal = Color(0xFF0D9488)
    val orange = Color(0xFFEA580C)
    val gradient = listOf(indigo, violet, pink)
}

/** Ekranların üstündeki renk geçişli başlık. */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String,
    colors: List<Color> = Brand.gradient,
    content: @Composable () -> Unit = {},
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.linearGradient(colors))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
    ) {
        Column {
            Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
            content()
        }
    }
}

/**
 * Tam ekran sınav seçici.
 * @param single true: tek sınav seçilir ve hemen döner.
 */
@Composable
fun ExamPickerDialog(
    title: String,
    exams: List<Exam>,
    favorites: Set<String>,
    single: Boolean,
    confirmText: String = "Seç",
    max: Int = Int.MAX_VALUE,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    val q = query.trim().lowercase()
    val shown = exams
        .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.category.label.lowercase().contains(q) }
        .sortedWith(compareBy({ it.id !in favorites }, { it.firstExamDate }))

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Kapat") }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Sınav ya da kategori ara") },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shown, key = { it.id }) { exam ->
                        val isOn = exam.id in selected
                        val accent = exam.category.color()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (isOn) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable {
                                    if (single) onConfirm(setOf(exam.id))
                                    else selected = when {
                                        isOn -> selected - exam.id
                                        selected.size >= max -> selected
                                        else -> selected + exam.id
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) { Text(exam.category.emoji, fontSize = 18.sp) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    (if (exam.id in favorites) "★ " else "") + exam.name,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    "Sınav: ${exam.firstExamDate.tr()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!single) {
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (isOn) accent else MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center,
                                ) { if (isOn) Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
                if (!single) {
                    Button(
                        onClick = { onConfirm(selected) },
                        enabled = selected.isNotEmpty(),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
                    ) { Text(if (selected.isEmpty()) confirmText else "$confirmText (${selected.size})") }
                }
            }
        }
    }
}
