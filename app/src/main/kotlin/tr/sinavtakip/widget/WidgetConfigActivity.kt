package tr.sinavtakip.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import tr.sinavtakip.core.Exam
import tr.sinavtakip.core.ExamStatus
import tr.sinavtakip.core.tr
import tr.sinavtakip.data.ExamRepository
import tr.sinavtakip.data.Favorites
import tr.sinavtakip.data.WidgetSelections
import tr.sinavtakip.ui.AppTheme
import java.time.LocalDate

/**
 * Widget ana ekrana eklenirken (ve Android 12+ uzun basıp "Ayarla" ile) açılır.
 * Geri sayım widget'ında tek sınav, liste widget'ında birden çok sınav seçilir.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Kullanıcı geri tuşuyla çıkarsa widget eklenmesin.
        setResult(Activity.RESULT_CANCELED, resultIntent(appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val providerClass = AppWidgetManager.getInstance(this)
            .getAppWidgetInfo(appWidgetId)?.provider?.className.orEmpty()
        val kind = WidgetPinner.Kind.ofProvider(providerClass) ?: WidgetPinner.Kind.UPCOMING
        val single = kind == WidgetPinner.Kind.COUNTDOWN
        val max = if (kind == WidgetPinner.Kind.MULTI) 3 else Int.MAX_VALUE

        // Widget uygulamanın içinden seçilip eklendiyse seçimi tekrar sorma.
        WidgetSelections.takePending(this)?.let { pending ->
            lifecycleScope.launch { save(appWidgetId, pending.takeIf { it.isNotEmpty() }, kind) }
            return
        }

        val today = LocalDate.now()
        val exams = ExamRepository.catalog(this).exams.filterNot { ExamStatus.isPast(it, today) }
        val initial = WidgetSelections.get(this, appWidgetId)

        setContent {
            AppTheme {
                ConfigScreen(
                    single = single,
                    max = max,
                    exams = exams,
                    favorites = Favorites.ids(this),
                    initial = initial,
                    onSave = { selection -> save(appWidgetId, selection, kind) },
                )
            }
        }
    }

    private suspend fun save(appWidgetId: Int, selection: Set<String>?, kind: WidgetPinner.Kind) {
        WidgetSelections.set(this, appWidgetId, selection)
        WidgetData.refresh(this, appWidgetId, kind.factory())
        setResult(Activity.RESULT_OK, resultIntent(appWidgetId))
        finish()
    }

    private fun resultIntent(appWidgetId: Int) =
        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfigScreen(
    single: Boolean,
    max: Int,
    exams: List<Exam>,
    favorites: Set<String>,
    initial: Set<String>?,
    onSave: suspend (Set<String>?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    // null = otomatik (★ takip edilenler)
    var selection by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    // Takip edilenler listenin başında.
    val shown = exams
        .filter { q.isEmpty() || it.name.lowercase().contains(q) }
        .sortedWith(compareBy({ it.id !in favorites }, { it.firstExamDate }))

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Text(
                    when {
                        single -> "Geri sayım için sınav seç"
                        max < Int.MAX_VALUE -> "En fazla $max sınav seç"
                        else -> "Widget'ta gösterilecek sınavlar"
                    },
                )
            })
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = { scope.launch { onSave(selection) } },
                    enabled = selection == null || selection!!.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                ) { Text("Widget'ı kaydet") }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OptionRow(
                    title = "★ Takip ettiklerimi otomatik göster",
                    subtitle = "Yıldızladığın sınavlardan tarihi en yakın olan(lar)",
                    checked = selection == null,
                    single = true,
                    onClick = { selection = null },
                )
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Sınav ara") },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
            }
            items(shown, key = { it.id }) { exam ->
                val checked = selection?.contains(exam.id) == true
                OptionRow(
                    title = (if (exam.id in favorites) "★ " else "") + exam.name,
                    subtitle = "Sınav: " + exam.firstExamDate.tr(),
                    checked = checked,
                    single = single,
                    onClick = {
                        selection = if (single) {
                            setOf(exam.id)
                        } else {
                            val current = selection.orEmpty()
                            when {
                                checked -> current - exam.id
                                current.size >= max -> current
                                else -> current + exam.id
                            }
                        }
                    },
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun OptionRow(title: String, subtitle: String, checked: Boolean, single: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (single) RadioButton(selected = checked, onClick = onClick)
            else Checkbox(checked = checked, onCheckedChange = { onClick() })
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
