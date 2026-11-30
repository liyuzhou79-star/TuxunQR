package com.tuxunqr.android

import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.28: contact cards gain address / URL / note, end to end. */
class ContactFieldsTest {

    private fun fullPayload(): String = QrBuilders.buildVCard(
        name = "張三",
        phone = "13800138000",
        email = "zhangsan@example.com",
        org = "示例公司",
        address = "上海市黃浦區南京東路 100 號",
        url = "https://example.com/zhangsan",
        note = "老客戶，週一到週五聯繫"
    )

    @Test
    fun generatedCardClassifiesBackWithEveryField() {
        val content = classifyContent(fullPayload(), "QR_CODE")
        assertTrue(content is ScanContent.Contact)
        content as ScanContent.Contact
        assertEquals("張三", content.name)
        assertEquals(listOf("13800138000"), content.phones)
        assertEquals(listOf("zhangsan@example.com"), content.emails)
        assertEquals("示例公司", content.org)
        assertEquals("上海市黃浦區南京東路 100 號", content.address)
        assertEquals("https://example.com/zhangsan", content.url)
        assertEquals("老客戶，週一到週五聯繫", content.note)
    }

    @Test
    fun escapedSeparatorsSurviveTheRoundTrip() {
        val payload = QrBuilders.buildVCard(
            name = "李四",
            phone = null,
            email = null,
            org = null,
            address = "北京市朝陽區;建國路 1 號,2 層",
            url = null,
            note = "第一行\n第二行;帶分號,和逗號"
        )
        val content = classifyContent(payload, "QR_CODE") as ScanContent.Contact
        assertEquals("北京市朝陽區;建國路 1 號,2 層", content.address)
        assertEquals("第一行\n第二行;帶分號,和逗號", content.note)
    }

    @Test
    fun recreateRefillsAndRebuildsIdenticalPayload() {
        val payload = fullPayload()
        val draft = RecreateLogic.draftFromPayload(payload, "QR_CODE")
        assertEquals("CONTACT", draft.type)
        assertEquals("上海市黃浦區南京東路 100 號", draft.contactAddress)
        assertEquals("https://example.com/zhangsan", draft.contactUrl)
        assertEquals("老客戶，週一到週五聯繫", draft.contactNote)
        val rebuilt = QrBuilders.buildVCard(
            draft.name,
            draft.phone.ifBlank { null },
            draft.email.ifBlank { null },
            draft.org.ifBlank { null },
            draft.contactAddress.ifBlank { null },
            draft.contactUrl.ifBlank { null },
            draft.contactNote.ifBlank { null }
        )
        assertEquals(payload, rebuilt)
    }

    @Test
    fun oldCardWithoutNewFieldsParsesThemAsEmpty() {
        val payload = QrBuilders.buildVCard("王五", "13900139000", null, null)
        val content = classifyContent(payload, "QR_CODE") as ScanContent.Contact
        assertNull(content.address)
        assertNull(content.url)
        assertNull(content.note)
        // And the payload itself is byte-identical to the old shape.
        assertTrue(!payload.contains("ADR:"))
        assertTrue(!payload.contains("URL:"))
        assertTrue(!payload.contains("NOTE:"))
    }

    @Test
    fun draftJsonRoundTripsNewFields() {
        val draft = CreateDraft(
            type = "CONTACT",
            name = "張三",
            contactAddress = "某地址",
            contactUrl = "https://a.com",
            contactNote = "某備註"
        )
        val parsed = CreateDraft.fromJson(draft.toJson())
        assertEquals(draft, parsed)
    }

    @Test
    fun oldDraftJsonWithoutNewKeysParsesWithBlanks() {
        val parsed = CreateDraft.fromJson("""{"type":"CONTACT","name":"張三"}""")
        assertTrue(parsed != null)
        assertEquals("", parsed!!.contactAddress)
        assertEquals("", parsed.contactUrl)
        assertEquals("", parsed.contactNote)
    }
}
