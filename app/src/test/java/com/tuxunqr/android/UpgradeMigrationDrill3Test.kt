package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.116 upgrade-migration drill, round 3: data written by
 * v1.0.101 and earlier (the last pre-scan-overhaul, pre-payment,
 * pre-encryption, pre-engine-swap version) read by today's
 * code. The new surfaces since round 2 (v1.0.74) are the point:
 *
 *  - Two settings switches were added after v1.0.101
 *    (continuousDedupeOnce in v1.0.75, autoOpenPaymentCode in
 *    v1.0.105). An era backup has neither key; both must come
 *    back at their defaults (off) while every value the era
 *    DID write is preserved — the settings block must not be
 *    dropped over two missing keys.
 *  - Encryption did not exist in v1.0.101. Restoring era data
 *    must not conjure any secret material, and today's backups
 *    that DO carry encrypted entries restore them as the
 *    ciphertext strings they are — nothing else exists to
 *    restore; the password was never persisted anywhere.
 *  - The engine swap (v1.0.111) changed no stored shape:
 *    history format strings from the Java-only era restore
 *    byte-identical.
 *
 * Standard: zero lost, zero crashes. Rounds 1 and 2 keep
 * running unchanged alongside.
 */
class UpgradeMigrationDrill3Test {

    // ---- 1. v1.0.101-era full backup --------------------------

    /**
     * A full backup as v1.0.101 would have written it: the
     * settings block carries the 14 keys of that era (through
     * appearanceMode), the entries use Java-era format names.
     */
    private val era101Backup = """
        {"app":"tuxunqr","kind":"full-backup","version":2,
         "exportedAt":1735689600000,
         "entries":[
           {"id":11,"kind":"scan","content":"https://example.com/old",
            "format":"QR_CODE","timestamp":1735689500000,"favorite":true},
           {"id":12,"kind":"scan","content":"PDF417-DRILL-1234",
            "format":"PDF_417","timestamp":1735689400000,"favorite":false},
           {"id":13,"kind":"create","content":"WIFI:T:WPA;S:HomeNet;P:pw123456;;",
            "format":"QR_CODE","timestamp":1735689300000,"favorite":false}
         ],
         "settings":{"theme":"BLUE","vibrateOnScan":true,"soundOnScan":false,
           "invertScan":true,"autoCopyOnScan":false,"autoOpenUrlOnScan":false,
           "continuousAutoSave":true,"viewfinderSize":"SMALL",
           "autoTorchOnLowLight":false,"defaultEcLevel":"Q",
           "keepScreenOnScan":false,"powerSaveScan":true,
           "startDestination":"SCAN","appearanceMode":"DARK"},
         "templates":[]}
    """.trimIndent()

    @Test
    fun era101BackupRestoresEverythingWithNewSwitchesOff() {
        val result = FullBackup.parseBackup(era101Backup)
        assertTrue("era backup must parse: $result", result is FullBackup.ParseResult.Ok)
        val ok = result as FullBackup.ParseResult.Ok
        assertEquals(0, ok.skipped)
        assertEquals(3, ok.entries.size)
        // Java-era format strings survive the engine swap untouched.
        assertEquals("PDF_417", ok.entries[1].format)
        assertEquals("PDF417-DRILL-1234", ok.entries[1].content)
        assertTrue(ok.entries[0].favorite)
        // The settings block survives: every era value preserved.
        assertNotNull(ok.settings)
        val settings = ok.settings!!
        assertEquals("BLUE", settings.theme)
        assertEquals("SMALL", settings.viewfinderSize)
        assertEquals("Q", settings.defaultEcLevel)
        assertTrue(settings.powerSaveScan)
        assertEquals("SCAN", settings.startDestination)
        assertEquals("DARK", settings.appearanceMode)
        // The two switches the era predates land on their
        // defaults — off, both of them. Auto-opening a payment
        // app must never switch itself on via an old backup.
        assertFalse(settings.continuousDedupeOnce)
        assertFalse(settings.autoOpenPaymentCode)
        assertNotNull(ok.templates)
        assertEquals(0, ok.templates!!.size)
    }

    @Test
    fun era101EntriesRoundTripByteIdentical() {
        val ok = FullBackup.parseBackup(era101Backup) as FullBackup.ParseResult.Ok
        for (entry in ok.entries) {
            val again = HistoryEntry.fromJson(entry.toJson())
            assertEquals(entry, again)
        }
    }

    // ---- 2. Today's encrypted entries through a backup --------

    @Test
    fun encryptedAndNoiseEntriesRestoreAsCiphertextOnly() {
        val password = "correct horse"
        val envelope = SecretEnvelope.encrypt("a secret note", password)
        assertTrue(envelope.startsWith("TXE1:"))
        val entries = listOf(
            HistoryEntry(
                id = 21, kind = HistoryEntry.KIND_SCAN,
                content = envelope, format = "QR_CODE",
                timestamp = 1735689500000
            ),
            HistoryEntry(
                id = 22, kind = HistoryEntry.KIND_SCAN,
                content = envelope, format = "NOISE",
                timestamp = 1735689400000
            )
        )
        val settings = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M", keepScreenOnScan = true,
            powerSaveScan = false, startDestination = "HOME",
            appearanceMode = "SYSTEM", continuousDedupeOnce = true,
            autoOpenPaymentCode = true
        )
        val text = FullBackup.toBackupJson(entries, settings, emptyList(), 1735689600000)
        // The backup file itself holds no plaintext and no password.
        assertFalse(text.contains("a secret note"))
        assertFalse(text.contains(password))
        val ok = FullBackup.parseBackup(text) as FullBackup.ParseResult.Ok
        assertEquals(entries, ok.entries)
        // And what was restored is still just an envelope:
        // classified as encrypted, openable only with the password.
        val classified = classifyContent(ok.entries[0].content, ok.entries[0].format)
        assertTrue(classified is ScanContent.Encrypted)
        assertEquals(
            "a secret note",
            SecretEnvelope.decrypt(ok.entries[0].content, password)
        )
    }

    // ---- 3. Secret-shaped keys in old drafts/templates --------

    @Test
    fun secretShapedKeysInDraftsNeverEnterTheModel() {
        // A draft JSON carrying keys the encrypted-create form
        // only ever holds in memory: the parser reads its known
        // fields and the extras die on the floor — and the
        // re-serialised draft must not carry them either.
        val poisoned = """
            {"type":"TEXT","text":"hello",
             "secretText":"hunter2","secretPassword":"hunter2"}
        """.trimIndent()
        val draft = CreateDraft.fromJson(poisoned)
        assertNotNull(draft)
        assertEquals("hello", draft!!.text)
        val written = draft.toJson()
        assertFalse(written.contains("secretText"))
        assertFalse(written.contains("secretPassword"))
        assertFalse(written.contains("hunter2"))
        // Same through the templates list.
        val templates = CreateTemplates.listFromJson(
            """[{"id":3,"name":"x","draft":$poisoned}]"""
        )
        assertEquals(1, templates.size)
        assertFalse(templates[0].draft.toJson().contains("hunter2"))
    }

    // ---- 4. Preference key set --------------------------------

    @Test
    fun preferenceKeysPinTheCurrentSetIncludingPayment() {
        assertEquals(24, SettingsStore.KNOWN_KEYS.size)
        assertTrue("auto_open_payment_code" in SettingsStore.KNOWN_KEYS)
        assertEquals(
            "auto_open_payment_code",
            SettingsStore.KEY_AUTO_OPEN_PAYMENT
        )
        assertEquals(
            "continuous_dedupe_once",
            SettingsStore.KEY_CONT_DEDUPE_ONCE
        )
    }
}
