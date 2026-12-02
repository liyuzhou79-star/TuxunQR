package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.SettingsSnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Draft / template compatibility for the five form fields
 * added in v1.0.164 (v1.0.165): the draft JSON is the single
 * carrier for the persisted draft, the templates and the
 * templates block inside a full backup, so all three rides
 * are pinned here — new fields round-trip, pre-v1.0.164 JSON
 * (which lacks the five keys) reads back with the defaults,
 * and a default draft's serialized shape is byte-identical
 * to the pre-v1.0.164 shape (the fields write only when
 * non-default, the barcodeHeight convention).
 */
class DraftTemplateCompatTest {

    private fun loadedDraft() = CreateDraft(
        type = "EMAIL",
        text = "文字", url = "https://example.com", ssid = "我家網",
        wifiPassword = "pw", wifiSecurity = "WPA2",
        name = "張三", phone = "111", email = "z@example.com",
        org = "圖尋", contactAddress = "某路 1 號",
        contactUrl = "https://example.com/z", contactNote = "老同學",
        telNumber = "139", mailAddress = "a@b.com",
        mailSubject = "主題", smsNumber = "10086", smsBody = "內容",
        latitude = "31.2304", longitude = "121.4737",
        eventTitle = "會", eventStart = "2026-12-05 10:00",
        eventEnd = "2026-12-05 11:00", eventLocation = "辦公室",
        eventDescription = "備註", barcodeFormat = "EAN_13",
        barcodeInput = "6923450657714",
        mailBody = "正文第一行", phone2 = "222", geoQuery = "外灘",
        wifiHidden = true, eventAllDay = true
    )

    @Test
    fun newFieldsRoundTripThroughDraftJson() {
        val draft = loadedDraft()
        val restored = CreateDraft.fromJson(draft.toJson())
        assertEquals(draft, restored)
        // The five keys are really in the JSON when non-default.
        val json = JSONObject(draft.toJson())
        assertEquals("正文第一行", json.getString("mailBody"))
        assertEquals("222", json.getString("phone2"))
        assertEquals("外灘", json.getString("geoQuery"))
        assertTrue(json.getBoolean("wifiHidden"))
        assertTrue(json.getBoolean("eventAllDay"))
    }

    @Test
    fun defaultDraftKeepsThePre164SerializedShape() {
        // A draft with every v1.0.164 field at its default must
        // not grow any of the five keys: old readers see exactly
        // the document they always saw.
        val json = JSONObject(CreateDraft(type = "WIFI", ssid = "網").toJson())
        for (key in listOf(
            "mailBody", "phone2", "geoQuery", "wifiHidden", "eventAllDay"
        )) {
            assertFalse("default draft grew key $key", json.has(key))
        }
    }

    @Test
    fun pre164DraftJsonReadsBackWithDefaults() {
        // Simulate a pre-v1.0.164 draft document: the same JSON
        // with the five keys absent (they did not exist).
        val oldJson = JSONObject(loadedDraft().toJson())
        for (key in listOf(
            "mailBody", "phone2", "geoQuery", "wifiHidden", "eventAllDay"
        )) {
            oldJson.remove(key)
        }
        val restored = CreateDraft.fromJson(oldJson.toString())
        assertTrue(restored != null)
        restored!!
        // The five fields fall back to the defaults — which are
        // exactly the pre-v1.0.164 behaviour (nothing written
        // into any payload).
        assertEquals("", restored.mailBody)
        assertEquals("", restored.phone2)
        assertEquals("", restored.geoQuery)
        assertFalse(restored.wifiHidden)
        assertFalse(restored.eventAllDay)
        // Every older field survives untouched.
        assertEquals(
            loadedDraft().copy(
                mailBody = "", phone2 = "", geoQuery = "",
                wifiHidden = false, eventAllDay = false
            ),
            restored
        )
    }

    @Test
    fun templatesCarryTheNewFields() {
        val template = CreateTemplate(
            id = 7L, name = "郵箱 · a@b.com", draft = loadedDraft()
        )
        val restored = CreateTemplates.listFromJson(
            CreateTemplates.listToJson(listOf(template))
        )
        assertEquals(listOf(template), restored)
    }

    @Test
    fun pre164TemplateJsonReadsBackWithDefaults() {
        val template = CreateTemplate(
            id = 3L, name = "WiFi · 我家網", draft = loadedDraft()
        )
        val root = org.json.JSONArray(
            CreateTemplates.listToJson(listOf(template))
        )
        val draftJson = root.getJSONObject(0).getJSONObject("draft")
        for (key in listOf(
            "mailBody", "phone2", "geoQuery", "wifiHidden", "eventAllDay"
        )) {
            draftJson.remove(key)
        }
        val restored = CreateTemplates.listFromJson(root.toString())
        assertEquals(1, restored.size)
        assertEquals("", restored[0].draft.mailBody)
        assertFalse(restored[0].draft.wifiHidden)
        assertEquals("我家網", restored[0].draft.ssid)
    }

    @Test
    fun fullBackupCarriesTemplatesWithTheNewFields() {
        val settings = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M", keepScreenOnScan = true,
            appearanceMode = "SYSTEM"
        )
        val template = CreateTemplate(
            id = 9L, name = "郵箱 · a@b.com", draft = loadedDraft()
        )
        val backup = FullBackup.toBackupJson(
            entries = emptyList(),
            settings = settings,
            templates = listOf(template),
            exportedAtMs = 1_700_000_000_000L
        )
        val parsed = FullBackup.parseBackup(backup)
        assertTrue(parsed is FullBackup.ParseResult.Ok)
        val ok = parsed as FullBackup.ParseResult.Ok
        assertEquals(listOf(template), ok.templates)
    }
}
