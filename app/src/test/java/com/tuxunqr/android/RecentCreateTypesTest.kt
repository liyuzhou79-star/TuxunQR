package com.tuxunqr.android

import com.tuxunqr.android.qr.RecentCreateTypes
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * v1.0.63: the create page's type row remembers the types the user
 * generated with most recently. Ordering, recording and the stored
 * string are pinned here so the row can never scramble itself.
 */
class RecentCreateTypesTest {

    private val all = listOf(
        "TEXT", "URL", "WIFI", "CONTACT", "PHONE",
        "EMAIL", "SMS", "LOCATION", "BARCODE", "EVENT"
    )

    @Test
    fun noHistoryKeepsTheOriginalOrderWordForWord() {
        assertEquals(all, RecentCreateTypes.orderedTypes(all, emptyList()))
        assertEquals(all, RecentCreateTypes.orderedTypes(all, RecentCreateTypes.parseStored(null)))
        assertEquals(all, RecentCreateTypes.orderedTypes(all, RecentCreateTypes.parseStored("")))
    }

    @Test
    fun recentTypesComeFirstAndTheRestKeepTheirOrder() {
        val ordered = RecentCreateTypes.orderedTypes(all, listOf("WIFI", "TEXT"))
        assertEquals(
            listOf(
                "WIFI", "TEXT", "URL", "CONTACT", "PHONE",
                "EMAIL", "SMS", "LOCATION", "BARCODE", "EVENT"
            ),
            ordered
        )
        // Same set, nothing lost, nothing duplicated.
        assertEquals(all.toSet(), ordered.toSet())
        assertEquals(all.size, ordered.size)
    }

    @Test
    fun unknownAndDuplicateRecentKeysAreDropped() {
        val ordered = RecentCreateTypes.orderedTypes(
            all, listOf("NOPE", "SMS", "SMS", "ALSO_NOPE")
        )
        assertEquals("SMS", ordered.first())
        assertEquals(all.toSet(), ordered.toSet())
        assertEquals(all.size, ordered.size)
    }

    @Test
    fun recordUseMovesToFrontDeduplicatesAndCaps() {
        var recent = emptyList<String>()
        recent = RecentCreateTypes.recordUse(recent, "TEXT")
        assertEquals(listOf("TEXT"), recent)
        recent = RecentCreateTypes.recordUse(recent, "WIFI")
        assertEquals(listOf("WIFI", "TEXT"), recent)
        // Re-using the front type is a no-op.
        assertEquals(recent, RecentCreateTypes.recordUse(recent, "WIFI"))
        // Re-using an older type pulls it back to the front.
        recent = RecentCreateTypes.recordUse(recent, "TEXT")
        assertEquals(listOf("TEXT", "WIFI"), recent)
        // The fourth distinct type pushes the oldest out (cap 3).
        recent = RecentCreateTypes.recordUse(recent, "URL")
        recent = RecentCreateTypes.recordUse(recent, "PHONE")
        assertEquals(listOf("PHONE", "URL", "TEXT"), recent)
    }

    @Test
    fun storedFormRoundTripsAndToleratesJunk() {
        val recent = listOf("WIFI", "TEXT", "EVENT")
        assertEquals(
            recent,
            RecentCreateTypes.parseStored(RecentCreateTypes.toStored(recent))
        )
        assertEquals("", RecentCreateTypes.toStored(emptyList()))
        assertEquals(emptyList<String>(), RecentCreateTypes.parseStored(" , ,"))
        assertEquals(
            listOf("WIFI", "TEXT"),
            RecentCreateTypes.parseStored("WIFI,, TEXT ,WIFI")
        )
    }
}
