package dz.bazoul.assistantfootball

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

private const val CLOUD_URL = "https://zvcxyukgjdqcjoclhenv.supabase.co"
private const val CLOUD_KEY = "sb_publishable_BSys4B3KJdFPsVcPz5iuQA_Uaz8rpnD"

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

private data class CloudAdmin(val id: String, val email: String, val role: String)

@Composable
fun CloudAccessPanel() {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var inviteEmail by remember { mutableStateOf("") }
    var token by remember { mutableStateOf<String?>(null) }
    var role by remember { mutableStateOf("") }
    var signedEmail by remember { mutableStateOf("") }
    var admins by remember { mutableStateOf(emptyList<CloudAdmin>()) }
    var message by remember { mutableStateOf("Connectez-vous avec votre compte autorisé pour accéder à l'espace en ligne.") }
    var busy by remember { mutableStateOf(false) }
    var signupMode by remember { mutableStateOf(false) }

    fun runTask(task: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true
            message = "Veuillez patienter…"
            try { task() } catch (e: Exception) { message = e.message ?: "Une erreur est survenue." }
            finally { busy = false }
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
                if (token == null) {
                    OutlinedTextField(email, { email = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Adresse e-mail") }, singleLine = true)
                    OutlinedTextField(password, { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Mot de passe") }, singleLine = true)
                    Button(
                        enabled = !busy && email.contains("@") && password.length >= 6,
                        onClick = {
                            runTask {
                                val result = withContext(Dispatchers.IO) {
                                    if (signupMode) cloudRequest("/auth/v1/signup", "POST", JSONObject().put("email", email.trim()).put("password", password))
                                    else cloudRequest("/auth/v1/token?grant_type=password", "POST", JSONObject().put("email", email.trim()).put("password", password))
                                }
                                val access = result.optString("access_token")
                                if (signupMode || access.isBlank()) {
                                    message = "Demande envoyée. Vérifiez votre boîte e-mail pour confirmer l'adresse, puis revenez vous connecter."
                                    signupMode = false
                                } else {
                                    token = access
                                    signedEmail = result.optJSONObject("user")?.optString("email").orEmpty().ifBlank { email.trim() }
                                    val bootstrap = withContext(Dispatchers.IO) { adminCall(access, "bootstrap_owner") }
                                    val bootRole = bootstrap.optString("role")
                                    val who = if (bootRole == "owner") bootstrap else withContext(Dispatchers.IO) { adminCall(access, "whoami") }
                                    role = who.optString("role")
                                    if (role.isBlank()) {
                                        token = null
                                        message = who.optString("error", "Ce compte n'est pas autorisé.")
                                    } else {
                                        message = "Connexion réussie : ${if (role == "owner") "Propriétaire" else "Administrateur"}."
                                        if (role == "owner") {
                                            val list = withContext(Dispatchers.IO) { adminCall(access, "list_admins") }
                                            val arr = list.optJSONArray("admins") ?: JSONArray()
                                            admins = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { CloudAdmin(it.optString("user_id"), it.optString("email"), it.optString("role")) } }
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Icon(Icons.Default.Lock, null); Spacer(Modifier.width(7.dp)); Text(if (signupMode) "Créer mon compte" else "Se connecter") }
                    TextButton(onClick = { signupMode = !signupMode }) {
                        Text(if (signupMode) "J'ai déjà un compte : me connecter" else "Première connexion : créer un compte")
                    }
                } else {
                    Text(signedEmail, style = MaterialTheme.typography.titleSmall)
                    Text(if (role == "owner") "PROPRIÉTAIRE — gestion des accès et de l'équipe" else "ADMINISTRATEUR — gestion sportive et publications", color = Accent)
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
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Security, null, tint = Accent)
                            Text("La gestion des invitations et des accès est réservée au propriétaire.", color = Muted)
                        }
                    }
                    OutlinedButton(onClick = { token = null; role = ""; admins = emptyList(); password = ""; message = "Vous êtes déconnecté." }, modifier = Modifier.fillMaxWidth()) { Text("Se déconnecter") }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(message, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}