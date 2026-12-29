package dz.bazoul.assistantfootball

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
private val Panel = Color(0xFF1A2A3D)
private val Muted = Color(0xFF9EADBD)

data class Player(val name:String,val category:String,val position:String,val number:String,val phone:String="")
data class MatchItem(val opponent:String,val date:String,val venue:String,val competition:String="Amical",val home:Int=-1,val away:Int=-1,val scorers:String="",val notes:String="")
data class Training(val date:String,val theme:String,val place:String,val attendance:String="")

private class Store(c:Context) {
    private val p=c.getSharedPreferences("football_pro",Context.MODE_PRIVATE)
    fun players():List<Player>{ val a=arr("players"); return (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{ o->Player(o.optString("name"),o.optString("category"),o.optString("position"),o.optString("number"),o.optString("phone"))}}}
    fun matches():List<MatchItem>{val a=arr("matches");return (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{o->MatchItem(o.optString("opponent"),o.optString("date"),o.optString("venue"),o.optString("competition","Amical"),o.optInt("home",-1),o.optInt("away",-1),o.optString("scorers"),o.optString("notes"))}}}
    fun trainings():List<Training>{val a=arr("trainings");return (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{o->Training(o.optString("date"),o.optString("theme"),o.optString("place"),o.optString("attendance"))}}}
    fun callups():JSONObject=runCatching{JSONObject(p.getString("callups","{}"))}.getOrElse{JSONObject()}
    private fun arr(k:String)=runCatching{JSONArray(p.getString(k,"[]"))}.getOrElse{JSONArray()}
    fun savePlayers(v:List<Player>){val a=JSONArray();v.forEach{a.put(JSONObject().put("name",it.name).put("category",it.category).put("position",it.position).put("number",it.number).put("phone",it.phone))};p.edit().putString("players",a.toString()).apply()}
    fun saveMatches(v:List<MatchItem>){val a=JSONArray();v.forEach{a.put(JSONObject().put("opponent",it.opponent).put("date",it.date).put("venue",it.venue).put("competition",it.competition).put("home",it.home).put("away",it.away).put("scorers",it.scorers).put("notes",it.notes))};p.edit().putString("matches",a.toString()).apply()}
    fun saveTrainings(v:List<Training>){val a=JSONArray();v.forEach{a.put(JSONObject().put("date",it.date).put("theme",it.theme).put("place",it.place).put("attendance",it.attendance))};p.edit().putString("trainings",a.toString()).apply()}
    fun saveCallups(v:JSONObject){p.edit().putString("callups",v.toString()).apply()}
    fun backup():String=JSONObject().put("app","Mon Assistant Football PRO").put("season","2026-2027").put("players",JSONArray(p.getString("players","[]"))).put("matches",JSONArray(p.getString("matches","[]"))).put("trainings",JSONArray(p.getString("trainings","[]"))).put("callups",callups()).toString(2)
}

class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{FootballApp(this)}}}

@Composable
fun FootballApp(context:Context){
    val db=remember{Store(context)}
    val players=remember{mutableStateListOf<Player>().apply{addAll(db.players())}}
    val matches=remember{mutableStateListOf<MatchItem>().apply{addAll(db.matches())}}
    val trainings=remember{mutableStateListOf<Training>().apply{addAll(db.trainings())}}
    val callups=remember{db.callups()}
    var tab by remember{mutableStateOf("Accueil")}
    var playerDialog by remember{mutableStateOf(false)}
    var matchDialog by remember{mutableStateOf(false)}
    var trainingDialog by remember{mutableStateOf(false)}
    var resultAt by remember{mutableIntStateOf(-1)}
    var filter by remember{mutableStateOf("Toutes")}
    var matchKey by remember{mutableStateOf("")}
    var tactic by remember{mutableStateOf("4-3-3")}
    fun save(){db.savePlayers(players);db.saveMatches(matches);db.saveTrainings(trainings);db.saveCallups(callups)}
    val played=matches.filter{it.home>=0&&it.away>=0}
    val wins=played.count{it.home>it.away}
    val draws=played.count{it.home==it.away}
    val losses=played.size-wins-draws
    MaterialTheme(colorScheme=darkColorScheme(primary=Gold,background=Navy,surface=Panel,onPrimary=Navy,onBackground=Color.White,onSurface=Color.White)){
        Scaffold(containerColor=Navy,bottomBar={
            NavigationBar(containerColor=Panel){
                listOf("Accueil" to Icons.Default.Dashboard,"Effectif" to Icons.Default.Groups,"Matchs" to Icons.Default.SportsSoccer,"Convocations" to Icons.Default.Assignment,"Entraînements" to Icons.Default.FitnessCenter,"Stats" to Icons.Default.BarChart).forEach{(name,ic)->
                    NavigationBarItem(selected=tab==name,onClick={tab=name},icon={Icon(ic,null)},label={Text(name,fontSize=9.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Gold,selectedTextColor=Gold,indicatorColor=Navy,unselectedIconColor=Muted,unselectedTextColor=Muted))
                }
            }
        }){pad->
            LazyColumn(Modifier.fillMaxSize().padding(pad),contentPadding=PaddingValues(15.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
                item{
                    Row(Modifier.fillMaxWidth().padding(top=3.dp,bottom=5.dp),verticalAlignment=Alignment.CenterVertically){
                        Card(colors=CardDefaults.cardColors(containerColor=Gold),shape=RoundedCornerShape(17.dp)){
                            Box(Modifier.size(58.dp),contentAlignment=Alignment.Center){Icon(Icons.Default.SportsSoccer,null,tint=Navy,modifier=Modifier.size(34.dp))}
                        }
                        Column(Modifier.weight(1f).padding(start=12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
                            Text("MON ASSISTANT",color=Gold,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
                            Text("FOOTBALL PRO",fontSize=23.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=0.5.sp)
                            Text("Séniors et vétérans de Bazoul",color=Muted,fontSize=12.sp)
                        }
                    }
                }
                item{Season()}
                when(tab){
                    "Accueil"->{
                        item{Text("Tableau de bord",fontSize=20.sp,fontWeight=FontWeight.Bold)}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Joueurs",players.size.toString(),Modifier.weight(1f));Metric("Matchs",matches.size.toString(),Modifier.weight(1f));Metric("Séances",trainings.size.toString(),Modifier.weight(1f))}}
                        item{PanelCard("PROCHAINE RENCONTRE",matches.firstOrNull{it.home<0}?.let{"VS "+it.opponent+" • "+it.date+" • "+it.venue}?: "Aucun match à venir","Calendrier de la saison 2026–2027")}
                        item{PanelCard("BILAN SPORTIF",wins.toString()+" victoire(s) • "+draws+" nul(s) • "+losses+" défaite(s)","Sur "+played.size+" match(s) avec résultat saisi.")}
                        item{PanelCard("EFFECTIF",players.count{it.category.contains("Séniors")}.toString()+" Séniors • "+players.count{it.category.contains("Vétérans") }+" Vétérans","Un joueur peut appartenir aux deux catégories.")}
                    }
                    "Effectif"->{
                        item{Row(verticalAlignment=Alignment.CenterVertically){Text("Fiches joueurs",fontSize=19.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Button(onClick={playerDialog=true}){Icon(Icons.Default.Add,null);Text("Ajouter")}}}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Toutes","Séniors","Vétérans").forEach{FilterChip(selected=filter==it,onClick={filter=it},label={Text(it)})}}}
                        val visible=players.filter{filter=="Toutes"||it.category.contains(filter)}
                        if(visible.isEmpty())item{PanelCard("EFFECTIF VIDE","Ajoutez vos joueurs avec leur poste, numéro et coordonnées.")}
                        items(visible){p->Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(13.dp)){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(p.name,fontWeight=FontWeight.Bold);Text(p.category+" • "+p.position+" • N° "+p.number,color=Muted,fontSize=12.sp);if(p.phone.isNotBlank())Text("Tél. "+p.phone,color=Muted,fontSize=11.sp)};IconButton(onClick={players.remove(p);save()}){Icon(Icons.Default.Delete,"Supprimer",tint=Color(0xFFE58A8A))}}}}
                    }
                    "Matchs"->{
                        item{Row(verticalAlignment=Alignment.CenterVertically){Text("Calendrier et résultats",fontSize=18.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Button(onClick={matchDialog=true}){Icon(Icons.Default.Add,null);Text("Match")}}}
                        if(matches.isEmpty())item{PanelCard("CALENDRIER VIDE","Programmez votre première rencontre.")}
                        items(matches){m->Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(13.dp)){Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Text("BAZOUL • "+m.venue.uppercase(),color=Gold,fontSize=10.sp,fontWeight=FontWeight.Bold);Text("VS "+m.opponent,fontWeight=FontWeight.Bold,fontSize=17.sp);Text(m.date+" • "+m.competition,color=Muted,fontSize=12.sp);if(m.home>=0)Text("Score Bazoul : "+m.home+" – "+m.away+" : adversaire",color=Gold,fontSize=18.sp,fontWeight=FontWeight.Bold);if(m.scorers.isNotBlank())Text("Buteurs : "+m.scorers,color=Muted,fontSize=12.sp);if(m.notes.isNotBlank())Text("Événements : "+m.notes,color=Muted,fontSize=12.sp);Row{OutlinedButton(onClick={resultAt=matches.indexOf(m)}){Text(if(m.home<0)"Saisir résultat" else "Modifier résultat")};Spacer(Modifier.width(6.dp));OutlinedButton(onClick={matchKey=m.opponent+" • "+m.date;tab="Convocations"}){Text("Convoquer")};IconButton(onClick={matches.remove(m);save()}){Icon(Icons.Default.Delete,"Supprimer",tint=Color(0xFFE58A8A))}}}}}
                    }
                    "Convocations"->{
                        item{Text("Convocations et composition",fontSize=19.sp,fontWeight=FontWeight.Bold)}
                        item{var open by remember{mutableStateOf(false)};Box{OutlinedButton(onClick={open=true},Modifier.fillMaxWidth()){Text(if(matchKey.isBlank())"Choisir une rencontre" else matchKey);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(open,{open=false}){matches.forEach{m->DropdownMenuItem(text={Text(m.opponent+" • "+m.date)},onClick={matchKey=m.opponent+" • "+m.date;open=false})}}}}
                        item{var open by remember{mutableStateOf(false)};Box{OutlinedButton(onClick={open=true},Modifier.fillMaxWidth()){Text("Système tactique : "+tactic);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(open,{open=false}){listOf("4-3-3","4-4-2","4-2-3-1","3-5-2","5-3-2").forEach{DropdownMenuItem(text={Text(it)},onClick={tactic=it;open=false})}}}}
                        val picked=callups.optJSONArray(matchKey)?:JSONArray()
                        item{PanelCard("SÉLECTION",picked.length().toString()+" joueur(s) sélectionné(s)","Cochez les joueurs convoqués pour cette rencontre.")}
                        items(players){p->val checked=(0 until picked.length()).any{picked.optString(it)==p.name};Row(verticalAlignment=Alignment.CenterVertically){Checkbox(checked, { v ->val next=JSONArray();(0 until picked.length()).forEach{if(picked.optString(it)!=p.name)next.put(picked.optString(it))};if(v)next.put(p.name);callups.put(matchKey,next);db.saveCallups(callups)});Column{Text(p.name,fontWeight=FontWeight.SemiBold);Text(p.position+" • "+p.category,color=Muted,fontSize=11.sp)}}}
                        item{PanelCard("FEUILLE DE MATCH","Formation "+tactic,"La sélection est sauvegardée sur cet appareil. La désignation du capitaine et le placement graphique seront ajoutés dans la prochaine itération.")}
                    }
                    "Entraînements"->{
                        item{Row(verticalAlignment=Alignment.CenterVertically){Text("Entraînements et présence",fontSize=18.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Button(onClick={trainingDialog=true}){Icon(Icons.Default.Add,null);Text("Séance")}}}
                        if(trainings.isEmpty())item{PanelCard("AUCUNE SÉANCE","Planifiez une séance et consignez les présences.")}
                        items(trainings){t->Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(13.dp)){Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(t.theme,fontWeight=FontWeight.Bold);Text(t.date+" • "+t.place,color=Muted,fontSize=12.sp);Text("Présences : "+t.attendance.ifBlank{"Non renseignées"},color=Gold,fontSize=12.sp)};IconButton(onClick={trainings.remove(t);save()}){Icon(Icons.Default.Delete,"Supprimer",tint=Color(0xFFE58A8A))}}}}
                    }
                    "Stats"->{
                        item{Text("Statistiques • Saison 2026–2027",fontSize=19.sp,fontWeight=FontWeight.Bold)}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Metric("Joués",played.size.toString(),Modifier.weight(1f));Metric("Victoires",wins.toString(),Modifier.weight(1f));Metric("Nuls",draws.toString(),Modifier.weight(1f))}}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Metric("Défaites",losses.toString(),Modifier.weight(1f));Metric("Buts pour",played.sumOf{it.home}.toString(),Modifier.weight(1f));Metric("Buts contre",played.sumOf{it.away}.toString(),Modifier.weight(1f))}}
                        item{PanelCard("EFFECTIF",players.size.toString()+" joueur(s)","Séniors : "+players.count{it.category.contains("Séniors")}+" • Vétérans : "+players.count{it.category.contains("Vétérans")})}
                        item{PanelCard("ENTRAÎNEMENTS",trainings.size.toString()+" séance(s)","Séances conservées dans l'application.")}
                        item{Button(onClick={val i=Intent(Intent.ACTION_SEND).apply{type="application/json";putExtra(Intent.EXTRA_SUBJECT,"Sauvegarde Mon Assistant Football PRO");putExtra(Intent.EXTRA_TEXT,db.backup())};context.startActivity(Intent.createChooser(i,"Exporter la sauvegarde"))},Modifier.fillMaxWidth()){Icon(Icons.Default.Backup,null);Text("Exporter sauvegarde complète")}}
                        item{OutlinedButton(onClick={val csv=buildString{append("Adversaire;Date;Lieu;Compétition;Score Bazoul;Score adversaire;Buteurs\n");matches.forEach{append(it.opponent+";"+it.date+";"+it.venue+";"+it.competition+";"+(if(it.home<0)"" else it.home.toString())+";"+(if(it.away<0)"" else it.away.toString())+";"+it.scorers+"\n")}};val i=Intent(Intent.ACTION_SEND).apply{type="text/csv";putExtra(Intent.EXTRA_SUBJECT,"Résultats Bazoul");putExtra(Intent.EXTRA_TEXT,csv)};context.startActivity(Intent.createChooser(i,"Exporter CSV"))},Modifier.fillMaxWidth()){Icon(Icons.Default.TableChart,null);Text("Exporter résultats CSV / Excel")}}
                        item{PanelCard("SYNCHRONISATION EN LIGNE","Configuration Supabase nécessaire","L'application fonctionne hors ligne. La synchronisation sera raccordée après configuration des accès sécurisés.")}
                    }
                }
                item{Text("SAISON SPORTIVE 2026–2027",color=Muted,fontSize=10.sp)}
            }
        }
        if(playerDialog)PlayerDialog({playerDialog=false}){players.add(it);save();playerDialog=false}
        if(matchDialog)MatchDialog({matchDialog=false}){matches.add(it);save();matchDialog=false}
        if(trainingDialog)TrainingDialog({trainingDialog=false}){trainings.add(it);save();trainingDialog=false}
        if(resultAt in matches.indices)ResultDialog(matches[resultAt],{resultAt=-1}){matches[resultAt]=it;save();resultAt=-1}
    }
}

@Composable private fun PlayerDialog(close:()->Unit,save:(Player)->Unit){
    var name by remember{mutableStateOf("")};var category by remember{mutableStateOf("Séniors")};var position by remember{mutableStateOf("Milieu")};var number by remember{mutableStateOf("")};var phone by remember{mutableStateOf("")}
    AlertDialog(onDismissRequest=close,title={Text("Fiche joueur")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(name,{name=it},label={Text("Nom et prénom")},singleLine=true);Text("Catégorie");Row{listOf("Séniors","Vétérans","Séniors, Vétérans").forEach{FilterChip(selected=category==it,onClick={category=it},label={Text(it)})}};var open by remember{mutableStateOf(false)};Box{OutlinedButton(onClick={open=true},Modifier.fillMaxWidth()){Text(position);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(open,{open=false}){listOf("Gardien","Défenseur","Latéral","Milieu","Ailier","Attaquant").forEach{DropdownMenuItem(text={Text(it)},onClick={position=it;open=false})}}};OutlinedTextField(number,{number=it.filter(Char::isDigit).take(2)},label={Text("Numéro")},singleLine=true);OutlinedTextField(phone,{phone=it},label={Text("Téléphone")},singleLine=true)}},confirmButton={Button(onClick={if(name.isNotBlank())save(Player(name.trim(),category,position,number,phone))},enabled=name.isNotBlank()){Text("Enregistrer")}},dismissButton={TextButton(onClick=close){Text("Annuler")}})
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun MatchDialog(close:()->Unit,save:(MatchItem)->Unit){
    var opponent by remember{mutableStateOf("")};var date by remember{mutableStateOf("")};var venue by remember{mutableStateOf("Domicile")};var comp by remember{mutableStateOf("Amical")};var calendar by remember{mutableStateOf(false)};var venueOpen by remember{mutableStateOf(false)};var compOpen by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=close,title={Text("Programmer une rencontre")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(opponent,{opponent=it},label={Text("Équipe adverse")},singleLine=true);OutlinedButton(onClick={calendar=true},Modifier.fillMaxWidth()){Icon(Icons.Default.CalendarMonth,null);Text(if(date.isBlank())"Choisir la date" else date)};Box{OutlinedButton(onClick={venueOpen=true},Modifier.fillMaxWidth()){Text("Lieu : "+venue);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(venueOpen,{venueOpen=false}){listOf("Domicile","Extérieur").forEach{DropdownMenuItem(text={Text(it)},onClick={venue=it;venueOpen=false})}}};Box{OutlinedButton(onClick={compOpen=true},Modifier.fillMaxWidth()){Text("Compétition : "+comp);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(compOpen,{compOpen=false}){listOf("Amical","Championnat","Coupe","Tournoi","Autre").forEach{DropdownMenuItem(text={Text(it)},onClick={comp=it;compOpen=false})}}}}},confirmButton={Button(onClick={if(opponent.isNotBlank()&&date.isNotBlank())save(MatchItem(opponent.trim(),date,venue,comp))},enabled=opponent.isNotBlank()&&date.isNotBlank()){Text("Enregistrer")}},dismissButton={TextButton(onClick=close){Text("Annuler")}})
    if(calendar){val s= rememberDatePickerState();DatePickerDialog(onDismissRequest={calendar=false},confirmButton={TextButton(onClick={s.selectedDateMillis?.let{date=SimpleDateFormat("dd/MM/yyyy",Locale.FRANCE).apply{timeZone=TimeZone.getTimeZone("UTC")}.format(Date(it))};calendar=false}){Text("Valider")}},dismissButton={TextButton(onClick={calendar=false}){Text("Annuler")}}){DatePicker(state=s,title={Text("Date du match")})}}
}

@Composable private fun ResultDialog(m:MatchItem,close:()->Unit,save:(MatchItem)->Unit){
    var a by remember{mutableStateOf(if(m.home<0)"" else m.home.toString())};var b by remember{mutableStateOf(if(m.away<0)"" else m.away.toString())};var scorers by remember{mutableStateOf(m.scorers)};var notes by remember{mutableStateOf(m.notes)}
    AlertDialog(onDismissRequest=close,title={Text("Résultat : "+m.opponent)},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(a,{a=it.filter(Char::isDigit).take(2)},label={Text("Buts Bazoul")},modifier=Modifier.weight(1f));OutlinedTextField(b,{b=it.filter(Char::isDigit).take(2)},label={Text("Buts adverse")},modifier=Modifier.weight(1f))};OutlinedTextField(scorers,{scorers=it},label={Text("Buteurs")});OutlinedTextField(notes,{notes=it},label={Text("Cartons, remplacements, observations")},minLines=2)}},confirmButton={Button(onClick={if(a.isNotBlank()&&b.isNotBlank())save(m.copy(home=a.toInt(),away=b.toInt(),scorers=scorers,notes=notes))},enabled=a.isNotBlank()&&b.isNotBlank()){Text("Enregistrer")}},dismissButton={TextButton(onClick=close){Text("Annuler")}})
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun TrainingDialog(close:()->Unit,save:(Training)->Unit){
    var date by remember{mutableStateOf("")};var theme by remember{mutableStateOf("")};var place by remember{mutableStateOf("Stade de Bazoul")};var attendance by remember{mutableStateOf("")};var calendar by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=close,title={Text("Séance d'entraînement")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedButton(onClick={calendar=true},Modifier.fillMaxWidth()){Icon(Icons.Default.CalendarMonth,null);Text(if(date.isBlank())"Choisir la date" else date)};OutlinedTextField(theme,{theme=it},label={Text("Thème de la séance")});OutlinedTextField(place,{place=it},label={Text("Lieu")});OutlinedTextField(attendance,{attendance=it},label={Text("Présents / absents")},minLines=2)}},confirmButton={Button(onClick={if(date.isNotBlank()&&theme.isNotBlank())save(Training(date,theme,place,attendance))},enabled=date.isNotBlank()&&theme.isNotBlank()){Text("Enregistrer")}},dismissButton={TextButton(onClick=close){Text("Annuler")}})
    if(calendar){val s= rememberDatePickerState();DatePickerDialog(onDismissRequest={calendar=false},confirmButton={TextButton(onClick={s.selectedDateMillis?.let{date=SimpleDateFormat("dd/MM/yyyy",Locale.FRANCE).apply{timeZone=TimeZone.getTimeZone("UTC")}.format(Date(it))};calendar=false}){Text("Valider")}},dismissButton={TextButton(onClick={calendar=false}){Text("Annuler")}}){DatePicker(state=s,title={Text("Date de l'entraînement")})}}
}

@Composable private fun Season(){
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){
                Surface(color=Gold.copy(alpha=0.16f),shape=RoundedCornerShape(13.dp)){Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Icon(Icons.Default.EmojiEvents,null,tint=Gold,modifier=Modifier.size(23.dp))}}
            }
            Column(Modifier.weight(1f).padding(start=12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
                Text("SAISON SPORTIVE",color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
                Text("2026 — 2027",color=Color.White,fontSize=21.sp,fontWeight=FontWeight.ExtraBold)
                Text("Football à 11 • Bazoul",color=Muted,fontSize=11.sp)
            }
            Surface(color=Gold.copy(alpha=0.15f),shape=RoundedCornerShape(30.dp)){
                Text("EN COURS",Modifier.padding(horizontal=10.dp,vertical=6.dp),color=Gold,fontSize=9.sp,fontWeight=FontWeight.Bold)
            }
        }
    }
}
@Composable private fun Metric(t:String,v:String,m:Modifier=Modifier){
    Card(m,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp)){
        Column(Modifier.padding(horizontal=12.dp,vertical=13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
            Text(t.uppercase(),color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=0.7.sp)
            Text(v,color=Gold,fontSize=25.sp,fontWeight=FontWeight.ExtraBold)
            Box(Modifier.fillMaxWidth().height(3.dp).background(Gold.copy(alpha=0.22f),RoundedCornerShape(4.dp)))
        }
    }
}
@Composable private fun PanelCard(t:String,h:String,d:String=""){
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(15.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.width(3.dp).height(43.dp).background(Gold,RoundedCornerShape(4.dp)))
            Column(Modifier.weight(1f).padding(start=12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(t.uppercase(),color=Gold,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.1.sp)
                Text(h,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                if(d.isNotBlank())Text(d,color=Muted,fontSize=11.sp,lineHeight=15.sp)
            }
        }
    }
}
