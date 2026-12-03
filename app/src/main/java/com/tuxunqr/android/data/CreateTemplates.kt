package com.tuxunqr.android.data

import com.tuxunqr.android.data.tr
import org.json.JSONArray
import org.json.JSONObject

/**
 * A saved create-page form, kept under a name so a creation the
 * user makes often (the home Wi-Fi, a shop's payment code text…)
 * can be redone in one tap. Stored locally only, as a JSON list.
 */
data class CreateTemplate(
    val id: Long,
    val name: String,
    val draft: CreateDraft
)

object CreateTemplates {

    const val MAX_TEMPLATES = 20

    private val TYPE_LABELS = mapOf(
        "TEXT" to "文字",
        "URL" to "網址",
        "WIFI" to "WiFi",
        "CONTACT" to "名片",
        "PHONE" to "電話",
        "EMAIL" to "郵箱",
        "SMS" to "短信",
        "LOCATION" to "位置",
        "BARCODE" to "條碼",
        "EVENT" to "日曆事件"
    )

    /** The field a template name should quote for each type. */
    fun primarySnippet(draft: CreateDraft): String = when (draft.type) {
        "URL" -> draft.url
        "WIFI" -> draft.ssid
        "CONTACT" -> draft.name
        "PHONE" -> draft.telNumber
        "EMAIL" -> draft.mailAddress
        "SMS" -> draft.smsNumber
        "LOCATION" -> listOf(draft.latitude, draft.longitude)
            .filter { it.isNotBlank() }.joinToString(", ")
        "BARCODE" -> draft.barcodeInput
        "EVENT" -> draft.eventTitle
        else -> draft.text
    }.replace("\n", " ").trim()

    /** "WiFi · HomeNet" style default name for a fresh template. */
    fun defaultName(
        draft: CreateDraft,
        language: String = LanguageLogic.TRADITIONAL
    ): String {
        val label = (TYPE_LABELS[draft.type] ?: "文字").let { tr(it, language) }
        val snippet = primarySnippet(draft)
        if (snippet.isBlank()) return label
        val short = if (snippet.length > 24) snippet.substring(0, 24) + "…" else snippet
        return "$label · $short"
    }

    /** Newest first; adding past the cap drops the oldest. */
    fun add(list: List<CreateTemplate>, template: CreateTemplate): List<CreateTemplate> =
        (listOf(template) + list.filterNot { it.id == template.id }).take(MAX_TEMPLATES)

    fun remove(list: List<CreateTemplate>, id: Long): List<CreateTemplate> =
        list.filterNot { it.id == id }

    fun listToJson(list: List<CreateTemplate>): String {
        val array = JSONArray()
        for (template in list) {
            val obj = JSONObject()
            obj.put("id", template.id)
            obj.put("name", template.name)
            // The draft rides inside as a parsed object, so a single
            // JSON pass restores everything.
            obj.put("draft", JSONObject(template.draft.toJson()))
            array.put(obj)
        }
        return array.toString()
    }

    /** Bad entries are skipped one by one; a broken file is empty. */
    fun listFromJson(text: String?): List<CreateTemplate> {
        if (text.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(text)
            val out = mutableListOf<CreateTemplate>()
            for (i in 0 until array.length()) {
                try {
                    val obj = array.getJSONObject(i)
                    val draft = CreateDraft.fromJson(obj.getJSONObject("draft").toString())
                        ?: continue
                    out.add(
                        CreateTemplate(
                            id = obj.optLong("id"),
                            name = obj.optString("name", defaultName(draft)),
                            draft = draft
                        )
                    )
                } catch (e: Exception) {
                    // skip the broken entry, keep the rest
                }
            }
            out.take(MAX_TEMPLATES)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
