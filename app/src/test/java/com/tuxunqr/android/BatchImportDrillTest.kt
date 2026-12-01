package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ScanDedupGate
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.144: the continuous / batch gallery-import drill. A
 * mixed picture set — ordinary, payment, login-authorisation,
 * TXE1 envelope, noise plaintext, noise encrypted, a
 * multi-code picture, a blank, and a duplicate — is fed
 * through the same composition the batch import path uses
 * (per-picture single decode, [GalleryImportLogic.summarize],
 * the [ScanDedupGate] in continuous mode, verbatim history
 * recording), and every class's landing spot and the counts
 * are pinned:
 *
 *  - login payloads classify as LoginAuth (never a plain
 *    openable link, never a payment), and their history entry
 *    is found by the platform name at read time;
 *  - envelopes land as envelopes — the recorded text IS the
 *    ciphertext and neither secret appears anywhere in the
 *    serialised history;
 *  - a multi-code picture contributes exactly one code to a
 *    batch (the marker picker is single-picture import only,
 *    v1.0.143);
 *  - dedupe-once shares one seen-set between camera and
 *    import; with it off, imports always land.
 *
 * The still decode composition mirrors QrAndroid.decodeBitmap's
 * Java branch (QrCodec, then the noise sampler with the same
 * ARGB-to-gray conversion); the native zxing-cpp first pass
 * cannot run on the JVM and stays CI/device territory, as with
 * every still-image test in this suite.
 */
class BatchImportDrillTest {

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()

    private val ordinaryText = "https://example.com/batch-ordinary"
    private val paymentText = "https://qr.alipay.com/fkx123456789"
    private val loginText = "https://login.weixin.qq.com/l/AbCdEf123"
    private val secretPlain = "批量裡的秘密不要存明文"
    private val noisePlainText = "噪點明文一條"
    private val noiseSecret = "噪點裡的秘密"
    private val multiA = "https://example.com/multi-a"
    private val multiB = "https://example.com/multi-b"

    private fun blitQr(
        pixels: IntArray, w: Int, h: Int,
        matrix: BitMatrix, ox: Int, oy: Int
    ) {
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) {
                val px = ox + x
                val py = oy + y
                if (px in 0 until w && py in 0 until h) {
                    pixels[py * w + px] = black
                }
            }
        }
    }

    /** One QR centred on a white square picture. */
    private fun qrPicture(text: String, side: Int = 560): Triple<IntArray, Int, Int> {
        val pixels = IntArray(side * side) { white }
        val matrix = QrCodec.encodeQrMatrix(text, size = 400)
        blitQr(pixels, side, side, matrix, (side - 400) / 2, (side - 400) / 2)
        return Triple(pixels, side, side)
    }

    /** One noise code as an ARGB picture (its renderer speaks
     *  gray; the import path speaks ARGB). */
    private fun noisePicture(
        payload: ByteArray, encrypted: Boolean
    ): Triple<IntArray, Int, Int> {
        val grid = NoiseCode.encode(payload, encrypted)!!
        val (gray, side) = NoiseCode.renderToPixels(grid, 12)
        val pixels = IntArray(gray.size) { i ->
            val g = gray[i]
            (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
        return Triple(pixels, side, side)
    }

    /** The production still composition, Java branch. */
    private fun decodeStill(
        picture: Triple<IntArray, Int, Int>
    ): DecodedCode? {
        val (pixels, w, h) = picture
        QrCodec.decodeFromPixels(pixels, w, h)?.let { return it }
        // QrAndroid.decodeNoise, mirrored: same gray weights,
        // same sampler, same DecodedCode shape.
        val gray = IntArray(pixels.size) { i ->
            val c = pixels[i]
            (((c shr 16) and 0xFF) * 299 +
                ((c shr 8) and 0xFF) * 587 +
                (c and 0xFF) * 114) / 1000
        }
        val decoded = NoiseCode.decodeFromPixels(gray, w, h) ?: return null
        return DecodedCode(decoded.toText(), NoiseCode.FORMAT_NAME)
    }

    /** The nine-picture mixed set, in pick order. */
    private fun mixedResults(): List<DecodedCode?> {
        val envelope = SecretEnvelope.encrypt(secretPlain, "pw1234")
        val multiPixels = IntArray(1280 * 640) { white }
        blitQr(
            multiPixels, 1280, 640,
            QrCodec.encodeQrMatrix(multiA, size = 320), 120, 160
        )
        blitQr(
            multiPixels, 1280, 640,
            QrCodec.encodeQrMatrix(multiB, size = 320), 840, 160
        )
        val pictures = listOf(
            qrPicture(ordinaryText),
            qrPicture(paymentText),
            qrPicture(loginText),
            qrPicture(envelope),
            noisePicture(noisePlainText.toByteArray(Charsets.UTF_8), false),
            noisePicture(
                SecretEnvelope.encryptToBytes(noiseSecret, "pw5678"), true
            ),
            Triple(multiPixels, 1280, 640),
            Triple(IntArray(480 * 480) { white }, 480, 480),
            qrPicture(ordinaryText)
        )
        return pictures.map { decodeStill(it) }
    }

    @Test
    fun mixedSetDecodesAndClassifiesPerClass() {
        val results = mixedResults()
        assertEquals(9, results.size)

        val ordinary = results[0]!!
        assertEquals(ordinaryText, ordinary.text)
        assertTrue(classifyContent(ordinary.text, ordinary.format) is ScanContent.Url)
        assertNull(PaymentCodeLogic.detect(ordinary.text))

        val payment = results[1]!!
        assertEquals(paymentText, payment.text)
        assertNotNull(PaymentCodeLogic.detect(payment.text))
        // Payment is a banner over the URL route, never a
        // login claim and never an envelope.
        assertTrue(classifyContent(payment.text, payment.format) is ScanContent.Url)

        val login = results[2]!!
        assertEquals(loginText, login.text)
        val loginContent = classifyContent(login.text, login.format)
        assertTrue(loginContent is ScanContent.LoginAuth)
        assertEquals("微信", (loginContent as ScanContent.LoginAuth).platform)
        assertNull("login and payment never collide", PaymentCodeLogic.detect(login.text))

        val envelope = results[3]!!
        assertTrue(envelope.text.startsWith("TXE1:"))
        assertFalse(envelope.text.contains(secretPlain))
        assertTrue(
            classifyContent(envelope.text, envelope.format) is ScanContent.Encrypted
        )

        val noisePlain = results[4]!!
        assertEquals(NoiseCode.FORMAT_NAME, noisePlain.format)
        assertEquals(noisePlainText, noisePlain.text)
        assertTrue(
            classifyContent(noisePlain.text, noisePlain.format) is ScanContent.PlainText
        )

        val noiseEnc = results[5]!!
        assertEquals(NoiseCode.FORMAT_NAME, noiseEnc.format)
        assertFalse(noiseEnc.text.contains(noiseSecret))
        assertTrue(
            classifyContent(noiseEnc.text, noiseEnc.format) is ScanContent.Encrypted
        )

        // A multi-code picture contributes exactly one code to
        // a batch — the first the single chain finds; the
        // picker belongs to single-picture import (v1.0.143).
        val multi = results[6]!!
        assertTrue(multi.text == multiA || multi.text == multiB)

        assertNull("blank picture finds nothing", results[7])
        assertEquals(ordinaryText, results[8]!!.text)
    }

    @Test
    fun summarizeCountsAndHistoryLanding() {
        val summary = GalleryImportLogic.summarize(mixedResults())
        assertEquals(9, summary.total)
        assertEquals(1, summary.notFound)
        assertEquals(1, summary.duplicates)
        assertEquals(7, summary.kept.size)
        assertEquals(
            listOf(
                ordinaryText, paymentText, loginText,
                summary.kept[3].text, noisePlainText,
                summary.kept[5].text, summary.kept[6].text
            ),
            summary.kept.map { it.text }
        )

        // Recording is verbatim (recordScan stores the decoded
        // text; classification is derived at read time).
        val entries = summary.kept.mapIndexed { index, decoded ->
            HistoryEntry(
                id = 1000L + index,
                kind = HistoryEntry.KIND_SCAN,
                content = decoded.text,
                format = decoded.format,
                timestamp = 1000L + index
            )
        }
        val json = HistoryEntry.listToJson(entries)
        assertFalse("no plaintext secret in history", json.contains(secretPlain))
        assertFalse("no noise secret in history", json.contains(noiseSecret))
        assertTrue(entries[3].content.startsWith("TXE1:"))

        // The login entry is a login entry at read time: the
        // platform search finds it, the explainer route claims
        // it — it never sits in history as a plain link.
        assertTrue(LoginAuthLogic.matchesQuery(entries[2].content, "微信"))
        assertTrue(
            classifyContent(entries[2].content, entries[2].format)
                is ScanContent.LoginAuth
        )
    }

    @Test
    fun dedupeOnceGateSharedBetweenCameraAndImport() {
        val kept = GalleryImportLogic.summarize(mixedResults()).kept
        val gate = ScanDedupGate(dedupeOnce = true)
        // The camera already recorded the ordinary code in
        // this batch.
        assertTrue(gate.shouldRecord(ordinaryText, "QR_CODE", 0L))
        val landed = kept.filter {
            gate.shouldRecordImport(it.text, it.format, 10L)
        }
        assertEquals(6, landed.size)
        assertFalse(landed.any { it.text == ordinaryText })
        assertEquals(1, gate.skippedOnceCount)
        // A second import of the same set lands nothing new.
        val landedAgain = kept.filter {
            gate.shouldRecordImport(it.text, it.format, 20L)
        }
        assertTrue(landedAgain.isEmpty())
        assertEquals(1 + 7, gate.skippedOnceCount)
    }

    @Test
    fun windowGateImportAlwaysLands() {
        val gate = ScanDedupGate(dedupeOnce = false)
        assertTrue(gate.shouldRecord(ordinaryText, "QR_CODE", 0L))
        // Inside the 3-second window an import still lands —
        // the historical behaviour the gate's doc promises;
        // within-import duplicates are summarize's job.
        assertTrue(gate.shouldRecordImport(ordinaryText, "QR_CODE", 100L))
        assertEquals(0, gate.skippedOnceCount)
    }
}
