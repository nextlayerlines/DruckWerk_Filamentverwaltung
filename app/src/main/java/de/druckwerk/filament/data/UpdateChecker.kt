package de.druckwerk.filament.data

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

/** Ein Download einer GitHub-Release (z. B. die APK). */
@Serializable
data class GitHubAsset(
    val name: String = "",
    val browser_download_url: String = "",
)

/** Ausschnitt der Antwort von `releases/latest`; unbekannte Felder werden ignoriert. */
@Serializable
data class GitHubRelease(
    val tag_name: String = "",
    val name: String = "",
    val html_url: String = "",
    val body: String = "",
    val published_at: String = "",
    val assets: List<GitHubAsset> = emptyList(),
)

/** Ergebnis einer Update-Prüfung gegen die GitHub-Releases. */
sealed interface UpdateCheckResult {
    /** Eine neuere Version als die installierte ist verfügbar. */
    data class UpdateAvailable(
        val latestVersion: String,
        val currentVersion: String,
        val releaseUrl: String,
        val apkUrl: String?,
        val notes: String,
        val publishedAt: String,
    ) : UpdateCheckResult

    /** Die installierte Version ist aktuell. */
    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
    ) : UpdateCheckResult

    /** Die Prüfung war nicht möglich (Netz, Rate-Limit, ungültige Antwort). */
    data class Failed(val message: String) : UpdateCheckResult
}

/**
 * Prüft die öffentliche GitHub-Release-Seite auf eine neuere Version.
 *
 * Es wird bewusst nur `releases/latest` gelesen: Entwürfe und Vorabversionen
 * sind dort nicht enthalten. Ohne Token erlaubt GitHub 60 Anfragen pro Stunde
 * und IP; deshalb prüft die App automatisch höchstens einmal pro Tag.
 */
class UpdateChecker(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
    private val endpoint: String = LATEST_RELEASE_URL,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Fragt die neueste Release ab und vergleicht sie mit [currentVersion]
     * (z. B. `1.4.2`). Blockiert nicht den Hauptthread.
     */
    suspend fun check(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "DruckWerk-Filamentverwaltung")
                .build()
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@use UpdateCheckResult.Failed(httpMessage(response.code))
                }
                val release = runCatching { json.decodeFromString<GitHubRelease>(text) }
                    .getOrElse {
                        return@use UpdateCheckResult.Failed(
                            "Die Release-Antwort konnte nicht gelesen werden.",
                        )
                    }
                val latest = release.tag_name.ifBlank { release.name }
                if (latest.isBlank()) {
                    return@use UpdateCheckResult.Failed(
                        "Die Release-Antwort enthält keine Versionsnummer.",
                    )
                }
                val latestVersion = cleanVersion(latest)
                if (isNewerVersion(latest, currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(
                        latestVersion = latestVersion,
                        currentVersion = currentVersion,
                        releaseUrl = release.html_url.ifBlank { RELEASES_PAGE_URL },
                        apkUrl = release.assets
                            .firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                            ?.browser_download_url
                            ?.takeIf { it.isNotBlank() },
                        notes = release.body.trim(),
                        publishedAt = release.published_at,
                    )
                } else {
                    UpdateCheckResult.UpToDate(
                        currentVersion = currentVersion,
                        latestVersion = latestVersion,
                    )
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Failed(e.friendlyMessage())
        }
    }

    private fun httpMessage(code: Int): String = when (code) {
        403, 429 -> "GitHub begrenzt gerade die Anfragen. Bitte später erneut versuchen."
        404 -> "Kein Release gefunden. Ist das GitHub-Repository öffentlich " +
            "und wurde ein Release veröffentlicht?"
        else -> "GitHub antwortet mit HTTP $code."
    }

    companion object {
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/nextlayerlines/DruckWerk_Filamentverwaltung/releases/latest"
        const val RELEASES_PAGE_URL =
            "https://github.com/nextlayerlines/DruckWerk_Filamentverwaltung/releases/latest"
    }
}

/** Abstand zwischen zwei automatischen Prüfungen: ein Tag. */
const val AUTO_UPDATE_CHECK_INTERVAL_MILLIS = 24L * 60 * 60 * 1000

/**
 * Wahr, wenn die automatische Prüfung fällig ist. [enabled] ist der
 * Benutzerschalter; die manuelle Prüfung ist davon unabhängig.
 */
fun shouldAutoCheck(
    enabled: Boolean,
    lastCheckMillis: Long,
    nowMillis: Long,
): Boolean {
    if (!enabled) return false
    return nowMillis - lastCheckMillis >= AUTO_UPDATE_CHECK_INTERVAL_MILLIS
}

/** Entfernt ein führendes `v`/`V` und Leerraum aus einer Versionsnummer. */
fun cleanVersion(raw: String): String =
    raw.trim().removePrefix("v").removePrefix("V").trim()

/**
 * Zerlegt eine Versionsnummer in ihre Zahlenblöcke. `v1.4.2` und `1.4.2-beta`
 * ergeben beide `[1, 4, 2]`. Nicht-numerische Reste werden ignoriert.
 */
fun versionParts(raw: String): List<Int> =
    cleanVersion(raw)
        .split(Regex("[^0-9]+"))
        .filter { it.isNotBlank() }
        .map { it.toIntOrNull() ?: 0 }

/**
 * Wahr, wenn [latest] numerisch neuer ist als [current]. Fehlende Stellen
 * zählen als 0 (`1.5` > `1.4.9`). Ist [latest] älter oder gleich, wird false
 * zurückgegeben.
 */
fun isNewerVersion(latest: String, current: String): Boolean {
    val a = versionParts(latest)
    val b = versionParts(current)
    val size = maxOf(a.size, b.size)
    for (index in 0 until size) {
        val newer = a.getOrElse(index) { 0 }
        val installed = b.getOrElse(index) { 0 }
        if (newer != installed) return newer > installed
    }
    return false
}
