package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryJsonTest {

    @Test
    fun historyListRoundTrips() {
        val entries = listOf(
            HistoryEntry(3L, HistoryEntry.KIND_SCAN, "https://a.com", "QR_CODE", 3000L),
            HistoryEntry(2L, HistoryEntry.KIND_CREATE, "WIFI:T:nopass;S:Cafe;;", "QR_CODE", 2000L),
            HistoryEntry(1L, HistoryEntry.KIND_SCAN, "6901234567892", null, 1000L)
        )
        val restored = HistoryEntry.listFromJson(HistoryEntry.listToJson(entries))
        assertEquals(entries, restored)
        assertNull(restored[2].format)
    }

    @Test
    fun emptyAndBrokenJsonGiveEmptyList() {
        assertEquals(emptyList<HistoryEntry>(), HistoryEntry.listFromJson(""))
        assertEquals(emptyList<HistoryEntry>(), HistoryEntry.listFromJson("not json"))
    }
}
