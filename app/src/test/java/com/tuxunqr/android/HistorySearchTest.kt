package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * History search drill (v1.0.158): the probe corpus from the
 * batch-52 bench (480 fillers + planted targets) as a standing
 * test. The pre-fix filter failed 14 of these 23 find-it
 * scenarios; every one must stay findable, the old rule's hit
 * set must stay a subset (search only ever widened), and label
 * searches must not spray false positives over the fillers.
 */
class HistorySearchTest {

    private var nextId = 0L
    private fun entry(
        content: String,
        format: String? = "QR_CODE",
        note: String = "",
        kind: String = HistoryEntry.KIND_SCAN
    ): HistoryEntry = HistoryEntry(
        id = nextId++,
        kind = kind,
        content = content,
        format = format,
        timestamp = 1_700_000_000_000L + nextId * 1000L,
        note = note
    )

    private class Corpus(val entries: List<HistoryEntry>) {
        val byLabel = HashMap<String, HistoryEntry>()
        fun target(label: String): HistoryEntry = byLabel.getValue(label)
    }

    private fun buildCorpus(): Corpus {
        nextId = 0L
        val list = ArrayList<HistoryEntry>()
        for (i in 0 until 480) {
            when (i % 6) {
                0 -> list += entry("https://site$i.example.org/path/$i")
                1 -> list += entry("隨手記下的文字 $i 號備忘")
                2 -> list += entry("69012345%04d".format(i * 7 % 10000), format = "EAN_13")
                3 -> list += entry("WIFI:T:WPA;S:鄰居家網路$i;P:pw$i;;")
                4 -> list += entry("產品說明書連結 https://manual$i.vendor.net/doc")
                else -> list += entry("CODE128-%05d".format(i), format = "CODE_128")
            }
        }
        val corpus = Corpus(list)
        fun plant(label: String, e: HistoryEntry) {
            list += e
            corpus.byLabel[label] = e
        }
        plant("wifiHome", entry("WIFI:T:WPA;S:我家書房;P:homepw123;;", note = "家裡的網"))
        plant("wifiCafe", entry("WIFI:T:WPA;S:星巴克咖啡;P:cafepw;;"))
        plant(
            "contactZhang",
            entry("BEGIN:VCARD\nVERSION:3.0\nFN:張三\nTEL;TYPE=CELL:13800138000\nEND:VCARD")
        )
        plant("barcodeMilk", entry("6923450657714", format = "EAN_13", note = "牛奶條碼"))
        plant("alipayCode", entry("https://qr.alipay.com/fkx08169abc123def"))
        plant("wechatPayCode", entry("wxp://f2f0randompaycode123"))
        val emvBody = "000201" + "1518" + "622202123456789012" + "5802CN"
        val emv = emvBody + "6304" + "%04X".format(
            PaymentCodeLogic.crc16Ccitt(emvBody + "6304")
        )
        plant("unionPayCode", entry(emv))
        plant("loginWechat", entry("https://login.weixin.qq.com/qrcode/AbCdEf123"))
        plant("urlExample", entry("https://www.example.com/products?id=42"))
        plant("phoneEntry", entry("tel:13912345678"))
        plant("smsEntry", entry("smsto:10086:查詢餘額"))
        plant("geoEntry", entry("geo:31.2304,121.4737?q=外灘"))
        plant("mailEntry", entry("mailto:someone@sample.net?subject=你好"))
        plant(
            "eventEntry",
            entry("BEGIN:VEVENT\nSUMMARY:牙醫覆診\nDTSTART:20261205T020000Z\nDTSTAMP:20261201T000000Z\nEND:VEVENT")
        )
        plant("noteTarget", entry("https://plain-link.org/x", note = "給媽媽的藥單"))
        plant("dmEntry", entry("DM-PAYLOAD-7788", format = "DATA_MATRIX"))
        plant("encryptedEntry", entry("TXE1:AAAABBBBCCCCDDDD"))
        return corpus
    }

    private fun search(corpus: Corpus, query: String): List<HistoryEntry> =
        HistoryLogic.filter(corpus.entries, HistoryLogic.Mode.ALL, null, query)

    @Test
    fun scenarioTableAllFindable() {
        val corpus = buildCorpus()
        val scenarios = listOf(
            Triple("星巴克", "wifiCafe", "SSID 品牌找 WiFi"),
            Triple("wifi", "wifiHome", "關鍵字找 WiFi"),
            Triple("牛奶", "barcodeMilk", "備註詞找條碼"),
            Triple("692345", "barcodeMilk", "半角數字片段找條碼"),
            Triple("６９２３４５", "barcodeMilk", "全角數字片段找條碼"),
            Triple("ｗｉｆｉ", "wifiHome", "全角字母找 WiFi"),
            Triple("支付寶", "alipayCode", "品牌名找支付寶收款碼"),
            Triple("微信", "wechatPayCode", "品牌名找微信收款碼"),
            Triple("微信", "loginWechat", "平台名找登錄條目"),
            Triple("雲閃付", "unionPayCode", "品牌名找銀聯碼"),
            Triple("名片", "contactZhang", "類型名找 vCard"),
            Triple("張三", "contactZhang", "姓名找名片"),
            Triple("example.com", "urlExample", "域名找網址"),
            Triple("電話", "phoneEntry", "類型名找 tel 條目"),
            Triple("短信", "smsEntry", "類型名找 smsto 條目"),
            Triple("位置", "geoEntry", "類型名找 geo 條目"),
            Triple("郵件", "mailEntry", "類型名找 mailto 條目"),
            Triple("日曆", "eventEntry", "類型名找事件條目"),
            Triple("藥單", "noteTarget", "備註找條目"),
            Triple("EAN", "barcodeMilk", "格式名找條碼"),
            Triple("Data Matrix", "dmEntry", "格式名找 DM"),
            Triple("加密", "encryptedEntry", "類型名找信封條目"),
            Triple("登錄授權", "loginWechat", "類型名找登錄條目")
        )
        for ((query, label, desc) in scenarios) {
            val target = corpus.target(label)
            assertTrue(
                "$desc：搜「$query」應找到 $label",
                search(corpus, query).any { it.id == target.id }
            )
        }
    }

    @Test
    fun labelSearchesDoNotSprayFillers() {
        val corpus = buildCorpus()
        // Type/brand label searches land exactly on their target:
        // no filler classifies as phone / alipay / contact / geo.
        assertEquals(
            listOf(corpus.target("phoneEntry").id),
            search(corpus, "電話").map { it.id }
        )
        assertEquals(
            listOf(corpus.target("alipayCode").id),
            search(corpus, "支付寶").map { it.id }
        )
        assertEquals(
            listOf(corpus.target("contactZhang").id),
            search(corpus, "名片").map { it.id }
        )
        assertEquals(
            listOf(corpus.target("unionPayCode").id),
            search(corpus, "雲閃付").map { it.id }
        )
        assertEquals(
            listOf(corpus.target("geoEntry").id),
            search(corpus, "位置").map { it.id }
        )
    }

    /** The pre-v1.0.158 rule, restated: content/note substring
     *  (case-insensitive) plus the login platform face. */
    private fun oldRule(entry: HistoryEntry, query: String): Boolean =
        query.isBlank() ||
            entry.content.contains(query, ignoreCase = true) ||
            entry.note.contains(query, ignoreCase = true) ||
            LoginAuthLogic.matchesQuery(entry.content, query)

    @Test
    fun oldHitSetIsSubsetOfNew() {
        val corpus = buildCorpus()
        val queries = listOf(
            "星巴克", "wifi", "WIFI", "牛奶", "692345", "張三",
            "example.com", "微信", "登錄授權", "藥單", "site1",
            "鄰居家", "文字", "manual", "CODE128", "不存在的xyz"
        )
        for (q in queries) {
            val newHits = search(corpus, q).map { it.id }.toSet()
            for (e in corpus.entries) {
                if (oldRule(e, q)) {
                    assertTrue(
                        "舊口徑搜「$q」命中的 ${e.id} 在新口徑丟了",
                        e.id in newHits
                    )
                }
            }
        }
    }

    @Test
    fun normalizeFoldsFullWidth() {
        assertEquals("692345", HistorySearchLogic.normalize("６９２３４５"))
        assertEquals("wifi", HistorySearchLogic.normalize("ｗｉｆｉ"))
        assertEquals("WIFI:T", HistorySearchLogic.normalize("ＷＩＦＩ：Ｔ"))
        assertEquals("a b", HistorySearchLogic.normalize("a　b"))
        assertEquals("已半角 abc 123", HistorySearchLogic.normalize("已半角 abc 123"))
        assertEquals("中文不變", HistorySearchLogic.normalize("中文不變"))
    }

    @Test
    fun formatNameCompactVariantsAllHit() {
        val corpus = buildCorpus()
        val code128Filler = corpus.entries.first { it.format == "CODE_128" }
        for (q in listOf("code128", "CODE-128", "Code 128", "code 128")) {
            assertTrue(
                "搜「$q」應命中 Code 128 條目",
                search(corpus, q).any { it.id == code128Filler.id }
            )
        }
        // EAN-13 written three ways finds the milk barcode.
        for (q in listOf("ean13", "EAN-13", "ean 13")) {
            assertTrue(
                "搜「$q」應命中牛奶條碼",
                search(corpus, q).any { it.id == corpus.target("barcodeMilk").id }
            )
        }
    }

    @Test
    fun barcodeLabelFindsOneDimensionalOnly() {
        val corpus = buildCorpus()
        val hits = search(corpus, "條碼")
        assertTrue(hits.any { it.id == corpus.target("barcodeMilk").id })
        assertTrue(hits.all { it.format in setOf(
            "EAN_13", "EAN_8", "UPC_A", "UPC_E",
            "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR"
        ) || it.note.contains("條碼") || it.content.contains("條碼") })
        assertFalse(hits.any { it.id == corpus.target("dmEntry").id })
    }
}
