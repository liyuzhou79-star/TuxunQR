package com.tuxunqr.android.qr

import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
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
    fun typeLabel(content: ScanContent): String =
        typeLabel(content, LanguageLogic.TRADITIONAL)

    /** The type words in [language]; the no-arg form stays Traditional. */
    fun typeLabel(content: ScanContent, language: String): String = when (content) {
        is ScanContent.Url -> tr("網址", language)
        is ScanContent.Wifi -> "WiFi"
        is ScanContent.Contact -> tr("名片", language)
        is ScanContent.Phone -> tr("電話", language)
        is ScanContent.Email -> tr("郵箱", language)
        is ScanContent.Sms -> tr("短信", language)
        is ScanContent.Geo -> tr("位置", language)
        is ScanContent.CalendarEvent -> tr("日曆事件", language)
        is ScanContent.PlainText -> tr("文字", language)
        is ScanContent.Encrypted -> tr("加密內容", language)
        is ScanContent.LoginAuth ->
            tr("登錄授權碼 · %s", language).format(tr(content.platform, language))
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
        entryNote: String = "",
        /** Render language (v1.0.203); Traditional when omitted. */
        language: String = LanguageLogic.TRADITIONAL
    ): ResultCardModel {
        val badge = typeLabel(content, language) + " · " +
            FormatNames.displayName(
                format ?: (content as? ScanContent.PlainText)?.format,
                language
            )
        val fields = mutableListOf<Pair<String, String>>()
        var body: String? = null
        when (content) {
            is ScanContent.Wifi -> {
                fields += tr("名稱", language) to content.ssid
                fields += tr("密碼", language) to (content.password ?: tr("（無密碼）", language))
                fields += tr("加密", language) to content.security
            }
            is ScanContent.Contact -> {
                fields += tr("姓名", language) to content.name
                content.phones.forEach { fields += tr("電話", language) to it }
                content.emails.forEach { fields += tr("郵箱", language) to it }
                content.org?.takeIf { it.isNotBlank() }?.let { fields += tr("公司", language) to it }
                content.address?.takeIf { it.isNotBlank() }?.let { fields += tr("地址", language) to it }
                content.url?.takeIf { it.isNotBlank() }?.let { fields += tr("網址", language) to it }
                content.note?.takeIf { it.isNotBlank() }?.let { fields += tr("備註", language) to it }
            }
            is ScanContent.Phone -> fields += tr("號碼", language) to content.number
            is ScanContent.Email -> {
                fields += tr("郵箱", language) to content.address
                content.subject?.takeIf { it.isNotBlank() }?.let { fields += tr("主題", language) to it }
                content.body?.takeIf { it.isNotBlank() }?.let { fields += tr("正文", language) to it }
            }
            is ScanContent.Sms -> {
                fields += tr("號碼", language) to content.number
                content.body?.takeIf { it.isNotBlank() }?.let { fields += tr("內容", language) to it }
            }
            is ScanContent.Geo -> {
                fields += tr("緯度", language) to content.latitude.toString()
                fields += tr("經度", language) to content.longitude.toString()
                content.query?.takeIf { it.isNotBlank() }?.let { fields += tr("地點", language) to it }
            }
            is ScanContent.CalendarEvent -> {
                // Same all-day treatment as the result page: an
                // all-day event shows dates and its last covered
                // day, not the exclusive stored end.
                val insertFields = CalendarInsertLogic.fieldsFor(content)
                fields += tr("標題", language) to content.title
                if (insertFields.allDay) {
                    fields += tr("時間", language) to tr("全天", language)
                    insertFields.beginMs?.let { fields += tr("開始日期", language) to dateText(it) }
                    CalendarInsertLogic.lastDayMs(insertFields)?.let {
                        fields += tr("結束日期", language) to dateText(it)
                    }
                } else {
                    content.beginMs?.let { fields += tr("開始", language) to timeText(it) }
                    content.endMs?.let { fields += tr("結束", language) to timeText(it) }
                }
                content.location?.takeIf { it.isNotBlank() }?.let { fields += tr("地點", language) to it }
                content.description?.takeIf { it.isNotBlank() }?.let { fields += tr("備註", language) to it }
            }
            is ScanContent.Url -> body = content.url
            is ScanContent.PlainText -> body = content.raw
            is ScanContent.Encrypted -> {
                // The card shows the lock state, never a guess at
                // the content; the ciphertext itself rides along
                // as the raw text below, as any scanner would see.
                fields += tr("狀態", language) to tr("已加密，解開後才能看內容", language)
            }
            is ScanContent.LoginAuth -> {
                fields += tr("平台", language) to tr(content.platform, language)
                fields += tr("說明", language) to tr("登錄授權碼，要在%s裡確認", language).format(tr(content.platform, language))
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
            val place = Gs1Prefix.registrationPlace(effectiveFormat, content.raw, language)
            val special = if (place == null) {
                Gs1Prefix.specialKind(effectiveFormat, content.raw, language)
            } else {
                null
            }
            place?.let { clampedFields += tr("條碼註冊地", language) to clamp(it, MAX_FIELD_CHARS) }
            special?.let { clampedFields += tr("條碼種類", language) to clamp(it, MAX_FIELD_CHARS) }
            // Same check-digit verdict as the result page
            // (v1.0.76), from the same one implementation.
            Gs1CheckDigit.cardValue(effectiveFormat, content.raw, language)?.let {
                clampedFields += tr("校驗位", language) to clamp(it, MAX_FIELD_CHARS)
            }
            // A UDI is broken into its fields on the result
            // page; the card carries the same rows (v1.0.225),
            // so the shared image identifies the code instead
            // of showing only the raw element string. A drug
            // trace code has no fields to split and keeps just
            // its raw body. Appended after the rawText decision,
            // like the GS1 rows, so the body is not duplicated
            // as raw text.
            when (val hit = MedicalCodeLogic.detect(content.raw, effectiveFormat)) {
                is MedicalCodeLogic.Hit.Udi -> {
                    val f = hit.fields
                    clampedFields += tr("產品編號（GTIN）", language) to clamp(f.gtin, MAX_FIELD_CHARS)
                    f.lot?.let { clampedFields += tr("批號", language) to clamp(it, MAX_FIELD_CHARS) }
                    f.serial?.let { clampedFields += tr("序列號", language) to clamp(it, MAX_FIELD_CHARS) }
                    MedicalCodeLogic.gs1DateDisplay(f.expiry)?.let {
                        clampedFields += tr("有效期", language) to clamp(it, MAX_FIELD_CHARS)
                    }
                    MedicalCodeLogic.gs1DateDisplay(f.productionDate)?.let {
                        clampedFields += tr("生產日期", language) to clamp(it, MAX_FIELD_CHARS)
                    }
                }
                else -> { /* drug trace or not medical: no rows */ }
            }
        }
        // The entry's note is the last field row (v1.0.52).
        if (entryNote.isNotBlank()) {
            clampedFields += tr("備註", language) to clamp(entryNote, MAX_FIELD_CHARS)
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
