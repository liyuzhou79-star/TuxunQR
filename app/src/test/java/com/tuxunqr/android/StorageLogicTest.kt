package com.tuxunqr.android

import com.tuxunqr.android.data.StorageLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class StorageLogicTest {

    @Test
    fun formatBytesBoundaries() {
        assertEquals("0 B", StorageLogic.formatBytes(0))
        assertEquals("512 B", StorageLogic.formatBytes(512))
        assertEquals("1023 B", StorageLogic.formatBytes(1023))
        assertEquals("1.0 KB", StorageLogic.formatBytes(1024))
        assertEquals("1.5 KB", StorageLogic.formatBytes(1536))
        assertEquals("1.0 MB", StorageLogic.formatBytes(1024L * 1024L))
        assertEquals("5.0 MB", StorageLogic.formatBytes(5L * 1024L * 1024L))
        assertEquals("0 B", StorageLogic.formatBytes(-7))
    }

    @Test
    fun totalBytesClampsNegatives() {
        assertEquals(300L, StorageLogic.totalBytes(100, 200, 0))
        assertEquals(100L, StorageLogic.totalBytes(100, -50, 0))
        assertEquals(0L, StorageLogic.totalBytes())
    }

    @Test
    fun usageTotalSumsTheThreeByteParts() {
        val usage = StorageLogic.Usage(
            historyCount = 12,
            historyBytes = 2048,
            templateCount = 3,
            draftBytes = 512,
            shareCacheBytes = 1024
        )
        assertEquals(3584L, usage.totalBytes)
        assertEquals(12, usage.historyCount)
        assertEquals(3, usage.templateCount)
    }
}
