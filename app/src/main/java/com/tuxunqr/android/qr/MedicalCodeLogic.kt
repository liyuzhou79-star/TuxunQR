package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * Medical / drug code recognition (v1.0.170), content-layer
 * only — the carriers were always decodable; what was missing
 * is naming what the payload IS. Same discipline as the login
 * table and the payment detector: evidence first, a strict
 * structural gate, rather-miss-than-mislabel, and copy that
 * never promises an online authenticity check (the app has no
 * INTERNET permission and cannot verify anything against a
 * registry). Full evidence table: docs/FORMAT_COVERAGE.md.
 *
 * Two kinds:
 *
 *  - DRUG_TRACE — China's drug traceability code (the
 *    electronic supervision code lineage): carrier Code 128,
 *    payload exactly 20 digits, first digit 8. Sources: the
 *    Mashang Fangxin printing specification (the platform
 *    that inherited the supervision-code system) — "the
 *    traceability code is a 20-digit encrypted number,
 *    carried by a Code 128C one-dimensional barcode", worked
 *    example 81234…; NMPAB/T 1002-2019 (code length 20
 *    characters, or the ISO/GS1 route); the CFDA's 2015
 *    supervision-code announcements (20-digit number). The
 *    standard mentions a check digit but no public source
 *    found publishes its algorithm, so it is NOT part of the
 *    gate; the result card says the format matches, nothing
 *    more.
 *
 *  - GS1_UDI — a GS1 element string in UDI shape: AI (01)
 *    plus a GTIN-14 whose GS1 check digit verifies, followed
 *    only by known application identifiers, the whole string
 *    consumed exactly, and at least one production
 *    identifier (AI 10 lot or AI 21 serial). That is the
 *    shape medical-device UDI takes (and one of the shapes
 *    GS1-route drug traceability takes — the card says so).
 *    Carriers: GS1-128, GS1 DataMatrix, GS1 QR Code.
 */
object MedicalCodeLogic {

    enum class Kind { DRUG_TRACE, GS1_UDI }

    /** Short label for banners, rows and search faces. */
    fun kindLabel(
        kind: Kind,
        language: String = LanguageLogic.TRADITIONAL
    ): String = tr(
        when (kind) {
            Kind.DRUG_TRACE -> "藥品追溯碼"
            Kind.GS1_UDI -> "醫療器械 UDI"
        },
        language
    )

    /** Parsed GS1 fields worth showing, when a UDI matches. */
    data class Gs1Fields(
        val gtin: String,
        val lot: String?,
        val serial: String?,
        val expiry: String?,
        val productionDate: String?
    )

    sealed interface Hit {
        data object DrugTrace : Hit
        data class Udi(val fields: Gs1Fields) : Hit
    }

    fun detect(raw: String, format: String?): Hit? {
        if (isDrugTrace(raw, format)) return Hit.DrugTrace
        parseGs1Udi(raw, format)?.let { return Hit.Udi(it) }
        return null
    }

    /** The kind only, for callers that do not show fields. */
    fun detectKind(raw: String, format: String?): Kind? =
        when (detect(raw, format)) {
            is Hit.DrugTrace -> Kind.DRUG_TRACE
            is Hit.Udi -> Kind.GS1_UDI
            null -> null
        }

    /**
     * History-row suffix in the house style (v1.0.225): the
     * medical kind label, or null when this is not a medical
     * code — same shape as PaymentCodeLogic.historySuffix, so
     * the row slot stays one suffix per classifier.
     */
    fun historySuffix(
        raw: String,
        format: String?,
        language: String = LanguageLogic.TRADITIONAL
    ): String? = detectKind(raw, format)?.let { kindLabel(it, language) }

    // ---- Drug traceability code --------------------------------

    /**
     * Code 128 carrier and a payload of exactly 20 digits
     * starting with 8 — no trimming, no partial credit: the
     * printed human-readable form groups the digits with
     * spaces, but what a decoder returns is the bare string.
     */
    fun isDrugTrace(raw: String, format: String?): Boolean {
        if (format != "CODE_128") return false
        if (raw.length != 20) return false
        if (raw[0] != '8') return false
        return raw.all { it.isDigit() }
    }

    // ---- GS1 UDI -----------------------------------------------

    private val UDI_FORMATS = setOf("CODE_128", "DATA_MATRIX", "QR_CODE")

    /** GS1 group separator, how FNC1 arrives in PLAIN text. */
    private const val GS = '\u001D'

    /** Fixed-length AIs we accept: AI -> value length. */
    private val FIXED_AIS = mapOf(
        "01" to 14, // GTIN (handled first, listed for completeness)
        "11" to 6,  // production date YYMMDD
        "12" to 6,  // due date
        "13" to 6,  // packaging date
        "15" to 6,  // best-before date
        "16" to 6,  // sell-by date
        "17" to 6,  // expiry date
        "20" to 2   // product variant
    )

    /** Variable-length AIs we accept (need GS or end of string),
     *  with each AI's GS1 maximum value length: lot / serial 20,
     *  counts 8, the rest 30. */
    private val VARIABLE_AI_MAX_LEN = mapOf(
        "10" to 20, // lot / batch
        "21" to 20, // serial
        "30" to 8, // count
        "37" to 8, // count of trade items
        "240" to 30, // additional product identification
        "241" to 30, // customer part number
        "250" to 30, // secondary serial
        "251" to 30  // reference to source entity
    )

    private val DATE_AIS = setOf("11", "12", "13", "15", "16", "17")

    /**
     * Strictly parse [raw] as a GS1 element string in UDI
     * shape; null when any element is off. The string must be
     * consumed exactly — a trailing fragment fails the parse.
     */
    fun parseGs1Udi(raw: String, format: String?): Gs1Fields? {
        if (format !in UDI_FORMATS) return null
        // A leading FNC1 is the carrier's own mark; decoders
        // may or may not surface it as a leading GS.
        var s = raw.removePrefix(GS.toString())
        if (s.length < 16) return null
        if (!s.startsWith("01")) return null
        val gtin = s.substring(2, 16)
        if (!gtin.all { it.isDigit() }) return null
        if (!gtinCheckDigitValid(gtin)) return null
        s = s.substring(16)

        var lot: String? = null
        var serial: String? = null
        var expiry: String? = null
        var productionDate: String? = null
        var elements = 0
        // Each AI appears at most once in a GS1 element string;
        // a repeat is malformed, not a second value to keep.
        val seenAis = mutableSetOf<String>()
        while (s.isNotEmpty()) {
            if (s.startsWith(GS)) {
                s = s.substring(1)
                if (s.isEmpty()) break // trailing separator is fine
            }
            if (s.length < 2) return null
            val ai2 = s.substring(0, 2)
            val ai3 = if (s.length >= 3) s.substring(0, 3) else ""
            val fixed = FIXED_AIS[ai2]
            when {
                ai2 == "01" -> return null // GTIN only leads, once
                fixed != null -> {
                    if (!seenAis.add(ai2)) return null
                    if (s.length < 2 + fixed) return null
                    val value = s.substring(2, 2 + fixed)
                    if (ai2 in DATE_AIS) {
                        if (!value.all { it.isDigit() } ||
                            !gs1DatePlausible(value)
                        ) {
                            return null
                        }
                        if (ai2 == "17") expiry = value
                        if (ai2 == "11") productionDate = value
                    } else if (!value.all { it.isDigit() }) {
                        return null
                    }
                    s = s.substring(2 + fixed)
                }
                ai2 in VARIABLE_AI_MAX_LEN || ai3 in VARIABLE_AI_MAX_LEN -> {
                    val ai = if (ai2 in VARIABLE_AI_MAX_LEN) ai2 else ai3
                    if (!seenAis.add(ai)) return null
                    val rest = s.substring(ai.length)
                    val end = rest.indexOf(GS)
                    val value =
                        if (end >= 0) rest.substring(0, end) else rest
                    if (value.isEmpty() ||
                        value.length > VARIABLE_AI_MAX_LEN.getValue(ai)
                    ) {
                        return null
                    }
                    if (ai == "30" || ai == "37") {
                        // Counts are numeric, not free text.
                        if (!value.all { it.isDigit() }) {
                            return null
                        }
                    } else if (!value.all { it.isLetterOrDigit() ||
                            it == '-' || it == '.' || it == '/' }
                    ) {
                        return null
                    }
                    if (ai == "10") lot = value
                    if (ai == "21") serial = value
                    s = if (end >= 0) rest.substring(end) else ""
                }
                else -> return null // unknown AI: not our shape
            }
            elements++
        }
        if (elements == 0) return null
        // A UDI's production identifier must carry a lot or a
        // serial; GTIN + dates alone is a product label, not
        // a unit identifier.
        if (lot == null && serial == null) return null
        return Gs1Fields(gtin, lot, serial, expiry, productionDate)
    }

    /** GS1 mod-10 check over the full 14-digit GTIN. */
    fun gtinCheckDigitValid(gtin14: String): Boolean {
        if (gtin14.length != 14 || !gtin14.all { it.isDigit() }) {
            return false
        }
        // From the rightmost data digit leftwards the weights
        // alternate 3, 1, 3, 1… (the check digit itself is
        // position 0 and not summed).
        var sum = 0
        for (i in 0 until 13) {
            val d = gtin14[12 - i] - '0'
            sum += if (i % 2 == 0) d * 3 else d
        }
        val expected = (10 - sum % 10) % 10
        return expected == gtin14[13] - '0'
    }

    /** YYMMDD with a real calendar day: the day must exist in
     *  that month of that year (February 29 only in a leap
     *  year, 30-day months end on the 30th). Day 00 is legal in
     *  GS1 dates: it means "end of month". */
    private fun gs1DatePlausible(yymmdd: String): Boolean {
        val year = 2000 + yymmdd.substring(0, 2).toInt()
        val month = yymmdd.substring(2, 4).toInt()
        val day = yymmdd.substring(4, 6).toInt()
        if (month !in 1..12) return false
        if (day !in 0..31) return false
        if (day == 0) return true
        val maxDay = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            else -> if (isLeapYear(year)) 29 else 28
        }
        return day <= maxDay
    }

    /** Gregorian leap years: divisible by 400, or by 4 but not by 100. */
    private fun isLeapYear(year: Int): Boolean =
        year % 400 == 0 || (year % 4 == 0 && year % 100 != 0)

    /** "260131" -> "2026-01-31" for display; day 00 shows the
     *  month only, as GS1 intends. */
    fun gs1DateDisplay(yymmdd: String?): String? {
        if (yymmdd == null || yymmdd.length != 6) return null
        val year = 2000 + yymmdd.substring(0, 2).toInt()
        val month = yymmdd.substring(2, 4)
        val day = yymmdd.substring(4, 6)
        return if (day == "00") {
            "$year-$month"
        } else {
            "$year-$month-$day"
        }
    }
}
