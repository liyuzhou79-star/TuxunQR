package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.ZxingCppEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 64, v1.0.196: audit close. This file does not re-pin
 * the two专项 tests (Batch64ScanChainTest, Batch64ClassificationTest)
 * — it pins the cross-cutting claims the audit verified by
 * reading code and re-running measurements, so the close itself
 * is checkable in the suite:
 *
 *  - the FAQ's "19 種" claim is tied to the engine's actual
 *    request set, spelling by spelling;
 *  - the FAQ's "支付自動打開默認是關的" claim has a code
 *    anchor: the backup snapshot's default for that switch;
 *  - the guide / FAQ counts at batch close (25 / 16);
 *  - the two专项 conclusions, restated in one place: the
 *    still-image DataBar gate is exactly the DataBar trio,
 *    and a valid UDI element string under a DataBar format
 *    still gets no medical card.
 */
class Batch64AuditTest {

    @Test
    fun faqFormatCountMatchesTheEngine() {
        val faqAnswer = Faq.ENTRIES
            .first { it.question == "能掃哪些碼？" }.answer
        assertTrue(faqAnswer.contains("一共 19 種"))
        assertEquals(19, ZxingCppEngine.requestedFormatNames.size)
        // Every requested format's display name must appear
        // in that answer, in the FAQ's own spelling. Three
        // 2D names are written short in the FAQ ("QR" /
        // "Micro QR" / "rMQR" without the trailing "碼");
        // the other sixteen match the display table exactly.
        for (format in ZxingCppEngine.requestedFormatNames) {
            val display = FormatNames.displayName(format)
            val expected = when (format) {
                "QR_CODE" -> "QR、Micro QR"
                "MICRO_QR_CODE" -> "Micro QR、"
                "RMQR_CODE" -> "rMQR、"
                else -> display
            }
            assertTrue(
                "FAQ must name $display",
                faqAnswer.contains(expected)
            )
        }
    }

    @Test
    fun backupDefaultKeepsPaymentAutoOpenOff() {
        // The FAQ promises the payment auto-open switch is
        // off by default; the snapshot that carries settings
        // across backup/restore must default the same way, or
        // a restored phone would silently opt the user in.
        val snapshot = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        assertFalse(snapshot.autoOpenPaymentCode)
        assertFalse(snapshot.toJson().getBoolean("autoOpenPaymentCode"))
    }

    @Test
    fun guideAndFaqCountsAtBatchClose() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }

    @Test
    fun batchConclusionsRestated() {
        // .194: the still-image second opinion applies to
        // exactly the DataBar family — no more, no less.
        assertTrue(QrAndroid.needsStillVerify("DATA_BAR"))
        assertTrue(QrAndroid.needsStillVerify("DATA_BAR_EXPANDED"))
        assertTrue(QrAndroid.needsStillVerify("DATA_BAR_LIMITED"))
        assertFalse(QrAndroid.needsStillVerify("QR_CODE"))
        assertFalse(QrAndroid.needsStillVerify("EAN_13"))
        // .195: a valid UDI element string under a DataBar
        // format gets no medical card — only the format gate
        // stands between it and the card. (The string must
        // carry a lot: GTIN + dates alone is a product label,
        // not a unit identifier, and the parser refuses it
        // under every format.)
        assertNull(
            MedicalCodeLogic.detect(
                "01697123456789071726013110LOT123", "DATA_BAR_EXPANDED"
            )
        )
        // And the same string under a UDI carrier does get one.
        assertEquals(
            MedicalCodeLogic.Kind.GS1_UDI,
            MedicalCodeLogic.detectKind(
                "01697123456789071726013110LOT123", "QR_CODE"
            )
        )
    }
}
