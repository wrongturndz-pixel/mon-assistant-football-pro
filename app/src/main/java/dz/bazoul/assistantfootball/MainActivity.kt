package dz.bazoul.assistantfootball

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val Navy = Color(0xFF101C2C)
private val Gold = Color(0xFFD8AD57)
private val SurfaceDark = Color(0xFF1A2A3D)
private val Muted = Color(0xFF9EADBD)

data class Player(val name: String, val category: String, val position: String, val number: String)
data class MatchItem(val opponent: String, val date: String, val venue: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FootballApp(this) }
    }
}

@Composable
fun FootballApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("football_pro", Context.MODE_PRIVATE) }
    val players = remember { mutableStateListOf<Player>().apply {
        val a = runCatching { JSONArray(prefs.getString("players", "[]")) }.getOrNull() ?: JSONArray()
        for (i in 0 until a.length()) { val o = a.optJSONObject(i) ?: continue
            add(Player(o.optString("name"), o.optString("category"), o.optString("position"), o.optString("number")))
        }
    } }
    val matches = remember { mutableStateListOf<MatchItem>().apply {
        val a = runCatching { JSONArray(prefs.getString("matches", "[]")) }.getOrNull() ?: JSONArray()
        for (i in 0 until a.length()) { val o = a.optJSONObject(i) ?: continue
            add(MatchItem(o.optString("opponent"), o.optString("date"), o.optString("venue")))
        }
    } }
    fun savePlayers() { val a = JSONArray(); players.forEach { a.put(JSONObject().put("name",it.name).put("category",it.category).put("position",it.position).put("number",it.number)) }; prefs.edit().putString("players",a.toString()).apply() }
    fun saveMatches() { val a = JSONArray(); matches.forEach { a.put(JSONObject().put("opponent",it.opponent).put("date",it.date).put("venue",it.venue)) }; prefs.edit().putString("matches",a.toString()).apply() }

    var selected by remember { mutableStateOf("Accueil") }
    var showPlayerDialog by remember { mutableStateOf(false) }
    var showMatchDialog by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Navy, surface = SurfaceDark, onPrimary = Navy, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(containerColor = Navy, bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                listOf("Accueil" to Icons.Default.Dashboard, "Joueurs" to Icons.Default.Groups, "Matchs" to Icons.Default.SportsSoccer, "Stats" to Icons.Default.BarChart).forEach { (label, icon) ->
                    NavigationBarItem(selected = selected == label, onClick = { selected = label }, icon = { Icon(icon, contentDescription = label) }, label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Navy, unselectedTextColor = Muted, unselectedIconColor = Muted))
                }
            }
        }) { padding ->
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Text("MON ASSISTANT", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("FOOTBALL PRO", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Séniors et vétérans de Bazoul", color = Muted, fontSize = 14.sp)
                }
                item { SeasonCard() }
                when (selected) {
                    "Accueil" -> {
                        item { Text("Vue d'ensemble", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricCard("Joueurs", players.size.toString(), Modifier.weight(1f))
                            MetricCard("Matchs", matches.size.toString(), Modifier.weight(1f))
                        } }
                        item { SectionCard("Prochain match", matches.firstOrNull()?.let { "${it.opponent} • ${it.date}" } ?: "Aucune rencontre programmée", "Ajoutez une rencontre dans l'onglet Matchs.") }
                        item { SectionCard("Effectif", "${players.size} joueur(s) enregistré(s)", "Les données sont conservées sur cet appareil.") }
                    }
                    "Joueurs" -> {
                        item { Row(verticalAlignment = Alignment.CenterVertically) { Text("Effectif", fontSize = 21.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); Button(onClick = { showPlayerDialog = true }) { Icon(Icons.Default.Add, null); Text("Ajouter") } } }
                        if (players.isEmpty()) item { SectionCard("Aucun joueur", "Commencez votre effectif", "Appuyez sur Ajouter pour enregistrer un joueur.") }
                        itemsIndexed(players) { index, p ->
                            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("${p.category} • ${p.position} • N° ${p.number.ifBlank { "—" }}", color = Muted, fontSize = 12.sp)
                                    }
                                    IconButton(onClick = { players.removeAt(index); savePlayers() }) { Icon(Icons.Default.Delete, "Supprimer", tint = Color(0xFFE58A8A)) }
                                }
                            }
                        }
                    }
                    "Matchs" -> {
                        item { Row(verticalAlignment = Alignment.CenterVertically) { Text("Calendrier", fontSize = 21.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); Button(onClick = { showMatchDialog = true }) { Icon(Icons.Default.Add, null); Text("Ajouter") } } }
                        if (matches.isEmpty()) item { SectionCard("Calendrier vide", "Programmez une rencontre", "Ajoutez l'adversaire, la date et le lieu du match.") }
                        itemsIndexed(matches) { index, m ->
                            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("VS  ${m.opponent}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("${m.date} • ${m.venue}", color = Muted, fontSize = 12.sp)
                                    }
                                    IconButton(onClick = { matches.removeAt(index); saveMatches() }) { Icon(Icons.Default.Delete, "Supprimer", tint = Color(0xFFE58A8A)) }
                                }
                            }
                        }
                    }
                    else -> {
                        item { Text("Statistiques", fontSize = 21.sp, fontWeight = FontWeight.Bold) }
                        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard("Joueurs", players.size.toString(), Modifier.weight(1f)); MetricCard("Matchs programmés", matches.size.toString(), Modifier.weight(1f)) } }
                        item { SectionCard("Bilan", "Saison 2026–2027", "Les scores, buteurs et statistiques détaillées seront ajoutés dans une prochaine étape.") }
                    }
                }
                item { Text("SAISON SPORTIVE 2026–2027", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp) }
            }
        }
        if (showPlayerDialog) AddPlayerDialog(onDismiss = { showPlayerDialog = false }, onSave = { p -> players.add(p); savePlayers(); showPlayerDialog = false })
        if (showMatchDialog) AddMatchDialog(onDismiss = { showMatchDialog = false }, onSave = { m -> matches.add(m); saveMatches(); showMatchDialog = false })
    }
}

@Composable
private fun AddPlayerDialog(onDismiss: () -> Unit, onSave: (Player) -> Unit) {
    var name by remember { mutableStateOf("") }; var category by remember { mutableStateOf("Séniors") }
    var position by remember { mutableStateOf("Gardien") }; var number by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Nouveau joueur") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Nom et prénom") }, singleLine = true)
            Text("Catégorie"); Row { listOf("Séniors", "Vétérans").forEach { FilterChip(selected = category == it, onClick = { category = it }, label = { Text(it) }, modifier = Modifier.padding(end = 6.dp)) } }
            var expanded by remember { mutableStateOf(false) }
            Box { OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(position); Spacer(Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }
                DropdownMenu(expanded, { expanded = false }) { listOf("Gardien","Défenseur","Milieu","Attaquant").forEach { DropdownMenuItem(text = { Text(it) }, onClick = { position = it; expanded = false }) } }
            }
            OutlinedTextField(number, { number = it.filter(Char::isDigit).take(2) }, label = { Text("Numéro de maillot") }, singleLine = true)
        } }, confirmButton = { Button(onClick = { if (name.isNotBlank()) onSave(Player(name.trim(), category, position, number)) }, enabled = name.isNotBlank()) { Text("Enregistrer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMatchDialog(onDismiss: () -> Unit, onSave: (MatchItem) -> Unit) {
    var opponent by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("Domicile") }
    var showCalendar by remember { mutableStateOf(false) }
    var venueExpanded by remember { mutableStateOf(false) }

    AlertDialog(onDismissRequest = onDismiss, title = { Text("Programmer un match") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(opponent, { opponent = it }, label = { Text("Équipe adverse") }, singleLine = true)
            Text("Date de la rencontre", color = Muted, fontSize = 13.sp)
            OutlinedButton(onClick = { showCalendar = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (date.isBlank()) "Choisir une date dans l’agenda" else date)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            Text("Lieu de la rencontre", color = Muted, fontSize = 13.sp)
            Box {
                OutlinedButton(onClick = { venueExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(venue)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = venueExpanded, onDismissRequest = { venueExpanded = false }) {
                    listOf("Domicile", "Extérieur").forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { venue = option; venueExpanded = false })
                    }
                }
            }
        } },
        confirmButton = { Button(onClick = { if (opponent.isNotBlank() && date.isNotBlank()) onSave(MatchItem(opponent.trim(), date, venue)) }, enabled = opponent.isNotBlank() && date.isNotBlank()) { Text("Enregistrer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } })

    if (showCalendar) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showCalendar = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).apply { timeZone = TimeZone.getTimeZone("UTC") }
                        date = formatter.format(Date(millis))
                    }
                    showCalendar = false
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { showCalendar = false }) { Text("Annuler") } }
        ) {
            DatePicker(state = datePickerState, title = { Text("Sélectionner la date") }, headline = { Text("Date du match") })
        }
    }
}

@Composable
private fun SeasonCard() {
    Card(colors = CardDefaults.cardColors(containerColor = Gold), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) { Text("SAISON EN COURS", color = Navy.copy(alpha = .7f), fontSize = 11.sp, fontWeight = FontWeight.Bold); Text("2026 — 2027", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold); Text("Football à 11  •  Gestion personnelle", color = Navy, fontSize = 12.sp) }
    }
}
@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(16.dp)) { Column(Modifier.padding(16.dp)) { Text(value, color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold); Text(title, color = Muted, fontSize = 12.sp) } }
}
@Composable
private fun SectionCard(title: String, headline: String, detail: String) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { Text(title.uppercase(), color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp); Text(headline, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Text(detail, color = Muted, fontSize = 13.sp) }
    }
}
