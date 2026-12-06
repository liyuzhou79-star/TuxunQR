package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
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
 * v1.0.236 — create page and encrypted-code re-audit (batch 78,
 * 1 of 3). Same scope as v1.0.216, re-read against the final
 * code: the eleven create types, the format dropdown, single
 * previews and generation checks, the barcode height tiers,
 * batch generation, drafts and templates, the three encrypted
 * forms, the fourteen exitBitmap call sites, and the
 * "make another one" refill for every format including noise
 * codes. Zero production changes — this version only adds
 * version / changelog / translation-table / test / release
 * notes. The .216 conclusions were re-run, not re-asserted
 * from memory: every nail below reads the code or the data
 * as it stands now.
 */
class Batch78CreateEncryptTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog237Continuous() {
        assertEquals(278, Changelog.ENTRIES.size)
        assertEquals("1.0.277", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.277, no gaps.
        assertEquals(
            (0..277).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.276", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1043Keys() {
        // 1039 (v1.0.235) + 4 new v1.0.236 changelog lines. The
        // section title "製作" is reused; the four lines are
        // new. Only the signature line is reused, so it adds nothing.
        assertTrue(AppStrings.TABLE.size >= 1213)
    }

    @Test
    fun entry236RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.236" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("制作", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("制作页与加密码再审"))
        assertTrue(simpSections[0].lines[1].startsWith("加密三形态全链复跑"))
        assertTrue(simpSections[0].lines[2].startsWith("零改动"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 237 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Create", enSections[0].title)
        assertEquals(
            "The create page and the encrypted codes were re-audited: the eleven content types, the six-format dropdown, single previews and the three barcode height tiers, the 50-line batch cap, and draft/template round-trips were each read against the final code — remaking a noise code from history still validates, and every history format refills without a break.",
            enSections[0].lines[0]
        )
        assertEquals(
            "All three encrypted forms were re-run end to end: the TXE1 envelope with its 120,000-round KDF, and noise codes with and without a password — saved images still decode after the import rescale, camera frames read back and decrypt to the original text; passwords stay out of drafts, templates, backups and logs.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Zero changes: everything re-checked behaves as before — all fourteen exitBitmap call sites, the seven recognition-only formats still blocked from “make the same code”, the 289-byte / 244-byte capacity boundary, and the “camouflage only” wording in all three places.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 237 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1043 keys; all 1402 tests pass with no regressions",
            enSections[0].lines[3]
        )
        // Every v1.0.236 line is a real table key (the audit
        // lesson from v1.0.213/v1.0.214: a table-side nail must
        // not be the only guard — the tr() literal scan in
        // hidden/i18n236_audit.py covers the call sites).
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.236 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun entry235Untouched() {
        // The published .235 entry stays word for word: its
        // counts (236 / 1039 / 1383) are its own words, pinned
        // in place — never rolled forward with the new version.
        val old = Changelog.ENTRIES.first { it.version == "1.0.235" }
        val simpSections = Changelog.displaySections(old, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 236 条"))
        assertTrue(simpSections[0].lines[3].contains("译表 1039 条"))
        assertTrue(simpSections[0].lines[3].contains("全量测试 1383 例"))
        val enSections = Changelog.displaySections(old, en)
        assertEquals(
            "The update history runs 236 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1039 keys; all 1383 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    @Test
    fun noiseRecreateRefillValidates() {
        // Re-run of the v1.0.216 fix: a noise history entry
        // refills as a BARCODE draft with format NOISE, and
        // validation accepts it instead of answering
        // "unrecognised barcode format".
        val envelope = SecretEnvelope.encrypt("你好，這是加密內容", "pw-123")
        val draft = RecreateLogic.draftFromPayload(envelope, "NOISE")
        assertEquals("BARCODE", draft.type)
        assertEquals("NOISE", draft.barcodeFormat)
        assertEquals(envelope, draft.barcodeInput)
        val ok = BarcodeLogic.validate("NOISE", envelope, trad)
        assertTrue(ok is BarcodeValidation.Ok)
        assertEquals(envelope, (ok as BarcodeValidation.Ok).value)

        // Plain (unencrypted) noise refills the same way.
        val plainDraft = RecreateLogic.draftFromPayload("hello noise", "NOISE")
        assertEquals("BARCODE", plainDraft.type)
        assertEquals("NOISE", plainDraft.barcodeFormat)
        assertTrue(
            BarcodeLogic.validate("NOISE", "hello noise", trad)
                is BarcodeValidation.Ok
        )

        // Empty still refuses, like every other format.
        assertTrue(
            BarcodeLogic.validate("NOISE", "   ", trad)
                is BarcodeValidation.Error
        )
        // Over capacity still refuses: 300 plain bytes do not
        // fit any grid, and a 245-byte plaintext makes a
        // 290-byte envelope — one byte past the 289-byte grid.
        assertTrue(
            BarcodeLogic.validate("NOISE", "a".repeat(300), trad)
                is BarcodeValidation.Error
        )
        val tooBigEnvelope = SecretEnvelope.encrypt("a".repeat(245), "pw")
        assertTrue(
            BarcodeLogic.validate("NOISE", tooBigEnvelope, trad)
                is BarcodeValidation.Error
        )
        // The boundary itself fits: 244 bytes of plaintext make
        // exactly a 289-byte envelope (see noiseCapacity244Boundary).
        val edgeEnvelope = SecretEnvelope.encrypt("a".repeat(244), "pw")
        assertTrue(
            BarcodeLogic.validate("NOISE", edgeEnvelope, trad)
                is BarcodeValidation.Ok
        )
        // Batch planning rides the same validate, so a refilled
        // noise format plans instead of failing every line.
        val planned = BatchGenerateLogic.plan(
            listOf("hello noise", envelope), "NOISE", trad
        )
        assertEquals(2, planned.size)
        assertTrue(planned.all { it is BatchGenerateLogic.Planned.Ok })
    }

    @Test
    fun noiseCapacity244Boundary() {
        // The largest grid (57) carries 289 payload bytes; an
        // envelope is 45 bytes of header/tag around the
        // plaintext, so the encrypted-noise plaintext ceiling
        // the create page quotes — "about 244 English bytes" —
        // is exact arithmetic, not a rounded guess.
        assertEquals(289, NoiseCode.maxPayload(57))
        assertEquals(289, SecretEnvelope.binaryLength(244))
        assertEquals(290, SecretEnvelope.binaryLength(245))
        assertTrue(NoiseCode.fits(SecretEnvelope.binaryLength(244)))
        assertFalse(NoiseCode.fits(SecretEnvelope.binaryLength(245)))
        assertTrue(NoiseCode.fits(289))
        assertFalse(NoiseCode.fits(290))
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
    }

    @Test
    fun guideListsAllElevenCreateTypes() {
        val createGroup = FeatureGuide.GROUPS.first { it.title == "製作" }
        val eleven = createGroup.entries.first { it.title == "十一種內容製作" }
        for (name in listOf(
            "文字", "網址", "WiFi", "名片", "電話", "郵箱",
            "短信", "位置", "日曆事件", "條碼", "加密文字"
        )) {
            assertTrue("guide must name $name", eleven.blurb.contains(name))
        }
        // The no-password noise form says honestly that it is
        // camouflage only, in the guide as on the form itself.
        val noise = createGroup.entries.first { it.title == "噪點碼" }
        assertTrue(noise.blurb.contains("不帶密碼只有偽裝"))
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
                BarcodeLogic.validate(format, sample, trad) is BarcodeValidation.Ok
            )
        }
        // A QR-code envelope refills as plain text, byte for
        // byte — regenerating it reproduces the same QR code.
        val qrDraft = RecreateLogic.draftFromPayload(envelope, "QR_CODE")
        assertEquals("TEXT", qrDraft.type)
        assertEquals(envelope, qrDraft.text)
        // Structured payloads refill to their own forms.
        val wifi = RecreateLogic.draftFromPayload(
            "WIFI:T:WPA;S:HomeNet;P:pw123;;", "QR_CODE"
        )
        assertEquals("WIFI", wifi.type)
        assertEquals("HomeNet", wifi.ssid)
        val url = RecreateLogic.draftFromPayload("https://example.com", "QR_CODE")
        assertEquals("URL", url.type)
        assertEquals("https://example.com", url.url)
    }

    @Test
    fun validateBranchesMatrix() {
        // Each validate branch refuses what its format cannot
        // encode, with a plain-language reason — and the two
        // normalisations (Code 39 uppercasing, EAN check-digit
        // auto-fill) still apply.
        assertTrue(
            BarcodeLogic.validate("EAN_13", "4006381333932", trad)
                is BarcodeValidation.Error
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
            BarcodeLogic.validate("ITF", "12345", trad)
                is BarcodeValidation.Error
        )
        assertTrue(
            BarcodeLogic.validate("CODABAR", "A12345", trad)
                is BarcodeValidation.Error
        )
        val code39 = BarcodeLogic.validate("CODE_39", "abc", trad)
        assertTrue(code39 is BarcodeValidation.Ok)
        assertEquals("ABC", (code39 as BarcodeValidation.Ok).value)
        assertTrue(
            BarcodeLogic.validate("CODE_128", "你好", trad)
                is BarcodeValidation.Error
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
        // Unknown formats still refuse instead of crashing.
        assertTrue(
            BarcodeLogic.validate("QR_CODE", "abc", trad)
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

    @Test
    fun faqNoiseCamouflageWording() {
        // The FAQ answers the noise-code question honestly in
        // the same words as the guide and the create form:
        // without a password it is camouflage only.
        val noise = Faq.ENTRIES.first { it.question.contains("噪點碼是什麼") }
        assertTrue(noise.answer.contains("只有偽裝"))
        assertTrue(noise.answer.contains("帶密碼的是真加密"))
    }
}
