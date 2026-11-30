package com.tuxunqr.android

import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryImportLogicTest {

    @Test
    fun allFoundKeptInPickOrder() {
        val summary = GalleryImportLogic.summarize(
            listOf(
                DecodedCode("https://a.example", "QR_CODE"),
                DecodedCode("012345678905", "UPC_A"),
                DecodedCode("hello", "DATA_MATRIX")
            )
        )
        assertEquals(3, summary.total)
        assertEquals(3, summary.kept.size)
        assertEquals("https://a.example", summary.kept[0].text)
        assertEquals("hello", summary.kept[2].text)
        assertEquals(0, summary.notFound)
        assertEquals(0, summary.duplicates)
    }

    @Test
    fun duplicatesSameTextAndFormatCountedOnce() {
        val summary = GalleryImportLogic.summarize(
            listOf(
                DecodedCode("same", "QR_CODE"),
                DecodedCode("same", "QR_CODE"),
                DecodedCode("same", "QR_CODE")
            )
        )
        assertEquals(1, summary.kept.size)
        assertEquals(2, summary.duplicates)
    }

    @Test
    fun sameTextDifferentFormatIsNotDuplicate() {
        val summary = GalleryImportLogic.summarize(
            listOf(
                DecodedCode("12345", "QR_CODE"),
                DecodedCode("12345", "CODE_128")
            )
        )
        assertEquals(2, summary.kept.size)
        assertEquals(0, summary.duplicates)
    }

    @Test
    fun notFoundPicturesCounted() {
        val summary = GalleryImportLogic.summarize(
            listOf(null, DecodedCode("x", "QR_CODE"), null)
        )
        assertEquals(3, summary.total)
        assertEquals(1, summary.kept.size)
        assertEquals(2, summary.notFound)
    }

    @Test
    fun emptyAndAllMissing() {
        val empty = GalleryImportLogic.summarize(emptyList())
        assertEquals(0, empty.total)
        assertTrue(empty.kept.isEmpty())
        val missing = GalleryImportLogic.summarize(listOf(null, null))
        assertEquals(0, missing.kept.size)
        assertEquals(2, missing.notFound)
    }
}
