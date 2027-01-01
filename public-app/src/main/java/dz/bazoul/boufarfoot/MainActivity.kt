package dz.bazoul.boufarfoot

import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

private val Forest = Color(0xFF123D32)
private val Green = Color(0xFF28A879)
private val Mint = Color(0xFFE9F5EF)
private val Ink = Color(0xFF172A25)
private val Muted = Color(0xFF71827B)
private val Canvas = Color(0xFFF5F8F6)
private const val CREATOR_PHOTO_B64 = "B64_PLACEHOLDER"
private const val SUPABASE_URL = "https://zvcxyukgjdqcjoclhenv.supabase.co"
private const val SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp2Y3h5dWtnamRxY2pvY2xoZW52Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTg1ODEyNTYsImV4cCI6MjExNDE1NzI1Nn0.qRzjURq-Npvm6z1WeginwmZer1BpCQQAz18k0Oqp41M"
private data class PlayerMatchStat(val name:String,val assists:Int,val minutes:Int)
private data class PublicMatch(val opponent:String,val date:String,val venue:String,val competition:String,val home:Int?,val away:Int?,val scorers:Map<String,Int>,val time:String="",val cancelled:Boolean=false,val cancelReason:String="",val weekday:String="",val playerStats:List<PlayerMatchStat> = emptyList())
private data class PublicPlayer(val name:String,val category:String,val position:String,val number:String,val photoUrl:String="",val isStarter:Boolean=false,val sortOrder:Int=0,val slotOrder:Int=Int.MAX_VALUE)
private data class PublicCallup(val label:String,val opponent:String,val date:String,val formation:String,val players:List<PublicPlayer>,val isGlobal:Boolean=false)
private data class ClubNews(val id:String,val title:String,val content:String,val createdAt:String)
private suspend fun loadClubNews():List<ClubNews> = withContext(Dispatchers.IO) {
    val c = (URL("$SUPABASE_URL/rest/v1/club_news?select=id,title,content,created_at&is_published=eq.true&order=created_at.desc").openConnection() as HttpURLConnection)
    c.requestMethod = "GET"; c.connectTimeout = 15000; c.readTimeout = 15000
    c.setRequestProperty("apikey", SUPABASE_KEY); c.setRequestProperty("Authorization", "Bearer $SUPABASE_KEY")
    try {
        val code=c.responseCode
        val raw=(if(code in 200..299)c.inputStream else c.errorStream)?.bufferedReader()?.use{it.readText()}.orEmpty()
        if(code !in 200..299) throw IllegalStateException("Erreur actualités (HTTP $code) : $raw")
        val rows=JSONArray(raw)
        (0 until rows.length()).map { i -> rows.getJSONObject(i).let { ClubNews(it.optString("id"),it.optString("title"),it.optString("content"),it.optString("created_at")) } }
    } finally { c.disconnect() }
}
private suspend fun loadPublicCallups():List<PublicCallup> = withContext(Dispatchers.IO) {
    val url = URL("$SUPABASE_URL/rest/v1/public_callups?select=local_id,match_label,opponent,match_date,formation,players&is_published=eq.true")
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15000
        readTimeout = 15000
        setRequestProperty("apikey", SUPABASE_KEY)
        setRequestProperty("Authorization", "Bearer $SUPABASE_KEY")
        setRequestProperty("Accept", "application/json")
        setRequestProperty("Accept-Profile", "public")
    }
    try {
        val code = connection.responseCode
        val body = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("Erreur serveur convocations (HTTP $code) : $body")
        val array = JSONArray(body)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val a = o.optJSONArray("players") ?: JSONArray()
            val ps = (0 until a.length()).mapNotNull { j ->
                a.optJSONObject(j)?.let { p ->
                    val name = p.optString("name").trim()
                    if (name.isBlank()) null else PublicPlayer(name, p.optString("category"), p.optString("position"), p.optString("number"), p.optString("photo_url"), p.optBoolean("is_starter", false), slotOrder = p.optInt("slot_order", Int.MAX_VALUE))
                }
            }
            PublicCallup(o.optString("match_label"), o.optString("opponent"), o.optString("match_date"), o.optString("formation", "4-3-3"), ps, o.optString("local_id") == "global_callup_pool")
        }
    } finally { connection.disconnect() }
}
private suspend fun loadPublicMatches():List<PublicMatch> = withContext(Dispatchers.IO) {
    val url = URL("$SUPABASE_URL/rest/v1/public_match_posts?select=opponent,match_date,match_time,match_weekday,venue,competition,home_goals,away_goals,scorers,player_stats,is_cancelled,cancellation_reason&is_published=eq.true&order=match_date.asc")
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12000
        readTimeout = 12000
        setRequestProperty("apikey", SUPABASE_KEY)
        setRequestProperty("Authorization", "Bearer $SUPABASE_KEY")
        setRequestProperty("Accept", "application/json")
    }
    try {
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("Supabase HTTP $code : $body")
        val array = JSONArray(body)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val scorerArray = o.optJSONArray("scorers") ?: JSONArray()
            val scorerMap = buildMap { for (j in 0 until scorerArray.length()) { val scorer = scorerArray.optJSONObject(j) ?: continue; val name = scorer.optString("name").trim(); val goals = scorer.optInt("goals", 0); if (name.isNotBlank() && goals > 0) put(name, goals) } }
            PublicMatch(o.optString("opponent"),o.optString("match_date"),o.optString("venue"),o.optString("competition"),if(o.isNull("home_goals")) null else o.optInt("home_goals"),if(o.isNull("away_goals")) null else o.optInt("away_goals"),scorerMap,o.optString("match_time"),o.optBoolean("is_cancelled",false),o.optString("cancellation_reason"),o.optString("match_weekday"),(o.optJSONArray("player_stats")?.let{arr->(0 until arr.length()).mapNotNull{index->val stat=arr.optJSONObject(index) ?: return@mapNotNull null;PlayerMatchStat(stat.optString("name"),stat.optInt("assists",0),stat.optInt("minutes",0))}}?:emptyList()))
        }
    } finally { connection.disconnect() }
}

private suspend fun loadPublicPlayers():List<PublicPlayer> = withContext(Dispatchers.IO) {
    val url = URL("$SUPABASE_URL/rest/v1/public_players?select=name,category,position,number,photo_url,sort_order&is_published=eq.true&order=sort_order.asc,name.asc")
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12000
        readTimeout = 12000
        setRequestProperty("apikey", SUPABASE_KEY)
        setRequestProperty("Authorization", "Bearer $SUPABASE_KEY")
        setRequestProperty("Accept", "application/json")
    }
    try {
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("Supabase HTTP $code : $body")
        val array = JSONArray(body)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            PublicPlayer(o.optString("name"),o.optString("category"),o.optString("position"),o.optString("number"),o.optString("photo_url"),sortOrder=o.optInt("sort_order",0))
        }.filter { it.name.isNotBlank() }.distinctBy { it.name.trim().lowercase(java.util.Locale.ROOT).replace(Regex("\\s+"), " ") }
    } finally { connection.disconnect() }
}

class MainActivity : ComponentActivity() {
    private var appResumed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BoufaraApp(appResumed) }
    }

    override fun onResume() {
        super.onResume()
        appResumed = true
    }

    override fun onPause() {
        appResumed = false
        super.onPause()
    }
}

@Composable
private fun BoufaraApp(isResumed: Boolean) {
    var arabic by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(0) }
    var matches by remember { mutableStateOf<List<PublicMatch>>(emptyList()) }
    var players by remember { mutableStateOf<List<PublicPlayer>>(emptyList()) }
    var callups by remember { mutableStateOf<List<PublicCallup>>(emptyList()) }
    var clubNews by remember { mutableStateOf<List<ClubNews>>(emptyList()) }
    var newsError by remember { mutableStateOf("") }
    var callupsError by remember { mutableStateOf("") }
    var playersLoading by remember { mutableStateOf(true) }
    var playersError by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf(false) }
    var loadErrorDetail by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }
    // Actualisation périodique uniquement lorsque BOUFARA FOOT est au premier plan.
    // Le premier rafraîchissement est immédiat à chaque retour dans l'application.
    LaunchedEffect(isResumed) {
        if (isResumed) {
            while (true) {
                refreshKey++
                delay(20_000)
            }
        }
    }
    LaunchedEffect(refreshKey) {
        loading = true
        try {
            matches = loadPublicMatches()
            loadError = false
            loadErrorDetail = ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            loadError = true
            loadErrorDetail = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "Erreur inconnue"}"
        } finally { loading = false }
        playersLoading = true
        try { players = loadPublicPlayers(); playersError = "" }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { playersError = e.localizedMessage ?: "Erreur de chargement" }
        finally { playersLoading = false }
        try { clubNews = loadClubNews(); newsError = "" }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { newsError = e.localizedMessage ?: "Erreur de chargement" }
        try { callups = loadPublicCallups(); callupsError = "" }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { callupsError = e.localizedMessage ?: "Erreur de chargement" }
    }
    CompositionLocalProvider(LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = lightColorScheme(primary = Forest, secondary = Green, background = Canvas, surface = Color.White, onPrimary = Color.White, onBackground = Ink, onSurface = Ink)) {
            Scaffold(
                containerColor = Canvas,
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        val labels = if (arabic) listOf("الرئيسية", "المباريات", "الفريق", "الاستدعاءات", "الإحصائيات", "حول التطبيق") else listOf("Accueil", "Matchs", "Effectif", "Convoqués", "Stats", "À PROPOS DE")
                        val icons = listOf(Icons.Filled.Home, Icons.Filled.SportsSoccer, Icons.Filled.Groups, Icons.Filled.Assignment, Icons.Filled.BarChart, Icons.Filled.Campaign)
                        labels.forEachIndexed { i, label ->
                            NavigationBarItem(selected = selected == i, onClick = { selected = i }, icon = { Icon(icons[i], contentDescription = label) }, label = { Text(label, fontSize = 10.sp) })
                        }
                    }
                }
            ) { padding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("BOUFARA FOOT", color = Forest, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                Text(if (arabic) "الأكابر والقدماء • بازول" else "Séniors et vétérans • Bazoul", color = Muted, fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { refreshKey++ }, enabled = !loading) {
                                    Icon(Icons.Filled.Refresh, contentDescription = if (arabic) "تحديث" else "Actualiser", tint = Forest)
                                }
                                FilledTonalButton(onClick = { arabic = !arabic }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Mint, contentColor = Forest)) {
                                    Text(if (arabic) "FR" else "عربي", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    item {
                        Column(Modifier.fillMaxWidth().background(Forest, RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(if (arabic) "معًا من أجل الفريق" else "TOUS DERRIÈRE L'ÉQUIPE", color = Color(0xFFBCE8D4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (arabic) "مرحبًا بكم في BOUFARA FOOT" else "Bienvenue sur BOUFARA FOOT", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(if (arabic) "تابعوا أخبار الفريق ونتائجه ومواعيده." else "Suivez les actualités, les résultats et les rendez-vous de l'équipe.", color = Color(0xFFE1EEE8), fontSize = 13.sp)
                            Text(if (arabic) "الموسم الرياضي 2026–2027" else "Saison sportive 2026–2027", color = Color.White, fontSize = 12.sp)
                        }
                    }
                    if (selected == 0) {
                        item { SectionTitle(if (arabic) "آخر المستجدات" else "À LA UNE", if (arabic) "أخبار الفريق" else "Les informations du club") }
                        if (newsError.isNotBlank()) item { PublicCard(Icons.Filled.CloudOff, if (arabic) "تعذر تحميل الأخبار" else "Impossible de charger les actualités", newsError) }
                        else if (clubNews.isEmpty()) item { PublicCard(Icons.Filled.Campaign, if (arabic) "لا توجد أخبار منشورة حاليًا" else "Aucune actualité publiée pour le moment", if (arabic) "ستظهر هنا الإعلانات والأخبار التي ينشرها المسؤول." else "Les annonces validées par l'administration apparaîtront ici.") }
                        else items(clubNews) { news ->
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
                                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(news.title, color = Forest, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    if (news.createdAt.isNotBlank()) Text(news.createdAt.take(10), color = Muted, fontSize = 10.sp)
                                    if (news.content.isNotBlank()) Text(news.content, color = Ink, fontSize = 13.sp, lineHeight = 19.sp)
                                }
                            }
                        }
                        item { SectionTitle(if (arabic) "المباريات المنشورة" else "CALENDRIER PUBLIC", if (arabic) "المباريات القادمة والنتائج" else "Rencontres validées par le club") }
                        if (loading) item { PublicCard(Icons.Filled.Sync, if (arabic) "جارٍ تحميل المباريات" else "Chargement des rencontres…", if (arabic) "يرجى الانتظار" else "Connexion à l'espace public.") }
                        else if (loadError) item { PublicCard(Icons.Filled.CloudOff, if (arabic) "تعذر الاتصال" else "Échec de connexion au serveur", loadErrorDetail) }
                        else if (matches.isEmpty()) item { PublicCard(Icons.Filled.EventBusy, if (arabic) "لا توجد مباراة منشورة" else "Aucune rencontre publiée", if (arabic) "ستظهر هنا المباريات التي يوافق المسؤول على نشرها." else "Les matchs apparaîtront ici après validation de leur publication dans Admin.") }
                        else items(matches) { match -> MatchPublicCard(match, arabic, players) }
                    } else if (selected == 3) {
                        item { SectionTitle(if (arabic) "اللاعبون المستدعون" else "Joueurs convoqués", if (arabic) "القوائم الرسمية المنشورة من إدارة الفريق" else "Listes officielles publiées par l’administration de l’équipe") }
                        if (callupsError.isNotBlank()) item { PublicCard(Icons.Filled.CloudOff, if (arabic) "تعذر تحميل الاستدعاءات" else "Impossible de charger les convocations", callupsError) }
                        else if (callups.isEmpty()) item { PublicCard(Icons.Filled.EventBusy, if (arabic) "لا توجد استدعاءات منشورة" else "Aucun joueur convoqué publié", if (arabic) "ستظهر هنا القوائم بعد نشرها من تطبيق الإدارة." else "Les listes apparaîtront ici après leur publication depuis l’application administrateur.") }
                        else items(callups.sortedBy { if (it.isGlobal) 0 else 1 }) { callup -> if (callup.isGlobal) GlobalRosterCard(callup, arabic) else PublicCallupCard(callup, arabic) }
                    } else if (selected == 4) {
                        val played = matches.filter { it.home != null && it.away != null }
                        val wins = played.count { it.home!! > it.away!! }
                        val draws = played.count { it.home == it.away }
                        val losses = played.size - wins - draws
                        val goalsFor = played.sumOf { it.home ?: 0 }
                        val goalsAgainst = played.sumOf { it.away ?: 0 }
                        val scorers = played.flatMap { it.scorers.entries }.groupBy { it.key }.mapValues { entry -> entry.value.sumOf { it.value } }.toList().sortedByDescending { it.second }
                        val homeGames = played.filter { it.venue.contains("Domicile", true) }
                        val awayGames = played.filter { it.venue.contains("Extérieur", true) || it.venue.contains("Exterieur", true) }
                        item { SectionTitle(if (arabic) "إحصائيات الموسم" else "Statistiques de la saison", if (arabic) "أكابر وقدامى بازول • 2026–2027" else "Séniors et vétérans de Bazoul • 2026–2027") }
                        item { PublicStatsCard(if (arabic) "الحصيلة العامة" else "Bilan général", listOf((if (arabic) "المباريات الملعوبة" else "Matchs joués") to played.size.toString(), (if (arabic) "الانتصارات" else "Victoires") to wins.toString(), (if (arabic) "التعادلات" else "Nuls") to draws.toString(), (if (arabic) "الهزائم" else "Défaites") to losses.toString(), (if (arabic) "النقاط" else "Points") to (wins * 3 + draws).toString(), (if (arabic) "نسبة الفوز" else "Taux de victoire") to (if (played.isEmpty()) 0 else wins * 100 / played.size).toString() + " %")) }
                        item { PublicStatsCard(if (arabic) "الفعالية الهجومية والدفاعية" else "Efficacité offensive et défensive", listOf((if (arabic) "الأهداف المسجلة" else "Buts marqués") to goalsFor.toString(), (if (arabic) "الأهداف المستقبلة" else "Buts encaissés") to goalsAgainst.toString(), (if (arabic) "فارق الأهداف" else "Différence de buts") to (if (goalsFor - goalsAgainst > 0) "+${goalsFor - goalsAgainst}" else (goalsFor - goalsAgainst).toString()), (if (arabic) "معدل التسجيل" else "Moyenne de buts marqués") to String.format(java.util.Locale.FRANCE, "%.2f", if (played.isEmpty()) 0.0 else goalsFor.toDouble() / played.size))) }
                        item { PublicStatsCard(if (arabic) "داخل وخارج الديار" else "Domicile et extérieur", listOf((if (arabic) "مباريات داخل الديار" else "Matchs à domicile") to homeGames.size.toString(), (if (arabic) "انتصارات داخل الديار" else "Victoires à domicile") to homeGames.count { it.home!! > it.away!! }.toString(), (if (arabic) "مباريات خارج الديار" else "Matchs à l’extérieur") to awayGames.size.toString(), (if (arabic) "انتصارات خارج الديار" else "Victoires à l’extérieur") to awayGames.count { it.home!! > it.away!! }.toString())) }
                        item { PublicScorersCard(if (arabic) "أفضل الهدافين" else "Meilleurs buteurs", scorers.take(10).mapNotNull { entry -> (players.firstOrNull { it.name.equals(entry.first,true) } ?: PublicPlayer(entry.first,"","","")) .let { it to entry.second } }, arabic, scorers.isEmpty()) }
                        val assists = played.flatMap { it.playerStats }.groupBy { it.name }.mapValues { e -> e.value.sumOf { stat -> stat.assists } }.filter { e -> e.key.isNotBlank() && e.value>0 }.toList().sortedByDescending { it.second }
                        val minutes = played.flatMap { it.playerStats }.groupBy { it.name }.mapValues { e -> e.value.sumOf { stat -> stat.minutes } }.filter { e -> e.key.isNotBlank() && e.value>0 }.toList().sortedByDescending { it.second }
                        item { PublicStatsCard(if(arabic) "أفضل صانعي الأهداف" else "Meilleurs passeurs", assists.take(10).map { it.first to it.second.toString() }) }
                        item { PublicStatsCard(if(arabic) "وقت اللعب" else "Temps de jeu cumulé", minutes.take(10).map { it.first to (it.second.toString()+" min") }) }
                        item { PublicStatsCard(if (arabic) "قوام الفريق" else "Effectif", listOf((if (arabic) "عدد اللاعبين المنشورين" else "Joueurs publiés") to players.size.toString(), (if (arabic) "الأكابر" else "Séniors") to players.count { it.category.contains("Séniors", true) }.toString(), (if (arabic) "القدماء" else "Vétérans") to players.count { it.category.contains("Vétérans", true) }.toString())) }
                        if (played.isEmpty()) item { PublicCard(Icons.Filled.Info, if (arabic) "لا توجد نتائج بعد" else "Pas encore de résultats", if (arabic) "أدخل النتائج في تطبيق الإدارة ثم انشرها لعرض الإحصائيات." else "Saisissez les scores dans l’application administrateur puis publiez-les pour alimenter les statistiques.") }
                    } else {
                        val title = when (selected) {
                            1 -> if (arabic) "المباريات والنتائج" else "Matchs et résultats"
                            2 -> if (arabic) "قائمة اللاعبين" else "Effectif de l'équipe"
                            else -> if (arabic) "أخبار وإعلانات الفريق" else "Actualités et annonces"
                        }
                        item { SectionTitle(title, if (arabic) "معلومات ينشرها مسؤولو الفريق" else "Informations publiées par l'administration") }
                        if (selected == 1) {
                            if (loading) item { PublicCard(Icons.Filled.Sync, if (arabic) "جارٍ التحميل" else "Chargement des matchs…", "") }
                            else if (matches.isNotEmpty()) items(matches) { match -> MatchPublicCard(match, arabic, players) }
                            else item { PublicCard(Icons.Filled.EventBusy, if (arabic) "لا توجد مباريات" else "Aucun match publié", if (arabic) "ستظهر المباريات المنشورة هنا." else "Les rencontres publiées apparaîtront ici.") }
                        } else if (selected == 2) {
                            if (playersLoading) item { PublicCard(Icons.Filled.Sync, if (arabic) "جارٍ تحميل اللاعبين" else "Chargement de l’effectif…", "") }
                            else if (playersError.isNotBlank()) item { PublicCard(Icons.Filled.CloudOff, if (arabic) "خطأ في الاتصال" else "Erreur de chargement", playersError) }
                            else if (players.isEmpty()) item { PublicCard(Icons.Filled.Groups, if (arabic) "لا يوجد لاعب منشور" else "Aucun joueur publié", if (arabic) "سيظهر اللاعبون بعد نشر القائمة من تطبيق الإدارة." else "Publiez l’effectif depuis l’application administrateur pour l’afficher ici.") }
                            else {
                                groupedPlayers(players).forEach { (label, members) ->
                                    item { Text(if (arabic) arabicPositionLabel(label) else label, color = Forest, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                                    items(members) { player -> PublicPlayerCard(player, arabic) }
                                }
                            }
                        } else if (selected == 5) {
                            item {
                                SectionTitle(
                                    if (arabic) "حول التطبيق" else "À PROPOS DE",
                                    if (arabic) "التعريف بصاحب التطبيق" else "Présentation de l’équipe et de son concepteur"
                                )
                            }
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    elevation = CardDefaults.cardElevation(1.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Text(
                                            if (arabic) "مصمم التطبيق" else "LE CONCEPTEUR",
                                            color = Green,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.5.sp
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            val creatorBitmap = remember {
                                                runCatching {
                                                    val bytes = Base64.decode(CREATOR_PHOTO_B64, Base64.DEFAULT)
                                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                                }.getOrNull()
                                            }
                                            if (creatorBitmap != null) {
                                                Image(
                                                    bitmap = creatorBitmap,
                                                    contentDescription = "Photo de CHATOUK Omar",
                                                    modifier = Modifier.size(width = 96.dp, height = 112.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Mint),
                                                    contentScale = ContentScale.Fit,
                                                    alignment = Alignment.Center
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text("CHATOUK Omar", color = Forest, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                Text(
                                                    if (arabic) "مصمم تطبيق BOUFARA FOOT" else "Concepteur de BOUFARA FOOT",
                                                    color = Muted,
                                                    fontSize = 12.sp,
                                                    lineHeight = 17.sp
                                                )
                                                Text("2026–2027", color = Green, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        HorizontalDivider(color = Mint)
                                        Text(
                                            if (arabic) "عن التطبيق" else "BOUFARA FOOT",
                                            color = Green,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.5.sp
                                        )
                                        Text(
                                            if (arabic)
                                                "فضاء لمتابعة أخبار فريق بازول ومبارياته ونتائجه وقائمة لاعبيه والاستدعاءات المنشورة."
                                            else
                                                "BOUFARA FOOT est l’espace public de l’équipe de Bazoul. Il permet aux joueurs et aux supporters de consulter les actualités, les matchs, les résultats, l’effectif et les convocations publiées.",
                                            color = Ink,
                                            fontSize = 14.sp,
                                            lineHeight = 21.sp
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = Green, modifier = Modifier.size(17.dp))
                                            Text(
                                                if (arabic) "تطبيق عمومي • للعرض فقط" else "Application publique • Consultation uniquement",
                                                color = Muted,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            item { PublicCard(Icons.Filled.Info, if (arabic) "لا توجد معلومات منشورة بعد" else "Aucune information publiée pour le moment", if (arabic) "ستُعرض هنا المعلومات التي يسمح المسؤول بنشرها." else "Les informations autorisées à la publication seront affichées ici.") }
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = Green, modifier = Modifier.size(18.dp))
                            Text(if (arabic) "تطبيق عمومي للعرض فقط" else "Application publique • Consultation uniquement", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicCallupCard(callup: PublicCallup, arabic: Boolean) {
    val lineup = buildPublicLineup(callup.players, callup.formation)
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text((if (arabic) "مواجهة ضد " else "Match contre ") + callup.opponent, color = Forest, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(callup.date + " • " + callup.players.size + if (arabic) " لاعب مستدعى" else " joueur(s) convoqué(s)", color = Muted, fontSize = 12.sp)
            LandscapeCallupPitch(lineup.first, lineup.second, callup.formation, arabic)
            HorizontalDivider(color = Mint)
            val starters = callup.players.filter { it.isStarter }
            Text(if (arabic) "اللاعبون الأساسيون حسب المراكز • " + starters.size else "TITULAIRES PAR POSTE • " + starters.size, color = Forest, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
            if (starters.isEmpty()) Text(if (arabic) "لا توجد تشكيلة أساسية منشورة." else "Aucun titulaire publié.", color = Muted, fontSize = 12.sp)
            else groupedPlayers(starters).forEach { (label, members) ->
                Text(if (arabic) arabicPositionLabel(label) else label, color = Forest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                members.forEach { player -> PublicPlayerCard(player, arabic) }
            }
            HorizontalDivider(color = Mint)
            Text(if (arabic) "الاحتياطيون حسب المراكز • " + lineup.third.size else "REMPLAÇANTS PAR POSTE • " + lineup.third.size, color = Forest, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
            if (lineup.third.isEmpty()) Text(if (arabic) "لا يوجد لاعبون احتياطيون ضمن القائمة المنشورة." else "Aucun remplaçant dans la liste publiée.", color = Muted, fontSize = 12.sp)
            else groupedPlayers(lineup.third).forEach { (label, members) ->
                Text(if (arabic) arabicPositionLabel(label) else label, color = Forest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                members.forEach { player -> PublicPlayerCard(player, arabic) }
            }
        }
    }
}

@Composable
private fun GlobalRosterCard(callup: PublicCallup, arabic: Boolean) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (arabic) "القائمة العامة للاعبين المستدعين" else "LISTE GLOBALE DES JOUEURS RETENUS", color = Forest, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text(if (arabic) callup.players.size.toString() + " لاعبًا ضمن القائمة المنشورة" else callup.players.size.toString() + " joueur(s) dans la liste publiée", color = Muted, fontSize = 12.sp)
            if (callup.players.isEmpty()) {
                Text(if (arabic) "لا يوجد لاعبون في القائمة حاليًا." else "Aucun joueur n’est actuellement retenu.", color = Muted, fontSize = 12.sp)
            } else {
                callup.players.sortedBy { it.slotOrder }.forEach { player -> PublicPlayerCard(player, arabic) }
            }
            Text(if (arabic) "تُحدد التشكيلة الأساسية والاحتياطيون لكل مباراة على حدة." else "Les titulaires et les remplaçants sont définis séparément pour chaque match.", color = Muted, fontSize = 11.sp)
        }
    }
}

private fun playerRole(player: PublicPlayer): Int {
    val p = player.position.lowercase()
    return when {
        "gardien" in p || "goal" in p -> 0
        "défenseur" in p || "defenseur" in p || "latéral" in p || "lateral" in p || "arrière" in p || "arriere" in p -> 1
        "milieu" in p -> 2
        "ailier" in p || "attaquant" in p || "avant" in p -> 3
        else -> 4
    }
}

private fun buildPublicLineup(players: List<PublicPlayer>, formation: String): Triple<PublicPlayer?, List<Pair<Float, List<PublicPlayer>>>, List<PublicPlayer>> {
    val selectedStarters = players.filter { it.isStarter }
    val substitutes = players.filterNot { it.isStarter }
    val parsed = formation.split("-").mapNotNull { it.trim().toIntOrNull() }
    val counts = if (parsed.size in 2..4 && parsed.all { it > 0 } && parsed.sum() == 10) parsed else listOf(4, 3, 3)
    val savedOrder = selectedStarters.filter { it.slotOrder in 0..10 }.sortedBy { it.slotOrder }
    val hasExactOrder = savedOrder.size == selectedStarters.size && savedOrder.map { it.slotOrder }.distinct().size == savedOrder.size && savedOrder.isNotEmpty()
    val ordered = if (hasExactOrder) savedOrder else {
        val goalkeeper = selectedStarters.firstOrNull { playerRole(it) == 0 } ?: selectedStarters.firstOrNull()
        val remaining = selectedStarters.filter { it != goalkeeper }.toMutableList()
        val lineRoles = when (counts.size) { 4 -> listOf(1, 2, 2, 3); 3 -> listOf(1, 2, 3); else -> listOf(1, 3) }
        val lines = mutableListOf<PublicPlayer>()
        counts.forEachIndexed { index, count ->
            val preferred = remaining.filter { playerRole(it) == lineRoles[index] }.take(count)
            preferred.forEach { remaining.remove(it) }
            val filled = (preferred + remaining.take((count - preferred.size).coerceAtLeast(0))).take(count)
            filled.forEach { remaining.remove(it) }
            lines.addAll(filled)
        }
        listOfNotNull(goalkeeper) + lines
    }
    val goalkeeper = ordered.firstOrNull()
    val remaining = ordered.drop(1)
    val lines = mutableListOf<Pair<Float, List<PublicPlayer>>>()
    var cursor = 0
    counts.forEachIndexed { index, count ->
        val members = remaining.drop(cursor).take(count)
        cursor += count
        val x = .78f - (.52f * index / (counts.size - 1).toFloat())
        lines.add(x to members)
    }
    return Triple(goalkeeper, lines, substitutes)
}
private fun groupedPlayers(players: List<PublicPlayer>): List<Pair<String, List<PublicPlayer>>> {
    val labels = listOf("Gardiens", "Défenseurs", "Milieux de terrain", "Ailiers et attaquants", "Autres postes")
    return labels.mapIndexed { index, label ->
        label to players.filter { playerRole(it) == index }.sortedWith(compareBy<PublicPlayer> { it.sortOrder }.thenBy { it.number.toIntOrNull() ?: Int.MAX_VALUE }.thenBy { it.name })
    }.filter { it.second.isNotEmpty() }
}

private fun arabicPositionLabel(label: String) = when (label) {
    "Gardiens" -> "حراس المرمى"
    "Défenseurs" -> "المدافعون"
    "Milieux de terrain" -> "لاعبو الوسط"
    "Ailiers et attaquants" -> "الأجنحة والمهاجمون"
    else -> "مراكز أخرى"
}

@Composable
private fun LandscapeCallupPitch(
    goalkeeper: PublicPlayer?,
    lines: List<Pair<Float, List<PublicPlayer>>>,
    formation: String,
    arabic: Boolean
) {
    // Terrain volontairement plus haut : les étiquettes de noms disposent d'un espace dédié.
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF176342))) {
        Canvas(Modifier.fillMaxSize()) {
            val line = Color.White.copy(alpha = .82f)
            val stroke = 2.dp.toPx()
            drawRect(line, topLeft = Offset(stroke * 2, stroke * 2), size = Size(size.width - stroke * 4, size.height - stroke * 4), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            drawLine(line, Offset(size.width / 2, stroke * 2), Offset(size.width / 2, size.height - stroke * 2), stroke)
            drawCircle(line, size.minDimension * .16f, Offset(size.width / 2, size.height / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            val boxW = size.width * .13f
            val boxH = size.height * .48f
            drawRect(line, Offset(stroke * 2, (size.height - boxH) / 2), Size(boxW, boxH), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            drawRect(line, Offset(size.width - boxW - stroke * 2, (size.height - boxH) / 2), Size(boxW, boxH), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        }
        @Composable fun placeLine(x: Float, members: List<PublicPlayer>) {
            members.forEachIndexed { index, player ->
                val y = if (members.size == 1) .50f else .14f + (.72f * index / (members.size - 1).toFloat())
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.offset(x = maxWidth * x - 39.dp, y = maxHeight * y - 31.dp).width(78.dp)
                ) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                        if (player.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = player.photoUrl,
                                contentDescription = player.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else {
                            Text(player.number.ifBlank { "•" }, color = Forest, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }
                    Text(
                        player.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                            .background(Color(0xB8102C22), RoundedCornerShape(5.dp))
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    )
                    if (player.number.isNotBlank()) {
                        Text("#" + player.number, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        goalkeeper?.let { placeLine(.92f, listOf(it)) }
        lines.forEach { (x, members) -> placeLine(x, members) }
    }
}

@Composable
private fun PublicStatsCard(title: String, rows: List<Pair<String, String>>) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = Forest, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            rows.forEachIndexed { index, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(row.first, color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(row.second, color = Forest, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                if (index < rows.lastIndex) HorizontalDivider(color = Mint)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = Forest, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun PublicCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Box(Modifier.size(46.dp).background(Mint, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Forest, modifier = Modifier.size(23.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(detail, color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
    }
}
@Composable
private fun PublicPlayerCard(player: PublicPlayer, arabic: Boolean) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (player.photoUrl.isNotBlank()) {
                AsyncImage(model = player.photoUrl, contentDescription = player.name, contentScale = ContentScale.Crop, modifier = Modifier.size(58.dp).clip(CircleShape).background(Mint))
            } else {
                Box(Modifier.size(44.dp).background(Mint, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = Forest, modifier = Modifier.size(23.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(player.name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                val details = listOf(player.category, player.position).filter { it.isNotBlank() }.joinToString(" • ")
                if (details.isNotBlank()) Text(details, color = Muted, fontSize = 12.sp)
            }
            if (player.number.isNotBlank()) Text("#" + player.number, color = Forest, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun PublicScorersCard(title: String, scorers: List<Pair<PublicPlayer,Int>>, arabic: Boolean, empty: Boolean) {
    Card(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=Color.White),elevation=CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Text(title,color=Forest,fontWeight=FontWeight.Bold,fontSize=15.sp)
            if(empty || scorers.isEmpty()) Text(if(arabic)"لا توجد بيانات هدافين" else "Aucun buteur renseigné",color=Muted,fontSize=12.sp)
            else scorers.forEachIndexed { index, entry -> Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                if(entry.first.photoUrl.isNotBlank()) AsyncImage(model=entry.first.photoUrl,contentDescription=entry.first.name,contentScale=ContentScale.Crop,modifier=Modifier.size(42.dp).clip(CircleShape)) else Box(Modifier.size(42.dp).background(Mint,CircleShape),contentAlignment=Alignment.Center){Icon(Icons.Filled.Person,null,tint=Forest)}
                Text("${index+1}. ${entry.first.name}",Modifier.weight(1f),color=Ink,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                Text("${entry.second}"+(if(arabic)" هدف" else " but(s)"),color=Green,fontWeight=FontWeight.Bold,fontSize=12.sp)
            } }
        }
    }
}

private fun formatPublicMatchDate(value:String):String = runCatching { val parsed=java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT).apply{isLenient=false}.parse(value) ?: return value; java.text.SimpleDateFormat("dd/MM/yyyy",java.util.Locale.FRANCE).format(parsed) }.getOrDefault(value)

@Composable
private fun MatchPublicCard(match: PublicMatch, arabic: Boolean, players: List<PublicPlayer>) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(if (match.cancelled) { if (arabic) "المباراة ملغاة" else "MATCH ANNULÉ" } else if (arabic) "بازول • ${match.venue}" else "BAZOUL • ${match.venue.uppercase()}", color = if(match.cancelled) Color(0xFFB94A48) else Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (arabic) "بازول" else "Bazoul", color = Forest, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(if(match.cancelled) { if(arabic) "ملغاة" else "ANNULÉ" } else if (match.home != null && match.away != null) "${match.home} – ${match.away}" else "VS", color = if(match.cancelled) Color(0xFFB94A48) else Green, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(match.opponent, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Text((if(match.weekday.isNotBlank())match.weekday+" • " else "")+formatPublicMatchDate(match.date)+(if(match.time.isNotBlank())" • "+match.time else "")+" • "+match.competition, color = Muted, fontSize = 12.sp)
            if(match.cancelled && match.cancelReason.isNotBlank()) Text((if(arabic)"سبب الإلغاء: " else "Motif de l’annulation : ")+match.cancelReason,color=Color(0xFFB94A48),fontSize=12.sp,fontWeight=FontWeight.SemiBold)
            if(match.scorers.isNotEmpty() && !match.cancelled){Text(if(arabic)"مسجلو الأهداف" else "BUTEURS",color=Forest,fontSize=10.sp,fontWeight=FontWeight.Bold);match.scorers.forEach{(name,count)->val photo=players.firstOrNull{it.name.equals(name,true)}?.photoUrl.orEmpty();Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){if(photo.isNotBlank())AsyncImage(model=photo,contentDescription=name,contentScale=ContentScale.Crop,modifier=Modifier.size(30.dp).clip(CircleShape)) else Icon(Icons.Filled.Person,null,tint=Muted,modifier=Modifier.size(30.dp));Text(name,Modifier.weight(1f),color=Ink,fontSize=12.sp);Text("× $count",color=Green,fontWeight=FontWeight.Bold)}}}
        }
    }
}
