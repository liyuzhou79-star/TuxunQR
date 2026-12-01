package com.tuxunqr.android.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.client.result.AddressBookParsedResult
import com.google.zxing.client.result.CalendarParsedResult
import com.google.zxing.client.result.EmailAddressParsedResult
import com.google.zxing.client.result.GeoParsedResult
import com.google.zxing.client.result.ResultParser
import com.google.zxing.client.result.SMSParsedResult
import com.google.zxing.client.result.TelParsedResult
import com.google.zxing.client.result.URIParsedResult
import com.google.zxing.client.result.WifiParsedResult
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** A decoded code: raw text plus the symbology name (QR_CODE, EAN_13, ...). */
data class DecodedCode(
    val text: String,
    val format: String,
    /**
     * What the decoder reported about this decode (error
     * correction level, repairs, ...), extracted by
     * [QrCodec.metadataOf]. A property of the decode event, not
     * of the code: it is never written into history (v1.0.85
     * design card), so results reopened from history carry an
     * empty map and the scan-info section stays hidden.
     */
    val metadata: Map<String, String> = emptyMap()
)

/** What a piece of scanned text means, with the fields actions need. */
sealed interface ScanContent {
    val raw: String

    data class Url(override val raw: String, val url: String) : ScanContent

    data class Wifi(
        override val raw: String,
        val ssid: String,
        val password: String?,
        val security: String,
        val hidden: Boolean
    ) : ScanContent

    data class Contact(
        override val raw: String,
        val name: String,
        val phones: List<String>,
        val emails: List<String>,
        val org: String?,
        val address: String? = null,
        val url: String? = null,
        val note: String? = null
    ) : ScanContent

    data class Phone(override val raw: String, val number: String) : ScanContent

    data class Email(
        override val raw: String,
        val address: String,
        val subject: String?,
        val body: String?
    ) : ScanContent

    data class Sms(
        override val raw: String,
        val number: String,
        val body: String?
    ) : ScanContent

    data class Geo(
        override val raw: String,
        val latitude: Double,
        val longitude: Double,
        val query: String?
    ) : ScanContent

    data class CalendarEvent(
        override val raw: String,
        val title: String,
        val beginMs: Long?,
        val endMs: Long?,
        val location: String?,
        val description: String?,
        /** True when the payload named dates, not moments
         *  (VEVENT DTSTART;VALUE=DATE): the event spans whole
         *  days and must reach the calendar as an all-day event. */
        val allDay: Boolean = false
    ) : ScanContent

    data class PlainText(override val raw: String, val format: String?) : ScanContent
}

object QrCodec {

    private val decodeHints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.CHARACTER_SET to "UTF-8",
        DecodeHintType.POSSIBLE_FORMATS to listOf(
            BarcodeFormat.QR_CODE,
            BarcodeFormat.EAN_13,
            BarcodeFormat.EAN_8,
            BarcodeFormat.UPC_A,
            BarcodeFormat.UPC_E,
            BarcodeFormat.CODE_128,
            BarcodeFormat.CODE_39,
            BarcodeFormat.CODE_93,
            BarcodeFormat.ITF,
            BarcodeFormat.CODABAR,
            BarcodeFormat.DATA_MATRIX,
            BarcodeFormat.AZTEC,
            BarcodeFormat.PDF_417
        )
    )

    /** Encode any text into a QR BitMatrix. Pure JVM: safe to unit test. */
    fun encodeQrMatrix(
        text: String,
        size: Int = 640,
        ecLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): BitMatrix {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ecLevel,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        return MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    }

    /** Encode a 1D barcode. [text] must already be validated/normalised. */
    fun encodeBarcodeMatrix(text: String, format: BarcodeFormat, width: Int = 960, height: Int = 360): BitMatrix {
        // 1D codes need real quiet zones on both sides or readers
        // cannot find the start/end guards — margin 10 is the ZXing
        // writer default and round-trips reliably (the QR margin of
        // 1 leaves under a module of quiet zone and EAN/UPC decoders
        // reject the result).
        val hints = mapOf(EncodeHintType.MARGIN to 10)
        return MultiFormatWriter().encode(text, format, width, height, hints)
    }

    /**
     * Encode [text] as a 2D symbology other than QR (Data Matrix,
     * Aztec, PDF417) through the generic writer. PDF417 is naturally
     * rectangular; the others render square.
     */
    fun encodeMatrix(text: String, format: BarcodeFormat, width: Int, height: Int): BitMatrix {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 2
        )
        return MultiFormatWriter().encode(text, format, width, height, hints)
    }

    /**
     * The display-worthy slice of a ZXing [Result]'s metadata,
     * as plain strings keyed by ResultMetadataType name. The
     * whitelist is deliberate: raw byte segments, AIM symbology
     * identifiers and the PDF417 metadata object are decoder
     * internals, and POSSIBLE_COUNTRY would duplicate the GS1
     * registration-place line with worse wording. One extraction
     * point for every decode path (pixels here, camera frames in
     * QrAndroid). See ScanInfoLogic for what gets displayed.
     */
    fun metadataOf(result: Result): Map<String, String> {
        val all = result.resultMetadata ?: return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (key in DISPLAY_METADATA_KEYS) {
            val value = try {
                all[com.google.zxing.ResultMetadataType.valueOf(key)]
            } catch (e: Exception) {
                null
            }
            if (value != null) out[key] = value.toString()
        }
        return out
    }

    private val DISPLAY_METADATA_KEYS = listOf(
        "ERROR_CORRECTION_LEVEL",
        "ERRORS_CORRECTED",
        "ERASURES_CORRECTED",
        "UPC_EAN_EXTENSION"
    )

    /** Decode a code from packed ARGB pixels. Pure JVM: safe to unit test. */
    fun decodeFromPixels(pixels: IntArray, width: Int, height: Int): DecodedCode? {
        val source = RGBLuminanceSource(width, height, pixels)
        val reader = MultiFormatReader().apply { setHints(decodeHints) }
        val attempts = listOf(
            { BinaryBitmap(HybridBinarizer(source)) },
            { BinaryBitmap(GlobalHistogramBinarizer(source)) },
            { BinaryBitmap(HybridBinarizer(source.invert())) }
        )
        for (makeBitmap in attempts) {
            try {
                val result: Result = reader.decodeWithState(makeBitmap())
                return DecodedCode(
                    result.text,
                    result.barcodeFormat?.name ?: "QR_CODE",
                    metadataOf(result)
                )
            } catch (e: Exception) {
                // try the next binarizer
            } finally {
                reader.reset()
            }
        }
        return null
    }

    /** Render a BitMatrix into packed ARGB pixels (black on white). */
    fun matrixToPixels(matrix: BitMatrix, black: Int = 0xFF000000.toInt(), white: Int = 0xFFFFFFFF.toInt()): IntArray {
        val pixels = IntArray(matrix.width * matrix.height)
        for (y in 0 until matrix.height) {
            val offset = y * matrix.width
            for (x in 0 until matrix.width) {
                pixels[offset + x] = if (matrix[x, y]) black else white
            }
        }
        return pixels
    }
}

/** Percent-decodes a URI component value (UTF-8). */
private fun percentDecode(value: String): String {
    if (!value.contains('%')) return value
    val bytes = mutableListOf<Byte>()
    var i = 0
    while (i < value.length) {
        val c = value[i]
        val decoded = if (c == '%' && i + 2 < value.length) {
            value.substring(i + 1, i + 3).toIntOrNull(16)
        } else {
            null
        }
        if (decoded != null) {
            bytes.add(decoded.toByte())
            i += 3
        } else {
            c.toString().toByteArray(Charsets.UTF_8).forEach { bytes.add(it) }
            i++
        }
    }
    return String(bytes.toByteArray(), Charsets.UTF_8)
}

/** Classify scanned text using ZXing's own result parsers. */
fun classifyContent(raw: String, format: String?): ScanContent {
    // mailto: is split by hand — ZXing's parser does not reliably
    // extract the subject/body query parameters, and the result
    // page needs them.
    if (raw.startsWith("mailto:", ignoreCase = true)) {
        val rest = raw.substring(7)
        val queryStart = rest.indexOf('?')
        val address = if (queryStart >= 0) rest.substring(0, queryStart) else rest
        if (address.isNotBlank()) {
            var subject: String? = null
            var body: String? = null
            if (queryStart >= 0) {
                for (pair in rest.substring(queryStart + 1).split('&')) {
                    val eq = pair.indexOf('=')
                    if (eq <= 0) continue
                    val value = percentDecode(pair.substring(eq + 1))
                    when (pair.substring(0, eq).lowercase()) {
                        "subject" -> subject = value
                        "body" -> body = value
                    }
                }
            }
            return ScanContent.Email(raw, percentDecode(address), subject, body)
        }
    }
    val barcodeFormat = try {
        format?.let { BarcodeFormat.valueOf(it) }
    } catch (e: Exception) {
        null
    }
    val parsed = try {
        ResultParser.parseResult(Result(raw, null, null, barcodeFormat ?: BarcodeFormat.QR_CODE))
    } catch (e: Exception) {
        null
    }
    return when (parsed) {
        is WifiParsedResult -> ScanContent.Wifi(
            raw = raw,
            ssid = parsed.ssid ?: "",
            password = parsed.password,
            security = parsed.networkEncryption ?: "nopass",
            hidden = parsed.isHidden
        )
        is AddressBookParsedResult -> ScanContent.Contact(
            raw = raw,
            name = parsed.names?.firstOrNull().orEmpty(),
            phones = parsed.phoneNumbers?.filterNotNull() ?: emptyList(),
            emails = parsed.emails?.filterNotNull() ?: emptyList(),
            org = parsed.org,
            address = parsed.addresses?.filterNotNull()?.firstOrNull(),
            url = parsed.getURLs()?.filterNotNull()?.firstOrNull(),
            note = parsed.note
        )
        is TelParsedResult -> ScanContent.Phone(raw, parsed.number ?: "")
        is EmailAddressParsedResult -> ScanContent.Email(
            raw = raw,
            address = parsed.tos?.firstOrNull() ?: parsed.emailAddress ?: "",
            subject = parsed.subject,
            body = parsed.body
        )
        is SMSParsedResult -> ScanContent.Sms(
            raw = raw,
            number = parsed.numbers?.firstOrNull() ?: "",
            body = parsed.body
        )
        is GeoParsedResult -> ScanContent.Geo(
            raw = raw,
            latitude = parsed.latitude,
            longitude = parsed.longitude,
            query = parsed.query
        )
        is CalendarParsedResult -> ScanContent.CalendarEvent(
            raw = raw,
            title = parsed.summary ?: "",
            beginMs = parsed.start?.time,
            endMs = parsed.end?.time,
            location = parsed.location,
            description = parsed.description,
            allDay = parsed.isStartAllDay
        )
        is URIParsedResult -> {
            // 2D symbologies (QR, Data Matrix, Aztec, PDF417) carry
            // real URL payloads, so they classify as openable URLs.
            // 1D product barcodes stay plain text: their digits can
            // happen to parse as a URI and must not become links.
            if (barcodeFormat == null ||
                barcodeFormat == BarcodeFormat.QR_CODE ||
                barcodeFormat == BarcodeFormat.DATA_MATRIX ||
                barcodeFormat == BarcodeFormat.AZTEC ||
                barcodeFormat == BarcodeFormat.PDF_417
            ) {
                ScanContent.Url(raw, parsed.uri)
            } else {
                ScanContent.PlainText(raw, format)
            }
        }
        else -> ScanContent.PlainText(raw, format)
    }
}

object QrBuilders {

    private fun escapeWifiField(value: String): String =
        value.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
            .replace("\"", "\\\"")

    /** Build the standard WIFI: payload understood by every scanner. */
    fun buildWifi(ssid: String, password: String?, security: String, hidden: Boolean = false): String {
        val enc = when (security.uppercase()) {
            "WPA", "WPA2", "WPA2-EAP" -> "WPA"
            "WEP" -> "WEP"
            else -> "nopass"
        }
        val sb = StringBuilder("WIFI:")
        sb.append("T:").append(enc).append(';')
        sb.append("S:").append(escapeWifiField(ssid)).append(';')
        if (enc != "nopass" && !password.isNullOrEmpty()) {
            sb.append("P:").append(escapeWifiField(password)).append(';')
        }
        if (hidden) sb.append("H:true;")
        sb.append(';')
        return sb.toString()
    }

    private fun escapeVCardValue(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")

    /**
     * Build a vCard 3.0 payload for the contact QR type. The three
     * optional fields added in v1.0.28 (address / URL / note) use the
     * standard ADR, URL and NOTE properties; the whole address goes
     * in ADR's street slot, which is where this app's own parser
     * (ZXing) reads it back from. Blank values write no line, so a
     * card built without them is byte-identical to the old output.
     */
    fun buildVCard(
        name: String,
        phone: String?,
        email: String?,
        org: String?,
        address: String? = null,
        url: String? = null,
        note: String? = null
    ): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCARD\n")
        sb.append("VERSION:3.0\n")
        sb.append("FN:").append(escapeVCardValue(name)).append('\n')
        sb.append("N:").append(escapeVCardValue(name)).append(";;;;\n")
        if (!phone.isNullOrBlank()) sb.append("TEL;TYPE=CELL:").append(escapeVCardValue(phone)).append('\n')
        if (!email.isNullOrBlank()) sb.append("EMAIL:").append(escapeVCardValue(email)).append('\n')
        if (!org.isNullOrBlank()) sb.append("ORG:").append(escapeVCardValue(org)).append('\n')
        if (!address.isNullOrBlank()) {
            sb.append("ADR:;;").append(escapeVCardValue(address)).append(";;;;\n")
        }
        if (!url.isNullOrBlank()) sb.append("URL:").append(escapeVCardValue(url)).append('\n')
        if (!note.isNullOrBlank()) sb.append("NOTE:").append(escapeVCardValue(note)).append('\n')
        sb.append("END:VCARD")
        return sb.toString()
    }

    /** Add https:// when the user typed a bare domain in the URL form. */
    fun normalizeUrlInput(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return trimmed
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }

    /** tel: payload for the phone create type. */
    fun buildTel(number: String): String = "tel:" + number.trim()

    /** mailto: payload, with an optional subject (percent-encoded, pure JVM). */
    fun buildMailto(address: String, subject: String?): String {
        val base = "mailto:" + address.trim()
        val subj = subject?.trim().orEmpty()
        return if (subj.isEmpty()) base
        else base + "?subject=" + percentEncode(subj)
    }

    private fun percentEncode(value: String): String {
        val sb = StringBuilder()
        for (byte in value.toByteArray(Charsets.UTF_8)) {
            // Judge the UNSIGNED byte value: converting a raw UTF-8
            // byte (>= 0x80) to a Char lands in the U+FFxx block,
            // where several values count as "letters" (halfwidth
            // katakana) and would leak into the payload unencoded.
            val b = byte.toInt() and 0xFF
            val c = b.toChar()
            if (b < 0x80 && (c.isLetterOrDigit() || c in "-._~")) {
                sb.append(c)
            } else {
                sb.append('%').append(String.format("%02X", b))
            }
        }
        return sb.toString()
    }

    /** SMSTO: payload understood by scanners (number + prefilled body). */
    fun buildSms(number: String, body: String?): String {
        val num = number.trim()
        val text = body?.trim().orEmpty()
        return if (text.isEmpty()) "SMSTO:$num" else "SMSTO:$num:$text"
    }

    /** geo: payload for the location create type. */
    fun buildGeo(latitude: Double, longitude: Double): String =
        "geo:$latitude,$longitude"

    private fun escapeVEventValue(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")

    /**
     * Build a VEVENT payload for the calendar-event create type.
     * Timestamps are written in UTC with the Z suffix so every
     * calendar app (and this app's own classifier) reads back the
     * exact same moment regardless of timezone. [endMs] null means
     * the form left it blank: the payload then ends one hour after
     * it begins (see EventTimeLogic.effectiveEnd).
     */
    fun buildCalendarEvent(
        title: String,
        beginMs: Long,
        endMs: Long?,
        location: String?,
        description: String?
    ): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VEVENT\n")
        sb.append("SUMMARY:").append(escapeVEventValue(title.trim())).append('\n')
        sb.append("DTSTART:")
            .append(EventTimeLogic.formatVEventUtc(beginMs)).append('\n')
        sb.append("DTEND:")
            .append(
                EventTimeLogic.formatVEventUtc(
                    EventTimeLogic.effectiveEnd(beginMs, endMs)
                )
            )
            .append('\n')
        if (!location.isNullOrBlank()) {
            sb.append("LOCATION:").append(escapeVEventValue(location.trim())).append('\n')
        }
        if (!description.isNullOrBlank()) {
            sb.append("DESCRIPTION:")
                .append(escapeVEventValue(description.trim())).append('\n')
        }
        sb.append("END:VEVENT")
        return sb.toString()
    }
}
