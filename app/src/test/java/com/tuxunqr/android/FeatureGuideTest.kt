package com.tuxunqr.android

import com.tuxunqr.android.data.FeatureGuide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureGuideTest {

    @Test
    fun groupsAreTheFourFixedGroupsInOrder() {
        assertEquals(
            listOf("掃描", "製作", "歷史", "其他"),
            FeatureGuide.GROUPS.map { it.title }
        )
        for (group in FeatureGuide.GROUPS) {
            assertTrue("empty group ${group.title}", group.entries.isNotEmpty())
        }
    }

    @Test
    fun entryCountMatchesTheWholeList() {
        assertEquals(22, FeatureGuide.entryCount())
        assertEquals(
            FeatureGuide.GROUPS.sumOf { it.entries.size },
            FeatureGuide.entryCount()
        )
    }

    @Test
    fun titlesAreUniqueAndNothingIsBlank() {
        val titles = FeatureGuide.GROUPS.flatMap { g -> g.entries.map { it.title } }
        assertEquals(titles.size, titles.toSet().size)
        for (group in FeatureGuide.GROUPS) {
            for (entry in group.entries) {
                assertTrue(entry.title.isNotBlank())
                assertTrue("blank blurb for ${entry.title}", entry.blurb.isNotBlank())
            }
        }
    }

    @Test
    fun targetsOnlyPointAtRealPages() {
        for (group in FeatureGuide.GROUPS) {
            for (entry in group.entries) {
                val target = entry.target ?: continue
                assertTrue(
                    "unknown target $target for ${entry.title}",
                    target in FeatureGuide.TARGETS
                )
            }
        }
        // Every navigable page is reachable from at least one entry.
        val used = FeatureGuide.GROUPS.flatMap { it.entries }
            .mapNotNull { it.target }.toSet()
        assertEquals(FeatureGuide.TARGETS, used)
    }
}
