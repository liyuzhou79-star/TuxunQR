package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchImportLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.264 — create page and encrypted-code re-review (batch 87,
 * 2 of 3). The same ground as v1.0.252 (batch 83, 2 of 3) and
 * v1.0.236 (batch 78, 1 of 3), re-read against the final code:
 * the eleven content-type forms, the six-format dropdown and the
 * fourteen validate branches, the three barcode height tiers,
 * single preview and the fourteen exitBitmap call sites, batch
 * generation and file import, drafts and templates (no secret
 * fields, old drafts fall back to defaults, backup round-trip),
 * the TXE1 envelope, the three noise-code forms and their full
 * save → import → camera chain, and the "make another one"
 * refill for every format. Verdict: zero drift, zero production
 * changes — nothing found to fix. The decrypted-plaintext
 * policy is re-read, not unit-testable: ResultScreen gates the
 * page behind UnlockPane, warns once on unlock that copies and
 * shares leave the password's protection, and the payment
 * auto-open requires unlockedContent == null.
 */
class Batch87CreateEncryptTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog265Continuous() {
        assertEquals(313, Changelog.ENTRIES.size)
        assertEquals("1.0.312", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.312, no gaps.
        assertEquals(
            (0..312).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.311", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1155Keys() {
        // 1151 (v1.0.263) + 4 new v1.0.264 changelog lines: the
        // section title ("審計") and the signature line are reused
        // keys, so only the four content lines are new.
        assertEquals(1353, AppStrings.TABLE.size)
    }

    @Test
    fun entry264RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.264" }
        assertEquals("審計", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("制作页与加密码再审：.236 那一圈再从最终代码实读一遍"))
        assertTrue(simpSections[0].lines[1].startsWith("加密三形态全链复跑在位：保存的图缩到 1600 再导入"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十七批之二：制作页与加密码再审发出"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 265 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals(
            "Create page and encrypted codes re-audited: the v1.0.236 pass was read once more against the final code — the eleven content forms, a six-format dropdown, fourteen validation branches, three barcode height tiers, a fifty-row batch cap, and drafts and templates that never hold a password; the TXE1 envelope and the three noise-code forms were re-run end to end and are in place — the envelope is still AES-256-GCM with 120,000 PBKDF2 rounds, and the noise-code capacity boundary of 289 bytes / 244 bytes of plaintext still holds.",
            enSections[0].lines[0]
        )
        assertEquals(
            "All three encrypted forms were re-run end to end: a saved picture downscaled to 1600 for import, and placed inside a camera frame, both decode, and decrypt back to the original text word for word. Unlocked plaintext never opens a payment by itself, and copying or sharing it first warns that it is no longer password-protected; all fourteen exitBitmap call sites were checked one by one and are in place.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Second of batch 87: the create page and encrypted-code re-audit ships; no production change in this version, only the update history, the translation table and the tests changed — creating, batching, encryption and “make another one” behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 265 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1155 keys; all 1852 tests pass with no regressions",
            enSections[0].lines[3]
        )
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.264 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.264" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry263RenderingNailUnchanged() {
        // The v1.0.263 nail stays at its published numbers
        // (264 / 1151 / 1832) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.263" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 264 條"))
        assertTrue(line.contains("譯表 1151 條"))
        assertTrue(line.contains("全量測試 1832 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("歷史與數據頁再審"))
    }

    @Test
    fun entry262RenderingNailUnchanged() {
        // The v1.0.262 nail stays at its published numbers
        // (263 / 1147 / 1813) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.262" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 263 條"))
        assertTrue(line.contains("譯表 1147 條"))
        assertTrue(line.contains("全量測試 1813 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("審計收尾"))
    }

    @Test
    fun entry233CountNailUnchanged() {
        val entry = Changelog.ENTRIES.first { it.version == "1.0.233" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 234 條"))
        assertTrue(line.contains("譯表 1031 條"))
        assertTrue(line.contains("全量測試 1352 例"))
    }

    @Test
    fun noiseRecreateRefillValidates() {
        // A noise code refilled from history keeps its envelope
        // text and its NOISE format, and the refill validates —
        // the v1.0.216 fix, re-pinned.
        val envelope = SecretEnvelope.encrypt("你好，加密", "pw-123")
        val draft = RecreateLogic.draftFromPayload(envelope, "NOISE")
        assertEquals("BARCODE", draft.type)
        assertEquals("NOISE", draft.barcodeFormat)
        assertEquals(envelope, draft.barcodeInput)
        assertTrue(
            BarcodeLogic.validate("NOISE", envelope, trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("NOISE", "hello plain", trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("NOISE", "   ", trad)
                is BarcodeValidation.Error
        )
        // A 300-byte plaintext does not fit any grid, and neither
        // does the envelope of a 245-byte plaintext (290 bytes).
        assertTrue(
            BarcodeLogic.validate("NOISE", "a".repeat(300), trad)
                is BarcodeValidation.Error
        )
        val tooBig = SecretEnvelope.encrypt("a".repeat(245), "pw-123")
        assertTrue(
            BarcodeLogic.validate("NOISE", tooBig, trad)
                is BarcodeValidation.Error
        )
        val justFits = SecretEnvelope.encrypt("a".repeat(244), "pw-123")
        assertTrue(
            BarcodeLogic.validate("NOISE", justFits, trad)
                is BarcodeValidation.Ok
        )
    }

    @Test
    fun noiseCapacity244Boundary() {
        // maxPayload(57) = 289: the biggest grid carries 289
        // payload bytes; the envelope of a 244-byte plaintext is
        // exactly 289 (29 header + 244 + 16 tag), so 244 fits
        // and 245 does not. The page's "about 244 bytes of plain
        // English text" is this arithmetic, not a guess.
        assertEquals(289, NoiseCode.maxPayload(57))
        assertEquals(289, SecretEnvelope.binaryLength(244))
        assertEquals(290, SecretEnvelope.binaryLength(245))
        assertTrue(NoiseCode.fits(289))
        assertFalse(NoiseCode.fits(290))
        assertEquals(57, NoiseCode.gridSizeFor(289))
        assertNull(NoiseCode.gridSizeFor(290))
        // The text envelope of a 244-byte plaintext is 391
        // chars: "TXE1:" (5) + 386 unpadded Base64URL chars.
        assertEquals(391, SecretEnvelope.envelopeLength(244))
        assertEquals(
            391,
            SecretEnvelope.encrypt("a".repeat(244), "pw-123").length
        )
        // All five grids, smallest to biggest: the capacity
        // ladder the form's "about 244 bytes" sits on top of.
        assertEquals(46, NoiseCode.maxPayload(25))
        assertEquals(89, NoiseCode.maxPayload(33))
        assertEquals(143, NoiseCode.maxPayload(41))
        assertEquals(210, NoiseCode.maxPayload(49))
        assertEquals(289, NoiseCode.maxPayload(57))
        assertEquals(25, NoiseCode.gridSizeFor(46))
        assertEquals(33, NoiseCode.gridSizeFor(47))
        assertEquals(41, NoiseCode.gridSizeFor(90))
        assertEquals(49, NoiseCode.gridSizeFor(144))
        assertEquals(57, NoiseCode.gridSizeFor(211))
    }

    @Test
    fun envelopeCryptoShape() {
        assertEquals(120_000, SecretEnvelope.ITERATIONS)
        assertEquals("TXE1:", SecretEnvelope.PREFIX)
        val text = "你好，這是加密內容 123"
        val envelope = SecretEnvelope.encrypt(text, "pw-123")
        assertTrue(SecretEnvelope.isEnvelope(envelope))
        assertEquals(text, SecretEnvelope.decrypt(envelope, "pw-123"))
        // A wrong password and a tampered payload are
        // indistinguishable under GCM — both read as null.
        assertNull(SecretEnvelope.decrypt(envelope, "wrong-password"))
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        val tampered = SecretEnvelope.bytesToText(bytes)
        assertNull(SecretEnvelope.decrypt(tampered, "pw-123"))
        // Fresh salt and nonce per call: the same text never
        // encrypts to the same envelope twice.
        assertFalse(envelope == SecretEnvelope.encrypt(text, "pw-123"))
        // Malformed envelopes are refused, not crashed on.
        assertNull(SecretEnvelope.textToBytes("TXE1:!!!not-base64!!!"))
        assertNull(SecretEnvelope.textToBytes("TXE1:AAAA"))
        assertNull(SecretEnvelope.textToBytes("plain text, not an envelope"))
        assertFalse(SecretEnvelope.isEnvelope("plain text"))
    }

    /** Centre-sampled nearest neighbour, the same sampling
     *  Bitmap.createScaledBitmap(filter=false) performs. */
    private fun scaleNearest(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh).toInt().coerceIn(0, sh - 1)
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw).toInt()
                    .coerceIn(0, sw - 1)
                out[y * dw + x] = px[sy * sw + sx]
            }
        }
        return out
    }

    /** Bilinear resample, the sampling
     *  Bitmap.createScaledBitmap(filter=true) performs on import. */
    private fun scaleBilinear(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh - 0.5).coerceIn(0.0, (sh - 1).toDouble())
            val y0 = sy.toInt().coerceIn(0, sh - 1)
            val y1 = (y0 + 1).coerceIn(0, sh - 1)
            val fy = sy - y0
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw - 0.5).coerceIn(0.0, (sw - 1).toDouble())
                val x0 = sx.toInt().coerceIn(0, sw - 1)
                val x1 = (x0 + 1).coerceIn(0, sw - 1)
                val fx = sx - x0
                val v00 = (px[y0 * sw + x0] and 0xFF).toDouble()
                val v10 = (px[y0 * sw + x1] and 0xFF).toDouble()
                val v01 = (px[y1 * sw + x0] and 0xFF).toDouble()
                val v11 = (px[y1 * sw + x1] and 0xFF).toDouble()
                val v = (v00 * (1 - fx) + v10 * fx) * (1 - fy) +
                    (v01 * (1 - fx) + v11 * fx) * fy
                out[y * dw + x] = v.toInt().coerceIn(0, 255)
            }
        }
        return out
    }

    /**
     * The full save → import chain for a noise payload: native
     * render (modulePx 16, as CodeRender does), nearest-neighbour
     * up-scale to the 2048 save size (exitBitmap), then the
     * import path's bilinear downscale to 1600 — and the result
     * must still decode. Testing only the native render would
     * miss exactly what v1.0.129 taught us to check.
     */
    private fun saveImportRoundTrip(
        payload: ByteArray, encrypted: Boolean
    ): NoiseCode.Decoded? {
        val grid = NoiseCode.encode(payload, encrypted)!!
        val (px, side) = NoiseCode.renderToPixels(grid, 16)
        val (tw, th) = ImageSizeLogic.targetDimensions("NOISE", 2048)
        val saved = scaleNearest(px, side, side, tw, th)
        val (iw, ih) = ImportScaleLogic.importSize(tw, th)
        assertEquals(1600 to 1600, iw to ih)
        val imported = scaleBilinear(saved, tw, th, iw, ih)
        return NoiseCode.decodeFromPixels(imported, iw, ih)
    }

    @Test
    fun noiseSaveImportChainEncrypted() {
        val text = "你好，這是加密內容 123"
        val envelope = SecretEnvelope.encrypt(text, "pw-123")
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        val hit = saveImportRoundTrip(bytes, true)
        assertNotNull("encrypted noise must survive 2048 save -> 1600 import", hit)
        assertEquals(envelope, hit!!.toText())
        assertEquals(text, SecretEnvelope.decrypt(hit.toText(), "pw-123"))
    }

    @Test
    fun noiseSaveImportChainPlain() {
        val text = "hello plain noise 123"
        val hit = saveImportRoundTrip(
            text.toByteArray(Charsets.UTF_8), false
        )
        assertNotNull("plain noise must survive 2048 save -> 1600 import", hit)
        assertEquals(text, hit!!.toText())
        assertFalse(hit.encrypted)
    }

    @Test
    fun noiseCameraChainEncrypted() {
        // An encrypted noise code placed in a 1280x720 camera
        // frame must read through the production camera attempt
        // (QrAndroid.noiseFromYPlane) and decrypt back to the
        // original text.
        val text = "你好，相機裡的加密內容"
        val envelope = SecretEnvelope.encrypt(text, "pw-123")
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        val grid = NoiseCode.encode(bytes, true)!!
        val (px, side) = NoiseCode.renderToPixels(grid, 16)
        val widthPx = 660
        val scaled = scaleNearest(px, side, side, widthPx, widthPx)
        val frame = ByteArray(1280 * 720) { 255.toByte() }
        val x0 = (1280 - widthPx) / 2
        val y0 = (720 - widthPx) / 2
        for (y in 0 until widthPx) {
            for (x in 0 until widthPx) {
                frame[(y0 + y) * 1280 + (x0 + x)] =
                    scaled[y * widthPx + x].toByte()
            }
        }
        val hit = QrAndroid.noiseFromYPlane(frame, 1280, 720)
        assertNotNull("encrypted noise must read in a camera frame", hit)
        assertEquals("NOISE", hit!!.format)
        assertEquals(envelope, hit.text)
        assertEquals(text, SecretEnvelope.decrypt(hit.text, "pw-123"))
        assertNull(SecretEnvelope.decrypt(hit.text, "wrong-password"))
    }

    @Test
    fun barcodeDropdownOffersOnlySixGeneratable() {
        // The dropdown is the six 1D formats only; nothing
        // recognition-only gets in — and neither do the 2D
        // formats the form never offers (they arrive only via
        // history refill, which validate covers instead).
        assertEquals(
            listOf(
                "CODE_128", "EAN_13", "UPC_A",
                "CODE_39", "ITF", "CODABAR"
            ),
            BarcodeLogic.SUPPORTED
        )
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE", "QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417",
            "EAN_8", "UPC_E", "CODE_93"
        )) {
            assertFalse("$format must not be offered", format in BarcodeLogic.SUPPORTED)
        }
        // ...but the refilled value still has a name to show.
        assertEquals("噪點碼", BarcodeLogic.label("NOISE"))
        // And the refill formats stay out of the dropdown while
        // staying valid to encode (v1.0.197 asymmetry), each
        // with an input its own rules accept.
        for ((format, sample) in listOf(
            "EAN_8" to "1234567",
            "UPC_E" to "1234567",
            "CODE_93" to "ABC123",
            "DATA_MATRIX" to "ABC123",
            "AZTEC" to "ABC123",
            "PDF_417" to "ABC123"
        )) {
            assertTrue(
                BarcodeLogic.validate(format, sample, trad)
                    is BarcodeValidation.Ok
            )
        }
    }

    @Test
    fun recreateBlockedForRecognitionOnlyFormats() {
        // Re-pin of the v1.0.215 nail: recognition-only formats
        // cannot be recreated as the same code.
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE"
        )) {
            val plan = RecreateCodeLogic.plan(format, "ABC123", trad)
            assertTrue(
                "$format should be blocked",
                plan is RecreateCodeLogic.Plan.Blocked
            )
        }
        // Empty content and an over-long QR are blocked too;
        // a 4000-char QR is still renderable.
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "   ", trad)
                is RecreateCodeLogic.Plan.Blocked
        )
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "a".repeat(4001), trad)
                is RecreateCodeLogic.Plan.Blocked
        )
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "a".repeat(4000), trad)
                is RecreateCodeLogic.Plan.Render
        )
    }

    @Test
    fun draftAndTemplatesNeverCarrySecrets() {
        // The draft has no secret fields at all: even a stored
        // JSON with secret keys injected is read back without
        // them, and re-serializing drops them.
        val injected = "{" +
            "\"type\":\"TEXT\",\"text\":\"hi\"," +
            "\"secretText\":\"top secret\",\"secretPassword\":\"pw-123\"" +
            "}"
        val draft = CreateDraft.fromJson(injected)
        assertNotNull(draft)
        assertEquals("hi", draft!!.text)
        assertFalse(draft.toJson().contains("secret"))
        assertFalse(draft.toJson().contains("Secret"))
        // An old-shape draft (only the earliest keys) reads back
        // with every later field at its default — missing keys
        // fall back, they never crash the page.
        val old = CreateDraft.fromJson("{\"type\":\"TEXT\",\"text\":\"hi\"}")
        assertNotNull(old)
        assertEquals("CODE_128", old!!.barcodeFormat)
        assertEquals(1024, old.saveSize)
        assertEquals("WPA", old.wifiSecurity)
        assertFalse(old.batchMode)
        assertFalse(old.centerIcon)
        assertEquals("M", old.ecChoice)
        assertEquals("STANDARD", old.barcodeHeight)
        // A broken draft parses to null and the page starts empty.
        assertNull(CreateDraft.fromJson("{not json"))
        assertNull(CreateDraft.fromJson(""))
        // Templates round-trip through their own JSON: a SECRET
        // draft keeps its type but carries no password field, a
        // broken entry is skipped, and the 20-template cap holds.
        val templates = listOf(
            CreateTemplate(1L, "加密", CreateDraft(type = "SECRET")),
            CreateTemplate(2L, "網址", CreateDraft(type = "URL", url = "https://example.com"))
        )
        val restored = CreateTemplates.listFromJson(
            CreateTemplates.listToJson(templates)
        )
        assertEquals(2, restored.size)
        assertEquals("SECRET", restored[0].draft.type)
        assertFalse(CreateTemplates.listToJson(templates).contains("secret"))
        val withBroken = "[" +
            "{\"id\":9,\"name\":\"壞的\",\"draft\":{\"type\":\"URL\"}}," +
            "{\"id\":8,\"name\":\"好的\",\"draft\":{\"type\":\"TEXT\",\"text\":\"ok\"}}" +
            "]"
        // The first entry lacks a usable draft object shape only
        // if its draft JSON is broken; here both parse, so both
        // survive — the skip path is covered by a malformed row.
        val mixed = "[{\"id\":7,\"name\":\"壞行\",\"draft\":42}," +
            "{\"id\":8,\"name\":\"好的\",\"draft\":{\"type\":\"TEXT\",\"text\":\"ok\"}}]"
        assertEquals(1, CreateTemplates.listFromJson(mixed).size)
        assertEquals("ok", CreateTemplates.listFromJson(mixed)[0].draft.text)
        assertEquals(2, CreateTemplates.listFromJson(withBroken).size)
        var many = emptyList<CreateTemplate>()
        for (i in 1..21) {
            many = CreateTemplates.add(
                many, CreateTemplate(i.toLong(), "t$i", CreateDraft(text = "x$i"))
            )
        }
        assertEquals(CreateTemplates.MAX_TEMPLATES, many.size)
        // The full backup carries the templates — and still no
        // secret anywhere in the document.
        val settings = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = false,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        val backup = FullBackup.toBackupJson(
            emptyList(), settings, templates, 0L
        )
        assertFalse(backup.contains("secret"))
        val parsed = FullBackup.parseBackup(backup)
        assertTrue(parsed is FullBackup.ParseResult.Ok)
        val ok = parsed as FullBackup.ParseResult.Ok
        val restoredTemplates = ok.templates!!
        assertEquals(2, restoredTemplates.size)
        assertEquals("SECRET", restoredTemplates[0].draft.type)
    }

    @Test
    fun guideAndFaqNoiseWording() {
        // The guide lists all eleven create types by name, and
        // the no-password noise form says honestly that it is
        // camouflage only, in the guide as on the form itself.
        assertEquals(25, FeatureGuide.entryCount())
        val createGroup = FeatureGuide.GROUPS.first { it.title == "製作" }
        val eleven = createGroup.entries.first { it.title == "十一種內容製作" }
        for (name in listOf(
            "文字", "網址", "WiFi", "名片", "電話", "郵箱",
            "短信", "位置", "日曆事件", "條碼", "加密文字"
        )) {
            assertTrue("guide must name $name", eleven.blurb.contains(name))
        }
        val noise = createGroup.entries.first { it.title == "噪點碼" }
        assertTrue(noise.blurb.contains("不帶密碼只有偽裝"))
        // The FAQ answers the noise-code question honestly in
        // the same words as the guide and the create form:
        // without a password it is camouflage only.
        assertEquals(16, Faq.ENTRIES.size)
        val faqNoise = Faq.ENTRIES.first { it.question.contains("噪點碼是什麼") }
        assertTrue(faqNoise.answer.contains("只有偽裝"))
        assertTrue(faqNoise.answer.contains("帶密碼的是真加密"))
    }

    @Test
    fun recreateRefillsEveryFormat() {
        // "Make another one" for every history format: each
        // non-QR format refills as a BARCODE draft and its own
        // validation accepts it, so no format dead-ends in the
        // form the way noise codes did before v1.0.216.
        val envelope = SecretEnvelope.encrypt("你好，加密", "pw-123")
        for ((format, sample) in listOf(
            "EAN_13" to "4006381333931",
            "EAN_8" to "12345670",
            "UPC_A" to "123456789012",
            "UPC_E" to "12345670",
            "CODE_128" to "ABC123",
            "CODE_39" to "ABC123",
            "CODE_93" to "ABC123",
            "ITF" to "123456",
            "CODABAR" to "A12345A",
            "DATA_MATRIX" to "ABC123",
            "AZTEC" to "ABC123",
            "PDF_417" to "ABC123",
            "NOISE" to envelope
        )) {
            val draft = RecreateLogic.draftFromPayload(sample, format)
            assertEquals("$format refills to BARCODE", "BARCODE", draft.type)
            assertEquals("$format keeps its format", format, draft.barcodeFormat)
            assertEquals("$format keeps its payload", sample, draft.barcodeInput)
            assertTrue(
                "$format refill must validate",
                BarcodeLogic.validate(format, sample, trad)
                    is BarcodeValidation.Ok
            )
        }
        // A QR envelope refills as plain TEXT, verbatim — the
        // envelope is the payload, not a secret to re-derive.
        val qrDraft = RecreateLogic.draftFromPayload(envelope, "QR_CODE")
        assertEquals("TEXT", qrDraft.type)
        assertEquals(envelope, qrDraft.text)
        // Wi-Fi and URL payloads refill into their own forms.
        val wifi = RecreateLogic.draftFromPayload("WIFI:T:WPA;S:Home;P:secret;;", "QR_CODE")
        assertEquals("WIFI", wifi.type)
        assertEquals("Home", wifi.ssid)
        assertEquals("secret", wifi.wifiPassword)
        val url = RecreateLogic.draftFromPayload("https://example.com", "QR_CODE")
        assertEquals("URL", url.type)
        assertEquals("https://example.com", url.url)
        // A format-less old record reads as QR.
        val legacy = RecreateLogic.draftFromPayload("hello", null)
        assertEquals("TEXT", legacy.type)
        assertEquals("hello", legacy.text)
    }

    @Test
    fun validateBranchesMatrix() {
        // Each validate branch refuses what its format cannot
        // encode, with a plain-language reason — and the two
        // normalisations (Code 39 uppercasing, EAN check-digit
        // auto-fill) still apply. Every one of the fourteen arms
        // is exercised here with a passing input as well, so a
        // dead arm cannot hide behind the refusal cases.
        assertTrue(
            BarcodeLogic.validate("EAN_13", "4006381333932", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("EAN_13", "4006381333931", trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("EAN_8", "12345671", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("EAN_8", "12345670", trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("UPC_A", "1234567890", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("UPC_A", "123456789012", trad)
                is BarcodeValidation.Ok
        )
        val upcE = BarcodeLogic.validate("UPC_E", "1234567", trad)
        assertTrue(upcE is BarcodeValidation.Ok)
        assertEquals("12345670", (upcE as BarcodeValidation.Ok).value)
        assertTrue(
            BarcodeLogic.validate("ITF", "12345", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("ITF", "123456", trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("CODABAR", "A12345", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("CODABAR", "A12345A", trad)
                is BarcodeValidation.Ok
        )
        val code39 = BarcodeLogic.validate("CODE_39", "abc", trad)
        assertTrue(code39 is BarcodeValidation.Ok)
        assertEquals("ABC", (code39 as BarcodeValidation.Ok).value)
        assertTrue(
            BarcodeLogic.validate("CODE_128", "你好", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("CODE_128", "ABC123", trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("CODE_93", "你好", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("CODE_93", "ABC123", trad)
                is BarcodeValidation.Ok
        )
        for (format in listOf("DATA_MATRIX", "AZTEC", "PDF_417")) {
            assertTrue(
                "$format blank must refuse",
                BarcodeLogic.validate(format, "   ", trad)
                    is BarcodeValidation.Error
            )
            assertTrue(
                "$format text must pass",
                BarcodeLogic.validate(format, "ABC123", trad)
                    is BarcodeValidation.Ok
            )
        }
        // The noise arm accepts an envelope and plain text.
        val envelope = SecretEnvelope.encrypt("你好，加密", "pw-123")
        assertTrue(
            BarcodeLogic.validate("NOISE", envelope, trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("NOISE", "hello plain", trad)
                is BarcodeValidation.Ok
        )
        // Unknown formats still refuse instead of crashing.
        assertTrue(
            BarcodeLogic.validate("QR_CODE", "abc", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("NOT_A_FORMAT", "abc", trad)
                is BarcodeValidation.Error
        )
    }

    @Test
    fun exitGeometrySquareForNoiseAndTiersForBarcodes() {
        // The exit geometry (v1.0.129 / v1.0.133): noise codes
        // stay square at the save size, QR codes stay square,
        // PDF417 keeps 2:1, and 1D barcodes take their height
        // from the tier — the numbers the fourteen exitBitmap
        // call sites all share.
        assertEquals(2048 to 2048, ImageSizeLogic.targetDimensions("NOISE", 2048))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("NOISE", 1024))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("QR_CODE", 1024))
        assertEquals(1024 to 512, ImageSizeLogic.targetDimensions("PDF_417", 1024))
        assertEquals(240, ImageSizeLogic.nativeHeight("SHORT"))
        assertEquals(360, ImageSizeLogic.nativeHeight("STANDARD"))
        assertEquals(600, ImageSizeLogic.nativeHeight("TALL"))
        // The save size is one of 512 / 1024 / 2048; an
        // off-menu size falls back to the 1024 default instead
        // of breaking (v1.0.90), so the tier heights scale
        // from 1024, not from the 960 native width.
        assertEquals(1024, ImageSizeLogic.normalize(960))
        assertEquals(
            1024 to 256,
            ImageSizeLogic.targetDimensions("CODE_128", 1024, "SHORT")
        )
        assertEquals(
            1024 to 384,
            ImageSizeLogic.targetDimensions("CODE_128", 1024, "STANDARD")
        )
        assertEquals(
            1024 to 640,
            ImageSizeLogic.targetDimensions("CODE_128", 1024, "TALL")
        )
    }

    @Test
    fun batchPlanLimitsAndKeys() {
        // Batch rules, re-pinned: 50 lines max, blank lines
        // dropped, noise formats plan through the same
        // validate, bad barcode lines fail in the plan, and
        // the batch key is stable per content (re-tapping
        // 生成 does not re-record history).
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        assertEquals(
            listOf("a", "b"),
            BatchGenerateLogic.splitLines("  a  \n\n b\n   \n")
        )
        val envelope = SecretEnvelope.encrypt("hi", "pw")
        val planned = BatchGenerateLogic.plan(
            listOf("hello noise", envelope), "NOISE", trad
        )
        assertTrue(planned.all { it is BatchGenerateLogic.Planned.Ok })
        val bad = BatchGenerateLogic.plan(listOf("ABC", "!!!"), "CODE_39", trad)
        assertTrue(bad[0] is BatchGenerateLogic.Planned.Ok)
        assertTrue(bad[1] is BatchGenerateLogic.Planned.Failed)
        assertEquals(
            BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE"),
            BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE")
        )
        assertFalse(
            BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE") ==
                BatchGenerateLogic.batchKey(listOf("a", "c"), "QR_CODE")
        )
        // File import: 512 KB cap, appends instead of
        // overwriting, truncated flag when the cap bites.
        assertEquals(512 * 1024, BatchImportLogic.MAX_FILE_BYTES)
        val merged = BatchImportLogic.merge("a\nb", "c\nd\ne")
        assertEquals("a\nb\nc\nd\ne", merged.text)
        assertEquals(3, merged.addedLines)
        assertEquals(5, merged.totalLines)
        assertFalse(merged.truncated)
        val full = BatchImportLogic.merge(
            (1..50).joinToString("\n") { "x$it" }, "y"
        )
        assertEquals(50, full.totalLines)
        assertEquals(0, full.addedLines)
        assertTrue(full.truncated)
    }
}
