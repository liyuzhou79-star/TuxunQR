package com.tuxunqr.android

import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.94: the result page's Copy-all and the QrView Copy-all
 * both copy [ShareTextLogic.textFor] — the exact text the Share
 * button sends. This pins the contract behind those buttons:
 * structured results copy human-readable field lines (never the
 * machine payload), while URL and plain text copy the raw text
 * verbatim, exactly as copy did before.
 */
class CopyAllContractTest {

    @Test
    fun structuredTypesCopyReadableLinesNotMachinePayload() {
        val samples: List<Pair<ScanContent, String>> = listOf(
            ScanContent.Wifi(
                raw = "WIFI:T:WPA;S:Home;P:secret;;",
                ssid = "Home", password = "secret", security = "WPA", hidden = false
            ) to "WIFI:",
            ScanContent.Contact(
                raw = "BEGIN:VCARD\nVERSION:3.0\nFN:張三\nEND:VCARD",
                name = "張三", phones = listOf("13800000000"),
                emails = emptyList(), org = null
            ) to "BEGIN:VCARD",
            ScanContent.Phone("tel:13800000000", "13800000000") to "tel:",
            ScanContent.Email(
                "mailto:a@example.com", "a@example.com", null, null
            ) to "mailto:",
            ScanContent.Sms("smsto:10086:查詢", "10086", "查詢") to "smsto:",
            ScanContent.Geo("geo:31.23,121.47", 31.23, 121.47, null) to "geo:",
            ScanContent.CalendarEvent(
                raw = "BEGIN:VEVENT\nSUMMARY:開會\nEND:VEVENT",
                title = "開會", beginMs = null, endMs = null,
                location = null, description = null
            ) to "BEGIN:VEVENT"
        )
        for ((content, machineMarker) in samples) {
            val text = ShareTextLogic.textFor(content, "QR_CODE")
            assertFalse(
                "${content::class.simpleName} copy text leaks $machineMarker",
                text.contains(machineMarker)
            )
            // First line is the human type label, like the card.
            assertTrue(
                "${content::class.simpleName} copy text has no label line",
                text.lines().first().isNotBlank()
            )
        }
    }

    @Test
    fun urlAndPlainTextCopyRawVerbatim() {
        val url = "http://example.com/path?q=1"
        assertEquals(
            url,
            ShareTextLogic.textFor(ScanContent.Url(url, url), "QR_CODE")
        )
        val plain = "隨便一段文字\n第二行"
        assertEquals(
            plain,
            ShareTextLogic.textFor(ScanContent.PlainText(plain, "QR_CODE"), "QR_CODE")
        )
        // A 1D barcode's text payload also passes through verbatim.
        val digits = "6901234567892"
        assertEquals(
            digits,
            ShareTextLogic.textFor(ScanContent.PlainText(digits, "EAN_13"), "EAN_13")
        )
    }

    @Test
    fun qrViewPathMatchesResultPagePath() {
        // QrView only holds the raw payload: it classifies it back
        // and runs the same textFor. For the same payload the two
        // paths must produce byte-identical copy text.
        val wifiRaw = "WIFI:T:WPA;S:Home;P:secret;;"
        val direct = ShareTextLogic.textFor(
            ScanContent.Wifi(
                raw = wifiRaw, ssid = "Home", password = "secret",
                security = "WPA", hidden = false
            ),
            "QR_CODE"
        )
        val viaClassify = ShareTextLogic.textFor(
            classifyContent(wifiRaw, "QR_CODE"), "QR_CODE"
        )
        assertEquals(direct, viaClassify)

        val telRaw = "tel:13800000000"
        assertEquals(
            ShareTextLogic.textFor(
                ScanContent.Phone(telRaw, "13800000000"), "QR_CODE"
            ),
            ShareTextLogic.textFor(classifyContent(telRaw, "QR_CODE"), "QR_CODE")
        )
    }
}
