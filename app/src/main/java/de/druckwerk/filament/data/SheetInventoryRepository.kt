package de.druckwerk.filament.data

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Nur-Lese-Zugriff auf ein öffentlich freigegebenes Google-Sheet.
 *
 * Die Freigabe erfolgt im Sheet über „Jeder mit dem Link – Betrachter“.
 * Gelesen wird ausschließlich das Blatt VIEW über den CSV-Export; es werden
 * keine Zugangsdaten oder Secrets benötigt.
 */
class SheetInventoryRepository(
    private val sheetUrl: String,
    private val client: OkHttpClient = defaultClient(),
) : InventoryRepository {

    override suspend fun list(): List<Spool> = withContext(Dispatchers.IO) {
        val id = spreadsheetId(sheetUrl)
            ?: error(
                "Der Link enthält keine gültige Google-Sheet-ID. " +
                    "Bitte den vollständigen Link aus der Adresszeile einfügen.",
            )
        val request = Request.Builder()
            .url(csvExportUrl(id))
            .get()
            .build()

        val text = try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 401 || response.code == 403 -> error(
                        "Auf das Sheet kann nicht zugegriffen werden. Prüfe den Link.",
                    )
                    response.code == 404 -> error(
                        "Das Sheet wurde nicht gefunden. Prüfe den Link.",
                    )
                    !response.isSuccessful -> error(
                        "Das Sheet antwortet mit HTTP ${response.code}. Prüfe den Link.",
                    )
                    else -> response.body?.string().orEmpty()
                }
            }
        } catch (e: IllegalArgumentException) {
            error("Der Link ist ungültig. Er muss auf docs.google.com/spreadsheets/… zeigen.")
        }

        if (text.isBlank()) {
            error("Die Tabelle hat keine Daten geliefert. Prüfe den Link.")
        }
        if (text.trimStart().startsWith("<")) {
            error("Google hat statt Daten eine Webseite geliefert. Prüfe den Link.")
        }

        val result = CsvImport.parseSheetView(text)
        result.error?.let { error(it) }
        result.spools
    }

    override suspend fun version(): String? = null

    override suspend fun update(id: String, fields: Map<String, String>) = readOnly()

    override suspend fun create(id: String, fields: Map<String, String>): String = readOnly()

    override suspend fun delete(id: String) = readOnly()

    override suspend fun prepare(): PrepareResult = readOnly()

    override suspend fun viewConfig(): ViewConfig = readOnly()

    override suspend fun setViewConfig(hidden: List<String>): ViewConfig = readOnly()

    private fun readOnly(): Nothing =
        error("Diese Tabelle ist nur lesbar. Änderungen sind hier nicht möglich.")

    companion object {
        /** CSV-Export des Blatts VIEW für eine Spreadsheet-ID. */
        fun csvExportUrl(spreadsheetId: String): String =
            "https://docs.google.com/spreadsheets/d/$spreadsheetId/" +
                "gviz/tq?tqx=out:csv&sheet=VIEW"

        /**
         * Zieht die Spreadsheet-ID aus einem normalen Google-Sheets-Link.
         * Akzeptiert auch eine bereits eingegebene reine ID.
         */
        fun spreadsheetId(input: String): String? {
            val value = input.trim()
            if (value.isEmpty()) return null
            Regex("""/spreadsheets/d/([a-zA-Z0-9_-]{20,})""")
                .find(value)
                ?.let { return it.groupValues[1] }
            if (value.matches(Regex("""[a-zA-Z0-9_-]{20,}"""))) return value
            return null
        }

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .build()
    }
}
