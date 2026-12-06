package com.tuxunqr.android

import com.tuxunqr.android.data.Changelog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogTest {

    private fun versionParts(version: String): List<Int> =
        version.split(".").map { it.toInt() }

    @Test
    fun versionsAreStrictlyDescendingWithoutDuplicates() {
        val versions = Changelog.ENTRIES.map { it.version }
        assertEquals(versions.size, versions.toSet().size)
        val sorted = versions.sortedWith { a, b ->
            val pa = versionParts(a)
            val pb = versionParts(b)
            var cmp = 0
            for (i in 0 until maxOf(pa.size, pb.size)) {
                cmp = (pb.getOrElse(i) { 0 }).compareTo(pa.getOrElse(i) { 0 })
                if (cmp != 0) break
            }
            cmp
        }
        assertEquals(sorted, versions)
    }

    @Test
    fun coversEveryReleaseFromCurrentBackToFirst() {
        assertEquals("1.0.274", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.274, no gaps.
        assertEquals(275, Changelog.ENTRIES.size)
        val expected = (0..274).map { "1.0.$it" }.toSet()
        assertEquals(expected, Changelog.ENTRIES.map { it.version }.toSet())
    }

    @Test
    fun everyEntryHasNonEmptySectionsAndLines() {
        for (entry in Changelog.ENTRIES) {
            assertTrue("no sections for ${entry.version}", entry.sections.isNotEmpty())
            for (section in entry.sections) {
                assertTrue(section.title.isNotBlank())
                assertTrue(
                    "empty section ${section.title} in ${entry.version}",
                    section.lines.isNotEmpty()
                )
                for (line in section.lines) {
                    assertTrue(line.isNotBlank())
                }
            }
        }
    }

    @Test
    fun currentAndPreviousSplitTheList() {
        assertEquals(Changelog.ENTRIES.first(), Changelog.current())
        assertEquals(Changelog.ENTRIES.drop(1), Changelog.previous())
        assertEquals("1.0.273", Changelog.previous().first().version)
    }
}
