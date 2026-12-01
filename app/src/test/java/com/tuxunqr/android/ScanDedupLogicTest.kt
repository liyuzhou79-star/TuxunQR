package com.tuxunqr.android

import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.qr.ScanDedupGate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.75 continuous-scan dedupe-once habit: the gate's two
 * modes, the shared camera/import seen-set, the skip counter,
 * and the new setting's backup behaviour (round trip plus the
 * pre-v1.0.75 missing-key fallback).
 */
class ScanDedupLogicTest {

    @Test
    fun windowModeMatchesHistoricalBehaviour() {
        val gate = ScanDedupGate(dedupeOnce = false)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 0L))
        // Inside the 3-second window the same code is dropped…
        assertFalse(gate.shouldRecord("A", "QR_CODE", 1_000L))
        // …but after the window it records again (the long-standing
        // default the new switch must not change while off).
        assertTrue(gate.shouldRecord("A", "QR_CODE", 3_500L))
        // Window drops are anti-jitter: never counted as skips.
        assertEquals(0, gate.skippedOnceCount)
    }

    @Test
    fun onceModeRecordsEachPayloadExactlyOnce() {
        val gate = ScanDedupGate(dedupeOnce = true)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 0L))
        assertFalse(gate.shouldRecord("A", "QR_CODE", 60_000L))
        assertFalse(gate.shouldRecord("A", "QR_CODE", 120_000L))
        assertEquals(2, gate.skippedOnceCount)
        // A different payload, or the same text in another
        // format, is a different code and records.
        assertTrue(gate.shouldRecord("B", "QR_CODE", 121_000L))
        assertTrue(gate.shouldRecord("A", "EAN_13", 122_000L))
        assertEquals(2, gate.skippedOnceCount)
    }

    @Test
    fun onceModeImportSharesTheCameraSeenSet() {
        val gate = ScanDedupGate(dedupeOnce = true)
        assertTrue(gate.shouldRecordImport("A", "QR_CODE", 0L))
        // Camera hit of the imported code is a duplicate…
        assertFalse(gate.shouldRecord("A", "QR_CODE", 10_000L))
        // …and the other way round too.
        assertTrue(gate.shouldRecord("B", "QR_CODE", 11_000L))
        assertFalse(gate.shouldRecordImport("B", "QR_CODE", 12_000L))
        assertEquals(2, gate.skippedOnceCount)
    }

    @Test
    fun windowModeImportAlwaysLandsButStillMarksTheWindow() {
        val gate = ScanDedupGate(dedupeOnce = false)
        assertTrue(gate.shouldRecordImport("A", "QR_CODE", 0L))
        // Re-importing right away still lands (historical
        // behaviour; within-import dedupe is GalleryImportLogic's
        // job)…
        assertTrue(gate.shouldRecordImport("A", "QR_CODE", 100L))
        // …but the import marked the window, so a camera hit of
        // the same code inside 3 s is deduped, as before.
        assertFalse(gate.shouldRecord("A", "QR_CODE", 200L))
        assertEquals(0, gate.skippedOnceCount)
    }

    @Test
    fun resetClearsSeenSetWindowAndCount() {
        val gate = ScanDedupGate(dedupeOnce = true)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 0L))
        assertFalse(gate.shouldRecord("A", "QR_CODE", 1_000L))
        gate.reset()
        assertEquals(0, gate.skippedOnceCount)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 2_000L))
    }

    @Test
    fun snapshotRoundTripsDedupeOnce() {
        val snapshot = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M", continuousDedupeOnce = true
        )
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
    }

    @Test
    fun preChangeBackupWithoutTheKeyRestoresAsOff() {
        // A v1.0.74-era settings block: every required key, no
        // continuousDedupeOnce. The block must still parse and
        // the habit falls back to its own default (off).
        val json = JSONObject(
            """
            {"theme":null,"vibrateOnScan":true,"soundOnScan":true,
             "invertScan":true,"autoCopyOnScan":false,
             "autoOpenUrlOnScan":false,"continuousAutoSave":true,
             "viewfinderSize":"MEDIUM","autoTorchOnLowLight":false,
             "defaultEcLevel":"M","keepScreenOnScan":true,
             "powerSaveScan":false,"startDestination":"HOME",
             "appearanceMode":"SYSTEM"}
            """.trimIndent()
        )
        val snapshot = SettingsSnapshot.fromJson(json)
        assertTrue(snapshot != null)
        assertFalse(snapshot!!.continuousDedupeOnce)
    }
}
