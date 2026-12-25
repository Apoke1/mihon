package eu.kanade.presentation.more.stats

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.LocalLibrary
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.QueryStats
import mihon.icons.materialsymbols.rounded.Schedule
import org.json.JSONObject
import tachiyomi.domain.history.service.ReadingReport
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun duration(ms: Long): String = when {
    ms < 60_000L -> "${ms / 1000} s"
    else -> "${ms / 3_600_000} h ${(ms / 60_000 % 60).toString().padStart(2, '0')}"
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Week(report: ReadingReport) {
    val today = LocalDate.now()
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val max = days.maxOf { report.days[it] ?: 0L }.coerceAtLeast(1)
    val formatter = DateTimeFormatter.ofPattern("EEE", Locale.FRENCH)
    var selected by rememberSaveable { mutableIntStateOf(6) }
    Card(shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("7 derniers jours", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                days.forEachIndexed { index, date ->
                    val amount = report.days[date] ?: 0L
                    Column(
                        Modifier.weight(1f).clickable { selected = index }.padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.fillMaxWidth(0.65f)
                                .height((100f * amount / max).coerceAtLeast(2f).dp)
                                .background(
                                    when {
                                        amount == 0L -> MaterialTheme.colorScheme.outlineVariant
                                        index == selected -> Color(0xFF59C7B0)
                                        else -> Color(0xFFAE8BEA)
                                    },
                                    RoundedCornerShape(6.dp),
                                ),
                        )
                        Text(date.format(formatter), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text("${days[selected]} · ${duration(report.days[days[selected]] ?: 0L)}")
        }
    }
}

@Composable
private fun Calendar(report: ReadingReport) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val now = YearMonth.now()
    val month = now.minusMonths(offset.toLong())
    val dates = List<LocalDate?>(month.atDay(1).dayOfWeek.value - 1) { null } +
        (1..month.lengthOfMonth()).map { month.atDay(it) }
    val max = report.days.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    var selected by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfMonth) }
    Card {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = month.monthValue > 1, onClick = {
                    offset++
                    selected = 1
                }) { Text("‹") }
                Text(
                    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH)),
                    Modifier.weight(1f),
                )
                TextButton(enabled = offset > 0, onClick = {
                    offset--
                    selected = 1
                }) { Text("›") }
            }
            Row {
                "LMMJVSD".forEach { Text(it.toString(), Modifier.weight(1f)) }
            }
            dates.chunked(7).forEach { week ->
                Row {
                    repeat(7) { index ->
                        val date = week.getOrNull(index)
                        val amount = report.days[date] ?: 0L
                        val color = when {
                            date?.dayOfMonth == selected -> MaterialTheme.colorScheme.tertiaryContainer
                            amount == 0L -> Color.Transparent
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f + 0.35f * amount / max)
                        }
                        Box(
                            Modifier.weight(1f).height(48.dp).padding(1.dp)
                                .background(color, RoundedCornerShape(8.dp))
                                .clickable(enabled = date != null) { selected = date?.dayOfMonth ?: 1 },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(date?.dayOfMonth?.toString().orEmpty())
                        }
                    }
                }
            }
            val chosen = month.atDay(selected.coerceIn(1, month.lengthOfMonth()))
            Text("$chosen · ${duration(report.days[chosen] ?: 0L)}")
        }
    }
}

@Composable
private fun ExportDays(report: ReadingReport, json: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extension = if (json) "json" else "csv"
    val contract = ActivityResultContracts.CreateDocument(if (json) "application/json" else "text/csv")
    val launcher = rememberLauncherForActivityResult(contract) { uri ->
        if (uri != null) {
            scope.launch {
                val message = try {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException()
                        output.bufferedWriter().use { writer ->
                            if (json) {
                                val days = JSONObject()
                                report.days.forEach { (day, value) -> days.put(day.toString(), value) }
                                writer.write(JSONObject().put("dailyMilliseconds", days).toString())
                            } else {
                                writer.write("date,active_ms\n")
                                report.days.forEach { (day, value) -> writer.write("$day,$value\n") }
                            }
                        }
                    }
                    "Export terminé"
                } catch (_: IOException) {
                    "Écriture impossible"
                } catch (_: SecurityException) {
                    "Accès au fichier refusé"
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
    TextButton(onClick = { launcher.launch("Mihon-${LocalDate.now()}.$extension") }) {
        Text("Exporter les durées de l’année en ${extension.uppercase()}")
    }
}

@Composable
fun ApokeDashboard(state: StatsScreenState.Success, paddingValues: PaddingValues, clear: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var period by rememberSaveable { mutableIntStateOf(7) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<Long?>(null) }
    val prefs = LocalContext.current.getSharedPreferences("apoke", 0)
    var goal by remember { mutableIntStateOf(prefs.getInt("goal", 30)) }
    val report = state.reports.getValue(period)
    val annual = state.reports.getValue(0)
    val titles = remember(state) { state.library.associateBy { it.id } }
    val ranked = remember(report) { report.byTitle.entries.sortedByDescending { it.value } }
    val genres = remember(report, titles) {
        val totals = mutableMapOf<String, Double>()
        report.byTitle.forEach { (id, ms) ->
            val tags = titles[id]?.manga?.genre.orEmpty().distinct().ifEmpty { listOf("Inconnu") }
            tags.forEach { genre ->
                totals[genre] = totals.getOrDefault(genre, 0.0) + ms.toDouble() / tags.size
            }
        }
        totals.entries.sortedByDescending { it.value }.take(5)
    }
    val labels = listOf("Résumé", "Activité", "Séries", "Objectifs", "Plus")
    val icons = with(MaterialSymbols.Rounded) { listOf(QueryStats, Schedule, LocalLibrary, Check, MoreVert) }
    BackHandler(tab != 0 || detail != null) {
        if (detail != null) detail = null else tab = 0
    }
    Column(Modifier.fillMaxSize().padding(paddingValues)) {
        if (tab == 5) {
            Box(Modifier.weight(1f)) { StatsScreenContent(state, PaddingValues(0.dp)) }
        } else {
            if (tab <= 2) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    mapOf(1 to "Aujourd’hui", 7 to "7 jours", 30 to "30 jours", 0 to "Année").forEach { (n, name) ->
                        FilterChip(selected = period == n, onClick = { period = n }, label = { Text(name) })
                    }
                }
            }
            key(tab, period, detail) {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (tab <= 2 && report.duration == 0L) {
                        item { Text("Aucune lecture enregistrée sur cette période depuis l’installation d’Apoke.") }
                    }
                    when (tab) {
                        0 -> {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Metric("Temps actif", duration(report.duration), Modifier.weight(1f))
                                    Metric("Pages distinctes", report.pages.toString(), Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Metric("Fins de chapitre", report.chapters.toString(), Modifier.weight(1f))
                                    Metric("Jours actifs", report.days.size.toString(), Modifier.weight(1f))
                                }
                            }
                            if (period == 7) item { Week(report) }
                            item { Metric("Temps cumulé Mihon", duration(state.overview.totalReadDuration)) }
                            item {
                                Text(
                                    "Le cumul Mihon inclut l’ancien historique. Les périodes utilisent le suivi actif.",
                                )
                            }
                        }
                        1 -> {
                            item { Metric("Sessions", report.sessions.size.toString()) }
                            item { Metric("Session la plus longue", duration(report.sessions.maxOrNull() ?: 0L)) }
                            item { Metric("Jours consécutifs sur la période", report.streak.toString()) }
                            if (report.duration > 0) {
                                item {
                                    Metric(
                                        "Pages distinctes par heure",
                                        (report.pages * 3_600_000L / report.duration).toString(),
                                    )
                                }
                            }
                            if (period == 0) item { Calendar(report) }
                            items(report.days.keys.sortedDescending()) { date ->
                                Metric(date.toString(), duration(report.days.getValue(date)), Modifier.fillMaxWidth())
                            }
                        }
                        2 -> {
                            val manga = detail?.let { titles[it] }
                            if (manga != null) {
                                item { TextButton(onClick = { detail = null }) { Text("Retour au classement") } }
                                item { Metric(manga.manga.title, duration(report.byTitle[manga.id] ?: 0L)) }
                                item { Metric("Chapitres lus", "${manga.readCount} / ${manga.totalChapters}") }
                                item { Metric("À rattraper", manga.unreadCount.toString()) }
                            } else {
                                item {
                                    Metric("Chapitres en attente", state.library.sumOf { it.unreadCount }.toString())
                                }
                                if (genres.isNotEmpty()) item { Text("Genres · temps réparti") }
                                items(genres) { genre ->
                                    Text("${genre.key} · ${duration(genre.value.toLong())}")
                                }
                                item { Text("Classement par temps actif") }
                                items(ranked) { entry ->
                                    val title = titles[entry.key]?.manga?.title ?: "Hors bibliothèque"
                                    Metric(
                                        title,
                                        duration(entry.value),
                                        Modifier.fillMaxWidth().clickable(enabled = entry.key in titles) {
                                            detail =
                                                entry.key
                                        },
                                    )
                                }
                            }
                        }
                        3 -> {
                            val minutes = state.reports.getValue(1).duration / 60_000
                            item { Metric("Objectif quotidien", "$minutes / $goal min") }
                            item {
                                Row {
                                    listOf(15, 30, 45, 60).forEach { target ->
                                        TextButton(onClick = {
                                            goal = target
                                            prefs.edit { putInt("goal", target) }
                                        }) { Text("$target") }
                                    }
                                }
                            }
                            item { Text(if (minutes >= goal) "Objectif atteint" else "Encore ${goal - minutes} min") }
                            item { Metric("Bilan annuel", duration(annual.duration)) }
                            item { Metric("Jours de lecture", annual.days.size.toString()) }
                            item { Metric("Séries consultées", annual.byTitle.size.toString()) }
                            item { Text("Trophées de l’année") }
                            item { Text(if (annual.chapters > 0) "✓ Premier chapitre" else "Termine un chapitre") }
                            item { Text("Explorateur · ${minOf(100L, annual.duration / 3_600_000)} / 100 h") }
                            item { Text("Bibliophile · ${minOf(100, annual.byTitle.size)} / 100 séries") }
                        }
                        4 -> {
                            item { ExportDays(annual, json = false) }
                            item { ExportDays(annual, json = true) }
                            item { Metric("Chapitres téléchargés", state.chapters.downloadCount.toString()) }
                            item { TextButton(onClick = { tab = 5 }) { Text("Statistiques classiques de Mihon") } }
                            item {
                                Text(
                                    "Pause après 5 minutes sans interaction. Nouvelle session après 15 minutes de pause.",
                                )
                            }
                            item { Text("Les données détaillées restent sur cet appareil. Le mode privé est exclu.") }
                            item { TextButton(onClick = { confirm = true }) { Text("Effacer le suivi détaillé") } }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, name ->
                val selected = tab == index || (tab == 5 && index == 4)
                Column(
                    Modifier.weight(1f).clickable {
                        tab = index
                        detail = null
                    }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        icons[index],
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    )
                    Text(name, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Effacer le suivi détaillé ?") },
            text = { Text("Cette suppression est définitive. L’historique classique de Mihon sera conservé.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    clear()
                }) { Text("Effacer") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Annuler") } },
        )
    }
}
