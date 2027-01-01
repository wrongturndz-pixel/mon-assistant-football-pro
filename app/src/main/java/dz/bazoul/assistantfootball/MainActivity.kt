package dz.bazoul.assistantfootball

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val DarkNavy = Color(0xFF101C2C)
private val DarkPanel = Color(0xFF1A2A3D)
private val LightNavy = Color(0xFFF2F5F9)
private val LightPanel = Color(0xFFFFFFFF)
private var Navy by mutableStateOf(DarkNavy)
private val BaseGold = Color(0xFFD8AD57)
var Accent by mutableStateOf(BaseGold)
var Panel by mutableStateOf(DarkPanel)
var Muted by mutableStateOf(Color(0xFF9EADBD))
private var PrimaryText by mutableStateOf(Color.White)
private var AppLanguage by mutableStateOf("Français")
private fun appLabel(fr:String, ar:String):String = if(AppLanguage=="العربية") ar else fr
private val arabicUi = mapOf(
        "Tableau de bord" to "لوحة التحكم",
        "Joueurs" to "اللاعبون",
        "Matchs" to "المباريات",
        "Séances" to "الحصص التدريبية",
        "PROCHAINS MATCHS" to "المباريات القادمة",
        "rencontre(s) programmée(s)" to "مباراة مبرمجة",
        "Calendrier de la saison " to "جدول الموسم ",
        "BILAN SPORTIF" to "الحصيلة الرياضية",
        "victoire(s)" to "فوز",
        "nul(s)" to "تعادل",
        "défaite(s)" to "هزيمة",
        "EFFECTIF" to "قائمة اللاعبين",
        "Fiches joueurs" to "بطاقات اللاعبين",
        "Ajouter" to "إضافة",
        "Toutes" to "الكل",
        "Séniors" to "الأكابر",
        "Vétérans" to "القدماء",
        "EFFECTIF VIDE" to "قائمة اللاعبين فارغة",
        "Ajoutez vos joueurs avec leur poste, numéro et coordonnées." to "أضف اللاعبين مع مراكزهم وأرقامهم وبيانات الاتصال بهم.",
        "Modifier" to "تعديل",
        "Supprimer" to "حذف",
        "Calendrier et résultats" to "الجدول والنتائج",
        "Match" to "مباراة",
        "CALENDRIER VIDE" to "الجدول فارغ",
        "Programmez votre première rencontre." to "برمج أول مباراة لك.",
        "Score Bazoul : " to "نتيجة بازول: ",
        " : adversaire" to " : المنافس",
        "Buteurs : " to "مسجلو الأهداف: ",
        "Événements : " to "الأحداث: ",
        "Saisir résultat" to "إدخال النتيجة",
        "Modifier résultat" to "تعديل النتيجة",
        "Convoquer" to "استدعاء",
        "Convocations et composition" to "الاستدعاءات والتشكيلة",
        "Choisir une rencontre" to "اختر مباراة",
        "Système tactique : " to "الخطة التكتيكية: ",
        "SÉLECTION OFFICIELLE" to "القائمة الرسمية",
        "joueur(s) convoqué(s)" to "لاعبًا مستدعى",
        "Cochez ou décochez les joueurs. La sélection est enregistrée automatiquement." to "حدد اللاعبين أو ألغِ تحديدهم. يتم حفظ القائمة تلقائيًا.",
        "FEUILLE DE MATCH • " to "ورقة المباراة • ",
        "Entraînements et présence" to "التدريبات والحضور",
        "Séance" to "حصة تدريبية",
        "AUCUNE SÉANCE" to "لا توجد حصص",
        "Planifiez une séance et consignez les présences." to "برمج حصة تدريبية وسجل الحضور.",
        "Présences : " to "الحضور: ",
        "Non renseignées" to "غير محدد",
        "CENTRE DE PERFORMANCE" to "مركز الأداء",
        "Statistiques de la saison" to "إحصائيات الموسم",
        "BILAN GÉNÉRAL" to "الحصيلة العامة",
        "points" to "نقطة",
        "TAUX DE VICTOIRE" to "نسبة الفوز",
        "rencontre(s) disputée(s) sur " to "مباراة ملعوبة من أصل ",
        " programmée(s)." to " مبرمجة.",
        "Résultats et efficacité" to "النتائج والفعالية",
        "Matchs joués" to "المباريات الملعوبة",
        "Victoires" to "الانتصارات",
        "Nuls" to "التعادلات",
        "Défaites" to "الهزائم",
        "Diff. buts" to "فارق الأهداف",
        "Production offensive et défensive" to "الإنتاج الهجومي والدفاعي",
        "Buts marqués" to "الأهداف المسجلة",
        "Buts encaissés" to "الأهداف المستقبلة",
        "Moy. marqués" to "معدل التسجيل",
        "Moy. encaissés" to "معدل استقبال الأهداف",
        "Sans encaisser" to "شباك نظيفة",
        "Sans marquer" to "دون تسجيل",
        "Performances domicile / extérieur" to "الأداء داخل وخارج الديار",
        "À domicile" to "داخل الديار",
        "À l’extérieur" to "خارج الديار",
        "Scores calculés du point de vue de Bazoul, quel que soit le lieu." to "تُحتسب النتائج من منظور فريق بازول بغض النظر عن مكان المباراة.",
        "Cinq dernières rencontres" to "آخر خمس مباريات",
        "AUCUN RÉSULTAT" to "لا توجد نتائج",
        "Saisissez les scores dans la rubrique Matchs pour alimenter le bilan." to "أدخل النتائج في قسم المباريات لعرض الحصيلة.",
        "VICTOIRE" to "فوز",
        "NUL" to "تعادل",
        "DÉFAITE" to "هزيمة",
        "Répartition par compétition" to "التوزيع حسب المنافسة",
        "AUCUNE DONNÉE" to "لا توجد بيانات",
        "Les compétitions apparaîtront après la saisie des premiers résultats." to "ستظهر المنافسات بعد إدخال النتائج الأولى.",
        "Effectif et entraînements" to "اللاعبون والتدريبات",
        "Gardiens" to "حراس المرمى",
        "Défenseurs" to "المدافعون",
        "Milieux" to "لاعبو الوسط",
        "ENTRAÎNEMENTS" to "التدريبات",
        "séance(s) enregistrée(s)" to "حصة مسجلة",
        "STATISTIQUES INDIVIDUELLES À VENIR" to "إحصائيات فردية قادمة",
        "Buteurs, cartons et temps de jeu" to "مسجلو الأهداف والبطاقات ووقت اللعب",
        "Exporter et sauvegarder" to "التصدير والنسخ الاحتياطي",
        "Exporter la sauvegarde complète" to "تصدير النسخة الاحتياطية الكاملة",
        "Exporter les résultats (CSV)" to "تصدير النتائج (CSV)",
        "MODE HORS LIGNE" to "وضع عدم الاتصال",
        "Données enregistrées sur cet appareil" to "البيانات محفوظة على هذا الجهاز",
        "Paramètres" to "الإعدادات",
        "À propos" to "حول التطبيق",
        "Nom de l’équipe" to "اسم الفريق",
        "Saison sportive" to "الموسم الرياضي",
        "Apparence" to "المظهر",
        "Langue" to "اللغة",
        "Catégories (séparées par des virgules)" to "الفئات (افصل بينها بفواصل)",
        "Postes (séparés par des virgules)" to "المراكز (افصل بينها بفواصل)",
        "Compétitions (séparées par des virgules)" to "المنافسات (افصل بينها بفواصل)",
        "Activer les notifications" to "تفعيل الإشعارات",
        "Sauvegarde automatique locale" to "النسخ الاحتياطي التلقائي المحلي",
        "Aucun code PIN défini." to "لم يتم تعيين رمز PIN.",
        "Un code PIN est défini." to "تم تعيين رمز PIN.",
        "Définir / modifier le code PIN" to "تعيين / تغيير رمز PIN",
        "Désactiver le code PIN" to "تعطيل رمز PIN",
        "Équipe : " to "الفريق: ",
        "Saison : " to "الموسم: ",
        "Concepteur : " to "المصمم: ",
        "Ajouter un joueur" to "إضافة لاعب",
        "Modifier le joueur" to "تعديل اللاعب",
        "Ajouter une photo" to "إضافة صورة",
        "Changer la photo" to "تغيير الصورة",
        "Prendre une photo" to "التقاط صورة",
        "Choisir dans la galerie" to "اختيار من المعرض",
        "Nom et prénom" to "الاسم واللقب",
        "Catégorie" to "الفئة",
        "Numéro" to "الرقم",
        "Téléphone" to "الهاتف",
        "Enregistrer" to "حفظ",
        "Annuler" to "إلغاء",
        "Programmer une rencontre" to "برمجة مباراة",
        "Équipe adverse" to "الفريق المنافس",
        "Choisir la date" to "اختر التاريخ",
        "Lieu : " to "المكان: ",
        "Domicile" to "داخل الديار",
        "Extérieur" to "خارج الديار",
        "Compétition : " to "المنافسة: ",
        "Valider" to "تأكيد",
        "Date du match" to "تاريخ المباراة",
        "Résultat : " to "النتيجة: ",
        "Buts Bazoul" to "أهداف بازول",
        "Buts adverse" to "أهداف المنافس",
        "CHOISIR LES BUTEURS" to "اختيار مسجلي الأهداف",
        "Sélectionnez les joueurs et indiquez le nombre de buts inscrits par chacun." to "حدد اللاعبين وأدخل عدد الأهداف التي سجلها كل لاعب.",
        "Aucun joueur dans l’effectif. Ajoutez d’abord les joueurs dans la rubrique Effectif." to "لا يوجد لاعبون في القائمة. أضف اللاعبين أولاً في قسم اللاعبين.",
        "Total des buts attribués : " to "مجموع الأهداف المسندة: ",
        "Cartons, remplacements, observations" to "البطاقات والتبديلات والملاحظات",
        "Séance d'entraînement" to "حصة تدريبية",
        "Thème de la séance" to "موضوع الحصة",
        "Lieu" to "المكان",
        "Présents / absents" to "الحاضرون / الغائبون",
        "Date de l'entraînement" to "تاريخ التدريب",
        "SAISON SPORTIVE" to "الموسم الرياضي",
        "EN COURS" to "جارٍ",
        "Code PIN de sécurité" to "رمز PIN للأمان",
        "Saisissez votre code PIN pour accéder à l’application." to "أدخل رمز PIN للوصول إلى التطبيق.",
        "Code PIN" to "رمز PIN",
        "Code PIN incorrect." to "رمز PIN غير صحيح.",
        "Déverrouiller" to "فتح القفل",
        "Confirmer la suppression" to "تأكيد الحذف",
        "Voulez-vous vraiment supprimer : " to "هل تريد بالتأكيد حذف: ",
        " ? Cette action est définitive." to "؟ هذا الإجراء نهائي.",
        "Configurer le code PIN" to "إعداد رمز PIN",
        "PIN (4 à 8 chiffres)" to "رمز PIN (من 4 إلى 8 أرقام)",
        "Confirmer le PIN" to "تأكيد رمز PIN",
        "1. Paramètres généraux" to "1. الإعدادات العامة",
        "2. Gestion de l’effectif" to "2. إدارة اللاعبين",
        "3. Compétitions et matchs" to "3. المنافسات والمباريات",
        "4. Notifications et rappels" to "4. الإشعارات والتذكيرات",
        "5. Sauvegarde et restauration" to "5. النسخ الاحتياطي والاستعادة",
        "6. Sécurité" to "6. الأمان",
        "7. Informations sur l’application" to "7. معلومات التطبيق",
        "À PROPOS DU CONCEPTEUR" to "حول المصمم",
        "Concepteur de Mon Assistant Football PRO" to "مصمم تطبيق مساعد كرة القدم الاحترافي",
        "PRÉSENTATION DE L’APPLICATION" to "تقديم التطبيق",
        "Mon Assistant Football PRO est une application conçue pour faciliter l’organisation et le suivi de l’équipe Séniors et vétérans de Bazoul tout au long de la saison sportive." to "تطبيق مساعد كرة القدم الاحترافي صُمم لتسهيل تنظيم ومتابعة فريق أكابر وقدامى بازول طوال الموسم الرياضي.",
        "Elle permet de gérer l’effectif et les fiches des joueurs, de programmer les rencontres, d’enregistrer les résultats et les buteurs, de préparer les convocations et les compositions d’équipe, de suivre les entraînements et de consulter des statistiques détaillées." to "يتيح التطبيق إدارة قائمة اللاعبين وبطاقاتهم، وبرمجة المباريات وتسجيل النتائج ومسجلي الأهداف، وإعداد الاستدعاءات والتشكيلات، ومتابعة التدريبات والاطلاع على إحصائيات مفصلة.",
        "Son objectif est de centraliser les informations essentielles de l’équipe dans un outil pratique, clair et accessible, utilisable même hors connexion." to "يهدف التطبيق إلى جمع المعلومات الأساسية للفريق في أداة عملية وواضحة وسهلة الاستخدام، حتى دون اتصال بالإنترنت.",
        "MON ASSISTANT FOOTBALL PRO • Version dédiée à l’équipe de Bazoul" to "مساعد كرة القدم الاحترافي • نسخة مخصصة لفريق بازول",
        "Tél. " to "الهاتف: ",
        "Séniors et vétérans de Bazoul • 2026–2027" to "أكابر وقدامى بازول • 2026–2027",
        "SAISON SPORTIVE 2026–2027" to "الموسم الرياضي 2026–2027",
        "\$playerCount joueur(s) enregistré(s)." to "عدد اللاعبين المسجلين: \$playerCount.",
        "\$matchCount rencontre(s) enregistrée(s)." to "عدد المباريات المسجلة: \$matchCount.",
        "Préférence enregistrée. La programmation des alertes Android sera ajoutée dans une évolution dédiée." to "تم حفظ التفضيل. ستتم إضافة جدولة تنبيهات Android في تحديث لاحق.",
        "\$trainingCount séance(s) d’entraînement." to "عدد الحصص التدريبية: \$trainingCount.",
        "La copie locale est actualisée lors de chaque enregistrement." to "يتم تحديث النسخة المحلية عند كل عملية حفظ.",
        "Mon Assistant Football PRO • Version 1.0.0" to "مساعد كرة القدم الاحترافي • الإصدار 1.0.0",
        "Équipe : \$team • Saison : \$season" to "الفريق: \$team • الموسم: \$season",
        "Concepteur : CHATOUK Omar" to "المصمم: CHATOUK Omar",
        "Application hors ligne • Données conservées sur cet appareil." to "تطبيق يعمل دون اتصال • تُحفظ البيانات على هذا الجهاز.",
        "TERRAIN • BAZOUL" to "ملعب بازول",
        "BUT ADVERSE" to "مرمى المنافس",
        "POSTE À PRÉCISER" to "مركز غير محدد",
        "Sélectionnez des joueurs pour afficher la composition." to "اختر اللاعبين لعرض التشكيلة.",
        "Les joueurs sont placés selon le poste indiqué dans leur fiche." to "يتم توزيع اللاعبين وفق المراكز المحددة في بطاقاتهم.",
        "VOTRE BUT" to "مرماكم",
        "Football à 11 • " to "كرة قدم 11 لاعبًا • ",
        "Aucun résultat enregistré." to "لم يتم تسجيل أي نتيجة.",
        "Buts : " to "الأهداف: ",
        "Match annulé" to "المباراة ملغاة",
        "MATCH ANNULÉ" to "المباراة ملغاة",
        "Annuler le match" to "إلغاء المباراة",
        "Rétablir" to "إعادة تفعيل المباراة",
        "Motif à communiquer aux supporters" to "سبب الإلغاء الذي سيظهر للمشجعين",
        "Confirmer l’annulation" to "تأكيد الإلغاء",
        "Motif de l’annulation : " to "سبب الإلغاء: ",
        "Choisir l’heure du match" to "اختيار وقت المباراة",
        "CARTONS PAR JOUEUR" to "البطاقات لكل لاعب",
        "Remplacements et observations" to "التبديلات والملاحظات"
)
private fun tr(value:String):String = if(AppLanguage=="العربية") arabicUi[value] ?: value else value

private const val CREATOR_PHOTO_B64 = "B64_PLACEHOLDER"



private fun writeStatisticsPdf(
    context:Context,
    uri:Uri,
    team:String,
    season:String,
    allMatches:List<MatchItem>,
    players:List<Player>,
    trainings:List<Training>,
    selectedPlayer:String?
):Boolean = runCatching {
    val played=allMatches.filter{it.home>=0&&it.away>=0}
    val matches=if(selectedPlayer.isNullOrBlank()) played else played.filter{parseScorerGoals(it.scorers).containsKey(selectedPlayer)}
    val wins=matches.count{it.home>it.away}
    val draws=matches.count{it.home==it.away}
    val losses=matches.size-wins-draws
    val gf=matches.sumOf{it.home}
    val ga=matches.sumOf{it.away}
    val scorerTotals=linkedMapOf<String,Int>()
    matches.forEach{m->parseScorerGoals(m.scorers).forEach{(name,count)->scorerTotals[name]=(scorerTotals[name]?:0)+count}}
    val lines=mutableListOf<Pair<String,Int>>()
    fun section(value:String){lines.add(value to 1)}
    fun line(value:String){lines.add(value to 0)}
    line("Équipe : $team")
    line("Saison sportive : $season")
    line("Édité le : "+SimpleDateFormat("dd/MM/yyyy à HH:mm",Locale.FRANCE).format(Date()))
    lines.add("" to 0)
    section(if(selectedPlayer.isNullOrBlank())"BILAN GÉNÉRAL" else "FICHE INDIVIDUELLE")
    if(selectedPlayer.isNullOrBlank()){
        line("Matchs joués : ${matches.size} / ${allMatches.size} programmés")
        line("Victoires : $wins    Nuls : $draws    Défaites : $losses")
        line("Points : ${wins*3+draws}    Taux de victoire : ${if(matches.isEmpty())0 else wins*100/matches.size}%")
        line("Buts marqués : $gf    Buts encaissés : $ga    Différence : ${gf-ga}")
        line("Moyenne de buts marqués : ${if(matches.isEmpty())"0,00" else String.format(Locale.FRANCE,"%.2f",gf.toDouble()/matches.size)}")
        line("Matchs sans encaisser : ${matches.count{it.away==0}}    Matchs sans marquer : ${matches.count{it.home==0}}")
        val home=matches.filter{it.venue.contains("Domicile",true)}
        val away=matches.filter{it.venue.contains("Extérieur",true)||it.venue.contains("Exterieur",true)}
        section("PERFORMANCES PAR LIEU")
        line("À domicile : ${home.size} match(s), ${home.count{it.home>it.away}} victoire(s), ${home.count{it.home==it.away}} nul(s), ${home.count{it.home<it.away}} défaite(s)")
        line("À l’extérieur : ${away.size} match(s), ${away.count{it.home>it.away}} victoire(s), ${away.count{it.home==it.away}} nul(s), ${away.count{it.home<it.away}} défaite(s)")
        section("EFFECTIF ET ENTRAÎNEMENTS")
        line("Joueurs enregistrés : ${players.size}")
        line("Séniors : ${players.count{it.category.contains("Séniors")}}    Vétérans : ${players.count{it.category.contains("Vétérans")}}")
        line("Séances d’entraînement enregistrées : ${trainings.size}")
        section("CLASSEMENT DES BUTEURS")
        if(scorerTotals.isEmpty()) line("Aucun buteur structuré n’est enregistré pour le moment.")
        else scorerTotals.entries.sortedByDescending{it.value}.forEachIndexed{index,e->line("${index+1}. ${e.key} : ${e.value} but(s)")}
    }else{
        val player=players.firstOrNull{it.name==selectedPlayer}
        line("Joueur : $selectedPlayer")
        if(player!=null){line("Catégorie : ${player.category}");line("Poste : ${player.position}");line("Numéro : ${player.number}")}
        val goals=scorerTotals[selectedPlayer]?:0
        line("Buts enregistrés : $goals")
        line("Match(s) avec au moins un but attribué : ${matches.size}")
        section("MATCHS AVEC BUT(S) ATTRIBUÉ(S)")
    }
    section("RÉSULTATS DES RENCONTRES")
    val listed=if(selectedPlayer.isNullOrBlank()) allMatches.filter{it.home>=0&&it.away>=0} else matches
    if(listed.isEmpty()) line("Aucun résultat correspondant n’est enregistré.")
    listed.sortedBy{runCatching{SimpleDateFormat("dd/MM/yyyy",Locale.FRANCE).parse(it.date)?.time?:Long.MAX_VALUE}.getOrDefault(Long.MAX_VALUE)}.forEach{m->
        val scorerText=parseScorerGoals(m.scorers).entries.joinToString(", "){it.key+" ("+it.value+")"}
        line("${m.date} • ${m.opponent} • ${m.home}-${m.away} • ${m.venue}")
        if(scorerText.isNotBlank()) line("  Buteurs : $scorerText")
        if(m.notes.isNotBlank()) line("  Observations : ${m.notes}")
    }
    val document=PdfDocument()
    val pageWidth=595
    val pageHeight=842
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(30,45,62);textSize=10f;typeface=Typeface.create(Typeface.SANS_SERIF,Typeface.NORMAL)}
    val headingPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(145,96,20);textSize=12f;typeface=Typeface.create(Typeface.SANS_SERIF,Typeface.BOLD)}
    val titlePaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb(25,42,62);textSize=20f;typeface=Typeface.create(Typeface.SANS_SERIF,Typeface.BOLD)}
    val footerPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.GRAY;textSize=8f}
    val perPage=43
    val pageCount=maxOf(1,(lines.size+perPage-1)/perPage)
    for(pageNumber in 0 until pageCount){
        val page=document.startPage(PdfDocument.PageInfo.Builder(pageWidth,pageHeight,pageNumber+1).create())
        val canvas=page.canvas
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.drawText("MON ASSISTANT FOOTBALL PRO",40f,42f,titlePaint)
        canvas.drawText(if(selectedPlayer.isNullOrBlank())"RAPPORT STATISTIQUE DE LA SAISON" else "RAPPORT STATISTIQUE INDIVIDUEL",40f,63f,headingPaint)
        canvas.drawLine(40f,76f,555f,76f,headingPaint)
        var y=103f
        val start=pageNumber*perPage
        val end=minOf(lines.size,start+perPage)
        for(i in start until end){
            val (value,isSection)=lines[i]
            if(value.isBlank()){y+=8f;continue}
            if(isSection==1){y+=5f;canvas.drawText(value,40f,y,headingPaint);y+=19f}
            else{
                var remaining=value
                val maxChars=94
                while(remaining.length>maxChars){
                    val split=remaining.lastIndexOf(' ',maxChars).let{if(it<1)maxChars else it}
                    canvas.drawText(remaining.substring(0,split),40f,y,paint);y+=14f
                    remaining=remaining.substring(split).trimStart()
                }
                canvas.drawText(remaining,40f,y,paint);y+=15f
            }
        }
        canvas.drawLine(40f,805f,555f,805f,footerPaint)
        canvas.drawText("$team • Saison $season • Page ${pageNumber+1}/$pageCount",40f,821f,footerPaint)
        document.finishPage(page)
    }
    context.contentResolver.openOutputStream(uri)?.use{document.writeTo(it)}?:throw java.io.IOException("Destination PDF inaccessible")
    document.close()
    true
}.getOrElse{false}

private fun persistPlayerPhoto(context: Context, source: Uri): String {
    return runCatching {
        val directory = java.io.File(context.filesDir, "player_photos").apply { mkdirs() }
        val destination = java.io.File(directory, "player_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(source)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        } ?: throw java.io.IOException("Impossible de lire la photo sélectionnée")
        Uri.fromFile(destination).toString()
    }.getOrElse { "" }
}

data class Player(val name:String,val category:String,val position:String,val number:String,val phone:String="",val photoUri:String="")
data class MatchItem(val opponent:String,val date:String,val venue:String,val competition:String="Amical",val home:Int=-1,val away:Int=-1,val scorers:String="",val notes:String="",val time:String="",val cancelled:Boolean=false,val cancelReason:String="",val cards:String="",val weekday:String="",val playerStats:String="[]")
data class Training(val date:String,val theme:String,val place:String,val attendance:String="")
data class DeleteRequest(val kind:String,val index:Int,val label:String)

private fun normalizedMatchDate(value:String):String? =
    listOf("dd/MM/yyyy", "yyyy-MM-dd").firstNotNullOfOrNull { pattern ->
        runCatching { SimpleDateFormat(pattern, Locale.FRANCE).apply { isLenient = false }.parse(value.trim()) }
            .getOrNull()?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it) }
    }

private fun sanitizeCallups(matches:JSONArray, source:JSONObject):JSONObject {
    val valid = mutableSetOf<String>()
    for (i in 0 until matches.length()) {
        val match = matches.optJSONObject(i) ?: continue
        val opponent = match.optString("opponent").trim()
        val date = normalizedMatchDate(match.optString("date"))
        if (opponent.isNotBlank() && date != null) valid.add(opponent.lowercase(Locale.ROOT) + "|" + date)
    }
    val clean = JSONObject()
    val keys = source.keys()
    while (keys.hasNext()) {
        val label = keys.next()
        val parts = label.split(" • ", limit = 2)
        val opponent = parts.firstOrNull().orEmpty().trim()
        val date = normalizedMatchDate(parts.getOrNull(1).orEmpty())
        if (opponent.isNotBlank() && date != null && opponent.lowercase(Locale.ROOT) + "|" + date in valid) {
            clean.put(label, source.optJSONArray(label) ?: JSONArray())
        }
    }
    return clean
}

private class Store(c:Context) {
    private val p=c.getSharedPreferences("football_pro",Context.MODE_PRIVATE)
    fun players():List<Player>{ val a=arr("players"); return (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{ o->Player(o.optString("name"),o.optString("category"),o.optString("position"),o.optString("number"),o.optString("phone"),o.optString("photoUri"))}}}
    fun matches():List<MatchItem>{val a=arr("matches");return (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{o->MatchItem(o.optString("opponent"),o.optString("date"),o.optString("venue"),o.optString("competition","Amical"),o.optInt("home",-1),o.optInt("away",-1),o.optString("scorers"),o.optString("notes"),o.optString("time"),o.optBoolean("cancelled",false),o.optString("cancelReason"),o.optString("cards"),o.optString("weekday"),o.optString("playerStats","[]"))}}}
    fun trainings():List<Training>{val a=arr("trainings");return (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{o->Training(o.optString("date"),o.optString("theme"),o.optString("place"),o.optString("attendance"))}}}
    fun callups():JSONObject=runCatching{JSONObject(p.getString("callups","{}"))}.getOrElse{JSONObject()}
    fun lineupOrders():JSONObject=runCatching{JSONObject(p.getString("lineup_orders","{}"))}.getOrElse{JSONObject()}
    fun saveLineupOrders(v:JSONObject){p.edit().putString("lineup_orders",v.toString()).apply()}
    private fun arr(k:String)=runCatching{JSONArray(p.getString(k,"[]"))}.getOrElse{JSONArray()}
    fun savePlayers(v:List<Player>){val a=JSONArray();v.forEach{a.put(JSONObject().put("name",it.name).put("category",it.category).put("position",it.position).put("number",it.number).put("phone",it.phone).put("photoUri",it.photoUri))};p.edit().putString("players",a.toString()).apply()}
    fun saveMatches(v:List<MatchItem>){val a=JSONArray();v.forEach{a.put(JSONObject().put("opponent",it.opponent).put("date",it.date).put("venue",it.venue).put("competition",it.competition).put("home",it.home).put("away",it.away).put("scorers",it.scorers).put("notes",it.notes).put("time",it.time).put("cancelled",it.cancelled).put("cancelReason",it.cancelReason).put("cards",it.cards).put("weekday",it.weekday).put("playerStats",it.playerStats))};p.edit().putString("matches",a.toString()).apply()}
    fun saveTrainings(v:List<Training>){val a=JSONArray();v.forEach{a.put(JSONObject().put("date",it.date).put("theme",it.theme).put("place",it.place).put("attendance",it.attendance))};p.edit().putString("trainings",a.toString()).apply()}
    fun saveCallups(v:JSONObject){p.edit().putString("callups",v.toString()).apply()}
    fun backup():String=JSONObject().put("app","Mon Assistant Football PRO").put("season",p.getString("season","2026-2027")).put("tactic",p.getString("tactic","4-3-3")).put("players",JSONArray(p.getString("players","[]"))).put("matches",JSONArray(p.getString("matches","[]"))).put("trainings",JSONArray(p.getString("trainings","[]"))).put("callups",callups()).put("lineup_orders",lineupOrders()).put("global_callup_pool",JSONArray(p.getString("global_callup_pool","[]"))).toString(2)
    fun restoreBackup(json:String){val data=JSONObject(json);val e=p.edit();val restoredMatches=data.optJSONArray("matches")?:JSONArray();val restoredPlayers=data.optJSONArray("players")?:JSONArray();e.putString("players",restoredPlayers.toString());e.putString("matches",restoredMatches.toString());e.putString("trainings",data.optJSONArray("trainings")?.toString()?: "[]");e.putString("callups",sanitizeCallups(restoredMatches,data.optJSONObject("callups")?:JSONObject()).toString());e.putString("lineup_orders",(data.optJSONObject("lineup_orders")?:JSONObject()).toString());val restoredPool=data.optJSONArray("global_callup_pool")?:JSONArray().apply{for(i in 0 until restoredPlayers.length()){val n=restoredPlayers.optJSONObject(i)?.optString("name").orEmpty();if(n.isNotBlank())put(n)}};e.putString("global_callup_pool",restoredPool.toString());if(data.has("season"))e.putString("season",data.optString("season"));if(data.has("tactic"))e.putString("tactic",data.optString("tactic","4-3-3"));e.apply()}
    fun autoBackup(){if(p.getBoolean("auto_backup",true))p.edit().putString("automatic_backup",backup()).putLong("backup_time",System.currentTimeMillis()).apply()}
    fun pinHash():String=p.getString("pin_hash","")?:""
    fun setPin(value:String){p.edit().putString("pin_hash",if(value.isBlank())"" else java.security.MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString(""){"%02x".format(it)}).apply()}
    fun checkPin(value:String):Boolean=pinHash()==java.security.MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString(""){"%02x".format(it)}
    fun pref(key:String,default:String)=p.getString(key,default)?:default
    fun setPref(key:String,value:String){p.edit().putString(key,value).apply()}
    fun bool(key:String,default:Boolean)=p.getBoolean(key,default)
    fun setBool(key:String,value:Boolean){p.edit().putBoolean(key,value).apply()}
}

class MainActivity:ComponentActivity(){
    private var pendingAuthCallback by mutableStateOf<String?>(null)
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        pendingAuthCallback = intent?.dataString
        setContent { FootballApp(this, pendingAuthCallback) { pendingAuthCallback = null } }
    }
    override fun onNewIntent(intent:Intent){
        super.onNewIntent(intent)
        setIntent(intent)
        pendingAuthCallback = intent.dataString
    }
}

@Composable
fun FootballApp(context:Context, authCallbackUri:String? = null, onAuthCallbackConsumed:()->Unit = {}){
    val db=remember{Store(context)}
    val players=remember{mutableStateListOf<Player>().apply{addAll(db.players())}}
    val matches=remember{mutableStateListOf<MatchItem>().apply{addAll(db.matches())}}
    val trainings=remember{mutableStateListOf<Training>().apply{addAll(db.trainings())}}
    val callups=remember{db.callups()}
    val globalCallupPool=remember{mutableStateListOf<String>().apply{val raw=db.pref("global_callup_pool","");if(raw.isBlank()){addAll(players.map{it.name});val initial=JSONArray();forEach{initial.put(it)};db.setPref("global_callup_pool",initial.toString())}else{val saved=runCatching{JSONArray(raw)}.getOrElse{JSONArray()};for(i in 0 until saved.length()){val n=saved.optString(i);if(n.isNotBlank()&&players.any{it.name==n}&&!contains(n))add(n)}}}}
    val lineupOrders=remember{db.lineupOrders()}
    var tab by remember{mutableStateOf(if(authCallbackUri != null) "Espace en ligne" else "Accueil")}
    var appAppearance by remember{mutableStateOf(db.pref("appearance","Sombre"))}
    var appLanguage by remember{mutableStateOf(db.pref("language","Français"))}
    SideEffect {
        AppLanguage=appLanguage
        val light=appAppearance=="Clair"
        Navy=if(light) LightNavy else DarkNavy
        Panel=if(light) LightPanel else DarkPanel
        Muted=if(light) Color(0xFF596879) else Color(0xFF9EADBD)
        PrimaryText=if(light) Color(0xFF172334) else Color(0xFFF7F9FC)
        Accent=if(light) Color(0xFF855500) else BaseGold
    }
    var teamName by remember{mutableStateOf(db.pref("team_name","Séniors et vétérans de Bazoul"))}
    var seasonName by remember{mutableStateOf(db.pref("season","2026–2027"))}
    var playerCategories by remember{mutableStateOf(db.pref("categories","Séniors,Vétérans,Séniors et vétérans").split(",").map{it.trim()}.filter{it.isNotBlank()})}
    var playerPositions by remember{mutableStateOf(db.pref("positions","Gardien,Défenseur,Latéral,Milieu,Ailier,Attaquant").split(",").map{it.trim()}.filter{it.isNotBlank()})}
    var matchCompetitions by remember{mutableStateOf(db.pref("competitions","Amical,Championnat,Coupe,Tournoi,Autre").split(",").map{it.trim()}.filter{it.isNotBlank()})}
    var playerDialog by remember{mutableStateOf(false)}
    var editingPlayerIndex by remember{mutableIntStateOf(-1)}
    var selectedPhotoUri by remember{mutableStateOf("")}
    var callupRefresh by remember{mutableIntStateOf(0)}
    var playerRevision by remember{mutableIntStateOf(0)}
    var syncRevision by remember{mutableIntStateOf(0)}
    var playerSyncMessage by remember{mutableStateOf("")}
    var displayMode by remember{mutableStateOf("Photo + N°")}
    val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){ uri:Uri? -> uri?.let{selectedPhotoUri=persistPlayerPhoto(context,it)} }
    var pdfPlayerName by remember{mutableStateOf<String?>(null)}
    var showPlayerPdfDialog by remember{mutableStateOf(false)}
    val pdfLauncher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){ uri ->
        if(uri!=null){
            val result=writeStatisticsPdf(context,uri,teamName,seasonName,matches.toList(),players.toList(),trainings.toList(),pdfPlayerName)
            android.widget.Toast.makeText(context,if(result)"PDF enregistré avec succès." else "Impossible de créer le PDF.",android.widget.Toast.LENGTH_LONG).show()
        }
        pdfPlayerName=null
    }
    val cameraLauncher=rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()){ bitmap ->
        bitmap?.let { image ->
            runCatching {
                val photoFile=java.io.File(context.filesDir,"player_${System.currentTimeMillis()}.jpg")
                photoFile.outputStream().use { output -> image.compress(android.graphics.Bitmap.CompressFormat.JPEG,92,output) }
                selectedPhotoUri=Uri.fromFile(photoFile).toString()
            }
        }
    }
    var matchDialog by remember{mutableStateOf(false)}
    var editMatchIndex by remember{mutableIntStateOf(-1)}
    var trainingDialog by remember{mutableStateOf(false)}
    var resultAt by remember{mutableIntStateOf(-1)}
    var cancelAt by remember{mutableIntStateOf(-1)}
    var deleteRequest by remember{mutableStateOf<DeleteRequest?>(null)}
    var filter by remember{mutableStateOf("Toutes")}
    var matchKey by remember{mutableStateOf("")}
    var tactic by remember{mutableStateOf(db.pref("tactic","4-3-3"))}
    var pinUnlocked by remember{mutableStateOf(db.pinHash().isBlank())}
    var pinEntry by remember{mutableStateOf("")}
    var pinError by remember{mutableStateOf(false)}
    fun save(){db.savePlayers(players);db.saveMatches(matches);db.saveTrainings(trainings);db.saveCallups(callups);db.autoBackup();syncRevision++}
    val played=matches.filter{it.home>=0&&it.away>=0}
    val wins=played.count{it.home>it.away}
    val draws=played.count{it.home==it.away}
    val losses=played.size-wins-draws
    LaunchedEffect(syncRevision) {
        if (syncRevision > 0) {
            delay(800) // Regroupe les enregistrements rapprochés en une seule synchronisation.
            playerSyncMessage = "Synchronisation automatique avec BOUFARA FOOT…"
            try {
                val result = autoSyncPublicData(context, db.backup())
                playerSyncMessage = if (result == null) {
                    "Modification enregistrée sur cet appareil. Connectez-vous à l’Espace en ligne pour activer la synchronisation automatique."
                } else {
                    result
                }
            } catch (e: Exception) {
                playerSyncMessage = "Modification enregistrée localement. Synchronisation en attente : ${e.message ?: "connexion indisponible"}"
            }
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides if(appLanguage=="العربية") LayoutDirection.Rtl else LayoutDirection.Ltr) {
    MaterialTheme(colorScheme=if(appAppearance=="Clair") lightColorScheme(primary=Color(0xFF9A6A16),background=Navy,surface=Panel,onPrimary=Color.White,onBackground=PrimaryText,onSurface=PrimaryText) else darkColorScheme(primary=Accent,background=Navy,surface=Panel,onPrimary=Navy,onBackground=PrimaryText,onSurface=PrimaryText)){
        Scaffold(containerColor=Navy,bottomBar={
            NavigationBar(containerColor=Panel){
                listOf("Accueil" to Icons.Default.Dashboard,"Effectif" to Icons.Default.Groups,"Matchs" to Icons.Default.SportsSoccer,"Convocations" to Icons.Default.Assignment,"Entraînements" to Icons.Default.FitnessCenter,"Stats" to Icons.Default.BarChart).forEach{(name,ic)->
                    NavigationBarItem(selected=tab==name,onClick={tab=name},icon={Icon(ic,null)},label={Text(when(name){"Accueil"->appLabel("Accueil","الرئيسية");"Effectif"->appLabel("Effectif","التشكيلة");"Matchs"->appLabel("Matchs","المباريات");"Convocations"->appLabel("Convocations","الاستدعاءات");"Entraînements"->appLabel("Entraînements","التدريبات");else->appLabel("Stats","الإحصائيات")},fontSize=9.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Accent,selectedTextColor=Accent,indicatorColor=Navy,unselectedIconColor=Muted,unselectedTextColor=Muted))
                }
            }
        }){pad->
            LazyColumn(Modifier.fillMaxSize().padding(pad),contentPadding=PaddingValues(15.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
                item{
                    Row(Modifier.fillMaxWidth().padding(top=3.dp,bottom=5.dp),verticalAlignment=Alignment.CenterVertically){
                        Card(colors=CardDefaults.cardColors(containerColor=Accent),shape=RoundedCornerShape(17.dp)){
                            Box(Modifier.size(58.dp),contentAlignment=Alignment.Center){Icon(Icons.Default.SportsSoccer,null,tint=Navy,modifier=Modifier.size(34.dp))}
                        }
                        Column(Modifier.weight(1f).padding(start=12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
                            Text(tr("MON ASSISTANT"),color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
                            Text(tr("FOOTBALL PRO"),fontSize=23.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=0.5.sp)
                            Text(teamName,color=Muted,fontSize=12.sp)
                        }
                        IconButton(onClick={tab="Paramètres"}){Icon(Icons.Default.Settings,"Paramètres",tint=Accent)}
                        IconButton(onClick={tab="À propos"}){Icon(Icons.Default.Info,"À propos",tint=Accent)}
                    }
                }
                item{Season(seasonName,teamName)}
                when(tab){
                    "Accueil"->{
                        item{Text(appLabel("Tableau de bord","لوحة التحكم"),fontSize=20.sp,fontWeight=FontWeight.Bold)}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Joueurs",players.size.toString(),Modifier.weight(1f));Metric("Matchs",matches.size.toString(),Modifier.weight(1f));Metric("Séances",trainings.size.toString(),Modifier.weight(1f))}}
                        item{PanelCard("PROCHAINS MATCHS",matches.count{it.home<0}.toString()+" rencontre(s) programmée(s)","Calendrier de la saison "+seasonName)}
                        items(matches.filter{it.home<0}.sortedBy{runCatching{SimpleDateFormat("dd/MM/yyyy",Locale.FRANCE).parse(it.date)?.time?:Long.MAX_VALUE}.getOrDefault(Long.MAX_VALUE)}){m->
                            Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth()){
                                Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                                    Surface(color=Accent.copy(alpha=.14f),shape=RoundedCornerShape(10.dp)){Icon(Icons.Default.Event,null,tint=Accent,modifier=Modifier.padding(10.dp))}
                                    Column(Modifier.weight(1f).padding(start=10.dp)){Text(tr("BAZOUL  •  ") +m.venue.uppercase(),color=Accent,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(tr("VS ") +m.opponent,fontWeight=FontWeight.Bold);Text(m.date+" • "+m.competition,color=Muted,fontSize=11.sp)}
                                    IconButton(onClick={matchKey=m.opponent+" • "+m.date;tab="Convocations"}){Icon(Icons.Default.Assignment,null,tint=Accent)}
                                }
                            }
                        }
                        item{PanelCard("BILAN SPORTIF",wins.toString()+" victoire(s) • "+draws+" nul(s) • "+losses+" défaite(s)","Sur "+played.size+" match(s) avec résultat saisi.")}
                        item{PanelCard("EFFECTIF",players.count{it.category.contains("Séniors")}.toString()+" Séniors • "+players.count{it.category.contains("Vétérans") }+" Vétérans","Un joueur peut appartenir aux deux catégories.")}
                    }
                    "Paramètres"->{ item{SettingsPanel(context,db,players.size,matches.size,trainings.size,onOpenCloud={tab="Espace en ligne"},onAppearanceChanged={value->val light=value=="Clair";Navy=if(light)LightNavy else DarkNavy;Panel=if(light)LightPanel else DarkPanel;Muted=if(light)Color(0xFF596879) else Color(0xFF9EADBD);PrimaryText=if(light)Color(0xFF172334) else Color(0xFFF7F9FC);Accent=if(light)Color(0xFF855500) else BaseGold;appAppearance=value},onLanguageChanged={appLanguage=it}){teamName=db.pref("team_name","Séniors et vétérans de Bazoul");seasonName=db.pref("season","2026–2027");playerCategories=db.pref("categories","Séniors,Vétérans,Séniors et vétérans").split(",").map{it.trim()}.filter{it.isNotBlank()};playerPositions=db.pref("positions","Gardien,Défenseur,Latéral,Milieu,Ailier,Attaquant").split(",").map{it.trim()}.filter{it.isNotBlank()};matchCompetitions=db.pref("competitions","Amical,Championnat,Coupe,Tournoi,Autre").split(",").map{it.trim()}.filter{it.isNotBlank()}}} }
                    "Espace en ligne"->{ item{CloudAccessPanel(backupProvider={db.backup()},onRestore={backup->db.restoreBackup(backup);players.clear();players.addAll(db.players());matches.clear();matches.addAll(db.matches());trainings.clear();trainings.addAll(db.trainings());val restored=db.callups();val oldKeys=callups.keys();while(oldKeys.hasNext())callups.remove(oldKeys.next());val newKeys=restored.keys();while(newKeys.hasNext()){val key=newKeys.next();callups.put(key,restored.optJSONArray(key))};seasonName=db.pref("season","2026–2027");callupRefresh++},authCallbackUri=authCallbackUri,onAuthCallbackConsumed=onAuthCallbackConsumed)} }
                    "À propos"->{
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Panel),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(15.dp)
                                ) {
                                    Text("LE CONCEPTEUR", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                    Row(
                                        Modifier.fillMaxWidth(),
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
                                            androidx.compose.foundation.Image(
                                                bitmap = creatorBitmap,
                                                contentDescription = "Photo de CHATOUK Omar",
                                                modifier = Modifier.size(width = 88.dp, height = 104.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Panel),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                                alignment = Alignment.Center
                                            )
                                        }
                                        Column(
                                            Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("CHATOUK Omar", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = PrimaryText)
                                            Text("Concepteur de Mon Assistant Football PRO", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
                                            Text("Saison 2026–2027", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    HorizontalDivider(color = Muted.copy(alpha = .25f))
                                    Text("L’APPLICATION", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                    Text(
                                        "Mon Assistant Football PRO accompagne l’organisation de l’équipe Séniors et vétérans de Bazoul.",
                                        fontSize = 14.sp, lineHeight = 21.sp, color = PrimaryText
                                    )
                                    Text(
                                        "L’application centralise la gestion des joueurs, la programmation des matchs, les résultats, les buteurs, les convocations, les compositions, les entraînements et les statistiques de la saison.",
                                        fontSize = 14.sp, lineHeight = 21.sp, color = PrimaryText
                                    )
                                    Text(
                                        "Un espace de gestion conçu pour suivre l’équipe tout au long de la saison sportive.",
                                        fontSize = 12.sp, lineHeight = 18.sp, color = Muted
                                    )
                                }
                            }
                        }
                    }
                    "Effectif"->{
                        item{Row(verticalAlignment=Alignment.CenterVertically){Text(tr("Fiches joueurs"),fontSize=19.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Button(onClick={playerDialog=true}){Icon(Icons.Default.Add,null);Text(tr("Ajouter"))}}}
                        if(playerSyncMessage.isNotBlank()) item{Text(playerSyncMessage,color=Accent,fontSize=11.sp)}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Toutes","Séniors","Vétérans").forEach{FilterChip(selected=filter==it,onClick={filter=it},label={Text(it)})}}}
                        val visible=players.filter{filter=="Toutes"||it.category.contains(filter)}
                        item{Text(tr("Cochez les joueurs à convoquer pour les prochains matchs.")+" • "+globalCallupPool.size+" "+tr("joueur(s) sélectionné(s)"),color=Accent,fontSize=11.sp,fontWeight=FontWeight.SemiBold)}
                        if(visible.isEmpty())item{PanelCard("EFFECTIF VIDE","Ajoutez vos joueurs avec leur poste, numéro et coordonnées.")}
                        items(visible, key={it.name}){p->
                            Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(13.dp),modifier=Modifier.fillMaxWidth()){
                                Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically){
                                    Checkbox(checked=globalCallupPool.contains(p.name),onCheckedChange={checked->if(checked){if(!globalCallupPool.contains(p.name))globalCallupPool.add(p.name)}else globalCallupPool.remove(p.name);val saved=JSONArray();globalCallupPool.forEach{saved.put(it)};db.setPref("global_callup_pool",saved.toString());callupRefresh++;syncRevision++})
                                    PlayerAvatar(p,48)
                                    Column(Modifier.weight(1f).padding(start=10.dp)){Text(p.name,fontWeight=FontWeight.Bold);Text(p.category+" • "+p.position+" • N° "+p.number,color=Muted,fontSize=12.sp);if(p.phone.isNotBlank())Text(tr("Tél. ") +p.phone,color=Muted,fontSize=11.sp)}
                                    IconButton(onClick={editingPlayerIndex=players.indexOf(p);selectedPhotoUri=p.photoUri;playerDialog=true}){Icon(Icons.Default.Edit,"Modifier",tint=Accent)}
                                    IconButton(onClick={deleteRequest=DeleteRequest("player",players.indexOf(p),p.name)}){Icon(Icons.Default.Delete,"Supprimer",tint=Color(0xFFE58A8A))}
                                }
                            }
                        }
                    }
                    "Matchs"->{
                        item{Row(verticalAlignment=Alignment.CenterVertically){Text(tr("Calendrier et résultats"),fontSize=18.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Button(onClick={matchDialog=true}){Icon(Icons.Default.Add,null);Text(tr("Match"))}}}
                        if(matches.isEmpty())item{PanelCard("CALENDRIER VIDE","Programmez votre première rencontre.")}
                        items(matches){m->Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(13.dp)){Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(tr("BAZOUL • ")+m.venue.uppercase(),color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(tr("VS ")+m.opponent,fontWeight=FontWeight.Bold,fontSize=17.sp);Text((if(m.weekday.isNotBlank())m.weekday+" • " else "")+m.date+(if(m.time.isNotBlank())" • "+m.time else "")+" • "+m.competition,color=Muted,fontSize=12.sp);if(m.cancelled)Row(Modifier.fillMaxWidth().background(Color(0x22E07878),RoundedCornerShape(9.dp)).padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Default.EventBusy,null,tint=Color(0xFFE07878));Column{Text(tr("MATCH ANNULÉ"),color=Color(0xFFE07878),fontWeight=FontWeight.Bold,fontSize=12.sp);if(m.cancelReason.isNotBlank())Text(m.cancelReason,color=Muted,fontSize=12.sp)}}else if(m.home>=0)Text(tr("Score Bazoul : ")+m.home+" – "+m.away+" : adversaire",color=Accent,fontSize=18.sp,fontWeight=FontWeight.Bold);if(m.scorers.isNotBlank())Text(tr("Buteurs : ")+scorerSummary(m.scorers),color=Muted,fontSize=12.sp);if(m.notes.isNotBlank())Text(tr("Événements : ")+m.notes,color=Muted,fontSize=12.sp);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){OutlinedButton(onClick={resultAt=matches.indexOf(m)},modifier=Modifier.weight(1f)){Text(tr(if(m.home<0)"Saisir résultat" else "Modifier résultat"),maxLines=1)};OutlinedButton(onClick={matchKey=m.opponent+" • "+m.date;tab="Convocations"},modifier=Modifier.weight(1f)){Text(tr("Convoquer"),maxLines=1)}};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically){OutlinedButton(onClick={editMatchIndex=matches.indexOf(m);matchDialog=true},modifier=Modifier.weight(1f)){Icon(Icons.Default.Edit,null);Spacer(Modifier.width(5.dp));Text(tr("Modifier les informations"),maxLines=1)};OutlinedButton(onClick={if(!m.cancelled)cancelAt=matches.indexOf(m) else {val i=matches.indexOf(m);if(i in matches.indices){matches[i]=m.copy(cancelled=false,cancelReason="");save()}}},modifier=Modifier.weight(1f)){Icon(if(m.cancelled)Icons.Default.EventAvailable else Icons.Default.EventBusy,null);Spacer(Modifier.width(5.dp));Text(tr(if(m.cancelled)"Rétablir le match" else "Annuler le match"),maxLines=1)}};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){IconButton(onClick={deleteRequest=DeleteRequest("match",matches.indexOf(m),m.opponent+" • "+m.date)}){Icon(Icons.Default.Delete,tr("Supprimer"),tint=Color(0xFFE58A8A))}}}}}
                    }
                    "Convocations"->{
                        item{Text(tr("Convocations et composition"),fontSize=19.sp,fontWeight=FontWeight.Bold)}
                        item{var open by remember{mutableStateOf(false)};Box{OutlinedButton(onClick={open=true},Modifier.fillMaxWidth()){Text(if(matchKey.isBlank())tr("Choisir une rencontre") else matchKey);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(open,{open=false}){matches.forEach{m->DropdownMenuItem(text={Text(m.opponent+" • "+m.date)},onClick={matchKey=m.opponent+" • "+m.date;open=false})}}}}
                        item{var open by remember{mutableStateOf(false)};Box{OutlinedButton(onClick={open=true},Modifier.fillMaxWidth()){Text(tr("Système tactique : ") +tactic);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(open,{open=false}){listOf("4-3-3","4-4-2","4-2-3-1","3-5-2","5-3-2").forEach{DropdownMenuItem(text={Text(it)},onClick={tactic=it;db.setPref("tactic",it);open=false;syncRevision++})}}}}
                        callupRefresh
                        val picked=callups.optJSONArray(matchKey)?:JSONArray()
                        // Nettoyer les anciennes sélections : ne garder que les joueurs encore présents dans l’effectif, sans doublons.
                        val pickedNames=(0 until picked.length()).map{picked.optString(it)}.distinct().filter{n->players.any{it.name==n}&&globalCallupPool.contains(n)}.take(11)
                        if(pickedNames.size != picked.length()) {
                            val cleaned=JSONArray()
                            pickedNames.forEach{cleaned.put(it)}
                            callups.put(matchKey,cleaned)
                            db.saveCallups(callups);syncRevision++
                        }
                        val poolPlayers=players.filter{it.name in globalCallupPool}
                        val pickedPlayers=pickedNames.mapNotNull{n->poolPlayers.firstOrNull{it.name==n}}
                        val substitutes=poolPlayers.filter{it.name !in pickedNames}
                        item{PanelCard("LISTE DES CONVOQUÉS",poolPlayers.size.toString()+" joueur(s) • "+pickedPlayers.size+" titulaire(s) • "+substitutes.size+" remplaçant(s)","La sélection globale se fait dans Effectif. Ici, choisissez jusqu’à 11 titulaires ; les autres joueurs sélectionnés seront remplaçants.")}
                        item{Text(tr("TITULAIRES"),color=Accent,fontWeight=FontWeight.Bold,fontSize=12.sp)}
                        if(pickedPlayers.isEmpty())item{Text(tr("Aucun titulaire désigné pour le moment."),color=Muted,fontSize=11.sp)}
                        val orderedConvocationPlayers=pickedPlayers+substitutes
                        items(orderedConvocationPlayers, key={it.name}){p->
                            if(substitutes.isNotEmpty()&&p.name==substitutes.first().name)Text(tr("REMPLAÇANTS"),color=Accent,fontWeight=FontWeight.Bold,fontSize=12.sp)
                            val checked=pickedNames.contains(p.name)
                            var replaceMenu by remember(p.name,matchKey){mutableStateOf(false)}
                            var positionMenu by remember(p.name){mutableStateOf(false)}
                            Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(11.dp),modifier=Modifier.fillMaxWidth()){
                                Row(Modifier.padding(horizontal=8.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
                                    Checkbox(checked=checked,enabled=checked||pickedNames.size<11,onCheckedChange={v->
                                        val current=callups.optJSONArray(matchKey)?:JSONArray()
                                        val next=JSONArray()
                                        (0 until current.length()).forEach{if(current.optString(it)!=p.name)next.put(current.optString(it))}
                                        if(v&&next.length()<11)next.put(p.name)
                                        callups.put(matchKey,next);db.saveCallups(callups);callupRefresh++;syncRevision++
                                    })
                                    PlayerAvatar(p,42)
                                    Column(Modifier.weight(1f).padding(start=8.dp)){
                                        Text(p.name,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                                        Text(tr(p.position)+" • N° "+p.number,color=Muted,fontSize=10.sp)
                                        Text(if(checked)tr("TITULAIRE") else tr("REMPLAÇANT"),color=if(checked)Accent else Muted,fontSize=9.sp,fontWeight=FontWeight.Bold)
                                    }
                                    Box{
                                        TextButton(onClick={positionMenu=true}){Text(tr("Poste"),fontSize=11.sp)}
                                        DropdownMenu(positionMenu,{positionMenu=false}){
                                            db.pref("positions","Gardien,Défenseur,Latéral,Milieu,Ailier,Attaquant").split(",").map{it.trim()}.filter{it.isNotBlank()}.forEach{pos->
                                                DropdownMenuItem(text={Text(tr(pos))},onClick={
                                                    val index=players.indexOfFirst{it.name==p.name}
                                                    if(index>=0){players[index]=players[index].copy(position=pos);db.savePlayers(players);playerRevision++;callupRefresh++;syncRevision++}
                                                    positionMenu=false
                                                })
                                            }
                                        }
                                    }
                                    if(checked)Box{
                                        TextButton(onClick={replaceMenu=true}){Text(tr("Remplacer"),fontSize=10.sp)}
                                        DropdownMenu(replaceMenu,{replaceMenu=false}){
                                            substitutes.forEach{sub->
                                                DropdownMenuItem(text={
                                                    Row(verticalAlignment=Alignment.CenterVertically){
                                                        PlayerAvatar(sub,30)
                                                        Column(Modifier.padding(start=8.dp)){Text(sub.name,fontSize=12.sp);Text(tr(sub.position),fontSize=10.sp,color=Muted)}
                                                    }
                                                },onClick={
                                                    val current=callups.optJSONArray(matchKey)?:JSONArray()
                                                    val names=(0 until current.length()).map{current.optString(it)}.toMutableList()
                                                    val index=names.indexOf(p.name)
                                                    if(index>=0){
                                                        // Conserver exactement le slot tactique du titulaire remplacé.
                                                        val currentSlotOrder=lineupOrders.optJSONArray(matchKey)?.let{a->(0 until a.length()).map{a.optString(it)}}?.takeIf{it.isNotEmpty()}
                                                            ?: buildLineupSlotOrder(players,names,tactic)
                                                        val slotIndex=currentSlotOrder.indexOf(p.name)
                                                        val updatedSlots=currentSlotOrder.toMutableList()
                                                        if(slotIndex>=0)updatedSlots[slotIndex]=sub.name
                                                        val savedSlots=JSONArray();updatedSlots.forEach{savedSlots.put(it)}
                                                        lineupOrders.put(matchKey,savedSlots);db.saveLineupOrders(lineupOrders);syncRevision++
                                                        names[index]=sub.name
                                                        val next=JSONArray();names.forEach{next.put(it)}
                                                        callups.put(matchKey,next);db.saveCallups(callups);callupRefresh++;syncRevision++
                                                    }
                                                    replaceMenu=false
                                                })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item{Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
                            Text(tr("FEUILLE DE MATCH • ") +tactic,fontWeight=FontWeight.Bold,color=Accent)
                            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("Photo + N°","Photo","N°").forEach{FilterChip(selected=displayMode==it,onClick={displayMode=it},label={Text(tr(it),fontSize=10.sp)})}}
                            LineupPreview(players,pickedNames,lineupOrders.optJSONArray(matchKey)?.let{a->(0 until a.length()).map{a.optString(it)}},tactic,displayMode,onSwap={first,second,currentSlots->val slots=currentSlots.toMutableList();val a=slots.indexOf(first);val b=slots.indexOf(second);if(a>=0&&b>=0){val tmp=slots[a];slots[a]=slots[b];slots[b]=tmp};val saved=JSONArray();slots.forEach{saved.put(it)};lineupOrders.put(matchKey,saved);db.saveLineupOrders(lineupOrders);callupRefresh++;syncRevision++})
                        }}
                    }
                    "Entraînements"->{
                        item{Row(verticalAlignment=Alignment.CenterVertically){Text(tr("Entraînements et présence"),fontSize=18.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Button(onClick={trainingDialog=true}){Icon(Icons.Default.Add,null);Text(tr("Séance"))}}}
                        if(trainings.isEmpty())item{PanelCard("AUCUNE SÉANCE","Planifiez une séance et consignez les présences.")}
                        items(trainings){t->Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(13.dp)){Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(t.theme,fontWeight=FontWeight.Bold);Text(t.date+" • "+t.place,color=Muted,fontSize=12.sp);Text(tr("Présences : ") +t.attendance.ifBlank{"Non renseignées"},color=Accent,fontSize=12.sp)};IconButton(onClick={deleteRequest=DeleteRequest("training",trainings.indexOf(t),t.theme+" • "+t.date)}){Icon(Icons.Default.Delete,"Supprimer",tint=Color(0xFFE58A8A))}}}}
                    }
                    "Stats"->{
                        val gf=played.sumOf{it.home};val ga=played.sumOf{it.away};val diff=gf-ga;val points=wins*3+draws
                        val homeGames=played.filter{it.venue.contains("Domicile",true)}
                        val awayGames=played.filter{it.venue.contains("Extérieur",true)||it.venue.contains("Exterieur",true)}
                        val recent=played.sortedByDescending{runCatching{SimpleDateFormat("dd/MM/yyyy",Locale.FRANCE).parse(it.date)?.time?:0L}.getOrDefault(0L)}.take(5)
                        val comps=played.groupBy{it.competition.ifBlank{"Non précisée"}}.toList().sortedByDescending{it.second.size}
                        item{Column(verticalArrangement=Arrangement.spacedBy(4.dp)){Text(tr("CENTRE DE PERFORMANCE"),color=Accent,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp);Text(tr("Statistiques de la saison"),fontSize=22.sp,fontWeight=FontWeight.ExtraBold);Text(tr("Séniors et vétérans de Bazoul • 2026–2027"),color=Muted,fontSize=12.sp)}}
                        item{Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(tr("BILAN GÉNÉRAL"),color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(points.toString()+" points",color=Accent,fontSize=27.sp,fontWeight=FontWeight.ExtraBold)};Column(horizontalAlignment=Alignment.End){Text(tr("TAUX DE VICTOIRE"),color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold);Text((if(played.isEmpty())0 else wins*100/played.size).toString()+" %",color=Accent,fontSize=25.sp,fontWeight=FontWeight.ExtraBold)}};Row(Modifier.fillMaxWidth().height(9.dp).background(Color(0xFF344457),RoundedCornerShape(20.dp))){if(wins>0)Box(Modifier.weight(wins.toFloat()).fillMaxHeight().background(Color(0xFF45B982)));if(draws>0)Box(Modifier.weight(draws.toFloat()).fillMaxHeight().background(Color(0xFFE0B65F)));if(losses>0)Box(Modifier.weight(losses.toFloat()).fillMaxHeight().background(Color(0xFFE07878)))};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(tr("● ") +wins+" victoire(s)",color=Color(0xFF72D4A4),fontSize=10.sp);Text(tr("● ") +draws+" nul(s)",color=Color(0xFFE0B65F),fontSize=10.sp);Text(tr("● ") +losses+" défaite(s)",color=Color(0xFFE88D8D),fontSize=10.sp)};Text(played.size.toString()+" rencontre(s) disputée(s) sur "+matches.size+" programmée(s).",color=Muted,fontSize=11.sp)}}}
                        item{StatsHeading("Résultats et efficacité")}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Matchs joués",played.size.toString(),Modifier.weight(1f));Metric("Victoires",wins.toString(),Modifier.weight(1f));Metric("Nuls",draws.toString(),Modifier.weight(1f))}}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Défaites",losses.toString(),Modifier.weight(1f));Metric("Points",points.toString(),Modifier.weight(1f));Metric("Diff. buts",(if(diff>0)"+" else "")+diff,Modifier.weight(1f))}}
                        item{StatsHeading("Classement des buteurs")}
                        val scorerTotals=matches.filter{it.home>=0&&it.away>=0}.flatMap{parseScorerGoals(it.scorers).entries}.groupBy{it.key}.mapValues{e->e.value.sumOf{it.value}}.toList().sortedByDescending{it.second}
                        item{Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){if(scorerTotals.isEmpty())Text("Aucun buteur enregistré.",color=Muted) else scorerTotals.forEachIndexed{index,entry->val player=players.firstOrNull{it.name==entry.first};Row(verticalAlignment=Alignment.CenterVertically){if(player!=null)PlayerAvatar(player,38) else Icon(Icons.Default.Person,null,tint=Muted,modifier=Modifier.size(38.dp));Text("${index+1}. ${entry.first}",Modifier.weight(1f).padding(start=8.dp),fontWeight=FontWeight.SemiBold);Text("${entry.second} but(s)",color=Accent,fontWeight=FontWeight.Bold)}}}}}
                        item{StatsHeading("Production offensive et défensive")}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Buts marqués",gf.toString(),Modifier.weight(1f));Metric("Buts encaissés",ga.toString(),Modifier.weight(1f))}}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Moy. marqués",String.format(Locale.FRANCE,"%.2f",if(played.isEmpty())0.0 else gf.toDouble()/played.size),Modifier.weight(1f));Metric("Moy. encaissés",String.format(Locale.FRANCE,"%.2f",if(played.isEmpty())0.0 else ga.toDouble()/played.size),Modifier.weight(1f))}}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Sans encaisser",played.count{it.away==0}.toString(),Modifier.weight(1f));Metric("Sans marquer",played.count{it.home==0}.toString(),Modifier.weight(1f))}}
                        item{StatsHeading("Performances domicile / extérieur")}
                        item{Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){VenueStats("À domicile",homeGames);Divider(color=Muted.copy(alpha=.2f));VenueStats("À l’extérieur",awayGames);Text(tr("Scores calculés du point de vue de Bazoul, quel que soit le lieu."),color=Muted,fontSize=10.sp)}}}
                        item{StatsHeading("Cinq dernières rencontres")}
                        if(recent.isEmpty())item{PanelCard("AUCUN RÉSULTAT","Saisissez les scores dans la rubrique Matchs pour alimenter le bilan.")}
                        items(recent){m->val won=m.home>m.away;val drawn=m.home==m.away;val rc=if(won)Color(0xFF45B982) else if(drawn)Color(0xFFE0B65F) else Color(0xFFE07878);Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.width(4.dp).height(42.dp).background(rc,RoundedCornerShape(4.dp)));Column(Modifier.weight(1f).padding(start=10.dp)){Text(m.opponent,fontWeight=FontWeight.Bold);Text(m.date+" • "+tr(m.venue)+" • "+tr(m.competition),color=Muted,fontSize=10.sp)};Column(horizontalAlignment=Alignment.End){Text(m.home.toString()+" – "+m.away,color=PrimaryText,fontWeight=FontWeight.ExtraBold,fontSize=18.sp);Text(tr(if(won)"VICTOIRE" else if(drawn)"NUL" else "DÉFAITE"),color=rc,fontSize=9.sp,fontWeight=FontWeight.Bold)}}}}
                        item{StatsHeading("Répartition par compétition")}
                        if(comps.isEmpty())item{PanelCard("AUCUNE DONNÉE","Les compétitions apparaîtront après la saisie des premiers résultats.")}
                        items(comps){entry->StatLine(entry.first,entry.second.size.toString()+" match(s)")}
                        item{StatsHeading("Effectif et entraînements")}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Joueurs",players.size.toString(),Modifier.weight(1f));Metric("Séniors",players.count{it.category.contains("Séniors")}.toString(),Modifier.weight(1f));Metric("Vétérans",players.count{it.category.contains("Vétérans")}.toString(),Modifier.weight(1f))}}
                        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){Metric("Gardiens",players.count{it.position.contains("Gardien",true)}.toString(),Modifier.weight(1f));Metric("Défenseurs",players.count{it.position.contains("Défenseur",true)||it.position.contains("Latéral",true)}.toString(),Modifier.weight(1f));Metric("Milieux",players.count{it.position.contains("Milieu",true)}.toString(),Modifier.weight(1f))}}
                        item{PanelCard("ENTRAÎNEMENTS",trainings.size.toString()+" séance(s) enregistrée(s)","Les présences sont encore saisies en texte libre et ne permettent pas de calculer des taux individuels fiables.")}
                        item{StatsHeading("Classements individuels")}
                        val individualGoals=linkedMapOf<String,Int>();val individualAssists=linkedMapOf<String,Int>();val individualYellow=linkedMapOf<String,Int>();val individualRed=linkedMapOf<String,Int>();val individualMinutes=linkedMapOf<String,Int>()
                        played.forEach{match->parseScorerGoals(match.scorers).forEach{(n,v)->individualGoals[n]=(individualGoals[n]?:0)+v};parsePlayerCards(match.cards).forEach{(n,v)->individualYellow[n]=(individualYellow[n]?:0)+v.first;individualRed[n]=(individualRed[n]?:0)+v.second};parsePlayerAssists(match.playerStats).forEach{(n,v)->individualAssists[n]=(individualAssists[n]?:0)+v};parsePlayerMinutes(match.playerStats).forEach{(n,v)->individualMinutes[n]=(individualMinutes[n]?:0)+v}}
                        item{PanelCard("MEILLEURS BUTEURS",if(individualGoals.isEmpty())"Aucun buteur enregistré." else individualGoals.entries.sortedByDescending{it.value}.take(10).mapIndexed{idx,e->"${idx+1}. ${e.key} • ${e.value} but(s)"}.joinToString("\n"))}
                        item{PanelCard("PASSES DÉCISIVES",if(individualAssists.isEmpty())"Aucune passe décisive renseignée." else individualAssists.entries.sortedByDescending{it.value}.take(10).mapIndexed{idx,e->"${idx+1}. ${e.key} • ${e.value}"}.joinToString("\n"))}
                        item{PanelCard("DISCIPLINE",players.joinToString("\n"){p->"${p.name} • J: ${individualYellow[p.name]?:0} • R: ${individualRed[p.name]?:0}"})}
                        item{PanelCard("TEMPS DE JEU",if(individualMinutes.isEmpty())"Aucune minute renseignée." else individualMinutes.entries.sortedByDescending{it.value}.take(15).joinToString("\n"){ "${it.key} • ${it.value} min" })}
                        item{StatsHeading("Exporter les statistiques en PDF")}
                        item{Button(onClick={pdfPlayerName=null;pdfLauncher.launch("Statistiques-${seasonName.replace("–","-")}.pdf")},Modifier.fillMaxWidth()){Icon(Icons.Default.PictureAsPdf,null);Text("Exporter toute la saison en PDF")}}
                        item{OutlinedButton(onClick={showPlayerPdfDialog=true},Modifier.fillMaxWidth(),enabled=players.isNotEmpty()){Icon(Icons.Default.Person,null);Text("Exporter les statistiques d’un joueur")}}
                        item{StatsHeading("Exporter et sauvegarder")}
                        item{Button(onClick={val i=Intent(Intent.ACTION_SEND).apply{type="application/json";putExtra(Intent.EXTRA_SUBJECT,"Sauvegarde Mon Assistant Football PRO");putExtra(Intent.EXTRA_TEXT,db.backup())};context.startActivity(Intent.createChooser(i,"Exporter la sauvegarde"))},Modifier.fillMaxWidth()){Icon(Icons.Default.Backup,null);Text(tr("Exporter la sauvegarde complète"))}}
                        item{OutlinedButton(onClick={val csv=buildString{append("Adversaire;Date;Lieu;Compétition;Score Bazoul;Score adversaire;Buteurs\\n");matches.forEach{append(it.opponent+";"+it.date+";"+it.venue+";"+it.competition+";"+(if(it.home<0)"" else it.home.toString())+";"+(if(it.away<0)"" else it.away.toString())+";"+it.scorers+"\\n")}};val i=Intent(Intent.ACTION_SEND).apply{type="text/csv";putExtra(Intent.EXTRA_SUBJECT,"Résultats Bazoul");putExtra(Intent.EXTRA_TEXT,csv)};context.startActivity(Intent.createChooser(i,"Exporter CSV"))},Modifier.fillMaxWidth()){Icon(Icons.Default.TableChart,null);Text(tr("Exporter les résultats (CSV)"))}}
                        item{PanelCard("MODE HORS LIGNE","Données enregistrées sur cet appareil","La synchronisation en ligne nécessite encore une configuration sécurisée de Supabase.")}
                    }
                }
                item{Text(tr("SAISON SPORTIVE 2026–2027"),color=Muted,fontSize=10.sp)}
            }
        }
        if(showPlayerPdfDialog){
            var chosenPlayer by remember{mutableStateOf(players.firstOrNull()?.name.orEmpty())}
            AlertDialog(onDismissRequest={showPlayerPdfDialog=false},title={Text("Statistiques individuelles")},text={
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text("Sélectionnez un joueur pour créer son rapport PDF.")
                    var expanded by remember{mutableStateOf(false)}
                    Box{
                        OutlinedButton(onClick={expanded=true},Modifier.fillMaxWidth()){
                            Text(chosenPlayer.ifBlank{"Choisir un joueur"});Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)
                        }
                        DropdownMenu(expanded,{expanded=false}){
                            players.sortedBy{it.name}.forEach{p->DropdownMenuItem(text={Text(p.name)},onClick={chosenPlayer=p.name;expanded=false})}
                        }
                    }
                }
            },confirmButton={Button(onClick={pdfPlayerName=chosenPlayer;showPlayerPdfDialog=false;pdfLauncher.launch("Statistiques-${chosenPlayer.replace(" ","-")}-${seasonName.replace("–","-")}.pdf")},enabled=chosenPlayer.isNotBlank()){Text("Créer le PDF")}},dismissButton={TextButton(onClick={showPlayerPdfDialog=false}){Text(tr("Annuler"))}})
        }
        if(!pinUnlocked){
            AlertDialog(onDismissRequest={},title={Text(tr("Code PIN de sécurité"))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(tr("Saisissez votre code PIN pour accéder à l’application."));OutlinedTextField(pinEntry,{pinEntry=it.filter(Char::isDigit).take(8)},label={Text(tr("Code PIN"))},singleLine=true);if(pinError)Text(tr("Code PIN incorrect."),color=Color(0xFFE07878))}},confirmButton={Button(onClick={if(db.checkPin(pinEntry)){pinUnlocked=true;pinEntry="";pinError=false}else pinError=true}){Text(tr("Déverrouiller"))}})
        }
        if(deleteRequest!=null){val req=deleteRequest!!;AlertDialog(onDismissRequest={deleteRequest=null},title={Text(tr("Confirmer la suppression"))},text={Text(tr("Voulez-vous vraiment supprimer : ") +req.label+" ? Cette action est définitive.")},confirmButton={Button(onClick={when(req.kind){"player"->{if(req.index in players.indices)players.removeAt(req.index)};"match"->{if(req.index in matches.indices)matches.removeAt(req.index)};"training"->{if(req.index in trainings.indices)trainings.removeAt(req.index)}};save();deleteRequest=null},colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFB94A48))){Text(tr("Supprimer"))}},dismissButton={TextButton(onClick={deleteRequest=null}){Text(tr("Annuler"))}})}
        if(playerDialog)PlayerDialog(initial=if(editingPlayerIndex in players.indices)players[editingPlayerIndex] else null,photoUri=selectedPhotoUri,categories=playerCategories,positions=playerPositions,pickPhoto={photoPicker.launch(arrayOf("image/*"))},takePhoto={cameraLauncher.launch(null)},close={playerDialog=false;editingPlayerIndex=-1;selectedPhotoUri=""}){p->
            if(editingPlayerIndex in players.indices)players[editingPlayerIndex]=p else players.add(p)
            save();playerDialog=false;editingPlayerIndex=-1;selectedPhotoUri=""
        }
        if(matchDialog)MatchDialog(competitions=matchCompetitions,initial=if(editMatchIndex in matches.indices)matches[editMatchIndex] else null,close={matchDialog=false;editMatchIndex=-1}){updated->if(editMatchIndex in matches.indices)matches[editMatchIndex]=updated else matches.add(updated);save();matchDialog=false;editMatchIndex=-1}
        if(trainingDialog)TrainingDialog({trainingDialog=false}){trainings.add(it);save();trainingDialog=false}
        if(resultAt in matches.indices)ResultDialog(matches[resultAt],players,{resultAt=-1}){matches[resultAt]=it;save();resultAt=-1}
        if(cancelAt in matches.indices)CancellationDialog(matches[cancelAt],close={cancelAt=-1}){reason->matches[cancelAt]=matches[cancelAt].copy(cancelled=true,cancelReason=reason);save();cancelAt=-1}
    }
    }
}


@Composable private fun SettingsPanel(context:Context,db:Store,playerCount:Int,matchCount:Int,trainingCount:Int,onOpenCloud:()->Unit,onAppearanceChanged:(String)->Unit,onLanguageChanged:(String)->Unit,onSettingsChanged:()->Unit){
    var team by remember{mutableStateOf(db.pref("team_name","Séniors et vétérans de Bazoul"))}
    var season by remember{mutableStateOf(db.pref("season","2026–2027"))}
    var language by remember{mutableStateOf(db.pref("language","Français"))}
    var appearance by remember{mutableStateOf(db.pref("appearance","Sombre"))}
    var autoBackup by remember{mutableStateOf(db.bool("auto_backup",true))}
    var notifications by remember{mutableStateOf(db.bool("notifications",true))}
    var pinDialog by remember{mutableStateOf(false)}
    var pinValue by remember{mutableStateOf("")}
    var pinConfirm by remember{mutableStateOf("")}
    var competitions by remember{mutableStateOf(db.pref("competitions","Amical,Championnat,Coupe,Tournoi,Autre"))}
    var positions by remember{mutableStateOf(db.pref("positions","Gardien,Défenseur,Latéral,Milieu,Ailier,Attaquant"))}
    var categories by remember{mutableStateOf(db.pref("categories","Séniors,Vétérans,Séniors et vétérans"))}
    Column(verticalArrangement=Arrangement.spacedBy(11.dp)){
        Text(appLabel("PARAMÈTRES","الإعدادات"),color=Accent,fontSize=20.sp,fontWeight=FontWeight.ExtraBold)
        Button(onClick=onOpenCloud,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Cloud,null);Spacer(Modifier.width(8.dp));Text("Accéder à l'espace en ligne")}
        SettingsCard(appLabel("1. Paramètres généraux","1. الإعدادات العامة")){
            OutlinedTextField(team,{team=it;db.setPref("team_name",it);onSettingsChanged()},label={Text(tr("Nom de l’équipe"))},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(season,{season=it;db.setPref("season",it);onSettingsChanged()},label={Text(tr("Saison sportive"))},modifier=Modifier.fillMaxWidth())
            Text(appLabel("Apparence","المظهر"),color=Accent)
            Row{listOf("Clair","Sombre").forEach{FilterChip(selected=appearance==it,onClick={appearance=it;db.setPref("appearance",it);onAppearanceChanged(it)},label={Text(if(AppLanguage=="العربية") if(it=="Clair") "فاتح" else "داكن" else it)})}}
            Text(appLabel("Langue","اللغة"),color=Accent)
            Row{listOf("Français","العربية").forEach{FilterChip(selected=language==it,onClick={language=it;db.setPref("language",it);onLanguageChanged(it)},label={Text(if(AppLanguage=="العربية") if(it=="Français") "الفرنسية" else "العربية" else it)})}}
        }
        SettingsCard(appLabel("2. Gestion de l’effectif","2. إدارة اللاعبين")){
            OutlinedTextField(categories,{categories=it;db.setPref("categories",it);onSettingsChanged()},label={Text(tr("Catégories (séparées par des virgules)"))},modifier=Modifier.fillMaxWidth(),minLines=2)
            OutlinedTextField(positions,{positions=it;db.setPref("positions",it);onSettingsChanged()},label={Text(tr("Postes (séparés par des virgules)"))},modifier=Modifier.fillMaxWidth(),minLines=2)
            Text(tr("$playerCount joueur(s) enregistré(s)."),color=Muted)
        }
        SettingsCard(appLabel("3. Compétitions et matchs","3. البطولات والمباريات")){
            OutlinedTextField(competitions,{competitions=it;db.setPref("competitions",it);onSettingsChanged()},label={Text(tr("Compétitions (séparées par des virgules)"))},modifier=Modifier.fillMaxWidth(),minLines=2)
            Text(tr("$matchCount rencontre(s) enregistrée(s)."),color=Muted)
        }
        SettingsCard(appLabel("4. Notifications et rappels","4. الإشعارات والتذكيرات")){
            SettingSwitch("Activer les notifications",notifications){notifications=it;db.setBool("notifications",it)}
            Text(tr("Préférence enregistrée. La programmation des alertes Android sera ajoutée dans une évolution dédiée."),color=Muted,fontSize=11.sp)
            Text(tr("$trainingCount séance(s) d’entraînement."),color=Muted)
        }
        SettingsCard(appLabel("5. Sauvegarde et restauration","5. النسخ الاحتياطي والاستعادة")){
            SettingSwitch("Sauvegarde automatique locale",autoBackup){autoBackup=it;db.setBool("auto_backup",it);if(it)db.autoBackup()}
            Text(tr("La copie locale est actualisée lors de chaque enregistrement."),color=Muted,fontSize=11.sp)
            Button(onClick={val i=Intent(Intent.ACTION_SEND).apply{type="application/json";putExtra(Intent.EXTRA_SUBJECT,"Sauvegarde Mon Assistant Football PRO");putExtra(Intent.EXTRA_TEXT,db.backup())};context.startActivity(Intent.createChooser(i,"Exporter la sauvegarde"))},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Backup,null);Text(tr("Exporter la sauvegarde complète"))}
        }
        SettingsCard(appLabel("6. Sécurité","6. الأمان")){
            Text(tr(if(db.pinHash().isBlank())"Aucun code PIN défini." else "Un code PIN est défini."),color=Muted)
            Button(onClick={pinDialog=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Lock,null);Text(tr("Définir / modifier le code PIN"))}
            if(db.pinHash().isNotBlank())OutlinedButton(onClick={db.setPin("")},modifier=Modifier.fillMaxWidth()){Text(tr("Désactiver le code PIN"))}
        }
        SettingsCard(appLabel("7. Informations sur l’application","7. معلومات التطبيق")){
            Text(tr("Mon Assistant Football PRO • Version 1.0.0"))
            Text(tr("Équipe : $team • Saison : $season"),color=Muted)
            Text(tr("Concepteur : CHATOUK Omar"),color=Muted)
            Text(tr("Application hors ligne • Données conservées sur cet appareil."),color=Muted,fontSize=11.sp)
        }
    }
    if(pinDialog)AlertDialog(onDismissRequest={pinDialog=false;pinValue="";pinConfirm=""},title={Text(tr("Configurer le code PIN"))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(pinValue,{pinValue=it.filter(Char::isDigit).take(8)},label={Text(tr("PIN (4 à 8 chiffres)"))});OutlinedTextField(pinConfirm,{pinConfirm=it.filter(Char::isDigit).take(8)},label={Text(tr("Confirmer le PIN"))})}},confirmButton={Button(onClick={if(pinValue.length in 4..8&&pinValue==pinConfirm){db.setPin(pinValue);pinDialog=false;pinValue="";pinConfirm=""}}){Text(tr("Enregistrer"))}},dismissButton={TextButton(onClick={pinDialog=false}){Text(tr("Annuler"))}})
}
@Composable private fun SettingsCard(title:String,content:@Composable ColumnScope.()->Unit){
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){Text(tr(title),color=Accent,fontWeight=FontWeight.Bold);content()}
    }
}
@Composable private fun SettingSwitch(label:String,checked:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(tr(label),Modifier.weight(1f),fontSize=13.sp);Switch(checked=checked,onCheckedChange=onChange)}
}

@Composable private fun PlayerDialog(initial:Player?,photoUri:String,categories:List<String>,positions:List<String>,pickPhoto:()->Unit,takePhoto:()->Unit,close:()->Unit,save:(Player)->Unit){
    var name by remember(initial){mutableStateOf(initial?.name?:"")}
    var category by remember(initial){mutableStateOf(initial?.category?:"Séniors")}
    var position by remember(initial){mutableStateOf(initial?.position?:"Milieu")}
    var number by remember(initial){mutableStateOf(initial?.number?:"")}
    var phone by remember(initial){mutableStateOf(initial?.phone?:"")}
    AlertDialog(onDismissRequest=close,title={Text(tr(if(initial==null)"Ajouter un joueur" else "Modifier le joueur"))},text={
        Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                PlayerAvatar(Player(name,category,position,number,phone,photoUri),66)
                Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
                    OutlinedButton(onClick=takePhoto){Icon(Icons.Default.AddAPhoto,null);Text(tr("Prendre une photo"))}
                    OutlinedButton(onClick=pickPhoto){Icon(Icons.Default.Image,null);Text(tr("Choisir dans la galerie"))}
                }
            }
            OutlinedTextField(name,{name=it},label={Text(tr("Nom et prénom"))},singleLine=true)
            Text(tr("Catégorie"))
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){(categories+listOf("Séniors, Vétérans")).distinct().forEach{FilterChip(selected=category==it,onClick={category=it},label={Text(it,fontSize=10.sp)})}}
            var open by remember{mutableStateOf(false)}
            Box{OutlinedButton(onClick={open=true},Modifier.fillMaxWidth()){Text(tr(position));Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(open,{open=false}){positions.forEach{DropdownMenuItem(text={Text(tr(it))},onClick={position=it;open=false})}}}
            OutlinedTextField(number,{number=it.filter(Char::isDigit).take(2)},label={Text(tr("Numéro"))},singleLine=true)
            OutlinedTextField(phone,{phone=it},label={Text(tr("Téléphone"))},singleLine=true)
        }
    },confirmButton={Button(onClick={if(name.isNotBlank())save(Player(name.trim(),category,position,number,phone,photoUri))},enabled=name.isNotBlank()){Text(tr("Enregistrer"))}},dismissButton={TextButton(onClick=close){Text(tr("Annuler"))}})
}

@Composable private fun PlayerAvatar(player:Player,size:Int){
    val safePhoto = remember(player.photoUri) {
        runCatching {
            val raw = player.photoUri.trim()
            if (raw.isBlank()) null else {
                val uri = Uri.parse(raw)
                if (uri.scheme == "file") {
                    val path = uri.path?.trim().orEmpty()
                    if (path.isBlank()) null else {
                        val original = java.io.File(path)
                        // Répare les anciens chemins contenant un espace parasite
                        // juste après /files/ ou au début du nom du fichier.
                        val parent = original.parentFile
                        val cleanName = original.name.trim()
                        val candidates = listOfNotNull(
                            original,
                            parent?.let { java.io.File(it, cleanName) },
                            parent?.let { java.io.File(it, cleanName.removePrefix(" ")) },
                            parent?.let { java.io.File(it, "player_photos/$cleanName") }
                        ).distinct()
                        val existing = candidates.firstOrNull { it.isFile && it.length() > 0L }
                        existing?.let { Uri.fromFile(it) }
                    }
                } else uri
            }
        }.getOrNull()
    }
    Surface(modifier=Modifier.size(size.dp),shape=CircleShape,color=Navy){
        if(safePhoto!=null)AsyncImage(
            model=safePhoto,
            contentDescription="Photo de "+player.name,
            contentScale=androidx.compose.ui.layout.ContentScale.Crop,
            modifier=Modifier.fillMaxSize().clip(CircleShape),
            error=androidx.compose.ui.graphics.painter.ColorPainter(Navy),
            fallback=androidx.compose.ui.graphics.painter.ColorPainter(Navy)
        )
        else Box(contentAlignment=Alignment.Center){Text(player.number.ifBlank{"?"},color=Accent,fontWeight=FontWeight.ExtraBold,fontSize=(size/2).sp)}
    }
}

private fun buildLineupSlotOrder(allPlayers:List<Player>,starterNames:List<String>,formation:String):List<String>{
    val selected=starterNames.mapNotNull{name->allPlayers.firstOrNull{it.name==name}}
    fun role(p:Player):Int {
        val position=p.position.lowercase()
        return when {
            "gardien" in position || "goal" in position -> 0
            "défenseur" in position || "defenseur" in position || "latéral" in position || "lateral" in position || "arrière" in position || "arriere" in position -> 1
            "milieu" in position -> 2
            "ailier" in position || "attaquant" in position || "avant" in position -> 3
            else -> 4
        }
    }
    val parsed=formation.split("-").mapNotNull{it.trim().toIntOrNull()}
    val counts=if(parsed.size in 2..4 && parsed.all{it>0} && parsed.sum()==10) parsed else listOf(4,3,3)
    val goalkeeper=selected.firstOrNull{role(it)==0} ?: selected.firstOrNull()
    val remaining=selected.filter{it!=goalkeeper}.toMutableList()
    val lineRoles=when(counts.size){4->listOf(1,2,2,3);3->listOf(1,2,3);else->listOf(1,3)}
    val tacticalLines=mutableListOf<List<Player>>()
    counts.forEachIndexed{index,count->
        val preferred=remaining.filter{role(it)==lineRoles[index]}.take(count)
        preferred.forEach{remaining.remove(it)}
        val filled=(preferred+remaining.take((count-preferred.size).coerceAtLeast(0))).take(count)
        filled.forEach{remaining.remove(it)}
        tacticalLines.add(filled)
    }
    return (listOfNotNull(goalkeeper)+tacticalLines.flatten()).take(11).map{it.name}
}

@Composable private fun LineupPreview(allPlayers:List<Player>,starterNames:List<String>,savedOrder:List<String>?,formation:String,mode:String,onSwap:(String,String,List<String>)->Unit){
    var swapMenuFor by remember { mutableStateOf<String?>(null) }
    val selected=starterNames.mapNotNull{name->allPlayers.firstOrNull{it.name==name}}
    val substitutes=allPlayers.filter{it.name !in starterNames}
    fun role(p:Player):Int {
        val position=p.position.lowercase()
        return when {
            "gardien" in position || "goal" in position -> 0
            "défenseur" in position || "defenseur" in position || "latéral" in position || "lateral" in position || "arrière" in position || "arriere" in position -> 1
            "milieu" in position -> 2
            "ailier" in position || "attaquant" in position || "avant" in position -> 3
            else -> 4
        }
    }
    val parsed=formation.split("-").mapNotNull{it.trim().toIntOrNull()}
    val counts=if(parsed.size in 2..4 && parsed.all{it>0} && parsed.sum()==10) parsed else listOf(4,3,3)
    val initialSlots=buildLineupSlotOrder(allPlayers,starterNames,formation).mapNotNull{name->selected.firstOrNull{it.name==name}}
    val savedValid = savedOrder?.filter { n -> starterNames.contains(n) }?.distinct()?.take(11)
    val starters: List<Player> =
        if (savedValid != null && savedValid.size == initialSlots.size) {
            savedValid.mapNotNull { n -> selected.firstOrNull { it.name == n } }
        } else initialSlots
    val goalkeeperSlot: Player? = starters.firstOrNull()
    val arrangedLines = mutableListOf<Pair<Float, List<Player>>>()
    var slotCursor = 1
    counts.forEachIndexed { index, count ->
        val members = starters.drop(slotCursor).take(count)
        slotCursor += count
        val x = .78f - (.52f * index / (counts.size - 1).toFloat())
        arrangedLines.add(x to members)
    }
    Box(Modifier.fillMaxWidth().background(Color(0xFF174A3A),RoundedCornerShape(16.dp)).padding(8.dp)) {
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            // Terrain tactique en lecture seule : les changements se font avec les menus de la liste.
            BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(10.dp)).background(Color(0xFF176342))) {
                Canvas(Modifier.fillMaxSize()) {
                    val line=Color.White.copy(alpha=.85f); val stroke=1.7.dp.toPx()
                    drawRect(line,Offset(stroke*2,stroke*2),Size(size.width-stroke*4,size.height-stroke*4),style=androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    drawLine(line,Offset(size.width/2,stroke*2),Offset(size.width/2,size.height-stroke*2),stroke)
                    drawCircle(line,size.minDimension*.16f,Offset(size.width/2,size.height/2),style=androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    val boxW=size.width*.13f; val boxH=size.height*.48f
                    drawRect(line,Offset(stroke*2,(size.height-boxH)/2),Size(boxW,boxH),style=androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    drawRect(line,Offset(size.width-boxW-stroke*2,(size.height-boxH)/2),Size(boxW,boxH),style=androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                }
                @Composable fun placeLine(x:Float,members:List<Player>){
                    members.forEachIndexed{index,player->
                        val y=if(members.size==1).50f else .14f+(.72f*index/(members.size-1).toFloat())
                        Column(
                            horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.spacedBy(2.dp),
                            modifier=Modifier.offset(x=maxWidth*x-39.dp,y=maxHeight*y-31.dp).width(78.dp)
                                .clickable { swapMenuFor = player.name }
                        ){
                            PlayerAvatar(player,32)
                            Text(
                                player.name,
                                modifier=Modifier.fillMaxWidth()
                                    .background(Color(0xB8102C22),RoundedCornerShape(5.dp))
                                    .padding(horizontal=3.dp,vertical=2.dp),
                                color=Color.White,
                                fontSize=8.sp,
                                lineHeight=9.sp,
                                fontWeight=FontWeight.Bold,
                                textAlign=androidx.compose.ui.text.style.TextAlign.Center,
                                maxLines=2,
                                overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            if(player.number.isNotBlank())Text("#"+player.number,color=Accent,fontSize=8.sp,fontWeight=FontWeight.ExtraBold)
                            DropdownMenu(
                                expanded = swapMenuFor == player.name,
                                onDismissRequest = { swapMenuFor = null }
                            ) {
                                Text(
                                    tr("Échanger le poste avec"),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    color = Muted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                starters.filter { it.name != player.name }.forEach { other ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                PlayerAvatar(other, 30)
                                                Column(Modifier.padding(start = 9.dp)) {
                                                    Text(other.name, fontSize = 12.sp)
                                                    Text(tr(other.position), fontSize = 10.sp, color = Muted)
                                                }
                                            }
                                        },
                                        onClick = {
                                            onSwap(player.name,other.name,starters.map{it.name})
                                            swapMenuFor = null
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                goalkeeperSlot?.let{placeLine(.92f,listOf(it))}
                arrangedLines.forEach{(x,members)->placeLine(x,members)}
                if(selected.isEmpty())Text(tr("Sélectionnez des joueurs pour afficher la composition."),color=Color.White,fontSize=11.sp,modifier=Modifier.align(Alignment.Center))
            }
            Text(tr("Touchez un titulaire puis choisissez le joueur qui prendra exactement sa place. Le poste habituel reste inchangé."),color=Color.White.copy(alpha=.65f),fontSize=9.sp)
            Text(tr("TITULAIRES PAR POSTE") + " • " + starters.size,color=Accent,fontSize=10.sp,fontWeight=FontWeight.ExtraBold)
            listOf("Gardiens","Défenseurs","Milieux","Ailiers et attaquants","Autres postes").forEachIndexed { index, label ->
                val members = starters.filter { role(it) == index }.sortedWith(compareBy<Player> { it.number.toIntOrNull() ?: Int.MAX_VALUE }.thenBy { it.name })
                if (members.isNotEmpty()) LineupRoleRow(tr(label),members,mode)
            }
            Text(tr("REMPLAÇANTS") + " • " + substitutes.size,color=Accent,fontSize=10.sp,fontWeight=FontWeight.ExtraBold)
            if(substitutes.isEmpty()) Text(tr("Aucun remplaçant parmi les joueurs convoqués."),color=Color.White.copy(alpha=.75f),fontSize=10.sp)
            else listOf("Gardiens","Défenseurs","Milieux","Ailiers et attaquants","Autres postes").forEachIndexed { index, label ->
                val members = substitutes.filter { role(it) == index }.sortedWith(compareBy<Player> { it.number.toIntOrNull() ?: Int.MAX_VALUE }.thenBy { it.name })
                if (members.isNotEmpty()) {
                    Text(tr(label),color=Color.White.copy(alpha=.7f),fontSize=9.sp,fontWeight=FontWeight.Bold)
                    members.forEach { player ->
                        Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha=.08f),RoundedCornerShape(10.dp)).padding(8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            PlayerAvatar(player,42)
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                                Text(player.name,color=Color.White,fontSize=11.sp,fontWeight=FontWeight.Bold)
                                Text(player.position.ifBlank { tr("POSTE À PRÉCISER") },color=Color.White.copy(alpha=.7f),fontSize=9.sp)
                            }
                            if(player.number.isNotBlank()) Text("#"+player.number,color=Accent,fontSize=12.sp,fontWeight=FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun LineupRoleRow(label:String,players:List<Player>,mode:String){
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text(label,modifier=Modifier.align(Alignment.CenterHorizontally),color=Color.White.copy(alpha=.7f),fontSize=8.sp,fontWeight=FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically){
            players.forEach{LineupPlayer(it,mode)}
        }
    }
}

@Composable private fun LineupPlayer(player:Player,mode:String){
    Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.widthIn(min=58.dp,max=84.dp)){
        if(mode!="N°")PlayerAvatar(player,42) else Surface(color=Accent,shape=RoundedCornerShape(50)){Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){Text(player.number.ifBlank{"?"},color=Navy,fontWeight=FontWeight.ExtraBold)}}
        if(mode!="Photo")Text(tr("#") +player.number.ifBlank{"–"},color=Accent,fontWeight=FontWeight.Bold,fontSize=10.sp)
        Text(player.name.substringBefore(" "),color=Color.White,fontSize=9.sp,maxLines=1)
        Text(player.position,color=Color.White.copy(alpha=.7f),fontSize=8.sp,maxLines=1)
    }
}

@Composable private fun CancellationDialog(match:MatchItem,close:()->Unit,save:(String)->Unit){
    var reason by remember(match){mutableStateOf(match.cancelReason)}
    AlertDialog(onDismissRequest=close,title={Text("Annuler la rencontre")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Match contre ${match.opponent} — ${match.date}");OutlinedTextField(reason,{reason=it},label={Text("Motif à communiquer aux supporters")},minLines=2)}},confirmButton={Button(onClick={save(reason.trim())},enabled=reason.isNotBlank()){Text("Confirmer l’annulation")}},dismissButton={TextButton(onClick=close){Text(tr("Annuler"))}})
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun MatchDialog(competitions:List<String>,initial:MatchItem?=null,close:()->Unit,save:(MatchItem)->Unit){
    val context=androidx.compose.ui.platform.LocalContext.current;var opponent by remember(initial){mutableStateOf(initial?.opponent.orEmpty())};var date by remember(initial){mutableStateOf(initial?.date.orEmpty())};var time by remember(initial){mutableStateOf(initial?.time.orEmpty())};var cancelled by remember(initial){mutableStateOf(initial?.cancelled?:false)};var cancelReason by remember(initial){mutableStateOf(initial?.cancelReason.orEmpty())};var venue by remember(initial){mutableStateOf(initial?.venue?:"Domicile")};var comp by remember(initial,competitions){mutableStateOf(initial?.competition?:competitions.firstOrNull()?: "Amical")};var calendar by remember{mutableStateOf(false)};var venueOpen by remember{mutableStateOf(false)};var compOpen by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=close,title={Text(tr(if(initial==null)"Programmer une rencontre" else "Modifier les informations du match"))},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(opponent,{opponent=it},label={Text(tr("Équipe adverse"))},singleLine=true);OutlinedButton(onClick={calendar=true},Modifier.fillMaxWidth()){Icon(Icons.Default.CalendarMonth,null);Text(if(date.isBlank())tr("Choisir la date") else date+(weekdayFromDate(date)?.let{" • "+it}?: ""))};OutlinedButton(onClick={TimePickerDialog(context,{_,h,m->time="%02d:%02d".format(h,m)},12,0,true).show()},Modifier.fillMaxWidth()){Icon(Icons.Default.Schedule,null);Text(if(time.isBlank())tr("Choisir l’heure du match") else time)};Checkbox(checked=cancelled,onCheckedChange={cancelled=it});Text(tr("Match annulé"));if(cancelled)OutlinedTextField(cancelReason,{cancelReason=it},label={Text(tr("Motif de l’annulation"))},minLines=2);Box{OutlinedButton(onClick={venueOpen=true},Modifier.fillMaxWidth()){Text(tr("Lieu : ") +venue);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(venueOpen,{venueOpen=false}){listOf("Domicile","Extérieur").forEach{DropdownMenuItem(text={Text(it)},onClick={venue=it;venueOpen=false})}}};Box{OutlinedButton(onClick={compOpen=true},Modifier.fillMaxWidth()){Text(tr("Compétition : ") +comp);Spacer(Modifier.weight(1f));Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(compOpen,{compOpen=false}){competitions.forEach{DropdownMenuItem(text={Text(tr(it))},onClick={comp=it;compOpen=false})}}}}},confirmButton={Button(onClick={if(opponent.isNotBlank()&&date.isNotBlank())save((initial?:MatchItem(opponent.trim(),date,venue,comp)).copy(opponent=opponent.trim(),date=date,venue=venue,competition=comp,time=time,weekday=weekdayFromDate(date).orEmpty(),cancelled=cancelled,cancelReason=cancelReason.trim()))},enabled=opponent.isNotBlank()&&date.isNotBlank()&&(!cancelled||cancelReason.isNotBlank())){Text(tr("Enregistrer"))}},dismissButton={TextButton(onClick=close){Text(tr("Annuler"))}})
    if(calendar){val s= rememberDatePickerState();DatePickerDialog(onDismissRequest={calendar=false},confirmButton={TextButton(onClick={s.selectedDateMillis?.let{date=SimpleDateFormat("dd/MM/yyyy",Locale.FRANCE).apply{timeZone=TimeZone.getTimeZone("UTC")}.format(Date(it))};calendar=false}){Text(tr("Valider"))}},dismissButton={TextButton(onClick={calendar=false}){Text(tr("Annuler"))}}){DatePicker(state=s,title={Text(tr("Date du match"))})}}
}

@Composable private fun ResultDialog(m:MatchItem,players:List<Player>,close:()->Unit,save:(MatchItem)->Unit){
    var a by remember{mutableStateOf(if(m.home<0)"" else m.home.toString())}
    var b by remember{mutableStateOf(if(m.away<0)"" else m.away.toString())}
    val goalCounts=remember(m){mutableStateMapOf<String,Int>().apply{putAll(parseScorerGoals(m.scorers))}}
    val cardCounts=remember(m){mutableStateMapOf<String,Pair<Int,Int>>().apply{putAll(parsePlayerCards(m.cards))}}
    val assistCounts=remember(m){mutableStateMapOf<String,Int>().apply{putAll(parsePlayerAssists(m.playerStats))}}
    val minuteCounts=remember(m){mutableStateMapOf<String,Int>().apply{putAll(parsePlayerMinutes(m.playerStats))}}
    var notes by remember{mutableStateOf(m.notes)}
    val totalGoals=goalCounts.values.sum()
    AlertDialog(onDismissRequest=close,title={Text(tr("Résultat : ") +m.opponent)},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                OutlinedTextField(a,{a=it.filter(Char::isDigit).take(2)},label={Text(tr("Buts Bazoul"))},modifier=Modifier.weight(1f))
                OutlinedTextField(b,{b=it.filter(Char::isDigit).take(2)},label={Text(tr("Buts adverse"))},modifier=Modifier.weight(1f))
            }
            Text(tr("CHOISIR LES BUTEURS"),color=Accent,fontWeight=FontWeight.Bold,fontSize=11.sp)
            Text(tr("Sélectionnez les joueurs et indiquez le nombre de buts inscrits par chacun."),color=Muted,fontSize=11.sp)
            Column(Modifier.fillMaxWidth().heightIn(max=280.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)){
                if(players.isEmpty())Text(tr("Aucun joueur dans l’effectif. Ajoutez d’abord les joueurs dans la rubrique Effectif."),color=Muted,fontSize=12.sp)
                players.forEach{p->
                    val count=goalCounts[p.name]?:0
                    Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(9.dp)).padding(horizontal=8.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically){
                        PlayerAvatar(p,36)
                        Column(Modifier.weight(1f).padding(start=8.dp)){
                            Text(p.name,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                            Text(tr("N° ") +p.number+" • "+p.position,color=Muted,fontSize=10.sp)
                        }
                        IconButton(enabled=count>0,onClick={if(count<=1)goalCounts.remove(p.name) else goalCounts[p.name]=count-1}){Icon(Icons.Default.Remove,null,tint=Accent)}
                        Text(count.toString(),color=if(count>0)Accent else Muted,fontWeight=FontWeight.Bold)
                        IconButton(onClick={goalCounts[p.name]=count+1}){Icon(Icons.Default.Add,null,tint=Accent)}
                    }
                }
            }
            Text(tr("Total des buts attribués : ") +totalGoals+(if(a.isNotBlank())" / "+a else ""),color=if(a.isNotBlank()&&totalGoals!=a.toIntOrNull())Color(0xFFFFC36B) else Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
            Text(tr("CARTONS PAR JOUEUR"),color=Accent,fontWeight=FontWeight.Bold,fontSize=11.sp)
            Column(Modifier.fillMaxWidth().heightIn(max=230.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(4.dp)){
                players.forEach{p->val counts=cardCounts[p.name]?: (0 to 0);Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(9.dp)).padding(horizontal=8.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically){PlayerAvatar(p,34);Text(p.name,Modifier.weight(1f).padding(start=7.dp),fontSize=11.sp,fontWeight=FontWeight.SemiBold);Text("J",color=Color(0xFFE7C94B),fontWeight=FontWeight.Bold);IconButton(enabled=counts.first>0,onClick={cardCounts[p.name]=(counts.first-1).coerceAtLeast(0) to counts.second}){Icon(Icons.Default.Remove,null,tint=Accent)};Text(counts.first.toString());IconButton(onClick={cardCounts[p.name]=(counts.first+1) to counts.second}){Icon(Icons.Default.Add,null,tint=Accent)};Text("R",color=Color(0xFFE07878),fontWeight=FontWeight.Bold);IconButton(enabled=counts.second>0,onClick={cardCounts[p.name]=counts.first to (counts.second-1).coerceAtLeast(0)}){Icon(Icons.Default.Remove,null,tint=Accent)};Text(counts.second.toString());IconButton(onClick={cardCounts[p.name]=counts.first to (counts.second+1)}){Icon(Icons.Default.Add,null,tint=Accent)}}}
            }
            Text("PASSES DÉCISIVES ET TEMPS DE JEU",color=Accent,fontWeight=FontWeight.Bold,fontSize=11.sp)
            Text("Renseignez les passes décisives et les minutes jouées pour chaque joueur.",color=Muted,fontSize=11.sp)
            Column(Modifier.fillMaxWidth().heightIn(max=260.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
                players.forEach{p->
                    val assists=assistCounts[p.name]?:0
                    val minutes=minuteCounts[p.name]?:0
                    Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(9.dp)).padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Text(p.name,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            Text("Passes",color=Muted,fontSize=10.sp)
                            IconButton(enabled=assists>0,onClick={if(assists<=1)assistCounts.remove(p.name) else assistCounts[p.name]=assists-1}){Icon(Icons.Default.Remove,null,tint=Accent)}
                            Text(assists.toString(),fontWeight=FontWeight.Bold)
                            IconButton(onClick={assistCounts[p.name]=assists+1}){Icon(Icons.Default.Add,null,tint=Accent)}
                            Spacer(Modifier.weight(1f))
                            Text("Minutes",color=Muted,fontSize=10.sp)
                            OutlinedTextField(minutes.toString(),{minuteCounts[p.name]=it.filter(Char::isDigit).take(3).toIntOrNull()?.coerceAtMost(130)?:0},modifier=Modifier.width(72.dp),singleLine=true,label={Text("min")})
                        }
                    }
                }
            }
            OutlinedTextField(notes,{notes=it},label={Text(tr("Remplacements et observations"))},minLines=2)
        }
    },confirmButton={Button(onClick={if(a.isNotBlank()&&b.isNotBlank())save(m.copy(home=a.toInt(),away=b.toInt(),scorers=encodeScorerGoals(goalCounts),notes=notes,cards=encodePlayerCards(cardCounts),playerStats=encodePlayerStats(players,assistCounts,minuteCounts,cardCounts)))},enabled=a.isNotBlank()&&b.isNotBlank()){Text(tr("Enregistrer"))}},dismissButton={TextButton(onClick=close){Text(tr("Annuler"))}})
}

private fun parseScorerGoals(raw:String):Map<String,Int>{
    if(raw.isBlank())return emptyMap()
    return runCatching{
        val arr=JSONArray(raw)
        buildMap{
            for(i in 0 until arr.length()){
                val o=arr.optJSONObject(i)?:continue
                val name=o.optString("name")
                val goals=o.optInt("goals",0)
                if(name.isNotBlank()&&goals>0)put(name,goals)
            }
        }
    }.getOrElse{emptyMap()}
}
private fun parsePlayerAssists(raw:String):Map<String,Int> = runCatching { val arr=JSONArray(raw); buildMap { for(i in 0 until arr.length()){val o=arr.optJSONObject(i)?:continue;val n=o.optString("name");val v=o.optInt("assists",0);if(n.isNotBlank()&&v>0)put(n,v)} } }.getOrElse{emptyMap()}
private fun parsePlayerMinutes(raw:String):Map<String,Int> = runCatching { val arr=JSONArray(raw); buildMap { for(i in 0 until arr.length()){val o=arr.optJSONObject(i)?:continue;val n=o.optString("name");val v=o.optInt("minutes",0);if(n.isNotBlank()&&v>0)put(n,v)} } }.getOrElse{emptyMap()}
private fun encodePlayerStats(players:List<Player>,assists:Map<String,Int>,minutes:Map<String,Int>,cards:Map<String,Pair<Int,Int>>):String { val arr=JSONArray(); players.forEach { p -> val a=assists[p.name]?:0; val m=minutes[p.name]?:0; val c=cards[p.name]?: (0 to 0); if(a>0||m>0||c.first>0||c.second>0) arr.put(JSONObject().put("name",p.name).put("assists",a).put("minutes",m).put("yellow",c.first).put("red",c.second)) }; return arr.toString() }
private fun parsePlayerCards(raw:String):Map<String,Pair<Int,Int>> = runCatching { val arr=JSONArray(raw); buildMap { for(i in 0 until arr.length()){val o=arr.optJSONObject(i)?:continue;val n=o.optString("name");val y=o.optInt("yellow",0);val r=o.optInt("red",0);if(n.isNotBlank()&&(y>0||r>0))put(n,y to r)} } }.getOrElse{emptyMap()}
private fun encodePlayerCards(counts:Map<String,Pair<Int,Int>>):String{val arr=JSONArray();counts.forEach{(name,v)->if(v.first>0||v.second>0)arr.put(JSONObject().put("name",name).put("yellow",v.first).put("red",v.second))};return arr.toString()}
private fun weekdayFromDate(value:String):String? = runCatching { val d=SimpleDateFormat("dd/MM/yyyy",Locale.FRANCE).apply{isLenient=false}.parse(value) ?: return null; SimpleDateFormat("EEEE",Locale.FRANCE).format(d).replaceFirstChar{if(it.isLowerCase())it.titlecase(Locale.FRANCE) else it.toString()} }.getOrNull()

private fun encodeScorerGoals(counts:Map<String,Int>):String{
    val arr=JSONArray()
    counts.filterValues{it>0}.forEach{(name,count)->arr.put(JSONObject().put("name",name).put("goals",count))}
    return arr.toString()
}
private fun scorerSummary(raw:String):String{
    val parsed=parseScorerGoals(raw)
    if(parsed.isNotEmpty())return parsed.entries.joinToString(", "){it.key+(if(it.value>1)" (${it.value})" else "")}
    return raw
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun TrainingDialog(close:()->Unit,save:(Training)->Unit){
    var date by remember{mutableStateOf("")};var theme by remember{mutableStateOf("")};var place by remember{mutableStateOf("Stade de Bazoul")};var attendance by remember{mutableStateOf("")};var calendar by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=close,title={Text(tr("Séance d'entraînement"))},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedButton(onClick={calendar=true},Modifier.fillMaxWidth()){Icon(Icons.Default.CalendarMonth,null);Text(if(date.isBlank())"Choisir la date" else date)};OutlinedTextField(theme,{theme=it},label={Text(tr("Thème de la séance"))});OutlinedTextField(place,{place=it},label={Text(tr("Lieu"))});OutlinedTextField(attendance,{attendance=it},label={Text(tr("Présents / absents"))},minLines=2)}},confirmButton={Button(onClick={if(date.isNotBlank()&&theme.isNotBlank())save(Training(date,theme,place,attendance))},enabled=date.isNotBlank()&&theme.isNotBlank()){Text(tr("Enregistrer"))}},dismissButton={TextButton(onClick=close){Text(tr("Annuler"))}})
    if(calendar){val s= rememberDatePickerState();DatePickerDialog(onDismissRequest={calendar=false},confirmButton={TextButton(onClick={s.selectedDateMillis?.let{date=SimpleDateFormat("dd/MM/yyyy",Locale.FRANCE).apply{timeZone=TimeZone.getTimeZone("UTC")}.format(Date(it))};calendar=false}){Text(tr("Valider"))}},dismissButton={TextButton(onClick={calendar=false}){Text(tr("Annuler"))}}){DatePicker(state=s,title={Text(tr("Date de l'entraînement"))})}}
}

@Composable private fun Season(season:String,team:String){
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){
                Surface(color=Accent.copy(alpha=0.16f),shape=RoundedCornerShape(13.dp)){Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Icon(Icons.Default.EmojiEvents,null,tint=Accent,modifier=Modifier.size(23.dp))}}
            }
            Column(Modifier.weight(1f).padding(start=12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
                Text(tr("SAISON SPORTIVE"),color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
                Text(season.replace("–","—"),color=PrimaryText,fontSize=21.sp,fontWeight=FontWeight.ExtraBold)
                Text(tr("Football à 11 • ") +team,color=Muted,fontSize=11.sp)
            }
            Surface(color=Accent.copy(alpha=0.15f),shape=RoundedCornerShape(30.dp)){
                Text(tr("EN COURS"),Modifier.padding(horizontal=10.dp,vertical=6.dp),color=Accent,fontSize=9.sp,fontWeight=FontWeight.Bold)
            }
        }
    }
}
@Composable private fun StatsHeading(title:String){Row(Modifier.fillMaxWidth().padding(top=5.dp,bottom=1.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.width(3.dp).height(19.dp).background(Accent,RoundedCornerShape(3.dp)));Text(title,Modifier.padding(start=9.dp),fontSize=15.sp,fontWeight=FontWeight.Bold)}}
@Composable private fun StatLine(label:String,value:String){Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(10.dp)).padding(12.dp),verticalAlignment=Alignment.CenterVertically){Text(tr(label),Modifier.weight(1f),color=PrimaryText,fontWeight=FontWeight.Medium);Text(value,color=Accent,fontWeight=FontWeight.Bold,fontSize=12.sp)}}
@Composable private fun VenueStats(label:String,games:List<MatchItem>){val w=games.count{it.home>it.away};val d=games.count{it.home==it.away};val l=games.size-w-d;val gf=games.sumOf{it.home};val ga=games.sumOf{it.away};Column(verticalArrangement=Arrangement.spacedBy(5.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(tr(label),Modifier.weight(1f),fontWeight=FontWeight.Bold);Text(games.size.toString()+" match(s)",color=Muted,fontSize=10.sp)};if(games.isEmpty())Text(tr("Aucun résultat enregistré."),color=Muted,fontSize=11.sp) else {Text(w.toString()+" victoire(s) • "+d+" nul(s) • "+l+" défaite(s)",color=Muted,fontSize=11.sp);Row(Modifier.fillMaxWidth().height(7.dp).background(Color(0xFF344457),RoundedCornerShape(20.dp))){if(w>0)Box(Modifier.weight(w.toFloat()).fillMaxHeight().background(Color(0xFF45B982)));if(d>0)Box(Modifier.weight(d.toFloat()).fillMaxHeight().background(Color(0xFFE0B65F)));if(l>0)Box(Modifier.weight(l.toFloat()).fillMaxHeight().background(Color(0xFFE07878)))};Text(tr("Buts : ") +gf+" marqués • "+ga+" encaissés • Différence : "+(if(gf-ga>0)"+" else "")+(gf-ga),color=Muted,fontSize=10.sp)}}}
@Composable private fun Metric(t:String,v:String,m:Modifier=Modifier){
    Card(m,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp)){
        Column(Modifier.padding(horizontal=12.dp,vertical=13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
            Text(tr(t).uppercase(),color=Muted,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=0.7.sp)
            Text(v,color=Accent,fontSize=25.sp,fontWeight=FontWeight.ExtraBold)
            Box(Modifier.fillMaxWidth().height(3.dp).background(Accent.copy(alpha=0.22f),RoundedCornerShape(4.dp)))
        }
    }
}
@Composable private fun PanelCard(t:String,h:String,d:String=""){
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(15.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.width(3.dp).height(43.dp).background(Accent,RoundedCornerShape(4.dp)))
            Column(Modifier.weight(1f).padding(start=12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(tr(t).uppercase(),color=Accent,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=1.1.sp)
                Text(tr(h),fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                if(d.isNotBlank())Text(tr(d),color=Muted,fontSize=11.sp,lineHeight=15.sp)
            }
        }
    }
}
