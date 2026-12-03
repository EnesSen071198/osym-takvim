package tr.sinavtakip.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.ExamStatus
import tr.sinavtakip.core.Links
import tr.sinavtakip.core.NextEvent
import tr.sinavtakip.core.Phase
import tr.sinavtakip.core.daysText
import tr.sinavtakip.core.monthAbbr
import tr.sinavtakip.core.monthYear
import tr.sinavtakip.core.range
import tr.sinavtakip.core.step
import tr.sinavtakip.core.tr
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.ChecklistStore
import tr.sinavtakip.data.Favorites
import tr.sinavtakip.data.StudyStore
import tr.sinavtakip.core.ExamDayChecklist
import tr.sinavtakip.widget.refreshAllWidgets
import java.time.LocalDate
import java.time.YearMonth

private enum class Filter(val label: String) {
    UPCOMING("Yaklaşan"),
    OPEN("Başvurusu açık"),
    FAVORITES("Takip ettiklerim"),
    ALL("Tümü"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExamListScreen(onMakeTarget: () -> Unit = {}) {
    val context = LocalContext.current
    val catalog = remember { ExamRepository.catalog(context) }
    val favorites by Favorites.flow(context).collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(Filter.UPCOMING) }
    var query by rememberSaveable { mutableStateOf("") }
    val today = remember { LocalDate.now() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    // Takip listesi değişince widget'lar da güncellensin.
    LaunchedEffect(favorites) { refreshAllWidgets(context) }

    val favs = favorites.orEmpty()
    fun matches(exam: Exam, f: Filter) = when (f) {
        Filter.UPCOMING -> !ExamStatus.isPast(exam, today)
        Filter.OPEN -> ExamStatus.isApplicationOpen(exam, today)
        Filter.FAVORITES -> exam.id in favs && !ExamStatus.isPast(exam, today)
        Filter.ALL -> true
    }
    val q = query.trim().lowercase()
    val visible = catalog.exams.filter { exam ->
        matches(exam, filter) && (q.isEmpty() || exam.name.lowercase().contains(q))
    }
    val grouped = visible.groupBy { YearMonth.from(it.firstExamDate) }

    val hero = catalog.exams
        .filter { it.id in favs }
        .mapNotNull { exam -> ExamStatus.nextEvent(exam, today)?.let { exam to it } }
        .minByOrNull { it.second.date }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
        topBar = {
            LargeTopAppBar(
                title = { Text("Sınav Takvimi") },
                actions = {
                    TextButton(onClick = { context.openUrl(Links.OFFICIAL_HOME) }) { Text("Resmi site") }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            if (hero != null) {
                item(key = "hero") {
                    HeroCard(
                        exam = hero.first,
                        event = hero.second,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Sınav ara: KPSS, YDS, ALES…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                )
            }
            item(key = "filters") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(Filter.entries) { f ->
                        val count = catalog.exams.count { matches(it, f) }
                        FilterChip(
                            selected = f == filter,
                            onClick = { filter = f },
                            label = { Text("${f.label} · $count") },
                            shape = RoundedCornerShape(50),
                        )
                    }
                }
            }
            if (visible.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        text = when {
                            q.isNotEmpty() -> "\"$query\" için sonuç yok."
                            filter == Filter.OPEN -> "Şu an başvurusu açık sınav yok. Başvurusu yaklaşanları \"Yaklaşan\" sekmesinde görebilirsin."
                            filter == Filter.FAVORITES -> "Henüz takip ettiğin sınav yok. Bir sınavdaki ☆ işaretine dokun."
                            else -> "Gösterilecek sınav yok."
                        },
                    )
                }
            }
            grouped.forEach { (month, exams) ->
                stickyHeader(key = "h-$month") { MonthHeader(month.atDay(1).monthYear()) }
                items(exams, key = { it.id }) { exam ->
                    ExamCard(
                        exam = exam,
                        today = today,
                        favorite = exam.id in favs,
                        onToggle = { Favorites.toggle(context, exam.id) },
                        onMakeTarget = {
                            StudyStore.setTarget(context, exam.id)
                            onMakeTarget()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }
            item(key = "source") {
                SourceFooter(
                    source = catalog.source,
                    updated = catalog.updated,
                    onOpen = { context.openUrl(catalog.sourceUrl ?: Links.OFFICIAL_HOME) },
                )
            }
        }
    }
}

@Composable
private fun HeroCard(exam: Exam, event: NextEvent, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(colors.primary, colors.tertiary)))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "SIRADAKİ",
                    color = colors.onPrimary.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.5.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    exam.name,
                    color = colors.onPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${event.label} · ${event.date.tr()}",
                    color = colors.onPrimary.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (event.daysLeft == 0L) "!" else event.daysLeft.toString(),
                    color = colors.onPrimary,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 44.sp,
                )
                Text(
                    text = if (event.daysLeft == 0L) "bugün" else "gün",
                    color = colors.onPrimary.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun MonthHeader(title: String) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamCard(
    exam: Exam,
    today: LocalDate,
    favorite: Boolean,
    onToggle: () -> Unit,
    onMakeTarget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val phase = ExamStatus.phase(exam, today)
    val next = ExamStatus.nextEvent(exam, today)
    var expanded by rememberSaveable(exam.id) { mutableStateOf(false) }
    var showChecklist by remember { mutableStateOf(false) }
    if (showChecklist) ChecklistDialog(exam, onDismiss = { showChecklist = false })
    val past = phase == Phase.DONE

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (favorite) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            Modifier
                .clickable { expanded = !expanded }
                .animateContentSize()
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DateBadge(exam.firstExamDate, dimmed = past)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        exam.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(phase, next)
                        if (next != null) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${next.label} · ${daysText(next.daysLeft)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                IconButton(onClick = onToggle) {
                    Text(
                        text = if (favorite) "★" else "☆",
                        fontSize = 24.sp,
                        color = if (favorite) StatusColors.star else MaterialTheme.colorScheme.outline,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Timeline(phase)

            if (expanded) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))
                InfoLine("Başvuru", range(exam.applicationStart, exam.applicationEnd))
                InfoLine("Geç başvuru", range(exam.lateStart, exam.lateEnd))
                InfoLine("Sınav", exam.examDates.joinToString(", ") { it.tr() })
                InfoLine("Sonuç", exam.result?.tr())
                if (exam.history.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Geçmiş yıllar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    exam.history.forEach {
                        Text("• $it", style = MaterialTheme.typography.bodySmall)
                    }
                }
                exam.note?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (ExamStatus.isApplicationOpen(exam, today)) {
                        Button(onClick = { context.openUrl(Links.AIS) }) { Text("Başvuru sayfası") }
                    }
                    OutlinedButton(onClick = { context.openUrl(Links.examPage(exam)) }) { Text("Resmi sayfa") }
                    if (!past) CalendarButton(exam, today)
                    if (!past) FilledTonalButton(onClick = onMakeTarget) { Text("🎯 Hedef yap") }
                    if (!past) OutlinedButton(onClick = { showChecklist = true }) { Text("✓ Sınav günü listesi") }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Ayrıntılar",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (expanded) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Icon(
                        Icons.Filled.KeyboardArrowUp,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarButton(exam: Exam, today: LocalDate) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val options = buildList {
        exam.applicationStart?.takeIf { !it.isBefore(today) }?.let { add("Başvuru başlangıcı" to it) }
        exam.applicationEnd?.takeIf { !it.isBefore(today) }?.let { add("Son başvuru günü" to it) }
        exam.lateEnd?.takeIf { !it.isBefore(today) }?.let { add("Geç başvuru son gün" to it) }
        exam.examDates.filter { !it.isBefore(today) }.forEach { add("Sınav günü" to it) }
        exam.result?.takeIf { !it.isBefore(today) }?.let { add("Sonuç günü" to it) }
    }
    if (options.isEmpty()) return
    Box {
        FilledTonalButton(onClick = { open = true }) {
            Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Takvime ekle")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (label, date) ->
                DropdownMenuItem(
                    text = { Text("$label · ${date.tr()}") },
                    onClick = {
                        open = false
                        context.addToCalendar(
                            title = "${exam.name}: $label",
                            date = date,
                            description = "${context.getString(tr.sinavtakip.R.string.app_name)} uygulamasından eklendi. ${Links.examPage(exam)}",
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun DateBadge(date: LocalDate, dimmed: Boolean) {
    val bg = if (dimmed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
    val fg = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
    Column(
        modifier = Modifier
            .size(width = 54.dp, height = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(date.dayOfMonth.toString(), color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
        Text(date.monthAbbr(), color = fg.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatusPill(phase: Phase, next: NextEvent?) {
    val urgent = phase == Phase.APPLICATION_OPEN && next != null && next.label == "Başvuru bitiyor" && next.daysLeft <= 3
    val (fg, bg) = when {
        urgent -> StatusColors.urgent to StatusColors.urgentBg
        phase == Phase.APPLICATION_OPEN || phase == Phase.LATE_APPLICATION -> StatusColors.open to StatusColors.openBg
        phase == Phase.EXAM_DAY -> StatusColors.exam to StatusColors.examBg
        phase == Phase.DONE -> MaterialTheme.colorScheme.outline to MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    }
    Text(
        text = phase.label,
        color = fg,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Başvuru → Sınav → Sonuç ilerleme çizgisi. */
@Composable
private fun Timeline(phase: Phase) {
    val active = phase.step()
    val labels = listOf("Başvuru", "Sınav", "Sonuç")
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.outlineVariant
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            labels.indices.forEach { i ->
                val reached = i <= active
                Box(
                    Modifier
                        .size(if (i == active) 12.dp else 9.dp)
                        .clip(CircleShape)
                        .background(if (reached) on else off),
                )
                if (i < labels.lastIndex) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i < active) on else off),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEachIndexed { i, label ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (i == active) on else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (i == active) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String?) {
    if (value == null) return
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(100.dp),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun EmptyState(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(24.dp),
    )
}

@Composable
private fun SourceFooter(source: String, updated: LocalDate, onOpen: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
    ) {
        Text("Kaynak", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "$source ↗",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "Veri tarihi: ${updated.tr()}. Başvurudan önce tarihleri resmi kaynaktan doğrula. " +
                "Bu uygulama bağımsızdır; hiçbir kamu kurumunun resmi uygulaması değildir.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChecklistDialog(exam: Exam, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var checked by remember { mutableStateOf(ChecklistStore.checked(context, exam.id)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tamam") } },
        title = { Text("Sınav günü listesi") },
        text = {
            Column {
                Text(
                    "${exam.name} · ${checked.size}/${ExamDayChecklist.items.size} hazır",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                ExamDayChecklist.items.forEachIndexed { i, item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { checked = ChecklistStore.toggle(context, exam.id, i) },
                    ) {
                        Checkbox(checked = i in checked, onCheckedChange = { checked = ChecklistStore.toggle(context, exam.id, i) })
                        Text(item, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
    )
}
