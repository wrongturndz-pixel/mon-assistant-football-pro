package dz.bazoul.assistantfootball

import android.net.Uri
import android.content.Context
import android.webkit.MimeTypeMap
import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.ui.platform.LocalContext
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.security.KeyStore
import androidx.compose.runtime.LaunchedEffect

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

private const val CLOUD_URL = "https://zvcxyukgjdqcjoclhenv.supabase.co"
private const val CLOUD_KEY = "sb_publishable_BSys4B3KJdFPsVcPz5iuQA_Uaz8rpnD"
private const val AUTH_REDIRECT_URL = "dz.bazoul.assistantfootball://auth-callback"

private const val CLOUD_SESSION_PREFS = "football_cloud_session"
private const val CLOUD_SESSION_KEY = "refresh_token_enc"
private const val CLOUD_KEY_ALIAS = "football_cloud_refresh_v1"

private fun cloudKeystoreKey(): SecretKey {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (store.getKey(CLOUD_KEY_ALIAS, null) as? SecretKey)?.let { return it }
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    generator.init(KeyGenParameterSpec.Builder(CLOUD_KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
    return generator.generateKey()
}

private fun saveCloudRefreshToken(context: Context, refreshToken: String) {
    if (refreshToken.isBlank()) return
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, cloudKeystoreKey())
    val encrypted = cipher.doFinal(refreshToken.toByteArray(Charsets.UTF_8))
    val payload = cipher.iv + encrypted
    context.getSharedPreferences(CLOUD_SESSION_PREFS, Context.MODE_PRIVATE).edit().putString(CLOUD_SESSION_KEY, Base64.encodeToString(payload, Base64.NO_WRAP)).apply()
}

private fun readCloudRefreshToken(context: Context): String? = runCatching {
    val encoded = context.getSharedPreferences(CLOUD_SESSION_PREFS, Context.MODE_PRIVATE).getString(CLOUD_SESSION_KEY, null) ?: return null
    val payload = Base64.decode(encoded, Base64.NO_WRAP)
    require(payload.size > 12)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, cloudKeystoreKey(), GCMParameterSpec(128, payload.copyOfRange(0, 12)))
    String(cipher.doFinal(payload.copyOfRange(12, payload.size)), Charsets.UTF_8)
}.getOrNull()

private fun clearCloudRefreshToken(context: Context) {
    context.getSharedPreferences(CLOUD_SESSION_PREFS, Context.MODE_PRIVATE).edit().remove(CLOUD_SESSION_KEY).apply()
}
private fun cloudRequest(path: String, method: String, body: JSONObject?, token: String? = null): JSONObject {
    val connection = (URL("$CLOUD_URL$path").openConnection() as HttpURLConnection)
    connection.requestMethod = method
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("apikey", CLOUD_KEY)
    connection.setRequestProperty("Content-Type", "application/json")
    if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
    if (body != null) {
        connection.doOutput = true
        connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
    }
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    connection.disconnect()
    val result = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
    if (code !in 200..299) {
        val message = result.optString("msg").ifBlank {
            result.optString("message").ifBlank {
                result.optString("error_description").ifBlank { result.optString("error", "Erreur réseau ($code).") }
            }
        }
        throw IllegalStateException(message)
    }
    return result
}

private fun adminCall(token: String, action: String, extra: JSONObject = JSONObject()): JSONObject {
    extra.put("action", action)
    return cloudRequest("/functions/v1/admin-control", "POST", extra, token)
}

private fun cloudSaveWorkspace(token: String, userId: String, backup: String) {
    val connection = (URL("$CLOUD_URL/rest/v1/team_records?on_conflict=record_type,local_id").openConnection() as HttpURLConnection)
    connection.requestMethod = "POST"
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("apikey", CLOUD_KEY)
    connection.setRequestProperty("Authorization", "Bearer $token")
    connection.setRequestProperty("Content-Type", "application/json")
    connection.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
    connection.doOutput = true
    val body = JSONObject().put("record_type", "setting").put("local_id", "workspace-backup")
        .put("payload", JSONObject(backup)).put("updated_by", userId)
    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    connection.disconnect()
    if (code !in 200..299) throw IllegalStateException(runCatching { JSONObject(raw).optString("message") }.getOrNull().orEmpty().ifBlank { "Échec de la sauvegarde cloud ($code)." })
}

private fun cloudLoadWorkspace(token: String): String? {
    val connection = (URL("$CLOUD_URL/rest/v1/team_records?select=payload,updated_at&record_type=eq.setting&local_id=eq.workspace-backup&limit=1").openConnection() as HttpURLConnection)
    connection.requestMethod = "GET"
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("apikey", CLOUD_KEY)
    connection.setRequestProperty("Authorization", "Bearer $token")
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    connection.disconnect()
    if (code !in 200..299) throw IllegalStateException("Impossible de lire la sauvegarde cloud ($code).")
    val rows = JSONArray(raw)
    return if (rows.length() == 0) null else rows.optJSONObject(0)?.optJSONObject("payload")?.toString()
}

// Publie également les statistiques individuelles structurées de chaque rencontre.
private fun cloudPublishMatches(token: String, backup: String): Int {
    val matches = JSONObject(backup).optJSONArray("matches") ?: JSONArray()
    val posts = JSONArray()
    for (i in 0 until matches.length()) {
        val match = matches.optJSONObject(i) ?: continue
        val opponent = match.optString("opponent").trim()
        val dateText = match.optString("date").trim()
        if (opponent.isBlank() || dateText.isBlank()) continue
        val parsedDate = listOf("dd/MM/yyyy", "yyyy-MM-dd").firstNotNullOfOrNull { pattern ->
            runCatching { SimpleDateFormat(pattern, Locale.FRANCE).apply { isLenient = false }.parse(dateText) }.getOrNull()
        } ?: throw IllegalStateException("Date invalide pour le match contre $opponent : $dateText")
        val isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsedDate)
        val venueText = match.optString("venue")
        val venue = if (venueText.contains("extérieur", true) || venueText.contains("exterieur", true)) "Extérieur" else "Domicile"
        val home = match.optInt("home", -1)
        val away = match.optInt("away", -1)
        posts.put(JSONObject()
            .put("local_id", "match_" + java.security.MessageDigest.getInstance("SHA-256").digest((opponent.lowercase(Locale.ROOT) + "|" + isoDate + "|" + venue).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) })
            .put("opponent", opponent)
            .put("match_date", isoDate)
            .put("venue", venue)
            .put("competition", match.optString("competition", "Amical"))
            .put("home_goals", if (home >= 0) home else JSONObject.NULL)
            .put("away_goals", if (away >= 0) away else JSONObject.NULL)
            .put("scorers", runCatching { JSONArray(match.optString("scorers", "[]")) }.getOrElse { JSONArray() })
            .put("player_stats", runCatching { JSONArray(match.optString("playerStats", "[]")) }.getOrElse { JSONArray() })
            .put("match_time", match.optString("time", ""))
            .put("match_weekday", match.optString("weekday", ""))
            .put("is_cancelled", match.optBoolean("cancelled", false))
            .put("cancellation_reason", match.optString("cancelReason", ""))
            .put("is_published", true))
    }
    // Désactive d'abord les anciennes lignes : les suppressions et changements d'identité
    // ne restent ainsi jamais visibles dans BOUFARA FOOT.
    val retire = (URL("$CLOUD_URL/rest/v1/public_match_posts?is_published=eq.true").openConnection() as HttpURLConnection)
    retire.requestMethod = "PATCH"
    retire.connectTimeout = 15000
    retire.readTimeout = 20000
    retire.setRequestProperty("apikey", CLOUD_KEY)
    retire.setRequestProperty("Authorization", "Bearer $token")
    retire.setRequestProperty("Content-Type", "application/json")
    retire.doOutput = true
    retire.outputStream.use { it.write(JSONObject().put("is_published", false).toString().toByteArray(Charsets.UTF_8)) }
    val retireCode = retire.responseCode
    val retireRaw = (if (retireCode in 200..299) retire.inputStream else retire.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
    retire.disconnect()
    if (retireCode !in 200..299) throw IllegalStateException("Mise à jour du calendrier public impossible ($retireCode) : $retireRaw")
    if (posts.length() == 0) return 0
    val connection = (URL("$CLOUD_URL/rest/v1/public_match_posts?on_conflict=local_id").openConnection() as HttpURLConnection)
    connection.requestMethod = "POST"
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("apikey", CLOUD_KEY)
    connection.setRequestProperty("Authorization", "Bearer $token")
    connection.setRequestProperty("Content-Type", "application/json")
    connection.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
    connection.doOutput = true
    connection.outputStream.use { it.write(posts.toString().toByteArray(Charsets.UTF_8)) }
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    connection.disconnect()
    if (code !in 200..299) throw IllegalStateException(runCatching { JSONObject(raw).optString("message") }.getOrNull().orEmpty().ifBlank { "Publication des matchs impossible ($code)." })
    return posts.length()
}


private fun uploadPublicPlayerPhoto(context: Context, token: String, photoUri: String, objectName: String): String? {
    if (photoUri.isBlank()) return null
    val cache = context.getSharedPreferences("football_public_photo_cache", Context.MODE_PRIVATE)
    val cacheKey = java.security.MessageDigest.getInstance("SHA-256").digest(objectName.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    val cachedSource = cache.getString("source_$cacheKey", null)
    val cachedUrl = cache.getString("url_$cacheKey", null)
    if (cachedSource == photoUri && !cachedUrl.isNullOrBlank()) return cachedUrl
    val uri = Uri.parse(photoUri)
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalStateException("Impossible de lire la photo du joueur.")
    if (bytes.isEmpty()) return null
    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
    val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"
    val objectPath = "$objectName.$ext"
    val encodedPath = objectPath.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
    val connection = (URL("$CLOUD_URL/storage/v1/object/public-player-photos/$encodedPath").openConnection() as HttpURLConnection)
    connection.requestMethod = "POST"
    connection.connectTimeout = 20000
    connection.readTimeout = 30000
    connection.doOutput = true
    connection.setRequestProperty("apikey", CLOUD_KEY)
    connection.setRequestProperty("Authorization", "Bearer $token")
    connection.setRequestProperty("Content-Type", mime)
    connection.setRequestProperty("x-upsert", "true")
    connection.outputStream.use { it.write(bytes) }
    val code = connection.responseCode
    val raw = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
    connection.disconnect()
    if (code !in 200..299) throw IllegalStateException("Envoi de la photo impossible ($code) : $raw")
    val publicUrl = "$CLOUD_URL/storage/v1/object/public/public-player-photos/$encodedPath"
    cache.edit().putString("source_$cacheKey", photoUri).putString("url_$cacheKey", publicUrl).apply()
    return publicUrl
}

private fun cloudPublishPlayers(token: String, backup: String, context: Context, showPhoto: Boolean, showCategory: Boolean, showPosition: Boolean, showNumber: Boolean): Int {
    val players = JSONObject(backup).optJSONArray("players") ?: JSONArray()
    val posts = JSONArray()
    for (i in 0 until players.length()) {
        val player = players.optJSONObject(i) ?: continue
        val name = player.optString("name").trim()
        if (name.isBlank()) continue
        val category = player.optString("category").trim()
        val position = player.optString("position").trim()
        val number = player.optString("number").trim()
        val localId = java.security.MessageDigest.getInstance("SHA-256").digest(name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        val photoUrl = if (showPhoto) uploadPublicPlayerPhoto(context, token, player.optString("photoUri"), "players/$localId") else null
        posts.put(JSONObject().put("local_id", "player_" + localId).put("name", name)
            .put("category", if (showCategory) category else "")
            .put("position", if (showPosition) position else "")
            .put("number", if (showNumber) number else "")
            .put("sort_order", i)
            .put("photo_url", photoUrl ?: JSONObject.NULL).put("is_published", true))
    }
    // Retire les anciennes lignes publiées avant la synchronisation complète.
    val retire = (URL("$CLOUD_URL/rest/v1/public_players?is_published=eq.true").openConnection() as HttpURLConnection)
    retire.requestMethod = "PATCH"
    retire.connectTimeout = 15000
    retire.readTimeout = 20000
    retire.setRequestProperty("apikey", CLOUD_KEY)
    retire.setRequestProperty("Authorization", "Bearer $token")
    retire.setRequestProperty("Content-Type", "application/json")
    retire.doOutput = true
    retire.outputStream.use { it.write(JSONObject().put("is_published", false).toString().toByteArray(Charsets.UTF_8)) }
    val retireCode = retire.responseCode
    val retireRaw = (if (retireCode in 200..299) retire.inputStream else retire.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
    retire.disconnect()
    if (retireCode !in 200..299) throw IllegalStateException("Nettoyage de l’effectif public impossible ($retireCode) : $retireRaw")
    if (posts.length() == 0) return 0
    val connection = (URL("$CLOUD_URL/rest/v1/public_players?on_conflict=local_id").openConnection() as HttpURLConnection)
    connection.requestMethod = "POST"
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("apikey", CLOUD_KEY)
    connection.setRequestProperty("Authorization", "Bearer $token")
    connection.setRequestProperty("Content-Type", "application/json")
    connection.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
    connection.doOutput = true
    connection.outputStream.use { it.write(posts.toString().toByteArray(Charsets.UTF_8)) }
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    connection.disconnect()
    if (code !in 200..299) throw IllegalStateException(runCatching { JSONObject(raw).optString("message") }.getOrNull().orEmpty().ifBlank { "Publication de l’effectif impossible ($code)." })
    return posts.length()
}
suspend fun autoSyncPublicPlayers(context: Context, backup: String): Int? = withContext(Dispatchers.IO) {
    val savedRefresh = readCloudRefreshToken(context) ?: return@withContext null
    val refreshed = cloudRequest("/auth/v1/token?grant_type=refresh_token", "POST", JSONObject().put("refresh_token", savedRefresh))
    val access = refreshed.optString("access_token")
    val rotated = refreshed.optString("refresh_token")
    if (access.isBlank()) throw IllegalStateException("Session administrateur expirée.")
    val bootstrap = adminCall(access, "bootstrap_owner")
    val who = if (bootstrap.optString("role") == "owner") bootstrap else adminCall(access, "whoami")
    if (who.optString("role").isBlank()) throw IllegalStateException("Compte non autorisé à publier l’effectif.")
    if (rotated.isNotBlank()) saveCloudRefreshToken(context, rotated)
    val prefs = context.getSharedPreferences("football_public_player_fields", Context.MODE_PRIVATE)
    cloudPublishPlayers(access, backup, context, prefs.getBoolean("photo", true), prefs.getBoolean("category", true), prefs.getBoolean("position", true), prefs.getBoolean("number", true))
}


suspend fun autoSyncPublicData(context: Context, backup: String): String? = withContext(Dispatchers.IO) {
    val savedRefresh = readCloudRefreshToken(context) ?: return@withContext null
    val refreshed = cloudRequest("/auth/v1/token?grant_type=refresh_token", "POST", JSONObject().put("refresh_token", savedRefresh))
    val access = refreshed.optString("access_token")
    val rotated = refreshed.optString("refresh_token")
    if (access.isBlank()) throw IllegalStateException("Session administrateur expirée.")
    val bootstrap = adminCall(access, "bootstrap_owner")
    val who = if (bootstrap.optString("role") == "owner") bootstrap else adminCall(access, "whoami")
    if (who.optString("role").isBlank()) throw IllegalStateException("Compte non autorisé à synchroniser l'équipe.")
    if (rotated.isNotBlank()) saveCloudRefreshToken(context, rotated)
    val prefs = context.getSharedPreferences("football_public_player_fields", Context.MODE_PRIVATE)
    val matches = cloudPublishMatches(access, backup)
    val players = cloudPublishPlayers(access, backup, context, prefs.getBoolean("photo", true), prefs.getBoolean("category", true), prefs.getBoolean("position", true), prefs.getBoolean("number", true))
    val callups = if (prefs.getBoolean("callups_enabled", false)) {
        cloudPublishCallups(access, backup, context, prefs.getBoolean("photo", true), prefs.getBoolean("category", true), prefs.getBoolean("position", true), prefs.getBoolean("number", true))
    } else 0
    "$matches match(s), $players joueur(s) et $callups publication(s) de convocations synchronisés."
}


private fun buildPublishedLineupSlotOrder(players: JSONArray, playerMap: Map<String, JSONObject>, starterNames: List<String>, formation: String): List<String> {
    fun role(name: String): Int {
        val position = playerMap[name]?.optString("position").orEmpty().lowercase(Locale.ROOT)
        return when {
            "gardien" in position || "goal" in position -> 0
            "défenseur" in position || "defenseur" in position || "latéral" in position || "lateral" in position || "arrière" in position || "arriere" in position -> 1
            "milieu" in position -> 2
            "ailier" in position || "attaquant" in position || "avant" in position -> 3
            else -> 4
        }
    }
    val parsed = formation.split("-").mapNotNull { it.trim().toIntOrNull() }
    val counts = if (parsed.size in 2..4 && parsed.all { it > 0 } && parsed.sum() == 10) parsed else listOf(4, 3, 3)
    val selected = starterNames.filter { playerMap.containsKey(it) }
    val goalkeeper = selected.firstOrNull { role(it) == 0 } ?: selected.firstOrNull()
    val remaining = selected.filter { it != goalkeeper }.toMutableList()
    val lineRoles = when (counts.size) { 4 -> listOf(1, 2, 2, 3); 3 -> listOf(1, 2, 3); else -> listOf(1, 3) }
    val lines = mutableListOf<String>()
    counts.forEachIndexed { index, count ->
        val preferred = remaining.filter { role(it) == lineRoles[index] }.take(count)
        preferred.forEach { remaining.remove(it) }
        val filled = (preferred + remaining.take((count - preferred.size).coerceAtLeast(0))).take(count)
        filled.forEach { remaining.remove(it) }
        lines.addAll(filled)
    }
    return (listOfNotNull(goalkeeper) + lines).take(11)
}

private fun cloudPublishCallups(token: String, backup: String, context: Context, showPhoto: Boolean, showCategory: Boolean, showPosition: Boolean, showNumber: Boolean): Int {
    val root = JSONObject(backup)
    val callups = root.optJSONObject("callups") ?: JSONObject()
    val players = root.optJSONArray("players") ?: JSONArray()
    val matches = root.optJSONArray("matches") ?: JSONArray()
    val validMatchKeys = mutableSetOf<String>()
    for (i in 0 until matches.length()) {
        val match = matches.optJSONObject(i) ?: continue
        val opponent = match.optString("opponent").trim()
        val dateText = match.optString("date").trim()
        val date = listOf("dd/MM/yyyy", "yyyy-MM-dd").firstNotNullOfOrNull { pattern ->
            runCatching { SimpleDateFormat(pattern, Locale.FRANCE).apply { isLenient = false }.parse(dateText) }.getOrNull()
        }?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it) }
        if (opponent.isNotBlank() && date != null) validMatchKeys.add(opponent.lowercase(Locale.ROOT) + "|" + date)
    }
    val lineupOrders = root.optJSONObject("lineup_orders") ?: JSONObject()
    val playerMap = buildMap<String, JSONObject> { for (i in 0 until players.length()) { val p = players.optJSONObject(i) ?: continue; val name = p.optString("name").trim(); if (name.isNotBlank()) put(name, p) } }
    val posts = JSONArray()
    val selectedPool = root.optJSONArray("global_callup_pool") ?: JSONArray()
    val globalNames = (0 until selectedPool.length()).map { selectedPool.optString(it).trim() }.filter { it.isNotBlank() }.distinct()
    // Publication distincte de la liste globale retenue. Elle ne modifie jamais
    // les convocations de match ni les emplacements sauvegardés sur le terrain.
    if (root.has("global_callup_pool")) {
        val globalPlayers = JSONArray()
        globalNames.forEachIndexed { slot, name ->
            val p = playerMap[name] ?: return@forEachIndexed
            val photoId = java.security.MessageDigest.getInstance("SHA-256").digest((name.lowercase(Locale.ROOT) + "|" + p.optString("category").lowercase(Locale.ROOT) + "|" + p.optString("number")).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
            val photoUrl = if (showPhoto) uploadPublicPlayerPhoto(context, token, p.optString("photoUri"), "players/$photoId") else null
            globalPlayers.put(JSONObject().put("name", name)
                .put("category", if (showCategory) p.optString("category") else "")
                .put("position", if (showPosition) p.optString("position") else "")
                .put("number", if (showNumber) p.optString("number") else "")
                .put("photo_url", photoUrl ?: JSONObject.NULL)
                .put("is_starter", false)
                .put("slot_order", slot))
        }
        posts.put(JSONObject().put("local_id", "global_callup_pool")
            .put("match_label", "LISTE GLOBALE")
            .put("opponent", "Joueurs retenus")
            .put("match_date", JSONObject.NULL)
            .put("formation", "")
            .put("players", globalPlayers)
            .put("is_published", true))
    }
    val keys = callups.keys()
    while (keys.hasNext()) {
        val label = keys.next()
        val selected = callups.optJSONArray(label) ?: continue
        val names = (0 until selected.length()).map { selected.optString(it).trim() }.filter { it.isNotBlank() }.distinct()
        if (players.length() == 0) continue
        val parts = label.split(" • ", limit = 2)
        val opponent = parts.firstOrNull().orEmpty().trim()
        val dateText = parts.getOrNull(1).orEmpty().trim()
        if (opponent.isBlank()) continue
        val parsedDate = listOf("dd/MM/yyyy", "yyyy-MM-dd").firstNotNullOfOrNull { pattern -> runCatching { SimpleDateFormat(pattern, Locale.FRANCE).apply { isLenient = false }.parse(dateText) }.getOrNull() }
        val isoDate = parsedDate?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it) }
        if (isoDate == null || opponent.lowercase(Locale.ROOT) + "|" + isoDate !in validMatchKeys || globalNames.isEmpty()) continue
        val savedSlots = lineupOrders.optJSONArray(label)
        val savedOrder = (0 until (savedSlots?.length() ?: 0)).map { savedSlots!!.optString(it).trim() }.filter { it.isNotBlank() && it in names }.distinct()
        // Utiliser l'ordre manuel uniquement s'il contient exactement tous les titulaires,
        // comme LineupPreview dans l'application admin. Sinon, reprendre le même calcul
        // tactique de secours afin d'éviter un décalage de joueurs entre les deux terrains.
        val orderedStarters = if (savedOrder.size == names.size) {
            savedOrder
        } else {
            buildPublishedLineupSlotOrder(players, playerMap, names, root.optString("tactic", "4-3-3"))
        }
        val slotOrderByName = orderedStarters.withIndex().associate { it.value to it.index }
        // Publier uniquement les joueurs cochés dans la liste globale.
        // Les titulaires sont ceux choisis dans Convocations ; tous les autres
        // joueurs cochés deviennent remplaçants. Aucun joueur non coché n'est envoyé.
        val publicPlayers = JSONArray()
        globalNames.forEach { name ->
            val p = playerMap[name] ?: return@forEach
            val photoId = java.security.MessageDigest.getInstance("SHA-256").digest((name.lowercase(Locale.ROOT) + "|" + p.optString("category").lowercase(Locale.ROOT) + "|" + p.optString("number")).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
            val photoUrl = if (showPhoto) uploadPublicPlayerPhoto(context, token, p.optString("photoUri"), "players/$photoId") else null
            publicPlayers.put(JSONObject().put("name", name)
                .put("category", if (showCategory) p.optString("category") else "")
                .put("position", if (showPosition) p.optString("position") else "")
                .put("number", if (showNumber) p.optString("number") else "")
                .put("photo_url", photoUrl ?: JSONObject.NULL)
                .put("is_starter", name in orderedStarters)
                .put("slot_order", slotOrderByName[name] ?: 9999))
        }
        if (publicPlayers.length() == 0) continue
        val id = java.security.MessageDigest.getInstance("SHA-256").digest(label.lowercase(Locale.ROOT).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        posts.put(JSONObject().put("local_id", "callup_" + id).put("match_label", label).put("opponent", opponent).put("match_date", isoDate ?: JSONObject.NULL).put("formation", root.optString("tactic", "4-3-3")).put("players", publicPlayers).put("is_published", true))
    }
    val patch = (URL("$CLOUD_URL/rest/v1/public_callups?is_published=eq.true").openConnection() as HttpURLConnection)
    patch.requestMethod = "PATCH"; patch.connectTimeout = 15000; patch.readTimeout = 20000
    patch.setRequestProperty("apikey", CLOUD_KEY); patch.setRequestProperty("Authorization", "Bearer $token"); patch.setRequestProperty("Content-Type", "application/json"); patch.doOutput = true
    patch.outputStream.use { it.write(JSONObject().put("is_published", false).toString().toByteArray(Charsets.UTF_8)) }
    val patchCode = patch.responseCode; val patchRaw = (if (patchCode in 200..299) patch.inputStream else patch.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty(); patch.disconnect()
    if (patchCode !in 200..299) throw IllegalStateException("Mise à jour des convocations impossible ($patchCode) : $patchRaw")
    if (posts.length() == 0) return 0
    val connection = (URL("$CLOUD_URL/rest/v1/public_callups?on_conflict=local_id").openConnection() as HttpURLConnection)
    connection.requestMethod = "POST"; connection.connectTimeout = 15000; connection.readTimeout = 20000
    connection.setRequestProperty("apikey", CLOUD_KEY); connection.setRequestProperty("Authorization", "Bearer $token"); connection.setRequestProperty("Content-Type", "application/json"); connection.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
    connection.doOutput = true; connection.outputStream.use { it.write(posts.toString().toByteArray(Charsets.UTF_8)) }
    val code = connection.responseCode; val raw = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty(); connection.disconnect()
    if (code !in 200..299) throw IllegalStateException("Publication des convocations impossible ($code) : $raw")
    return posts.length()
}


/**
 * Ajoute les fichiers photo réels à la sauvegarde cloud.
 * Les chemins privés Android ne sont jamais considérés comme des fichiers cloud.
 */
private fun cloudBackupIncludingPlayerPhotos(context: Context, backup: String): String {
    val root = JSONObject(backup)
    val players = root.optJSONArray("players") ?: JSONArray()
    for (i in 0 until players.length()) {
        val player = players.optJSONObject(i) ?: continue
        player.remove("photo_backup_base64")
        player.remove("photo_backup_extension")
        val rawUri = player.optString("photoUri").trim()
        if (rawUri.isBlank()) continue
        val bytes = runCatching {
            val uri = Uri.parse(rawUri)
            when (uri.scheme) {
                "file" -> uri.path?.let { java.io.File(it).takeIf { file -> file.isFile }?.readBytes() }
                else -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull()
        if (bytes != null && bytes.isNotEmpty()) {
            val mime = runCatching { context.contentResolver.getType(Uri.parse(rawUri)) }.getOrNull().orEmpty()
            val extension = when {
                mime.contains("png", true) -> "png"
                mime.contains("webp", true) -> "webp"
                else -> "jpg"
            }
            player.put("photo_backup_base64", Base64.encodeToString(bytes, Base64.NO_WRAP))
            player.put("photo_backup_extension", extension)
        } else {
            // Ne pas sauvegarder un ancien chemin local qui ne pointe plus vers un fichier.
            player.put("photoUri", "")
        }
    }
    root.put("players", players)
    return root.toString()
}

/**
 * Réinstalle les photos dans le stockage privé de cette installation et
 * remplace les anciens chemins Android par les nouveaux chemins locaux.
 */
private fun restorePlayerPhotosFromCloud(context: Context, backup: String): String {
    val root = JSONObject(backup)
    val players = root.optJSONArray("players") ?: JSONArray()
    val directory = java.io.File(context.filesDir, "player_photos")
    if (!directory.exists() && !directory.mkdirs()) {
        throw IllegalStateException("Impossible de créer le dossier des photos des joueurs.")
    }
    for (i in 0 until players.length()) {
        val player = players.optJSONObject(i) ?: continue
        val encoded = player.optString("photo_backup_base64")
        if (encoded.isNotBlank()) {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            if (bytes.isNotEmpty()) {
                val extension = player.optString("photo_backup_extension", "jpg")
                    .lowercase(Locale.ROOT).takeIf { it in setOf("jpg", "jpeg", "png", "webp") } ?: "jpg"
                val destination = java.io.File(directory, "player_restore_${System.currentTimeMillis()}_${i}.$extension")
                destination.outputStream().use { it.write(bytes) }
                if (!destination.isFile || destination.length() == 0L) {
                    throw IllegalStateException("La photo du joueur ${player.optString("name")} n'a pas pu être restaurée.")
                }
                player.put("photoUri", Uri.fromFile(destination).toString())
            }
        } else {
            // Compatibilité avec les anciennes sauvegardes : garder uniquement un fichier encore présent.
            val raw = player.optString("photoUri").trim()
            val existing = runCatching {
                val uri = Uri.parse(raw)
                if (uri.scheme == "file") uri.path?.let { java.io.File(it).takeIf { file -> file.isFile && file.length() > 0L } } else null
            }.getOrNull()
            if (existing == null) player.put("photoUri", "") else player.put("photoUri", Uri.fromFile(existing).toString())
        }
        player.remove("photo_backup_base64")
        player.remove("photo_backup_extension")
    }
    root.put("players", players)
    return root.toString()
}

private data class CloudAdmin(val id: String, val email: String, val role: String)
private data class CloudActivity(val actor: String, val action: String, val recordType: String, val localId: String, val detail: String, val createdAt: String)

@Composable
fun CloudAccessPanel(backupProvider: () -> String, onRestore: (String) -> Unit, authCallbackUri: String? = null, onAuthCallbackConsumed: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var inviteEmail by remember { mutableStateOf("") }
    var token by remember { mutableStateOf<String?>(null) }
    var role by remember { mutableStateOf("") }
    var signedEmail by remember { mutableStateOf("") }
    var userId by remember { mutableStateOf("") }
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    var admins by remember { mutableStateOf(emptyList<CloudAdmin>()) }
    var activities by remember { mutableStateOf(emptyList<CloudActivity>()) }
    var message by remember { mutableStateOf("Connectez-vous avec votre compte autorisé pour accéder à l'espace en ligne.") }
    var busy by remember { mutableStateOf(false) }
    var signupMode by remember { mutableStateOf(false) }
    var recoveryMode by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    val publicPrefs = remember { appContext.getSharedPreferences("football_public_player_fields", Context.MODE_PRIVATE) }
    var showPlayerPhoto by remember { mutableStateOf(publicPrefs.getBoolean("photo", true)) }
    var showPlayerCategory by remember { mutableStateOf(publicPrefs.getBoolean("category", true)) }
    var showPlayerPosition by remember { mutableStateOf(publicPrefs.getBoolean("position", true)) }
    var showPlayerNumber by remember { mutableStateOf(publicPrefs.getBoolean("number", true)) }
    var newsTitle by remember { mutableStateOf("") }
    var newsContent by remember { mutableStateOf("") }
    var newsRows by remember { mutableStateOf(emptyList<JSONObject>()) }
    var selectedNews by remember { mutableStateOf<JSONObject?>(null) }
    suspend fun refreshClubNews(access: String) {
        val c = (URL("$CLOUD_URL/rest/v1/club_news?select=id,title,content,is_published,created_at&order=created_at.desc").openConnection() as HttpURLConnection)
        c.requestMethod = "GET"; c.setRequestProperty("apikey", CLOUD_KEY); c.setRequestProperty("Authorization", "Bearer $access")
        val code = c.responseCode
        val raw = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        c.disconnect()
        if (code !in 200..299) throw IllegalStateException("Erreur actualités ($code) : $raw")
        val rows = JSONArray(raw)
        newsRows = (0 until rows.length()).mapNotNull { rows.optJSONObject(it) }
    }

    fun runTask(task: suspend () -> Unit) {
        if (busy) {
            message = "Une opération est déjà en cours. Veuillez patienter."
            return
        }
        // Mettre à jour l'interface immédiatement au clic, avant de lancer le travail réseau.
        busy = true
        message = "Démarrage de l'opération…"
        scope.launch {
            try {
                task()
            } catch (e: Exception) {
                message = e.message?.takeIf { it.isNotBlank() } ?: "Échec de l'opération. Réessayez."
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(authCallbackUri) {
        val raw = authCallbackUri
        if (!raw.isNullOrBlank()) {
            val callback = Uri.parse(raw)
            val fragmentParams = Uri.parse("https://callback.invalid/?${callback.fragment.orEmpty()}")
            val access = callback.getQueryParameter("access_token") ?: fragmentParams.getQueryParameter("access_token")
            val callbackType = callback.getQueryParameter("type") ?: fragmentParams.getQueryParameter("type")
            val errorText = callback.getQueryParameter("error_description") ?: fragmentParams.getQueryParameter("error_description")
            if (!errorText.isNullOrBlank()) {
                message = "Confirmation impossible : ${Uri.decode(errorText)}"
            } else if (!access.isNullOrBlank() && callbackType == "recovery") {
                token = access
                recoveryMode = true
                message = "Lien de récupération validé. Choisissez un nouveau mot de passe."
            } else if (!access.isNullOrBlank()) {
                runTask {
                    token = access
                    val callbackRefresh = callback.getQueryParameter("refresh_token") ?: fragmentParams.getQueryParameter("refresh_token")
                    if (!callbackRefresh.isNullOrBlank()) withContext(Dispatchers.IO) { saveCloudRefreshToken(appContext, callbackRefresh) }
                    val profile = withContext(Dispatchers.IO) { cloudRequest("/auth/v1/user", "GET", null, access) }
                    signedEmail = profile.optString("email")
                    userId = profile.optString("id")
                    val bootstrap = withContext(Dispatchers.IO) { adminCall(access, "bootstrap_owner") }
                    val bootRole = bootstrap.optString("role")
                    val who = if (bootRole == "owner") bootstrap else withContext(Dispatchers.IO) { adminCall(access, "whoami") }
                    role = who.optString("role")
                    if (role.isBlank()) {
                        token = null
                        message = who.optString("error", "Lien validé, mais ce compte n'a pas de rôle administrateur.")
                    } else {
                        if (role == "owner") {
                            val list = withContext(Dispatchers.IO) { adminCall(access, "list_admins") }
                            val arr = list.optJSONArray("admins") ?: JSONArray()
                            admins = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { CloudAdmin(it.optString("user_id"), it.optString("email"), it.optString("role")) } }
                        }
                        val backup = backupProvider()
                        val publishedCount = withContext(Dispatchers.IO) { cloudPublishMatches(access, backup) }
                        val playerCount = withContext(Dispatchers.IO) { cloudPublishPlayers(access, backup, appContext, showPlayerPhoto, showPlayerCategory, showPlayerPosition, showPlayerNumber) }
                        message = "Adresse confirmée. $publishedCount rencontre(s) et $playerCount joueur(s) publiés dans BOUFARA FOOT."
                    }
                }
            } else if (callback.getQueryParameter("code") != null) {
                message = "Le lien a été ouvert, mais le code de session n'a pas pu être récupéré. Demandez un nouveau lien."
            }
            onAuthCallbackConsumed()
        }
    }

    LaunchedEffect(Unit) {
        val savedRefresh = withContext(Dispatchers.IO) { readCloudRefreshToken(appContext) }
        if (!savedRefresh.isNullOrBlank() && token == null) {
            runTask {
                val refreshed = withContext(Dispatchers.IO) { cloudRequest("/auth/v1/token?grant_type=refresh_token", "POST", JSONObject().put("refresh_token", savedRefresh)) }
                val access = refreshed.optString("access_token")
                val rotated = refreshed.optString("refresh_token")
                if (access.isBlank()) throw IllegalStateException("La session a expiré. Reconnectez-vous.")
                val profile = withContext(Dispatchers.IO) { cloudRequest("/auth/v1/user", "GET", null, access) }
                val bootstrap = withContext(Dispatchers.IO) { adminCall(access, "bootstrap_owner") }
                val bootRole = bootstrap.optString("role")
                val who = if (bootRole == "owner") bootstrap else withContext(Dispatchers.IO) { adminCall(access, "whoami") }
                val restoredRole = who.optString("role")
                if (restoredRole.isBlank()) {
                    withContext(Dispatchers.IO) { clearCloudRefreshToken(appContext) }
                    throw IllegalStateException("Ce compte n’est plus autorisé à gérer l’équipe.")
                }
                token = access
                role = restoredRole
                signedEmail = profile.optString("email")
                userId = profile.optString("id")
                if (rotated.isNotBlank()) withContext(Dispatchers.IO) { saveCloudRefreshToken(appContext, rotated) }
                if (role == "owner") {
                    val list = withContext(Dispatchers.IO) { adminCall(access, "list_admins") }
                    val arr = list.optJSONArray("admins") ?: JSONArray()
                    admins = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { CloudAdmin(it.optString("user_id"), it.optString("email"), it.optString("role")) } }
                }
                val backup = backupProvider()
                val matchCount = withContext(Dispatchers.IO) { cloudPublishMatches(access, backup) }
                val playerCount = withContext(Dispatchers.IO) { cloudPublishPlayers(access, backup, appContext, showPlayerPhoto, showPlayerCategory, showPlayerPosition, showPlayerNumber) }
                message = "Session restaurée automatiquement. $matchCount rencontre(s) et $playerCount joueur(s) synchronisés."
            }
        }
    }
    fun refreshActivity(activeToken: String) {
        runTask {
            val result = withContext(Dispatchers.IO) { adminCall(activeToken, "list_activity") }
            val array = result.optJSONArray("activities") ?: JSONArray()
            activities = (0 until array.length()).mapNotNull { i ->
                array.optJSONObject(i)?.let { event ->
                    CloudActivity(
                        event.optString("email"),
                        event.optString("action"),
                        event.optString("record_type"),
                        event.optString("local_id"),
                        event.optJSONObject("detail")?.toString().orEmpty(),
                        event.optString("created_at")
                    )
                }
            }
            message = "Historique actualisé : ${activities.size} événement(s)."
        }
    }

    fun refreshAdmins(activeToken: String) {
        runTask {
            val result = withContext(Dispatchers.IO) { adminCall(activeToken, "list_admins") }
            val array = result.optJSONArray("admins") ?: JSONArray()
            admins = (0 until array.length()).mapNotNull { i ->
                array.optJSONObject(i)?.let { CloudAdmin(it.optString("user_id"), it.optString("email"), it.optString("role")) }
            }
            message = "Liste des administrateurs actualisée."
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Cloud, contentDescription = null, tint = Accent)
                    Text("ESPACE EN LIGNE", color = Accent, style = MaterialTheme.typography.titleMedium)
                }
                Text("Connexion sécurisée des responsables de l'équipe. Les comptes ordinaires ne disposent d'aucun accès de gestion.", color = Muted)
                if (recoveryMode) {
                    Text("NOUVEAU MOT DE PASSE", color = Accent, style = MaterialTheme.typography.titleSmall)
                    Text("Saisissez un nouveau mot de passe pour votre compte administrateur.", color = Muted)
                    OutlinedTextField(newPassword, { newPassword = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nouveau mot de passe") }, singleLine = true)
                    OutlinedTextField(confirmNewPassword, { confirmNewPassword = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Confirmer le mot de passe") }, singleLine = true)
                    Button(enabled = !busy && newPassword.length >= 8 && newPassword == confirmNewPassword, onClick = {
                        runTask {
                            withContext(Dispatchers.IO) {
                                cloudRequest("/auth/v1/user", "PUT", JSONObject().put("password", newPassword), token)
                            }
                            token = null
                            recoveryMode = false
                            password = ""
                            newPassword = ""
                            confirmNewPassword = ""
                            message = "Mot de passe modifié avec succès. Vous pouvez maintenant vous connecter."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer le nouveau mot de passe") }
                    TextButton(onClick = { token = null; recoveryMode = false; newPassword = ""; confirmNewPassword = "" }) { Text("Retour à la connexion") }
                } else if (token == null) {
                    OutlinedTextField(email, { email = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Adresse e-mail") }, singleLine = true)
                    OutlinedTextField(password, { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Mot de passe") }, singleLine = true)
                    Button(
                        enabled = !busy && email.contains("@") && password.length >= 6,
                        onClick = {
                            runTask {
                                val result = withContext(Dispatchers.IO) {
                                    if (signupMode) cloudRequest("/auth/v1/signup?redirect_to=${Uri.encode(AUTH_REDIRECT_URL)}", "POST", JSONObject().put("email", email.trim()).put("password", password))
                                    else cloudRequest("/auth/v1/token?grant_type=password", "POST", JSONObject().put("email", email.trim()).put("password", password))
                                }
                                val access = result.optString("access_token")
                                if (signupMode || access.isBlank()) {
                                    message = "Demande envoyée. Vérifiez votre boîte e-mail pour confirmer l'adresse, puis revenez vous connecter."
                                    signupMode = false
                                } else {
                                    token = access
                                    result.optString("refresh_token").takeIf { it.isNotBlank() }?.let { refresh ->
                                        withContext(Dispatchers.IO) { saveCloudRefreshToken(appContext, refresh) }
                                    }
                                    signedEmail = result.optJSONObject("user")?.optString("email").orEmpty().ifBlank { email.trim() }
                                    userId = result.optJSONObject("user")?.optString("id").orEmpty()
                                    val bootstrap = withContext(Dispatchers.IO) { adminCall(access, "bootstrap_owner") }
                                    val bootRole = bootstrap.optString("role")
                                    val who = if (bootRole == "owner") bootstrap else withContext(Dispatchers.IO) { adminCall(access, "whoami") }
                                    role = who.optString("role")
                                    if (role.isBlank()) {
                                        token = null
                                        withContext(Dispatchers.IO) { clearCloudRefreshToken(appContext) }
                                        message = who.optString("error", "Ce compte n'est pas autorisé.")
                                    } else {
                                        if (role == "owner") {
                                            val list = withContext(Dispatchers.IO) { adminCall(access, "list_admins") }
                                            val arr = list.optJSONArray("admins") ?: JSONArray()
                                            admins = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { CloudAdmin(it.optString("user_id"), it.optString("email"), it.optString("role")) } }
                                        }
                                        val backup = backupProvider()
                                        val publishedCount = withContext(Dispatchers.IO) { cloudPublishMatches(access, backup) }
                                        val playerCount = withContext(Dispatchers.IO) { cloudPublishPlayers(access, backup, appContext, showPlayerPhoto, showPlayerCategory, showPlayerPosition, showPlayerNumber) }
                                        message = "Connexion réussie : ${if (role == "owner") "Propriétaire" else "Administrateur"}. $publishedCount rencontre(s) et $playerCount joueur(s) publiés dans BOUFARA FOOT."
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Icon(Icons.Default.Lock, null); Spacer(Modifier.width(7.dp)); Text(if (signupMode) "Créer mon compte" else "Se connecter") }
                    TextButton(onClick = { signupMode = !signupMode }) {
                        Text(if (signupMode) "J'ai déjà un compte : me connecter" else "Première connexion : créer un compte")
                    }
                    if (!signupMode) {
                        TextButton(enabled = !busy && email.contains("@"), onClick = {
                            runTask {
                                withContext(Dispatchers.IO) {
                                    cloudRequest("/auth/v1/recover?redirect_to=${Uri.encode(AUTH_REDIRECT_URL)}", "POST", JSONObject().put("email", email.trim()))
                                }
                                message = "Si cette adresse correspond à un compte, un e-mail de récupération vient d'être envoyé. Consultez aussi les courriers indésirables."
                            }
                        }) { Text("Mot de passe oublié ?") }
                    }
                } else {
                    Text(signedEmail, style = MaterialTheme.typography.titleSmall)
                    Text(if (role == "owner") "PROPRIÉTAIRE — gestion des accès et de l'équipe" else "ADMINISTRATEUR — gestion sportive et publications", color = Accent)
                    Divider()
                    Text("Synchronisation de l'espace de travail", style = MaterialTheme.typography.titleSmall)
                    Text("La sauvegarde cloud contient les joueurs, les matchs, les séances et les convocations. La restauration remplace les données locales de cet appareil.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Button(enabled = !busy, onClick = {
                        runTask {
                            val backup = backupProvider()
                            val backupWithPhotos = withContext(Dispatchers.IO) { cloudBackupIncludingPlayerPhotos(appContext, backup) }
                            withContext(Dispatchers.IO) { cloudSaveWorkspace(token!!, userId, backupWithPhotos) }
                            val publishedCount = withContext(Dispatchers.IO) { cloudPublishMatches(token!!, backup) }
                            val playerCount = withContext(Dispatchers.IO) { cloudPublishPlayers(token!!, backup, appContext, showPlayerPhoto, showPlayerCategory, showPlayerPosition, showPlayerNumber) }
                            message = "Sauvegarde envoyée : $publishedCount rencontre(s) et $playerCount joueur(s) publiés dans BOUFARA FOOT."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Cloud, null); Spacer(Modifier.width(7.dp)); Text("Sauvegarder dans le cloud") }
                    OutlinedButton(enabled = !busy, onClick = {
                        runTask {
                            val cloudBackup = withContext(Dispatchers.IO) { cloudLoadWorkspace(token!!) }
                            if (cloudBackup == null) message = "Aucune sauvegarde cloud n'est encore disponible."
                            else { pendingBackup = cloudBackup; message = "Sauvegarde trouvée : confirmez avant de remplacer les données locales." }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Restaurer depuis le cloud") }
                    OutlinedButton(enabled = !busy, onClick = {
                        runTask {
                            val count = withContext(Dispatchers.IO) { cloudPublishMatches(token!!, backupProvider()) }
                            message = if (count == 0) "Aucune rencontre à publier." else "$count rencontre(s) publiées ou mises à jour dans BOUFARA FOOT."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Publier le calendrier et les résultats") }

                    Divider()
                    Text("Actualités du club", style = MaterialTheme.typography.titleSmall)
                    Text("Publiez ici les informations qui apparaîtront dans À LA UNE sur BOUFARA FOOT.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(newsTitle, { newsTitle = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Titre de l’actualité") }, singleLine = true)
                    OutlinedTextField(newsContent, { newsContent = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Contenu de l’actualité") }, minLines = 3)
                    Button(enabled = !busy && newsTitle.isNotBlank(), onClick = {
                        runTask {
                            withContext(Dispatchers.IO) { cloudRequest("/rest/v1/club_news", "POST", JSONObject().put("title", newsTitle.trim()).put("content", newsContent.trim()).put("is_published", true), token!!) }
                            newsTitle = ""; newsContent = ""
                            withContext(Dispatchers.IO) { refreshClubNews(token!!) }
                            message = "Actualité publiée dans BOUFARA FOOT."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Publier l’actualité") }
                    OutlinedButton(enabled = !busy, onClick = { runTask { withContext(Dispatchers.IO) { refreshClubNews(token!!) }; message = "Actualités actualisées." } }, modifier = Modifier.fillMaxWidth()) { Text("Actualiser la liste") }
                    newsRows.forEach { news ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(news.optString("title"), style = MaterialTheme.typography.titleSmall)
                            Text(if (news.optBoolean("is_published")) "Publiée" else "Brouillon", color = Muted, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(enabled = !busy, onClick = { selectedNews = news }) {
                                    Text("Afficher")
                                }
                                TextButton(enabled = !busy, onClick = { runTask {
                                    val publish = !news.optBoolean("is_published")
                                    withContext(Dispatchers.IO) { cloudRequest("/rest/v1/club_news?id=eq." + news.optString("id"), "PATCH", JSONObject().put("is_published", publish), token!!) }
                                    withContext(Dispatchers.IO) { refreshClubNews(token!!) }
                                    message = if (publish) "Actualité publiée." else "Actualité dépubliée."
                                } }) { Text(if (news.optBoolean("is_published")) "Dépublier" else "Publier") }
                                TextButton(enabled = !busy, onClick = { runTask {
                                    withContext(Dispatchers.IO) { cloudRequest("/rest/v1/club_news?id=eq." + news.optString("id"), "DELETE", null, token!!) }
                                    withContext(Dispatchers.IO) { refreshClubNews(token!!) }
                                    message = "Actualité supprimée."
                                } }) { Icon(Icons.Default.Delete, null); Text("Supprimer") }
                            }
                        }
                        Divider()
                    }
                    Text("Publication de l'effectif et des joueurs convoqués", style = MaterialTheme.typography.titleSmall)
                    Text("Gérez ici les deux publications destinées à BOUFARA FOOT.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(enabled = !busy, onClick = {
                        runTask {
                            val backup = backupProvider()
                            val count = withContext(Dispatchers.IO) { cloudPublishPlayers(token!!, backup, appContext, showPlayerPhoto, showPlayerCategory, showPlayerPosition, showPlayerNumber) }
                            message = if (count == 0) "Aucun joueur dans l’effectif local à publier." else "$count joueur(s) publié(s) dans BOUFARA FOOT."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Publier l'effectif dans BOUFARA FOOT") }
                    OutlinedButton(enabled = !busy, onClick = {
                        runTask {
                            val count = withContext(Dispatchers.IO) { cloudPublishCallups(token!!, backupProvider(), appContext, showPlayerPhoto, showPlayerCategory, showPlayerPosition, showPlayerNumber) }
                            publicPrefs.edit().putBoolean("callups_enabled", true).apply()
                            message = if (count == 0) "Aucune convocation à publier. Vérifiez d’abord la rubrique Convocations." else "$count publication(s) actualisée(s) dans BOUFARA FOOT. Les prochaines modifications seront synchronisées automatiquement."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Publier la liste globale et les convocations") }
                    Divider()
                    Text("Informations affichées sur les fiches des joueurs", style = MaterialTheme.typography.titleSmall)
                    Text("Cochez les informations à afficher pour l'effectif et les joueurs convoqués.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    listOf(
                        Triple("Photo du joueur", showPlayerPhoto, "photo"),
                        Triple("Catégorie (Séniors / Vétérans)", showPlayerCategory, "category"),
                        Triple("Poste", showPlayerPosition, "position"),
                        Triple("Numéro", showPlayerNumber, "number")
                    ).forEach { (label, checked, key) ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { value ->
                                when (key) {
                                    "photo" -> showPlayerPhoto = value
                                    "category" -> showPlayerCategory = value
                                    "position" -> showPlayerPosition = value
                                    "number" -> showPlayerNumber = value
                                }
                                publicPrefs.edit().putBoolean(key, value).apply()
                            })
                            Text(label, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Text("Le nom et prénom restent toujours visibles. Les choix s'appliquent aux deux rubriques lors de leur prochaine publication.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(enabled = !busy, onClick = {
                        runTask {
                            val backup = backupProvider()
                            val matchCount = withContext(Dispatchers.IO) { cloudPublishMatches(token!!, backup) }
                            val playerCount = withContext(Dispatchers.IO) { cloudPublishPlayers(token!!, backup, appContext, showPlayerPhoto, showPlayerCategory, showPlayerPosition, showPlayerNumber) }
                            message = "Statistiques actualisées : $matchCount rencontre(s) et $playerCount joueur(s). Les données sont prêtes dans BOUFARA FOOT."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Publier / actualiser les statistiques") }
                    Text(if (publicPrefs.getBoolean("callups_enabled", false)) "Publication des convocations activée : les prochaines modifications seront synchronisées automatiquement." else "Les convocations restent privées jusqu’à votre première publication volontaire. Après cette activation, leurs modifications seront synchronisées automatiquement.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    if (role == "owner") {
                        Divider()
                        Text("Inviter un administrateur", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(inviteEmail, { inviteEmail = it }, modifier = Modifier.fillMaxWidth(), label = { Text("E-mail de votre ami") }, singleLine = true)
                        Button(
                            enabled = !busy && inviteEmail.contains("@"),
                            onClick = {
                                runTask {
                                    val result = withContext(Dispatchers.IO) { adminCall(token!!, "invite_admin", JSONObject().put("email", inviteEmail.trim())) }
                                    message = result.optString("message", "Invitation traitée.")
                                    inviteEmail = ""
                                    val list = withContext(Dispatchers.IO) { adminCall(token!!, "list_admins") }
                                    val arr = list.optJSONArray("admins") ?: JSONArray()
                                    admins = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { CloudAdmin(it.optString("user_id"), it.optString("email"), it.optString("role")) } }
                                }
                            }, modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(7.dp)); Text("Envoyer l'invitation") }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Comptes administrateurs", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { refreshAdmins(token!!) }, enabled = !busy) { Icon(Icons.Default.Refresh, null) }
                        }
                        admins.forEach { admin ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(admin.email)
                                    Text(if (admin.role == "owner") "Propriétaire" else "Administrateur", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                if (admin.role == "admin") {
                                    TextButton(enabled = !busy, onClick = {
                                        runTask {
                                            withContext(Dispatchers.IO) { adminCall(token!!, "revoke_admin", JSONObject().put("user_id", admin.id)) }
                                            admins = admins.filterNot { it.id == admin.id }
                                            message = "Accès retiré pour ${admin.email}."
                                        }
                                    }) { Icon(Icons.Default.Delete, null); Text("Retirer") }
                                }
                            }
                        }
                        OutlinedButton(enabled = !busy, onClick = { refreshActivity(token!!) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Security, null); Spacer(Modifier.width(7.dp)); Text("Consulter l'historique des activités")
                        }
                        activities.forEach { event ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val actionLabel = when (event.action) {
                                    "insert" -> "Création"
                                    "update" -> "Modification"
                                    "delete" -> "Suppression"
                                    "invite" -> "Invitation d'un administrateur"
                                    "revoke" -> "Retrait d'un administrateur"
                                    else -> event.action
                                }
                                Text(actionLabel, style = MaterialTheme.typography.bodyMedium)
                                val target = when (event.action) {
                                    "invite" -> runCatching { JSONObject(event.detail).optString("email") }.getOrDefault("")
                                    "revoke" -> "Compte : " + runCatching { JSONObject(event.detail).optString("user_id") }.getOrDefault("")
                                    else -> listOf(event.recordType, event.localId).filter { it.isNotBlank() }.joinToString(" • ")
                                }
                                if (target.isNotBlank()) Text(target, color = Muted, style = MaterialTheme.typography.bodySmall)
                                Text("${event.actor} • ${event.createdAt.replace("T", " ").take(16)}", color = Muted, style = MaterialTheme.typography.labelSmall)
                            }
                            Divider()
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Security, null, tint = Accent)
                            Text("La gestion des invitations et des accès est réservée au propriétaire.", color = Muted)
                        }
                    }
                    OutlinedButton(onClick = { token = null; role = ""; admins = emptyList(); password = ""; clearCloudRefreshToken(appContext); message = "Vous êtes déconnecté." }, modifier = Modifier.fillMaxWidth()) { Text("Se déconnecter") }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(message, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    selectedNews?.let { news ->
        AlertDialog(
            onDismissRequest = { selectedNews = null },
            title = { Text(news.optString("title", "Actualité du club")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (news.optBoolean("is_published")) "Statut : publiée" else "Statut : brouillon", color = Muted, style = MaterialTheme.typography.labelMedium)
                    Text(news.optString("content").ifBlank { "Aucun contenu renseigné." })
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedNews = null }) { Text("Fermer") }
            }
        )
    }
    if (pendingBackup != null) {
        AlertDialog(
            onDismissRequest = { pendingBackup = null },
            title = { Text("Confirmer la restauration") },
            text = { Text("Cette opération remplacera les données locales de cet appareil par la sauvegarde cloud. Continuer ?") },
            confirmButton = { Button(enabled = !busy, onClick = {
                val cloudBackup = pendingBackup ?: return@Button
                runTask {
                    val restoredBackup = withContext(Dispatchers.IO) { restorePlayerPhotosFromCloud(appContext, cloudBackup) }
                    onRestore(restoredBackup)
                    pendingBackup = null
                    message = "Données et photos restaurées depuis le cloud."
                }
            }) { Text("Restaurer") } },
            dismissButton = { TextButton(onClick = { pendingBackup = null }) { Text("Annuler") } }
        )
    }
}