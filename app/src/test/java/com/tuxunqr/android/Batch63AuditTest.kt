package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.HistoryCopyLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 63 audit close (v1.0.193): re-verify both专项 from the
 * final tree — the sensitivity decision over the full content
 * matrix, history-copy agreement with it, the new clipboard FAQ
 * entry, guide/FAQ counts, and the settings snapshot key set.
 */
class Batch63AuditTest {

    @Test
    fun sensitivityDecisionCoversFullContentMatrix() {
        // Sensitive: only structurally-known secrets.
        val sensitive = listOf(
            "WIFI:T:WPA;S:Home;P:secret;;",
            "WIFI:T:WEP;S:Old;P:12345;;",
            "https://login.weixin.qq.com/l/abc123",
            "tg://login?token=abc123"
        )
        for (raw in sensitive) {
            assertTrue(
                "expected sensitive: $raw",
                ClipboardLogic.isSensitive(classifyContent(raw, "QR_CODE"))
            )
        }
        // Not sensitive: everything else, including ciphertext and
        // opaque plaintext (the .122 unlock warning covers those).
        val notSensitive = listOf(
            "https://example.com",
            "hello world",
            "TEL:+8613800000000",
            "SMSTO:+8613800000000:hi",
            "MATMSG:TO:a@b.com;SUBJ:hi;;",
            "BEGIN:VCARD\nVERSION:3.0\nFN:Someone\nEND:VCARD",
            "geo:31.23,121.47?q=外灘",
            "BEGIN:VEVENT\nDTSTART:20261205T000000Z\nSUMMARY:Hi\nEND:VEVENT",
            "WIFI:T:nopass;S:Cafe;;",
            "TXE1AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
        )
        for (raw in notSensitive) {
            assertFalse(
                "expected not sensitive: $raw",
                ClipboardLogic.isSensitive(classifyContent(raw, "QR_CODE"))
            )
        }
    }

    @Test
    fun historyCopySensitivityAgreesWithClipboardLogic() {
        val rows = listOf(
            HistoryEntry(1, "scan", "WIFI:T:WPA;S:Home;P:secret;;", "QR_CODE", 0L),
            HistoryEntry(2, "scan", "WIFI:T:nopass;S:Cafe;;", "QR_CODE", 0L),
            HistoryEntry(3, "scan", "https://login.weixin.qq.com/l/abc123", "QR_CODE", 0L),
            HistoryEntry(4, "scan", "https://example.com", "QR_CODE", 0L),
            HistoryEntry(5, "scan", "TXE1AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA", "QR_CODE", 0L)
        )
        for (row in rows) {
            assertEquals(
                "history sensitivity must match clipboard logic for ${row.content}",
                ClipboardLogic.isSensitive(classifyContent(row.content, row.format)),
                HistoryCopyLogic.isSensitive(row)
            )
        }
    }

    @Test
    fun clipboardFaqEntryDocumentsTapGatedReads() {
        assertEquals(16, Faq.ENTRIES.size)
        val entry = Faq.ENTRIES.last()
        assertEquals("主頁的剪貼板入口會讀我的剪貼板嗎？", entry.question)
        assertTrue(entry.answer.contains("只在你點下它之後讀一次"))
        assertTrue(entry.answer.contains("只看剪貼板裡是文字還是圖片，不讀裡面的內容"))
        assertTrue(entry.answer.contains("系統不會把內容預覽出來"))
        assertEquals(25, FeatureGuide.entryCount())
    }

    @Test
    fun settingsSnapshotCarriesExactlyEighteenKeys() {
        val snapshot = SettingsSnapshot(
            theme = "PINK",
            vibrateOnScan = false,
            soundOnScan = true,
            invertScan = true,
            autoCopyOnScan = true,
            autoOpenUrlOnScan = true,
            continuousAutoSave = true,
            viewfinderSize = "LARGE",
            autoTorchOnLowLight = true,
            defaultEcLevel = "Q",
            keepScreenOnScan = false,
            powerSaveScan = true,
            startDestination = "SCAN",
            appearanceMode = "DARK",
            continuousDedupeOnce = true,
            autoOpenPaymentCode = true,
            language = "ENGLISH",
            // v1.0.293: uiStyle takes a non-default value here too,
            // so a dropped key would fail the equality below.
            uiStyle = "CLASSIC"
        )
        val json = snapshot.toJson()
        assertEquals(18, json.length())
        for (key in listOf(
            "theme", "vibrateOnScan", "soundOnScan", "invertScan",
            "autoCopyOnScan", "autoOpenUrlOnScan", "continuousAutoSave",
            "viewfinderSize", "autoTorchOnLowLight", "defaultEcLevel",
            "keepScreenOnScan", "powerSaveScan", "startDestination",
            "appearanceMode", "continuousDedupeOnce", "autoOpenPaymentCode",
            "language",
            "uiStyle"
        )) {
            assertTrue("missing settings key $key", json.has(key))
        }
    }
}
