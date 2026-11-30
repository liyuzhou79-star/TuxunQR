package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.qr.BatchShareLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.util.FileNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.59: share-chain audit pins (logic side of the audit). */
class ShareChainAuditTest {

    @Test
    fun shareTextCarriesEveryCardFieldValue() {
        // The share text and the card image draw from one field
        // source: every value on the card appears in the text.
        val content = ScanContent.Contact(
            raw = "BEGIN:VCARD",
            name = "張三",
            phones = listOf("13800000000"),
            emails = listOf("a@example.com"),
            org = "圖尋",
            address = "上海市",
            url = null, note = null
        )
        val card = ResultCardLogic.build(content, "QR_CODE", 0L)
        val text = ShareTextLogic.textFor(content, "QR_CODE")
        for ((_, value) in card.fields) {
            assertTrue("card value missing from share text: $value", text.contains(value))
        }
    }

    @Test
    fun shareCacheNamesShareOneFamily() {
        // Single share writes tuxunqr-<millis>.png; batch names keep
        // the same prefix/suffix so the cache stays recognisable and
        // the clear-share-cache sweep covers every share copy.
        val names = BatchShareLogic.fileNames(2, 42L)
        assertTrue(names.all { it.startsWith("tuxunqr-") && it.endsWith(".png") })
        assertEquals(2, names.toSet().size)
    }

    @Test
    fun documentFileNamesCarryPrefixAndExtension() {
        assertTrue(HistoryExport.exportFileName(0L, "csv").startsWith("tuxunqr-"))
        assertTrue(HistoryExport.exportFileName(0L, "csv").endsWith(".csv"))
        assertTrue(HistoryExport.batchFileName(0L, "txt").startsWith("tuxunqr-batch-"))
        assertTrue(HistoryExport.batchFileName(0L, "txt").endsWith(".txt"))
        assertTrue(FileNames.backupFileName(0L).startsWith("tuxunqr-backup-"))
        assertTrue(FileNames.backupFileName(0L).endsWith(".json"))
        assertTrue(FileNames.codeImageFileName(0L).endsWith(".png"))
    }
}
