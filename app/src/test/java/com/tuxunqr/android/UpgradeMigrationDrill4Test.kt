package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.140 upgrade-migration drill, round 4: data written by
 * v1.0.113 (the engine-era starting point) read by today's code.
 *
 * Pre-check finding this round is built on: no stored shape has
 * changed since v1.0.113 — the settings snapshot already had all
 * 16 keys (autoOpenPaymentCode was the last, v1.0.105), history
 * entries already carried note (v1.0.51) and pinned (v1.0.81),
 * and the create draft already had barcodeHeight (v1.0.90). So
 * the interesting surface is not fields but DERIVED
 * classification: login-authorisation (v1.0.121, table widened
 * in v1.0.124 and v1.0.138) and payment (v1.0.104) are computed
 * from content at read time, never stored. Entries the era app
 * saved as ordinary rows must gain today's classification
 * retroactively — data older than the feature, classified by
 * the feature anyway.
 *
 * Standard: zero lost, zero crashes. Rounds 1–3 keep running
 * unchanged alongside.
 */
class UpgradeMigrationDrill4Test {

    private val envelope: String =
        SecretEnvelope.encrypt("年代信封內容", "pw-era-113")

    /**
     * A full backup as v1.0.113 would have written it: settings
     * carry all 16 keys of the era, entries mix every field
     * combination the era could produce.
     */
    private val era113Backup: String = """
        {"app":"tuxunqr","kind":"full-backup","version":2,
         "exportedAt":1796000100000,
         "entries":[
           {"id":31,"kind":"scan","content":"https://login.weixin.qq.com/l/AbCdEf123",
            "format":"QR_CODE","timestamp":1796000000000,"favorite":true,
            "note":"年代備註","pinned":true},
           {"id":32,"kind":"scan","content":"https://user.mihoyo.com/qr_code_in_game.html?app_id=12&ticket=xyz",
            "format":"QR_CODE","timestamp":1795999900000,"favorite":false},
           {"id":33,"kind":"scan","content":"https://s.team/q/1/1711614348354244891",
            "format":"QR_CODE","timestamp":1795999800000,"favorite":false},
           {"id":34,"kind":"scan","content":"https://music.163.com/login?codekey=abc123xyz",
            "format":"QR_CODE","timestamp":1795999700000,"favorite":false},
           {"id":35,"kind":"scan","content":"https://wa.me/settings/linked_devices#aaaa,bbbb,cccc,dddd",
            "format":"QR_CODE","timestamp":1795999600000,"favorite":false},
           {"id":36,"kind":"scan","content":"https://qr.alipay.com/fkx1234567890abcdef",
            "format":"QR_CODE","timestamp":1795999500000,"favorite":false},
           {"id":37,"kind":"scan","content":"噪點裡的年代文字",
            "format":"NOISE","timestamp":1795999400000,"favorite":false},
           {"id":38,"kind":"scan","content":"$envelope",
            "format":"QR_CODE","timestamp":1795999300000,"favorite":false},
           {"id":39,"kind":"create","content":"年代純文字",
            "format":null,"timestamp":1795999200000,"favorite":false}
         ],
         "settings":{"theme":"BLUE","vibrateOnScan":false,"soundOnScan":true,
           "invertScan":false,"autoCopyOnScan":true,"autoOpenUrlOnScan":true,
           "continuousAutoSave":false,"viewfinderSize":"LARGE",
           "autoTorchOnLowLight":true,"defaultEcLevel":"H",
           "keepScreenOnScan":false,"powerSaveScan":true,
           "startDestination":"SCAN","appearanceMode":"LIGHT",
           "continuousDedupeOnce":true,"autoOpenPaymentCode":true},
         "templates":[
           {"id":7,"name":"條碼 · 6901234",
            "draft":{"type":"BARCODE","barcodeFormat":"EAN_13",
                     "barcodeInput":"6901234","barcodeHeight":"TALL",
                     "saveSize":2048}}
         ]}
    """.trimIndent()

    private fun eraEntries(): List<HistoryEntry> = listOf(
        HistoryEntry(
            id = 31, kind = HistoryEntry.KIND_SCAN,
            content = "https://login.weixin.qq.com/l/AbCdEf123",
            format = "QR_CODE", timestamp = 1796000000000,
            favorite = true, note = "年代備註", pinned = true
        ),
        HistoryEntry(
            id = 32, kind = HistoryEntry.KIND_SCAN,
            content = "https://user.mihoyo.com/qr_code_in_game.html?app_id=12&ticket=xyz",
            format = "QR_CODE", timestamp = 1795999900000
        ),
        HistoryEntry(
            id = 33, kind = HistoryEntry.KIND_SCAN,
            content = "https://s.team/q/1/1711614348354244891",
            format = "QR_CODE", timestamp = 1795999800000
        ),
        HistoryEntry(
            id = 34, kind = HistoryEntry.KIND_SCAN,
            content = "https://music.163.com/login?codekey=abc123xyz",
            format = "QR_CODE", timestamp = 1795999700000
        ),
        HistoryEntry(
            id = 35, kind = HistoryEntry.KIND_SCAN,
            content = "https://wa.me/settings/linked_devices#aaaa,bbbb,cccc,dddd",
            format = "QR_CODE", timestamp = 1795999600000
        ),
        HistoryEntry(
            id = 36, kind = HistoryEntry.KIND_SCAN,
            content = "https://qr.alipay.com/fkx1234567890abcdef",
            format = "QR_CODE", timestamp = 1795999500000
        ),
        HistoryEntry(
            id = 37, kind = HistoryEntry.KIND_SCAN,
            content = "噪點裡的年代文字",
            format = "NOISE", timestamp = 1795999400000
        ),
        HistoryEntry(
            id = 38, kind = HistoryEntry.KIND_SCAN,
            content = envelope,
            format = "QR_CODE", timestamp = 1795999300000
        ),
        HistoryEntry(
            id = 39, kind = HistoryEntry.KIND_CREATE,
            content = "年代純文字",
            format = null, timestamp = 1795999200000
        )
    )

    // ---- 1. The era backup restores whole ----------------------

    @Test
    fun era113BackupRestoresEverything() {
        val result = FullBackup.parseBackup(era113Backup)
        assertTrue("era backup must parse: $result", result is FullBackup.ParseResult.Ok)
        val ok = result as FullBackup.ParseResult.Ok
        assertEquals(0, ok.skipped)
        assertEquals(eraEntries(), ok.entries)
        // Every era settings value preserved — including the two
        // newest switches set to true. Round 3 pinned the
        // missing-key defaults; this pins that a value the era
        // DID write is never reset by a restore.
        assertNotNull(ok.settings)
        val settings = ok.settings!!
        assertEquals("BLUE", settings.theme)
        assertEquals("LARGE", settings.viewfinderSize)
        assertEquals("H", settings.defaultEcLevel)
        assertEquals("SCAN", settings.startDestination)
        assertEquals("LIGHT", settings.appearanceMode)
        assertTrue(settings.continuousDedupeOnce)
        assertTrue(settings.autoOpenPaymentCode)
        assertTrue(settings.powerSaveScan)
        // Templates: the era draft's non-default height tier and
        // save size ride through untouched.
        assertNotNull(ok.templates)
        assertEquals(1, ok.templates!!.size)
        val draft = ok.templates!![0].draft
        assertEquals("BARCODE", draft.type)
        assertEquals("EAN_13", draft.barcodeFormat)
        assertEquals("TALL", draft.barcodeHeight)
        assertEquals(2048, draft.saveSize)
    }

    @Test
    fun era113EntriesRoundTripByteIdentical() {
        val ok = FullBackup.parseBackup(era113Backup) as FullBackup.ParseResult.Ok
        for (entry in ok.entries) {
            assertEquals(entry, HistoryEntry.fromJson(entry.toJson()))
        }
        // And through the on-disk history file shape as well.
        val text = HistoryEntry.listToJson(ok.entries)
        assertEquals(ok.entries, HistoryEntry.listFromJson(text))
    }

    // ---- 2. Derived classification reaches back ----------------

    @Test
    fun eraLoginEntriesGainTodaysClassification() {
        val ok = FullBackup.parseBackup(era113Backup) as FullBackup.ParseResult.Ok
        val byId = ok.entries.associateBy { it.id }
        // The login feature did not exist in v1.0.113 (it landed
        // in v1.0.121); the era stored this as an ordinary link.
        // Today it classifies as a login payload all the same.
        val wechat = classifyContent(byId[31]!!.content, byId[31]!!.format)
        assertTrue(wechat is ScanContent.LoginAuth)
        assertEquals("微信", (wechat as ScanContent.LoginAuth).platform)
        // Platforms the table only learned in v1.0.124 / v1.0.138
        // classify era entries too — the table reads content,
        // not the age of the row.
        val expected = mapOf(
            32L to "米哈遊",
            33L to "Steam",
            34L to "網易雲音樂",
            35L to "WhatsApp"
        )
        for ((id, platform) in expected) {
            val entry = byId[id]!!
            val classified = classifyContent(entry.content, entry.format)
            assertTrue("$id must classify as login", classified is ScanContent.LoginAuth)
            assertEquals(platform, (classified as ScanContent.LoginAuth).platform)
            assertEquals("登錄授權碼 · $platform", LoginAuthLogic.historySuffix(entry.content))
        }
        // The v1.0.128 history treatment works on era rows:
        // search by platform name finds them, stats count them.
        val found = HistoryLogic.filter(
            ok.entries, HistoryLogic.Mode.ALL, null, "Steam"
        )
        assertEquals(listOf(byId[33]), found)
        val stats = HistoryLogic.stats(ok.entries, todayStartMs = 0L)
        assertEquals(ok.entries.size, stats.total)
        val dist = HistoryLogic.formatDistribution(ok.entries)
        assertEquals(ok.entries.size, dist.sumOf { it.count })
    }

    @Test
    fun eraPaymentAndEnvelopeEntriesKeepTheirOwnClassification() {
        val ok = FullBackup.parseBackup(era113Backup) as FullBackup.ParseResult.Ok
        val byId = ok.entries.associateBy { it.id }
        // Payment vs login stays mutually exclusive on era data.
        val alipay = byId[36]!!
        assertNotNull(PaymentCodeLogic.detect(alipay.content))
        assertNull(LoginAuthLogic.detect(alipay.content))
        assertTrue(classifyContent(alipay.content, alipay.format) !is ScanContent.LoginAuth)
        // The era envelope is still just an envelope today:
        // classified encrypted, openable only with its password.
        val env = byId[38]!!
        assertTrue(classifyContent(env.content, env.format) is ScanContent.Encrypted)
        assertEquals("年代信封內容", SecretEnvelope.decrypt(env.content, "pw-era-113"))
    }

    // ---- 3. Era draft / template shapes on their own -----------

    @Test
    fun eraDraftShapeReadsWhole() {
        val eraDraft = """
            {"type":"BARCODE","barcodeFormat":"EAN_13",
             "barcodeInput":"6901234","barcodeHeight":"TALL",
             "saveSize":2048,"batchMode":true}
        """.trimIndent()
        val draft = CreateDraft.fromJson(eraDraft)
        assertNotNull(draft)
        assertEquals("TALL", draft!!.barcodeHeight)
        assertEquals(2048, draft.saveSize)
        assertTrue(draft.batchMode)
        // Re-serialising keeps the non-default tier (it is only
        // omitted at the default), so the shape stays stable.
        assertTrue(draft.toJson().contains("\"barcodeHeight\":\"TALL\""))
        val templates = CreateTemplates.listFromJson(
            """[{"id":7,"name":"條碼 · 6901234","draft":$eraDraft}]"""
        )
        assertEquals(1, templates.size)
        assertEquals(draft, templates[0].draft)
    }

    // ---- 4. Merging era data into a current history ------------

    @Test
    fun mergingEraBackupKeepsCurrentNotesAndPins() {
        val ok = FullBackup.parseBackup(era113Backup) as FullBackup.ParseResult.Ok
        // A current history that already holds the WeChat login
        // row (same dedupe key) with its own note and pin, plus
        // one unrelated current row.
        val current = listOf(
            HistoryEntry(
                id = 900, kind = HistoryEntry.KIND_SCAN,
                content = "https://login.weixin.qq.com/l/AbCdEf123",
                format = "QR_CODE", timestamp = 1796000000000,
                note = "現行備註", pinned = true
            ),
            HistoryEntry(
                id = 901, kind = HistoryEntry.KIND_SCAN,
                content = "https://example.com/current",
                format = "QR_CODE", timestamp = 1796001000000
            )
        )
        val merged = HistoryBackup.merge(current, ok.entries)
        // The duplicate era row is skipped: the current row keeps
        // its own note and pin, never the era copy's.
        val kept = merged.single { it.id == 900L }
        assertEquals("現行備註", kept.note)
        assertTrue(kept.pinned)
        // The other eight era rows land, with their own fields —
        // the era pinned+noted row was the duplicate, so check a
        // landed row's identity instead: all non-duplicate era
        // contents are present exactly once.
        val contents = merged.map { it.content }
        assertEquals(contents.size, contents.toSet().size)
        assertEquals(current.size + ok.entries.size - 1, merged.size)
        assertTrue(contents.contains("https://s.team/q/1/1711614348354244891"))
    }
}
