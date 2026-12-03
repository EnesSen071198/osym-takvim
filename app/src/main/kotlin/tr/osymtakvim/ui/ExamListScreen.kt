package tr.osymtakvim.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import tr.osymtakvim.core.Exam
import tr.osymtakvim.core.ExamStatus
import tr.osymtakvim.core.Phase
import tr.osymtakvim.core.daysText
import tr.osymtakvim.core.range
import tr.osymtakvim.core.tr
import tr.osymtakvim.data.ExamRepository
import tr.osymtakvim.data.Favorites
import tr.osymtakvim.widget.ExamWidget
import java.time.LocalDate

private enum class Filter(val label: String) {
    UPCOMING("Yaklaşan"),
    OPEN("Başvurusu açık"),
    FAVORITES("Takip ettiklerim"),
    ALL("Tümü"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamListScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalog = remember { ExamRepository.catalog(context) }
    val favorites by Favorites.flow(context).collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(Filter.UPCOMING) }
    val today = remember { LocalDate.now() }

    // Takip listesi değişince widget'ı da güncelle.
    LaunchedEffect(favorites) { ExamWidget().updateAll(context) }

    val favs = favorites.orEmpty()
    val visible = catalog.exams.filter { exam ->
        when (filter) {
            Filter.UPCOMING -> !ExamStatus.isPast(exam, today)
            Filter.OPEN -> ExamStatus.isApplicationOpen(exam, today)
            Filter.FAVORITES -> exam.id in favs && !ExamStatus.isPast(exam, today)
            Filter.ALL -> true
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("ÖSYM Sınav Takvimi") }) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(Filter.entries) { f ->
                    FilterChip(
                        selected = f == filter,
                        onClick = { filter = f },
                        label = { Text(f.label) },
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (visible.isEmpty()) {
                    item {
                        Text(
                            text = when (filter) {
                                Filter.OPEN -> "Şu an başvurusu açık sınav yok."
                                Filter.FAVORITES -> "Takip ettiğin sınav yok. Bir sınavın yanındaki ☆ işaretine dokun."
                                else -> "Gösterilecek sınav yok."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                items(visible, key = { it.id }) { exam ->
                    ExamCard(
                        exam = exam,
                        today = today,
                        favorite = exam.id in favs,
                        onToggle = { scope.launch { Favorites.toggle(context, exam.id) } },
                    )
                }
                item {
                    Text(
                        text = "Kaynak: ${catalog.source}\nVeri tarihi: ${catalog.updated.tr()}. " +
                            "Tarihleri başvurudan önce osym.gov.tr üzerinden doğrula.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamCard(exam: Exam, today: LocalDate, favorite: Boolean, onToggle: () -> Unit) {
    val phase = ExamStatus.phase(exam, today)
    val next = ExamStatus.nextEvent(exam, today)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (favorite) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = exam.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onToggle) {
                    Text(
                        text = if (favorite) "★" else "☆",
                        fontSize = 22.sp,
                        color = if (favorite) Color(0xFFF9A825) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PhaseChip(phase)
                if (next != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${next.label}: ${daysText(next.daysLeft)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            InfoLine("Başvuru", range(exam.applicationStart, exam.applicationEnd))
            InfoLine("Geç başvuru", range(exam.lateStart, exam.lateEnd))
            InfoLine("Sınav", exam.examDates.joinToString(", ") { it.tr() })
            InfoLine("Sonuç", exam.result?.tr())
            exam.note?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String?) {
    if (value == null) return
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PhaseChip(phase: Phase) {
    val color = when (phase) {
        Phase.APPLICATION_OPEN, Phase.LATE_APPLICATION -> Color(0xFF2E7D32)
        Phase.EXAM_DAY -> Color(0xFFC62828)
        Phase.DONE -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.primary
    }
    AssistChip(
        onClick = {},
        label = { Text(phase.label) },
        colors = AssistChipDefaults.assistChipColors(labelColor = color),
    )
}
