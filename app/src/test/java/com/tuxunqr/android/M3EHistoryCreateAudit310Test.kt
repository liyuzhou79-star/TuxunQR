package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.NoteLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 16, first leg (v1.0.310): history and creation re-check,
 * second round — the .289 history fixes (full-width-space single
 * query, batch delete colliding with a pending single delete) and
 * the .290 creation fix classes (spacing counted twice, the
 * two-child fill-in-example block, the dead height row for
 * two-dimensional batch codes) read back line by line and still
 * in place, eleven history faces and nine creation faces checked
 * item by item. Zero real problems found, so production is
 * untouched; this file pins what the JVM suite can reach
 * (changelog, the >= table guard, the three-language rendering,
 * and the second-round behaviour probes), and the source-level
 * pins (the untouched production tree, the entrance / Box /
 * AnimatedVisibility child counts, the spacedBy + Spacer
 * co-occurrences, the zero Log.* pin, the fixture yardstick, the
 * .289/.290 fix sites themselves) live in hidden/sweep310.py and
 * hidden/i18n310_audit.py.
 *
 * Sixteenth batch (.311): >= guard (1349), non-closing version.
 */
class M3EHistoryCreateAudit310Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog311Continuous() {
        assertEquals(312, Changelog.ENTRIES.size)
        assertEquals("1.0.311", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.311, no gaps.
        assertEquals(
            (0..311).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.310", Changelog.previous().first().version)
        assertEquals(311, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1345Keys() {
        // 1341 (v1.0.309) + 4 new v1.0.310 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Sixteenth batch (.311): >= guard (1349), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1349)
    }

    @Test
    fun entry310RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.310" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十四版：历史与制作复查第二轮"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十六批第一版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 311 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, forty-fourth version: a second re-check of history and creation — the two v1.0.289 fixes and the three v1.0.290 fix classes read back line by line and still in place, eleven history faces and nine creation faces checked item by item; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero production changes: all five repair points hold line by line — the full-width-space single query, batch delete colliding with a pending single delete, spacing counted twice, the two-child fill-in-example block, and the dead height row for two-dimensional batch codes; the 500-entry cap on all three paths, 200-character notes, pinning, favorites and multi-select, the four filter dimensions, statistics and the 7-day chart, the format distribution, the CSV guard, medical suffixes, the 50-line batch cap, drafts and templates, captions, pinning and notes on the code page, and noise-code recreation are all untouched.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Sixteenth batch, first leg: v1.0.310, the second history-and-creation re-check, has shipped; the next leg, v1.0.311, re-checks the settings centre for the second time.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 311 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1345 keys; all 2187 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.310 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .310 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.310" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.310 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .309 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.309" }
        assertTrue(prev.sections[0].lines[3].contains("310 條"))
        assertTrue(prev.sections[0].lines[3].contains("1341 條"))
        assertTrue(prev.sections[0].lines[3].contains("2179 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry310ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.310" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.310" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.310 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry309RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.309" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 310 條"))
        assertTrue(line.contains("譯表 1341 條"))
        assertTrue(line.contains("全量測試 2179 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十三版"))
        // The sixteenth batch's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here: .310 is the
        // first leg (311 / 1345 / 2187), .311 / .312 are filled
        // in by the later legs.
        val leg310 = Changelog.ENTRIES.first { it.version == "1.0.310" }
        assertTrue(leg310.sections[0].lines[3].contains("311 條"))
        assertTrue(leg310.sections[0].lines[3].contains("1345 條"))
        assertTrue(leg310.sections[0].lines[3].contains("2187 例"))
    }

    // ---------- history + creation, second-round probes ----------

    private fun entry(id: Long, content: String, format: String?, ts: Long = id) =
        HistoryEntry(id, HistoryEntry.KIND_SCAN, content, format, ts)

    @Test
    fun historyCreateSecondRoundProbes() {
        val wx = entry(1, "微信支付", "QR_CODE")
        val hello = entry(2, "hello world", "QR_CODE")
        val entries = listOf(wx, hello)
        // --- .289 fix 1: a lone full-width space is no filter,
        // exactly like a lone ASCII space; a full-width space
        // inside a query still normalises and hits.
        assertEquals(
            setOf(1L, 2L),
            HistoryLogic.filter(entries, HistoryLogic.Mode.ALL, null, "　").map { it.id }.toSet()
        )
        assertEquals(
            setOf(1L, 2L),
            HistoryLogic.filter(entries, HistoryLogic.Mode.ALL, null, " ").map { it.id }.toSet()
        )
        assertEquals(listOf(wx), HistoryLogic.filter(entries, HistoryLogic.Mode.ALL, null, "　微信"))
        assertEquals(listOf(wx), HistoryLogic.filter(entries, HistoryLogic.Mode.ALL, null, "微信"))
        // --- Empty-format old records ride the QR bucket:
        // the QR chip must not drop them, the distribution
        // must count them there, and no dead chip appears.
        val blankFormat = listOf(
            entry(3, "old one", null),
            entry(4, "old two", ""),
            entry(5, "new one", "CODE_128")
        )
        val qrOnly = HistoryLogic.filter(blankFormat, HistoryLogic.Mode.ALL, "QR_CODE", "")
        assertEquals(setOf(3L, 4L), qrOnly.map { it.id }.toSet())
        val dist = HistoryLogic.formatDistribution(blankFormat)
        assertEquals(blankFormat.size, dist.sumOf { it.count })
        assertEquals(2, dist.first { it.format == "QR_CODE" }.count)
        assertEquals(listOf("CODE_128"), HistoryLogic.distinctFormats(blankFormat).sorted())
        // --- Pinned entries lead under every sort: NEWEST here.
        val pinned = listOf(
            entry(6, "new unpinned", "QR_CODE", ts = 3),
            entry(7, "old pinned", "QR_CODE", ts = 1).copy(pinned = true),
            entry(8, "mid unpinned", "QR_CODE", ts = 2)
        )
        assertEquals(
            listOf(7L, 6L, 8L),
            HistoryLogic.filter(pinned, HistoryLogic.Mode.ALL, null, "").map { it.id }
        )
        // --- Notes: 200 chars, blank stores as no note.
        assertEquals(200, NoteLogic.MAX_CHARS)
        assertEquals("x".repeat(200), NoteLogic.normalize("x".repeat(250)))
        assertEquals("", NoteLogic.normalize("   "))
        assertFalse(NoteLogic.hasNote("   "))
        assertEquals("a b c", NoteLogic.listLine("a\n\n  b\tc"))
        // --- CSV formula guard: = / + / - / @ first, and a
        // leading newline still counts as blank before the mark.
        val csv = HistoryExport.formatCsv(
            listOf(
                entry(9, "=2+2", "QR_CODE"),
                entry(10, "\n=HYPERLINK(\"x\")", "QR_CODE"),
                entry(11, "hello", "QR_CODE")
            )
        )
        assertTrue(csv.contains("\"'=2+2\""))
        assertTrue(csv.contains("'\n=HYPERLINK"))
        assertTrue(csv.contains("\"hello\""))
        assertFalse(csv.contains("'hello"))
        // --- Medical suffixes share one slot with payment and
        // login: a drug-trace row grows only the medical suffix,
        // and a UDI row grows only the UDI suffix.
        val drug = "81234567890123456789"
        assertNotNull(MedicalCodeLogic.historySuffix(drug, "CODE_128"))
        assertNull(PaymentCodeLogic.historySuffix(drug))
        assertNull(LoginAuthLogic.historySuffix(drug))
        val udi = "01" + "69712345678907" + "17000229" + "10LOT1"
        assertNotNull(MedicalCodeLogic.historySuffix(udi, "DATA_MATRIX"))
        assertNull(PaymentCodeLogic.historySuffix(udi))
        assertNull(LoginAuthLogic.historySuffix(udi))
        // --- 500-entry cap, third path (restore merge): 501
        // distinct imports keep the 500 newest, oldest drops.
        val big = (1..501).map { i -> entry(i.toLong(), "cap-$i", "QR_CODE", ts = i.toLong()) }
        val merged = HistoryBackup.merge(emptyList(), big)
        assertEquals(500, merged.size)
        assertEquals(501L, merged.first().timestamp)
        assertEquals(2L, merged.last().timestamp)
        assertFalse(merged.any { it.timestamp == 1L })
        // --- Noise capacity boundary: the biggest grid carries
        // 289 payload bytes; the envelope overhead is 45 bytes
        // (29 header + 16 GCM tag), so 244 bytes of plaintext
        // is exactly the encrypted boundary.
        assertEquals(289, NoiseCode.maxPayload(57))
        assertTrue(NoiseCode.fits(289))
        assertFalse(NoiseCode.fits(290))
        assertEquals(57, NoiseCode.gridSizeFor(289))
        assertNull(NoiseCode.gridSizeFor(290))
        assertEquals(45, SecretEnvelope.binaryLength(0))
        assertEquals(289, SecretEnvelope.binaryLength(244))
        assertNull(NoiseCode.payloadBytesFor("x".repeat(290)))
        // --- Noise recreation: a NOISE history text refills a
        // BARCODE draft, and validation takes the NOISE branch.
        val draft = RecreateLogic.draftFromPayload("hello noise", "NOISE")
        assertEquals("BARCODE", draft.type)
        assertEquals("NOISE", draft.barcodeFormat)
        assertEquals("hello noise", draft.barcodeInput)
        assertTrue(BarcodeLogic.validate("NOISE", "hello noise") is BarcodeValidation.Ok)
        assertTrue(BarcodeLogic.validate("NOISE", "") is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("NOISE", "x".repeat(500)) is BarcodeValidation.Error)
        // --- Batch cap: 50 lines, blanks dropped before counting.
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        val lines = BatchGenerateLogic.splitLines((1..51).joinToString("\n") { "line$it" } + "\n\n")
        assertEquals(51, lines.size)
        assertTrue(lines.size > BatchGenerateLogic.MAX_LINES)
        assertEquals(50, BatchGenerateLogic.splitLines((1..50).joinToString("\n") { "line$it" }).size)
        assertEquals(
            50,
            BatchGenerateLogic.plan((1..50).map { "line$it" }, "QR_CODE")
                .filterIsInstance<BatchGenerateLogic.Planned.Ok>().size
        )
        // --- Barcode height tiers: SHORT 240 / STANDARD 360 /
        // TALL 600, unknown tier falls back to standard, and a
        // two-dimensional format ignores the tier entirely.
        assertEquals(240, ImageSizeLogic.nativeHeight("SHORT"))
        assertEquals(360, ImageSizeLogic.nativeHeight("STANDARD"))
        assertEquals(600, ImageSizeLogic.nativeHeight("TALL"))
        assertEquals("STANDARD", ImageSizeLogic.normalizeHeightTier("BOGUS"))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("DATA_MATRIX", 1024, "TALL"))
        // Sizes normalise to 512 / 1024 / 2048 first (960 falls
        // back to 1024), and the tier height scales with the
        // width: SHORT 240 / STANDARD 360 / TALL 600 are the
        // native heights at BARCODE_NATIVE_WIDTH 960.
        assertEquals(1024, ImageSizeLogic.normalize(960))
        assertEquals(1024 to 256, ImageSizeLogic.targetDimensions("CODE_128", 1024, "SHORT"))
        assertEquals(1024 to 384, ImageSizeLogic.targetDimensions("CODE_128", 1024, "STANDARD"))
        assertEquals(1024 to 640, ImageSizeLogic.targetDimensions("CODE_128", 1024, "TALL"))
        assertEquals(512 to 128, ImageSizeLogic.targetDimensions("CODE_128", 512, "SHORT"))
        assertEquals(1024 to 512, ImageSizeLogic.targetDimensions("PDF_417", 1024, "TALL"))
        // --- Drafts and templates carry no secret: the JSON
        // shape has no secret key, and the template cap is 20,
        // newest first, oldest dropped.
        assertFalse(CreateDraft().toJson().contains("secret", ignoreCase = true))
        assertEquals(CreateDraft(), CreateDraft.fromJson(CreateDraft().toJson()))
        val many = (1..21).map { i -> CreateTemplate(i.toLong(), "t$i", CreateDraft(text = "x$i")) }
        val capped = many.fold(emptyList<CreateTemplate>()) { acc, t -> CreateTemplates.add(acc, t) }
        assertEquals(20, capped.size)
        assertEquals("t21", capped.first().name)
        assertFalse(capped.any { it.name == "t1" })
    }

    // ---------- i18n: three renderings + missing-key fallback ----------

    @Test
    fun missingKeyFallsBackToTraditional() {
        // Every key in the table must carry three non-blank
        // renderings: a blank simplified or English string
        // would show an empty label in that language.
        for ((traditional, pair) in AppStrings.TABLE) {
            assertTrue("blank traditional key", traditional.isNotBlank())
            assertTrue("blank simplified for $traditional", pair.first.isNotBlank())
            assertTrue("blank English for $traditional", pair.second.isNotBlank())
        }
        // A missing key falls back to the traditional text
        // itself, in all three languages — never blank, never
        // a crash, never a raw key shown as an empty string.
        val missing = "不存在的鍵"
        assertEquals(missing, tr(missing, trad))
        assertEquals(missing, tr(missing, simp))
        assertEquals(missing, tr(missing, en))
        // And the fallback only fires for missing keys: a real
        // key still returns its mapped rendering.
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
    }

    @Test
    fun guide25AndFaq16StillHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
