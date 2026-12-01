package com.tuxunqr.android.qr

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * What goes on a shareable result card image. Pure logic: given the
 * scanned content it decides the badge, the field rows, the body text
 * and the footer, with length clamps so a huge payload cannot make
 * an absurdly tall card. The Android renderer only draws this model.
 */
data class ResultCardModel(
    val badge: String,
    val fields: List<Pair<String, String>>,
    val body: String?,
    val rawText: String?,
    val footer: String
)

object ResultCardLogic {

    const val MAX_FIELD_CHARS = 400
    const val MAX_BODY_CHARS = 800
    const val MAX_RAW_CHARS = 300

    /** Truncate with an ellipsis marker so the card stays a sane size. */
    fun clamp(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.substring(0, maxChars) + "…"

    /** Same type words the result page uses. */
    fun typeLabel(content: ScanContent): String = when (content) {
        is ScanContent.Url -> "網址"
        is ScanContent.Wifi -> "WiFi"
        is ScanContent.Contact -> "名片"
        is ScanContent.Phone -> "電話"
        is ScanContent.Email -> "郵箱"
        is ScanContent.Sms -> "短信"
        is ScanContent.Geo -> "位置"
        is ScanContent.CalendarEvent -> "日曆事件"
        is ScanContent.PlainText -> "文字"
        is ScanContent.Encrypted -> "加密內容"
        is ScanContent.LoginAuth -> "登錄授權碼 · ${content.platform}"
    }

    private fun timeText(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(ms))

    /** Dates for all-day events are UTC midnights; format in UTC. */
    private fun dateText(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .format(Date(ms))

    fun build(
        content: ScanContent,
        format: String?,
        generatedAtMs: Long,
        /** The history entry's own note (v1.0.52); blank = no row. */
        entryNote: String = ""
    ): ResultCardModel {
        val badge = typeLabel(content) + " · " + FormatNames.displayName(
            format ?: (content as? ScanContent.PlainText)?.format
        )
        val fields = mutableListOf<Pair<String, String>>()
        var body: String? = null
        when (content) {
            is ScanContent.Wifi -> {
                fields += "名稱" to content.ssid
                fields += "密碼" to (content.password ?: "（無密碼）")
                fields += "加密" to content.security
            }
            is ScanContent.Contact -> {
                fields += "姓名" to content.name
                content.phones.forEach { fields += "電話" to it }
                content.emails.forEach { fields += "郵箱" to it }
                content.org?.takeIf { it.isNotBlank() }?.let { fields += "公司" to it }
                content.address?.takeIf { it.isNotBlank() }?.let { fields += "地址" to it }
                content.url?.takeIf { it.isNotBlank() }?.let { fields += "網址" to it }
                content.note?.takeIf { it.isNotBlank() }?.let { fields += "備註" to it }
            }
            is ScanContent.Phone -> fields += "號碼" to content.number
            is ScanContent.Email -> {
                fields += "郵箱" to content.address
                content.subject?.takeIf { it.isNotBlank() }?.let { fields += "主題" to it }
                content.body?.takeIf { it.isNotBlank() }?.let { fields += "正文" to it }
            }
            is ScanContent.Sms -> {
                fields += "號碼" to content.number
                content.body?.takeIf { it.isNotBlank() }?.let { fields += "內容" to it }
            }
            is ScanContent.Geo -> {
                fields += "緯度" to content.latitude.toString()
                fields += "經度" to content.longitude.toString()
                content.query?.takeIf { it.isNotBlank() }?.let { fields += "地點" to it }
            }
            is ScanContent.CalendarEvent -> {
                // Same all-day treatment as the result page: an
                // all-day event shows dates and its last covered
                // day, not the exclusive stored end.
                val insertFields = CalendarInsertLogic.fieldsFor(content)
                fields += "標題" to content.title
                if (insertFields.allDay) {
                    fields += "時間" to "全天"
                    insertFields.beginMs?.let { fields += "開始日期" to dateText(it) }
                    CalendarInsertLogic.lastDayMs(insertFields)?.let {
                        fields += "結束日期" to dateText(it)
                    }
                } else {
                    content.beginMs?.let { fields += "開始" to timeText(it) }
                    content.endMs?.let { fields += "結束" to timeText(it) }
                }
                content.location?.takeIf { it.isNotBlank() }?.let { fields += "地點" to it }
                content.description?.takeIf { it.isNotBlank() }?.let { fields += "備註" to it }
            }
            is ScanContent.Url -> body = content.url
            is ScanContent.PlainText -> body = content.raw
            is ScanContent.Encrypted -> {
                // The card shows the lock state, never a guess at
                // the content; the ciphertext itself rides along
                // as the raw text below, as any scanner would see.
                fields += "狀態" to "已加密，解開後才能看內容"
            }
            is ScanContent.LoginAuth -> {
                fields += "平台" to content.platform
                fields += "說明" to "登錄授權碼，要在${content.platform}裡確認"
            }
        }
        val clampedFields = fields.map { (label, value) ->
            label to clamp(value, MAX_FIELD_CHARS)
        }.toMutableList()
        // With fields on the card, the raw payload rides along
        // small at the bottom; without fields the body IS the raw.
        // Decided before the note row is appended, so a note on a
        // plain-text card does not duplicate the body as raw text.
        val rawText = if (fields.isNotEmpty()) {
            clamp(content.raw, MAX_RAW_CHARS)
        } else {
            null
        }
        // Product barcodes show their GS1 registration place on
        // the result page; the card carries it too (v1.0.56 audit).
        // Appended after the rawText decision, like the note row,
        // so a plain-text card's body is not duplicated as raw.
        if (content is ScanContent.PlainText) {
            val effectiveFormat =
                format ?: (content as? ScanContent.PlainText)?.format
            val place = Gs1Prefix.registrationPlace(effectiveFormat, content.raw)
            val special = if (place == null) {
                Gs1Prefix.specialKind(effectiveFormat, content.raw)
            } else {
                null
            }
            place?.let { clampedFields += "條碼註冊地" to clamp(it, MAX_FIELD_CHARS) }
            special?.let { clampedFields += "條碼種類" to clamp(it, MAX_FIELD_CHARS) }
            // Same check-digit verdict as the result page
            // (v1.0.76), from the same one implementation.
            Gs1CheckDigit.cardValue(effectiveFormat, content.raw)?.let {
                clampedFields += "校驗位" to clamp(it, MAX_FIELD_CHARS)
            }
        }
        // The entry's note is the last field row (v1.0.52).
        if (entryNote.isNotBlank()) {
            clampedFields += "備註" to clamp(entryNote, MAX_FIELD_CHARS)
        }
        return ResultCardModel(
            badge = badge,
            fields = clampedFields,
            body = body?.let { clamp(it, MAX_BODY_CHARS) },
            rawText = rawText,
            footer = "TuxunQR · " + timeText(generatedAtMs)
        )
    }
}
