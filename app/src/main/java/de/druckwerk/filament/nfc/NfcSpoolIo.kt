package de.druckwerk.filament.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable

/** Ergebnis eines Schreibversuchs auf einen NFC-Tag. */
sealed interface NfcWriteResult {
    /** Tag enthält jetzt `DruckWerk(ID…)` und bleibt beschreibbar. */
    data object Success : NfcWriteResult

    /** Schreiben nicht möglich; [message] ist für die Anzeige gedacht. */
    data class Failure(val message: String) : NfcWriteResult
}

/**
 * Liest und schreibt Spool-IDs auf NDEF-fähige NFC-Tags.
 *
 * Alle Aufrufe blockieren und dürfen nicht auf dem Main-Thread laufen.
 * Der Tag wird nie auf „nur lesbar“ gesetzt.
 */
object NfcSpoolIo {

    /**
     * NDEF-Nachricht mit zwei Records: zuerst der eigene MIME-Record für den
     * App-Start, danach der Textrecord `DruckWerk(ID…)` für andere Apps.
     */
    fun message(id: String): NdefMessage {
        val normalized = id.trim().uppercase()
        val text = NfcSpoolTag.payload(normalized).toByteArray(Charsets.UTF_8)
        val language = NfcSpoolTag.LANGUAGE.toByteArray(Charsets.US_ASCII)
        // Statusbyte: UTF-8 (Bit 7 = 0), untere 6 Bit = Länge des Sprachcodes.
        val textPayload = ByteArray(1 + language.size + text.size)
        textPayload[0] = language.size.toByte()
        language.copyInto(textPayload, 1)
        text.copyInto(textPayload, 1 + language.size)
        return NdefMessage(
            arrayOf(
                NdefRecord(
                    NdefRecord.TNF_MIME_MEDIA,
                    NfcSpoolTag.LAUNCH_MIME_TYPE.toByteArray(Charsets.US_ASCII),
                    ByteArray(0),
                    normalized.toByteArray(Charsets.UTF_8),
                ),
                NdefRecord(
                    NdefRecord.TNF_WELL_KNOWN,
                    NdefRecord.RTD_TEXT,
                    ByteArray(0),
                    textPayload,
                ),
            ),
        )
    }

    /** Spool-ID aus einer NDEF-Nachricht (z. B. aus dem Start-Intent). */
    fun spoolIdFrom(message: NdefMessage?): String? =
        message?.records?.firstNotNullOfOrNull(::recordId)

    /** Spool-ID aus einem aufgelegten Tag oder null, wenn keine App-ID darauf steht. */
    fun readSpoolId(tag: Tag): String? {
        val ndef = Ndef.get(tag) ?: return null
        return try {
            ndef.connect()
            val message = ndef.ndefMessage ?: ndef.cachedNdefMessage ?: return null
            spoolIdFrom(message)
        } catch (e: Exception) {
            null
        } finally {
            runCatching { ndef.close() }
        }
    }

    /** Schreibt die Spool-ID und lässt den Tag beschreibbar. */
    fun writeSpoolId(tag: Tag, id: String): NfcWriteResult {
        val message = message(id)
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            return try {
                ndef.connect()
                if (!ndef.isWritable) {
                    NfcWriteResult.Failure("Der Tag ist schreibgeschützt.")
                } else {
                    ndef.writeNdefMessage(message)
                    NfcWriteResult.Success
                }
            } catch (e: Exception) {
                NfcWriteResult.Failure(e.friendlyText())
            } finally {
                runCatching { ndef.close() }
            }
        }

        val formatable = NdefFormatable.get(tag)
        if (formatable != null) {
            return try {
                formatable.connect()
                // format() legt den NDEF-Datensatz an und lässt den Tag beschreibbar.
                formatable.format(message)
                NfcWriteResult.Success
            } catch (e: Exception) {
                NfcWriteResult.Failure(e.friendlyText())
            } finally {
                runCatching { formatable.close() }
            }
        }

        return NfcWriteResult.Failure("Dieser Tag unterstützt keine NDEF-Daten.")
    }

    /** Spool-ID aus einem Record: eigener Start-MIME-Record oder Textrecord. */
    private fun recordId(record: NdefRecord): String? {
        val launch = record.tnf == NdefRecord.TNF_MIME_MEDIA &&
            record.type.toString(Charsets.US_ASCII)
                .equals(NfcSpoolTag.LAUNCH_MIME_TYPE, true)
        if (launch) {
            val text = runCatching { record.payload.toString(Charsets.UTF_8) }.getOrNull()
            return NfcSpoolTag.parse(text)
        }
        return recordText(record)?.let(NfcSpoolTag::parse)
    }

    /** Text eines NDEF-Records, egal ob als RTD-Text oder als text/plain. */
    private fun recordText(record: NdefRecord): String? {
        val wellKnownText = record.tnf == NdefRecord.TNF_WELL_KNOWN &&
            record.type.contentEquals(NdefRecord.RTD_TEXT)
        if (wellKnownText) return textRecord(record.payload)
        val mime = record.tnf == NdefRecord.TNF_MIME_MEDIA &&
            record.type.toString(Charsets.US_ASCII).equals(NfcSpoolTag.MIME_TYPE, true)
        if (mime) return runCatching { record.payload.toString(Charsets.UTF_8) }.getOrNull()
        return null
    }

    /**
     * NDEF-Textrecord: Statusbyte, Sprachcode, Text. Bit 7 des Statusbytes
     * gibt UTF-16 an, die unteren 6 Bit die Länge des Sprachcodes.
     */
    private fun textRecord(payload: ByteArray): String? {
        if (payload.isEmpty()) return null
        val status = payload[0].toInt() and 0xFF
        val languageLength = status and 0x3F
        val start = 1 + languageLength
        if (payload.size < start) return null
        val charset = if (status and 0x80 != 0) Charsets.UTF_16 else Charsets.UTF_8
        return runCatching {
            String(payload, start, payload.size - start, charset)
        }.getOrNull()
    }

    private fun Exception.friendlyText(): String = when (this) {
        is java.io.IOException -> "Tag bitte ruhig auflegen und nicht bewegen."
        is android.nfc.FormatException -> "Tag konnte nicht beschrieben werden."
        else -> message?.takeIf { it.isNotBlank() } ?: "Tag konnte nicht beschrieben werden."
    }
}
