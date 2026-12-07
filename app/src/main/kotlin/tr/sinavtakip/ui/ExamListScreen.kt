package tr.sinavtakip.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.sinavtakip.core.Category
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.ExamDayChecklist
import tr.sinavtakip.core.ExamStatus
import tr.sinavtakip.core.Links
import tr.sinavtakip.core.NextEvent
import tr.sinavtakip.core.Phase
import tr.sinavtakip.core.category
import tr.sinavtakip.core.daysText
import tr.sinavtakip.core.monthAbbr
import tr.sinavtakip.core.monthYear
import tr.sinavtakip.core.range
import tr.sinavtakip.core.tr
import tr.sinavtakip.core.trShort
import tr.sinavtakip.data.ChecklistStore
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import tr.sinavtakip.data.StudyStore
import tr.sinavtakip.widget.WidgetPinner
import tr.sinavtakip.widget.refreshAllWidgets
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private enum class Filter(val label: String) {
    UPCOMING("Yaklaşan"),
    OPEN("Başvurusu açık"),
    FAVORITES("★ Takip"),
    ALL("Tümü"),
}

fun Category.color(): Color = Color(colorHex)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExamListScreen(onMakeTarget: () -> Unit = {}) {
    val context = LocalContext.current
    val catalog = remember { ExamRepository.catalog(context) }
    val favorites by Favorites.flow(context).collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(Filter.UPCOMING) }
    var categoryName by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val today = remember { LocalDate.now() }
    val category = categoryName?.let { Category.valueOf(it) }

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
    val byStatus = catalog.exams.filter { matches(it, filter) && (q.isEmpty() || it.name.lowercase().contains(q)) }
    val visible = byStatus.filter { category == null || it.category == category }
    val grouped = visible.groupBy { YearMonth.from(it.firstExamDate) }

    // Üstteki kart: kullanıcının kendi eklediği hedef sınav. Biz seçmiyoruz.
    val study by StudyStore.flow(context).collectAsStateWithLifecycle()
    val target = catalog.exams.firstOrNull { it.id == study?.targetId }
    val hero = target?.let { t -> ExamStatus.nextEvent(t, today)?.let { t to it } }
    var pickingTarget by remember { mutableStateOf(false) }
    if (pickingTarget) {
        ExamPickerDialog(
            title = "Hedef sınavını seç",
            exams = catalog.exams.filterNot { ExamStatus.isPast(it, today) },
            favorites = favs,
            single = true,
            onDismiss = { pickingTarget = false },
            onConfirm = { ids ->
                val id = ids.first()
                StudyStore.setTarget(context, id)
                if (id !in favs) Favorites.toggle(context, id)
                pickingTarget = false
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "header") { Header(today, hero, onAddTarget = { pickingTarget = true }) }
        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).offset(y = (-26).dp),
                placeholder = { Text("Sınav ara: KPSS, YDS, ALES…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, contentDescription = "Temizle") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
        }
        item(key = "categories") {
            Column(Modifier.offset(y = (-14).dp)) {
                SectionTitle("Kategoriler")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        CategoryTile("✨", "Tümü", byStatus.size, MaterialTheme.colorScheme.primary, category == null) {
                            categoryName = null
                        }
                    }
                    items(Category.entries) { c ->
                        CategoryTile(c.emoji, c.label, byStatus.count { it.category == c }, c.color(), category == c) {
                            categoryName = if (category == c) null else c.name
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(Filter.entries) { f ->
                        StatusTab(f.label, catalog.exams.count { matches(it, f) && (category == null || it.category == category) }, f == filter) {
                            filter = f
                        }
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    text = when {
                        q.isNotEmpty() -> "\"$query\" için sonuç yok."
                        category == Category.EKPSS -> "2027 takviminde EKPSS yok. Bir sonraki EKPSS tarihi açıklanınca burada görünecek."
                        filter == Filter.OPEN -> "Şu an başvurusu açık sınav yok. Başvurusu yaklaşanları \"Yaklaşan\" sekmesinde görebilirsin."
                        filter == Filter.FAVORITES -> "Henüz takip ettiğin sınav yok. Bir sınavdaki ☆ işaretine dokun."
                        category != null -> "Bu kategoride gösterilecek sınav yok. \"Tümü\" sekmesine geçmeyi dene."
                        else -> "Gösterilecek sınav yok."
                    },
                )
            }
        }
        grouped.forEach { (month, exams) ->
            stickyHeader(key = "h-$month") { MonthHeader(month.atDay(1).monthYear(), exams.size) }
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

private val TR = Locale.forLanguageTag("tr-TR")

@Composable
private fun Header(today: LocalDate, hero: Pair<Exam, NextEvent>?, onAddTarget: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF4F46E5), Color(0xFF7C3AED))))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 44.dp),
    ) {
        Column {
            Text(
                today.format(DateTimeFormatter.ofPattern("d MMMM EEEE", TR)),
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelLarge,
            )
            Text("Odak", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onAddTarget)
                    .padding(18.dp),
            ) {
                if (hero == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) { Text("＋", color = Color(0xFF4F46E5), fontSize = 28.sp, fontWeight = FontWeight.Black) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Hedef sınav ekle", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Hazırlandığın sınavı seç; geri sayım burada, plan Çalışmalarım'da.",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                } else {
                    val (exam, event) = hero
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("🎯 HEDEFİM · değiştirmek için dokun", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                            Text(exam.name, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text("${event.label} · ${event.date.tr()}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(
                            Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                if (event.daysLeft == 0L) "!" else event.daysLeft.toString(),
                                color = Color(0xFF4F46E5),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                lineHeight = 32.sp,
                            )
                            Text(if (event.daysLeft == 0L) "bugün" else "gün", color = Color(0xFF4F46E5), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun CategoryTile(emoji: String, label: String, count: Int, color: Color, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .background(if (selected) color.copy(alpha = 0.16f) else Color.Transparent)
            .border(if (selected) 1.5.dp else 0.dp, if (selected) color else Color.Transparent, RoundedCornerShape(20.dp))
            .padding(vertical = 10.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = 22.sp) }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatusTab(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) colors.onSurface else colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(label, color = if (selected) colors.surface else colors.onSurface, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(6.dp))
        Text(
            "$count",
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) colors.surface else colors.surfaceContainerHighest)
                .padding(horizontal = 7.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun MonthHeader(title: String, count: Int) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text("$count sınav", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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
    val accent = exam.category.color()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (favorite) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
    ) {
        Column(
            Modifier
                .clickable { expanded = !expanded }
                .animateContentSize()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                DateBadge(exam.firstExamDate, dimmed = past, color = accent)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${exam.category.emoji} ${exam.category.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(exam.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(phase, next)
                        if (next != null) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${next.label} · ${daysText(next.daysLeft)}",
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
                        if (favorite) "★" else "☆",
                        fontSize = 24.sp,
                        color = if (favorite) StatusColors.star else MaterialTheme.colorScheme.outline,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Timeline(exam, today, accent)

            if (expanded) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))
                InfoLine("Başvuru", range(exam.applicationStart, exam.applicationEnd))
                InfoLine("Geç başvuru", range(exam.lateStart, exam.lateEnd))
                InfoLine("Sınav", exam.examDates.joinToString(", ") { it.tr() })
                InfoLine("Sonuç", exam.result?.tr())
                if (exam.history.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Geçmiş yıllar", style = MaterialTheme.typography.labelLarge, color = accent)
                    exam.history.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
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
                    if (!past) OutlinedButton(onClick = {
                        val ok = WidgetPinner.pin(context, WidgetPinner.Kind.COUNTDOWN, setOf(exam.id))
                        android.widget.Toast.makeText(
                            context,
                            if (ok) "Açılan pencerede \"Ekle\"ye bas." else "Ana ekranda uzun bas > Widget'lar > Odak",
                            android.widget.Toast.LENGTH_LONG,
                        ).show()
                    }) { Text("📱 Widget") }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) "Kapat" else "Ayrıntılar",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun fraction(today: LocalDate, from: LocalDate?, to: LocalDate?): Float {
    if (from == null || to == null) return if (to != null && !today.isBefore(to)) 1f else 0f
    if (!today.isAfter(from)) return 0f
    if (!today.isBefore(to)) return 1f
    val total = ChronoUnit.DAYS.between(from, to).coerceAtLeast(1)
    return ChronoUnit.DAYS.between(from, today).toFloat() / total
}

/** Başvuru → Sınav → Sonuç: tarihli adımlar ve zamana göre dolan çizgiler. */
@Composable
private fun Timeline(exam: Exam, today: LocalDate, accent: Color) {
    val appEnd = exam.lateEnd ?: exam.applicationEnd
    val steps = listOf(
        Triple("📝", "Başvuru", exam.applicationStart?.let { s -> appEnd?.let { "${s.trShort()} – ${it.trShort()}" } ?: s.trShort() } ?: "—"),
        Triple("✏️", "Sınav", exam.firstExamDate.trShort() + if (exam.examDates.size > 1) " +${exam.examDates.size - 1}" else ""),
        Triple("🏁", "Sonuç", exam.result?.trShort() ?: "—"),
    )
    val reached = listOf(
        exam.applicationStart?.let { !today.isBefore(it) } ?: true,
        !today.isBefore(exam.firstExamDate),
        exam.result?.let { !today.isBefore(it) } ?: false,
    )
    val fills = listOf(
        fraction(today, exam.applicationStart ?: appEnd, exam.firstExamDate),
        fraction(today, exam.lastExamDate, exam.result),
    )
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            steps.indices.forEach { i ->
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (reached[i]) accent else track),
                    contentAlignment = Alignment.Center,
                ) { Text(steps[i].first, fontSize = 14.sp) }
                if (i < steps.lastIndex) {
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(track),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fills[i])
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.6f), accent))),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            steps.forEachIndexed { i, (_, label, date) ->
                Column(
                    horizontalAlignment = when (i) {
                        0 -> Alignment.Start
                        steps.lastIndex -> Alignment.End
                        else -> Alignment.CenterHorizontally
                    },
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(
                        date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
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
private fun DateBadge(date: LocalDate, dimmed: Boolean, color: Color) {
    val bg = if (dimmed) MaterialTheme.colorScheme.surfaceVariant else color
    val fg = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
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
