package dz.bazoul.assistantfootball

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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

private val Navy = Color(0xFF101C2C)
private val Gold = Color(0xFFD8AD57)
private val SurfaceDark = Color(0xFF1A2A3D)
private val Muted = Color(0xFF9EADBD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FootballApp() }
    }
}

@Composable
fun FootballApp() {
    var selected by remember { mutableStateOf("Accueil") }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Gold, background = Navy, surface = SurfaceDark,
        onPrimary = Navy, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(containerColor = SurfaceDark) {
                    listOf(
                        "Accueil" to Icons.Default.Dashboard,
                        "Joueurs" to Icons.Default.Groups,
                        "Matchs" to Icons.Default.SportsSoccer,
                        "Stats" to Icons.Default.BarChart
                    ).forEach { (label, icon) ->
                        NavigationBarItem(
                            selected = selected == label,
                            onClick = { selected = label },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Gold, selectedTextColor = Gold,
                                indicatorColor = Navy, unselectedTextColor = Muted,
                                unselectedIconColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text("MON ASSISTANT", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("FOOTBALL PRO", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Séniors et vétérans de Bazoul", color = Muted, fontSize = 14.sp)
                }
                item { SeasonCard() }
                when (selected) {
                    "Accueil" -> {
                        item { Text("Vue d'ensemble", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricCard("Joueurs", "0", Modifier.weight(1f))
                                MetricCard("Matchs", "0", Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricCard("Victoires", "0", Modifier.weight(1f))
                                MetricCard("Buts marqués", "0", Modifier.weight(1f))
                            }
                        }
                        item { SectionCard("Prochain match", "Aucune rencontre programmée", "Ajoutez un match pour commencer.") }
                        item { SectionCard("Accès rapide", "Effectif • Convocations • Résultats", "Les espaces de gestion seront activés dans les prochaines versions.") }
                    }
                    "Joueurs" -> item { SectionCard("Effectif", "Gestion des joueurs", "Ajout des joueurs, postes, numéros, catégories Séniors et Vétérans.") }
                    "Matchs" -> item { SectionCard("Calendrier", "Programmation des rencontres", "Adversaire, date, lieu, compétition et statut du match.") }
                    else -> item { SectionCard("Statistiques", "Bilan de la saison", "Résultats, classement des buteurs, cartons et historique.") }
                }
                item { Text("SAISON SPORTIVE 2026–2027", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp) }
            }
        }
    }
}

@Composable
private fun SeasonCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Gold),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("SAISON EN COURS", color = Navy.copy(alpha = .7f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("2026 — 2027", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Football à 11  •  Gestion personnelle", color = Navy, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(value, color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SectionCard(title: String, headline: String, detail: String) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title.uppercase(), color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(headline, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Muted, fontSize = 13.sp)
        }
    }
}
