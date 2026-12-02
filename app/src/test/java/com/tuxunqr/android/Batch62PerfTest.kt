package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 62 (v1.0.188) performance patrol: the search path
 * prepares each query once and gates the expensive detectors
 * behind cheap label pre-checks. Every test here pins that the
 * gated path returns exactly what the un-gated faces would —
 * a gate that ever skipped a real hit would be a search
 * regression, not an optimisation.
 */
class Batch62PerfTest {

    // ---- normalize fast path (v1.0.188) ----

    @Test
    fun normalizeReturnsInputUnchangedWhenNothingToFold() {
        val plain = "https://example.com/path?q=abc123"
        assertTrue(HistorySearchLogic.normalize(plain) === plain)
        val cjk = "隨手記下的文字 123 號備忘"
        assertTrue(HistorySearchLogic.normalize(cjk) === cjk)
        assertEquals("", HistorySearchLogic.normalize(""))
    }

    @Test
    fun normalizeStillFoldsFullWidth() {
        assertEquals("abc123", HistorySearchLogic.normalize("ａｂｃ１２３"))
        assertEquals("a b", HistorySearchLogic.normalize("a　b"))
        assertEquals("WIFI", HistorySearchLogic.normalize("ＷＩＦＩ"))
        // Mixed: only the folded characters change.
        assertEquals("ab12", HistorySearchLogic.normalize("ａb１2"))
    }

    // ---- gate drift guards ----

    @Test
    fun platformNamesAreTheNineKnownPlatforms() {
        assertEquals(
            listOf(
                "微信", "QQ", "Discord", "Telegram", "嗶哩嗶哩",
                "米哈遊", "WhatsApp", "Steam", "網易雲音樂"
            ),
            LoginAuthLogic.PLATFORM_NAMES
        )
    }

    @Test
    fun typeLabelUnionEqualsWhatTypeLabelsCanProduce() {
        // One entry per ScanContent variant, plus a 1D format
        // for the 條碼 face; the produced label set must equal
        // ALL_TYPE_LABELS exactly — a label added to typeLabels
        // without joining the union fails here instead of
        // silently disappearing from search.
        val gtin = "69712345678907"
        val entries = listOf(
            entry("https://www.example.com/x"),
            entry("WIFI:T:WPA;S:家;P:pw;;"),
            entry("BEGIN:VCARD\nVERSION:3.0\nFN:張三\nEND:VCARD"),
            entry("tel:13912345678"),
            entry("mailto:a@b.cc?subject=你好"),
            entry("smsto:10086:查餘額"),
            entry("geo:31.2304,121.4737?q=外灘"),
            entry("BEGIN:VEVENT\nSUMMARY:牙醫\nDTSTART:20261205T020000Z\nEND:VEVENT"),
            entry("TXE1:AAAABBBBCCCCDDDD"),
            entry("https://login.weixin.qq.com/qrcode/AbCdEf123"),
            entry("只是一些文字"),
            entry("6901234567890", format = "EAN_13"),
            entry("01" + gtin + "17260131" + "10LOT2026A" + "\u001D" + "21SN0001XYZ",
                format = "DATA_MATRIX")
        )
        val produced = entries.flatMap { HistorySearchLogic.typeLabels(it) }.toSet()
        assertEquals(HistorySearchLogic.ALL_TYPE_LABELS.toSet(), produced)
    }

    @Test
    fun gatesOpenAndCloseOnTheRightQueries() {
        val miss = HistorySearchLogic.prepare("zzzq")
        assertFalse(miss.mayHitPayment)
        assertFalse(miss.mayHitMedical)
        assertFalse(miss.mayHitLogin)
        assertFalse(miss.mayHitType)
        val wechat = HistorySearchLogic.prepare("微信")
        assertTrue(wechat.mayHitPayment)
        assertTrue(wechat.mayHitLogin)
        assertFalse(wechat.mayHitMedical)
        assertFalse(wechat.mayHitType)
        val drug = HistorySearchLogic.prepare("藥品")
        assertTrue(drug.mayHitMedical)
        assertFalse(drug.mayHitPayment)
        val url = HistorySearchLogic.prepare("網址")
        assertTrue(url.mayHitType)
        assertFalse(url.mayHitPayment)
        val barcode = HistorySearchLogic.prepare("條碼")
        assertTrue(barcode.mayHitType)
        val login = HistorySearchLogic.prepare("登錄授權")
        assertTrue(login.mayHitLogin)
        assertFalse(login.mayHitPayment)
        val empty = HistorySearchLogic.prepare("   ")
        assertTrue(empty.mayHitPayment)
        assertTrue(empty.mayHitType)
    }

    // ---- gated path == un-gated reference, entry by entry ----

    private var nextId = 0L
    private fun entry(
        content: String,
        format: String? = "QR_CODE",
        note: String = ""
    ): HistoryEntry = HistoryEntry(
        id = nextId++,
        kind = HistoryEntry.KIND_SCAN,
        content = content,
        format = format,
        timestamp = 1_700_000_000_000L + nextId * 1000L,
        note = note
    )

    private fun compactRef(text: String): String =
        HistorySearchLogic.normalize(text).lowercase()
            .filter { it != ' ' && it != '-' && it != '_' }

    private fun labelHitRef(label: String, compactQuery: String): Boolean =
        compactQuery.isNotEmpty() && compactRef(label).contains(compactQuery)

    /** The pre-1.0.188 faces, run un-gated, straight from the
     *  public detectors — the reference the gated path must equal. */
    private fun referenceMatches(entry: HistoryEntry, query: String): Boolean {
        val q = HistorySearchLogic.normalize(query).trim()
        if (q.isEmpty()) return false
        if (HistorySearchLogic.normalize(entry.content).contains(q, ignoreCase = true)) {
            return true
        }
        if (entry.note.isNotEmpty() &&
            HistorySearchLogic.normalize(entry.note).contains(q, ignoreCase = true)
        ) {
            return true
        }
        val cq = compactRef(q)
        if (labelHitRef(FormatNames.displayName(entry.format), cq)) return true
        PaymentCodeLogic.detect(entry.content)?.let { kind ->
            if (labelHitRef(PaymentCodeLogic.kindLabel(kind), cq)) return true
        }
        MedicalCodeLogic.detectKind(entry.content, entry.format)?.let { kind ->
            if (labelHitRef(MedicalCodeLogic.kindLabel(kind), cq)) return true
        }
        if (LoginAuthLogic.matchesQuery(entry.content, q)) return true
        return HistorySearchLogic.typeLabels(entry).any { labelHitRef(it, cq) }
    }

    @Test
    fun gatedMatchesEqualUngatedReferenceOnEveryFace() {
        val gtin = "69712345678907"
        val corpus = listOf(
            entry("https://www.example.com/products?id=42"),
            entry("WIFI:T:WPA;S:星巴克咖啡;P:cafepw;;", note = "家裡的網"),
            entry("BEGIN:VCARD\nVERSION:3.0\nFN:張三\nTEL:13800138000\nEND:VCARD"),
            entry("tel:13912345678"),
            entry("mailto:someone@sample.net?subject=你好"),
            entry("smsto:10086:查詢餘額"),
            entry("geo:31.2304,121.4737?q=外灘"),
            entry("BEGIN:VEVENT\nSUMMARY:牙醫覆診\nDTSTART:20261205T020000Z\nEND:VEVENT"),
            entry("TXE1:AAAABBBBCCCCDDDD"),
            entry("https://login.weixin.qq.com/qrcode/AbCdEf123"),
            entry("https://qr.alipay.com/fkx08169abc123def"),
            entry("wxp://f2f0randompaycode123"),
            entry(
                "00020115186222021234567890125802CN6304" + "%04X".format(
                    PaymentCodeLogic.crc16Ccitt(
                        "00020115186222021234567890125802CN6304"
                    )
                )
            ),
            entry("81234567890123456789", format = "CODE_128"),
            entry("01" + gtin + "17260131" + "10LOT2026A" + "\u001D" + "21SN0001XYZ",
                format = "DATA_MATRIX"),
            entry("6923450657714", format = "EAN_13", note = "牛奶條碼"),
            entry("CODE128-00001", format = "CODE_128"),
            entry("只是一些文字，隨手記下"),
            entry("https://site9.example.org/path/9"),
            entry("DM-PAYLOAD-7788", format = "DATA_MATRIX")
        )
        val queries = listOf(
            "", " ", "-", "zzzq", "微信", "支付寶", "雲閃付", "收款",
            "藥品", "醫療", "UDI", "登錄", "登錄授權", "登錄授權碼",
            "網址", "連結", "WiFi", "無線", "名片", "聯繫人", "電話",
            "郵件", "電郵", "短信", "位置", "地點", "日曆", "事件",
            "加密", "加密信封", "文字", "條碼", "EAN", "QR", "CODE128",
            "CODE-128", "code 128", "星巴克", "692345", "６９２３４５",
            "ｗｉｆｉ", "微", "信", "收", "款", "碼", "家", "牛奶",
            "13800138", "外灘", "牙醫", "example", "http", "login",
            "Discord", "Steam", "QQ", "ＷＩＦＩ"
        )
        val prepared = queries.associateWith { HistorySearchLogic.prepare(it) }
        for (e in corpus) {
            for (q in queries) {
                assertEquals(
                    "entry=[${e.content.take(30)}] query=[$q]",
                    referenceMatches(e, q),
                    HistorySearchLogic.matches(e, prepared.getValue(q))
                )
                // The two-arg form is the same call through prepare.
                assertEquals(
                    "two-arg entry=[${e.content.take(30)}] query=[$q]",
                    referenceMatches(e, q),
                    HistorySearchLogic.matches(e, q)
                )
            }
        }
    }

    @Test
    fun filterWithPreparedQueryMatchesOldFilterResults() {
        // HistoryLogic.filter prepares once internally; the
        // visible list must be identical to filtering with the
        // per-entry two-arg call.
        val corpus = listOf(
            entry("https://www.example.com/x"),
            entry("WIFI:T:WPA;S:星巴克;P:pw;;"),
            entry("6923450657714", format = "EAN_13"),
            entry("https://login.weixin.qq.com/qrcode/AbCdEf123"),
            entry("只是文字")
        )
        for (q in listOf("微信", "星巴克", "zzzq", "692345", "網址")) {
            val viaFilter = com.tuxunqr.android.data.HistoryLogic.filter(
                corpus, com.tuxunqr.android.data.HistoryLogic.Mode.ALL,
                null, q
            )
            val byHand = corpus.filter { HistorySearchLogic.matches(it, q) }
                .sortedByDescending { it.timestamp }
            assertEquals(byHand.map { it.id }, viaFilter.map { it.id })
        }
    }
}
