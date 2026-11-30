package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditTest {

    // The eight colour schemes' text pairs, copied from Theme.kt —
    // when a theme colour changes there, change it here too and let
    // this test judge whether the new pair still meets WCAG AA.
    // Order per scheme: primary, onPrimary, primaryContainer,
    // onPrimaryContainer, tertiary. Backgrounds are the M3 baseline
    // surfaces the schemes sit on (light #FFFBFE, dark #141218).
    private data class Scheme(
        val name: String,
        val background: Long,
        val primary: Long,
        val onPrimary: Long,
        val primaryContainer: Long,
        val onPrimaryContainer: Long,
        val tertiary: Long
    )

    private val schemes = listOf(
        Scheme("purple light", 0xFFFFFBFE, 0xFF6C4CE0, 0xFFFFFFFF, 0xFFE7DEFF, 0xFF21005D, 0xFF984061),
        Scheme("purple dark", 0xFF141218, 0xFFD0BCFF, 0xFF381E72, 0xFF4F378B, 0xFFEADDFF, 0xFFEFB8C8),
        Scheme("mono light", 0xFFFFFBFE, 0xFF1B1B1B, 0xFFFFFFFF, 0xFFE2E2E2, 0xFF1B1B1B, 0xFF5A5A5A),
        Scheme("mono dark", 0xFF141218, 0xFFE6E6E6, 0xFF1B1B1B, 0xFF3A3A3A, 0xFFE6E6E6, 0xFFBDBDBD),
        Scheme("pink light", 0xFFFFFBFE, 0xFFC2185B, 0xFFFFFFFF, 0xFFFFD9E3, 0xFF5F0F2C, 0xFF8E4585),
        Scheme("pink dark", 0xFF141218, 0xFFFFB1C8, 0xFF5F0F2C, 0xFF7E2749, 0xFFFFD9E3, 0xFFF2B8C6),
        Scheme("blue light", 0xFFFFFBFE, 0xFF1565C0, 0xFFFFFFFF, 0xFFD3E4FF, 0xFF001D36, 0xFF00696D),
        Scheme("blue dark", 0xFF141218, 0xFFA8C7FF, 0xFF0A305F, 0xFF00468C, 0xFFD3E4FF, 0xFF7DD3FC)
    )

    @Test
    fun contrastLogicSanity() {
        // Black on white is the maximum possible ratio, 21:1.
        assertEquals(21.0, ContrastLogic.ratio(0xFF000000, 0xFFFFFFFF), 0.01)
        assertEquals(1.0, ContrastLogic.ratio(0xFFFFFFFF, 0xFFFFFFFF), 0.01)
    }

    @Test
    fun everyThemeTextPairMeetsAA() {
        for (scheme in schemes) {
            assertTrue(
                "${scheme.name} primary on background",
                ContrastLogic.meetsAA(scheme.primary, scheme.background)
            )
            assertTrue(
                "${scheme.name} onPrimary on primary",
                ContrastLogic.meetsAA(scheme.onPrimary, scheme.primary)
            )
            assertTrue(
                "${scheme.name} onPrimaryContainer on primaryContainer",
                ContrastLogic.meetsAA(scheme.onPrimaryContainer, scheme.primaryContainer)
            )
            assertTrue(
                "${scheme.name} tertiary on background",
                ContrastLogic.meetsAA(scheme.tertiary, scheme.background)
            )
        }
    }

    @Test
    fun resultCardGreysMeetAAOnWhite() {
        // ResultCardRenderer's fixed white card: body text, the
        // label/raw grey and (after the v1.0.10 fix) the footer grey.
        assertTrue(ContrastLogic.meetsAA(0xFF111111, 0xFFFFFFFF))
        assertTrue(ContrastLogic.meetsAA(0xFF6E6E6E, 0xFFFFFFFF))
    }

    @Test
    fun historyLogicAtFullCapacity() {
        // 500 entries: the store's cap. Stats and the stacked filter
        // must stay correct at that size (both are single passes).
        val todayStart = 1_000_000L
        val entries = (0 until 500).map { i ->
            HistoryEntry(
                id = i.toLong(),
                kind = if (i % 2 == 0) HistoryEntry.KIND_CREATE else HistoryEntry.KIND_SCAN,
                content = "entry number $i,",
                format = if (i % 3 == 0) "EAN_13" else "QR_CODE",
                timestamp = if (i < 100) todayStart + i else todayStart - 1 - i,
                favorite = i % 5 == 0
            )
        }
        val stats = HistoryLogic.stats(entries, todayStart)
        assertEquals(500, stats.total)
        assertEquals(100, stats.favorites)
        assertEquals(100, stats.today)

        val qrOnly = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, "QR_CODE", ""
        )
        assertEquals(333, qrOnly.size)
        val searched = HistoryLogic.filter(
            entries, HistoryLogic.Mode.CREATES, null, "number 42,"
        )
        assertEquals(listOf(42L), searched.map { it.id })
        assertEquals(
            listOf("EAN_13", "QR_CODE"),
            HistoryLogic.distinctFormats(entries).sorted()
        )
    }
}
