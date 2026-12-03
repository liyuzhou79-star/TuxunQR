package com.tuxunqr.android.util

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.tuxunqr.android.qr.PrintLayoutLogic
import java.io.FileOutputStream

/**
 * Print a code bitmap through the system print manager. Framework
 * APIs only — printing needs no permission and no extra library.
 * The job name follows the saved-file naming habit so the print
 * queue shows the same timestamped name as Download/TuxunQR files.
 */
object CodePrint {

    fun print(
        context: Context,
        bitmap: Bitmap,
        language: String = LanguageLogic.TRADITIONAL
    ): Boolean {
        return try {
            val manager =
                context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    ?: return false
            val jobName = FileNames.codeImageFileName(System.currentTimeMillis())
                .removeSuffix(".png")
            manager.print(jobName, CodePrintAdapter(bitmap, jobName, language), null)
            true
        } catch (e: Exception) {
            false
        }
    }
}

private class CodePrintAdapter(
    private val bitmap: Bitmap,
    private val jobName: String,
    private val language: String = LanguageLogic.TRADITIONAL
) : PrintDocumentAdapter() {

    private var pageHeight = 0
    private var pageWidth = 0

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        try {
            val media = newAttributes.mediaSize
            pageWidth = (media?.widthMils ?: 8270) * 72 / 1000
            pageHeight = (media?.heightMils ?: 11690) * 72 / 1000
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(jobName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        } catch (e: Exception) {
            callback.onLayoutFailed(tr("排版失敗", language))
        }
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val document = PdfDocument()
        try {
            val width = if (pageWidth > 0) pageWidth else 595 // A4 at 72dpi
            val height = if (pageHeight > 0) pageHeight else 842
            val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            val rect = PrintLayoutLogic.fit(
                pageWidth = width,
                pageHeight = height,
                margin = 36,
                bitmapWidth = bitmap.width,
                bitmapHeight = bitmap.height
            )
            if (rect.width > 0 && rect.height > 0) {
                val dest = Rect(rect.left, rect.top, rect.left + rect.width, rect.top + rect.height)
                canvas.drawBitmap(bitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
            }
            document.finishPage(page)
            FileOutputStream(destination.fileDescriptor).use { out ->
                document.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(tr("寫入失敗", language))
        } finally {
            document.close()
        }
    }
}
