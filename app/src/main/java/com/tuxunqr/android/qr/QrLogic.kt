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
import com.google.zxing.client.result.EmailDoCoMoParsedResult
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
data class DecodedCode(val text: String, val format: String)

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
        val org: String?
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
        val description: String?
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
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        return MultiFormatWriter().encode(text, format, width, height, hints)
    }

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
                return DecodedCode(result.text, result.barcodeFormat?.name ?: "QR_CODE")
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

/** Classify scanned text using ZXing's own result parsers. */
fun classifyContent(raw: String, format: String?): ScanContent {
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
            org = parsed.org
        )
        is TelParsedResult -> ScanContent.Phone(raw, parsed.number ?: "")
        is EmailAddressParsedResult -> ScanContent.Email(
            raw = raw,
            address = parsed.address ?: "",
            subject = parsed.subject,
            body = parsed.body
        )
        is EmailDoCoMoParsedResult -> ScanContent.Email(
            raw = raw,
            address = parsed.to?.firstOrNull() ?: "",
            subject = parsed.subject,
            body = parsed.body
        )
        is SMSParsedResult -> ScanContent.Sms(
            raw = raw,
            number = parsed.phoneNumbers?.firstOrNull() ?: "",
            body = parsed.body
        )
        is GeoParsedResult -> ScanContent.Geo(
            raw = raw,
            latitude = parsed.lat,
            longitude = parsed.lng,
            query = parsed.query
        )
        is CalendarParsedResult -> ScanContent.CalendarEvent(
            raw = raw,
            title = parsed.summary ?: "",
            beginMs = parsed.start?.time,
            endMs = parsed.end?.time,
            location = parsed.location,
            description = parsed.description
        )
        is URIParsedResult -> {
            // Only treat QR payloads as openable URLs; a product barcode
            // whose digits happen to parse as a URI stays plain text.
            if (barcodeFormat == null || barcodeFormat == BarcodeFormat.QR_CODE) {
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

    /** Build a vCard 3.0 payload for the contact QR type. */
    fun buildVCard(name: String, phone: String?, email: String?, org: String?): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCARD\n")
        sb.append("VERSION:3.0\n")
        sb.append("FN:").append(escapeVCardValue(name)).append('\n')
        sb.append("N:").append(escapeVCardValue(name)).append(";;;;\n")
        if (!phone.isNullOrBlank()) sb.append("TEL;TYPE=CELL:").append(escapeVCardValue(phone)).append('\n')
        if (!email.isNullOrBlank()) sb.append("EMAIL:").append(escapeVCardValue(email)).append('\n')
        if (!org.isNullOrBlank()) sb.append("ORG:").append(escapeVCardValue(org)).append('\n')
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
            val c = byte.toInt().toChar()
            if (c.isLetterOrDigit() || c in "-._~") {
                sb.append(c)
            } else {
                sb.append('%').append(String.format("%02X", byte.toInt() and 0xFF))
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
}
