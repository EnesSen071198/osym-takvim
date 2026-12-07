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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tr.sinavtakip.core.FocusMath
import tr.sinavtakip.core.StudyStats
import tr.sinavtakip.data.FocusState
import tr.sinavtakip.data.FocusStore
import tr.sinavtakip.data.StudyState
import tr.sinavtakip.data.StudyStore
import java.time.LocalDate

private val FOCUS_PRESETS = listOf(25, 50, 90)
private val BREAK_PRESETS = listOf(5, 10, 15)

/** Odak zamanlayıcısı (pomodoro): çalışma seansı bitince süre Çalışmalarım'a eklenir. */
@Composable
fun FocusScreen() {
    val context = LocalContext.current
    val focus by FocusStore.flow(context).collectAsStateWithLifecycle()
    val study by StudyStore.flow(context).collectAsStateWithLifecycle()
    val f = focus ?: FocusState()
    val session = f.session
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var minutes by rememberSaveable { mutableIntStateOf(25) }

    LaunchedEffect(session) {
        while (session != null) {
            now = System.currentTimeMillis()
            if (now >= session.endAt) {
                FocusStore.complete(context)
                break
            }
            delay(500)
        }
    }

    val remaining = session?.let { FocusMath.remainingSeconds(it.endAt, now) } ?: (minutes * 60L)
    val total = (session?.minutes ?: minutes) * 60f
    val progress = if (session == null) 0f else 1f - remaining / total
    val isBreak = session?.isBreak == true
    val colors = if (isBreak) listOf(Brand.teal, Color(0xFF22C55E)) else listOf(Brand.violet, Brand.pink)
    val todayMin = (study ?: StudyState()).log[LocalDate.now()] ?: 0

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(
                title = "Odak",
                subtitle = if (isBreak) "Mola zamanı. Gözlerini dinlendir, su iç." else "Telefonu bırak, tek işe odaklan. Süre bitince çalışman kaydedilir.",
                colors = colors,
            ) {
                Spacer(Modifier.height(20.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val stroke = 14.dp.toPx()
                            drawArc(
                                color = Color.White.copy(alpha = 0.22f),
                                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                                topLeft = Offset(stroke, stroke),
                                size = Size(size.width - 2 * stroke, size.height - 2 * stroke),
                                style = Stroke(width = stroke),
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                                topLeft = Offset(stroke, stroke),
                                size = Size(size.width - 2 * stroke, size.height - 2 * stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(FocusMath.format(remaining), color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Black)
                            Text(
                                when {
                                    session == null -> "hazır"
                                    isBreak -> "mola"
                                    else -> "odaklan"
                                },
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderStat("🍅", "${f.doneToday} seans", Modifier.weight(1f))
                    HeaderStat("⏱", StudyStats.formatMinutes(todayMin), Modifier.weight(1f))
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) {
                Column(Modifier.padding(18.dp)) {
                    if (session == null) {
                        Text("Çalışma süresi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        ChoiceRow(FOCUS_PRESETS, minutes, Brand.violet) { minutes = it }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { FocusStore.start(context, minutes, isBreak = false) },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Brand.violet),
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                        ) { Text("▶  $minutes dakika odaklan", fontSize = 16.sp) }
                        Spacer(Modifier.height(18.dp))
                        Text("Mola", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BREAK_PRESETS.forEach { m ->
                                OutlinedButton(
                                    onClick = { FocusStore.start(context, m, isBreak = true) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) { Text("☕ $m dk") }
                            }
                        }
                    } else {
                        Text(
                            if (isBreak) "Mola sürüyor" else "${session.minutes} dakikalık seans sürüyor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Uygulamadan çıkabilirsin. Süre bitince bildirim gelir ve çalışman kaydedilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { FocusStore.stop(context) },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusColors.urgent),
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                        ) { Text(if (isBreak) "Molayı bitir" else "■  Durdur ve geçen süreyi kaydet", fontSize = 16.sp) }
                    }
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Text(
                    "💡 Pomodoro tekniği: 25 dakika odaklan, 5 dakika mola ver. 4 seanstan sonra 15 dakikalık uzun mola ver.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun HeaderStat(emoji: String, text: String, modifier: Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.18f)).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 16.sp)
        Spacer(Modifier.size(6.dp))
        Text(text, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ChoiceRow(options: List<Int>, selected: Int, accent: Color, onPick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { m ->
            val on = m == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) Brush.linearGradient(listOf(accent, Brand.pink)) else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.surfaceContainerHighest)))
                    .clickable { onPick(m) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$m dk",
                    color = if (on) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
