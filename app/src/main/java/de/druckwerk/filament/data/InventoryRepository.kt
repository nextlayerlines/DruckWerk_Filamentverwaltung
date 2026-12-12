package de.druckwerk.filament.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

interface InventoryRepository {
    suspend fun list(): List<Spool>
    suspend fun version(): String?
    suspend fun update(id: String, fields: Map<String, String>)
    suspend fun create(id: String, fields: Map<String, String>): String
    suspend fun delete(id: String)
    suspend fun prepare(): PrepareResult
    suspend fun viewConfig(): ViewConfig
    suspend fun setViewConfig(hidden: List<String>): ViewConfig
}

/**
 * Die einzige Stelle, die das Apps-Script-Backend kennt.
 * Ein späterer Wechsel auf OAuth/Sheets-API betrifft nur diese Klasse.
 */
class RemoteInventoryRepository(
    private val settings: SettingsStore,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(40, TimeUnit.SECONDS)
        .build(),
    /**
     * Optionale Zugangsdaten, um eine andere als die aktive Tabelle
     * anzusprechen (z. B. Verbindungstest oder CSV-Export).
     */
    private val credentials: (() -> Pair<String, String>)? = null,
) : InventoryRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        // Leere Sheet-Zellen können als null ankommen. Für String-Felder
        // soll dann der Default (leerer String) verwendet werden.
        coerceInputValues = true
    }

    private suspend fun rpc(request: RpcRequest): RpcResponse = withContext(Dispatchers.IO) {
        val override = credentials?.invoke()
        val endpoint = (override?.first ?: settings.endpoint).trim()
        val secret = (override?.second ?: settings.secret).trim()
        if (endpoint.isBlank() || secret.isBlank()) {
            error("Noch nicht verbunden. Bitte Endpoint und Secret in den Einstellungen eintragen.")
        }

        val payload = json.encodeToString(RpcRequest.serializer(), request.copy(secret = secret))
        val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
        val httpRequest = Request.Builder()
            .url(endpoint)
            .post(body)
            .build()

        try {
            client.newCall(httpRequest).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error(
                        "Server antwortet mit HTTP ${response.code}. " +
                            "Prüfe, ob die URL auf /exec endet und der Zugriff auf \"Jeder\" steht.",
                    )
                }
                val parsed = try {
                    json.decodeFromString(RpcResponse.serializer(), text)
                } catch (_: Exception) {
                    error(
                        "Die Antwort ist kein gültiges JSON. " +
                            "Prüfe Deployment, Secret und ob die Web-App als \"Jeder\" freigegeben ist.",
                    )
                }
                if (!parsed.ok) error(friendlyServerError(parsed.error))
                parsed
            }
        } catch (e: IllegalArgumentException) {
            error("Die Endpoint-URL ist ungültig. Sie muss mit https:// beginnen und auf /exec enden.")
        }
    }

    override suspend fun list(): List<Spool> =
        rpc(RpcRequest(secret = "", action = "list")).spools

    override suspend fun version(): String? =
        rpc(RpcRequest(secret = "", action = "version")).version

    override suspend fun update(id: String, fields: Map<String, String>) {
        rpc(RpcRequest(secret = "", action = "update", id = id, fields = fields))
    }

    override suspend fun create(id: String, fields: Map<String, String>): String =
        rpc(RpcRequest(secret = "", action = "create", id = id, fields = fields)).id
            ?: error("Der Server hat keine Spool-ID zurückgegeben.")

    override suspend fun delete(id: String) {
        rpc(RpcRequest(secret = "", action = "delete", id = id))
    }

    override suspend fun prepare(): PrepareResult {
        val response = rpc(RpcRequest(secret = "", action = "prepare"))
        return PrepareResult(
            prepared = response.prepared == true,
            sheet = response.sheet.orEmpty(),
            migrated = response.migrated == true,
            viewCreated = response.viewCreated == true,
            viewAdopted = response.viewAdopted == true,
            version = response.version,
        )
    }

    override suspend fun viewConfig(): ViewConfig {
        val response = rpc(RpcRequest(secret = "", action = "viewConfig"))
        return ViewConfig(
            columns = response.columns,
            viewReady = response.viewReady == true,
            version = response.version,
        )
    }

    override suspend fun setViewConfig(hidden: List<String>): ViewConfig {
        val response = rpc(
            RpcRequest(secret = "", action = "setViewConfig", hidden = hidden),
        )
        return ViewConfig(
            columns = response.columns,
            viewReady = response.viewReady == true,
            version = response.version,
        )
    }

    private fun friendlyServerError(error: String?): String = when (error) {
        "unauthorized" -> "Secret stimmt nicht (unauthorized). Bitte in den Einstellungen prüfen."
        "busy" -> "Die Tabelle ist gerade belegt. Bitte kurz warten und erneut versuchen."
        "not found" -> "Diese Spool-ID wurde in der Tabelle nicht gefunden."
        "id already exists" -> "Diese Spool-ID existiert bereits."
        "id required" -> "Bitte eine Spool-ID angeben."
        "invalid id" -> "Ungültige Spool-ID. Erlaubt sind Buchstaben, Zahlen, - und _."
        "header not found" -> "Im Sheet fehlt die Kopfzeile \"Spool ID #\". Bitte in den Einstellungen „Tabelle vorbereiten“ ausführen – dafür muss das Apps-Script aktuell bereitgestellt sein."
        "secret not configured" -> "Im Apps-Script ist noch kein Secret eingetragen."
        "sheet not empty" -> "Das Blatt ist nicht leer. Bitte ein leeres Blatt verwenden oder die Kopfzeile manuell setzen."
        "view not found" -> "Die Leseansicht VIEW fehlt. Bitte in den Einstellungen „Tabelle vorbereiten“ ausführen."
        "view not ready" -> "Die Leseansicht VIEW ist noch nicht eingerichtet. Bitte zuerst „Tabelle vorbereiten“ ausführen."
        "at least one column must stay visible" -> "Mindestens eine Spalte muss sichtbar bleiben."
        else -> if (error?.startsWith("unknown action:") == true) {
            "Das Apps-Script ist älter als die App. Bitte den Code aus " +
                "apps-script/Code.gs einfügen und als neue Web-App-Version bereitstellen."
        } else {
            error ?: "Unbekannter Serverfehler."
        }
    }
}

fun Throwable.friendlyMessage(): String = when (this) {
    is UnknownHostException -> "Keine Internetverbindung."
    is SocketTimeoutException -> "Der Server antwortet nicht (Timeout)."
    is SSLException -> "Sichere Verbindung fehlgeschlagen."
    is IOException -> message ?: "Netzwerkfehler."
    else -> message ?: "Unbekannter Fehler."
}
