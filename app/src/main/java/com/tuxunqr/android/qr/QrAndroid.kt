package com.tuxunqr.android.qr

import android.graphics.Bitmap
import androidx.camera.core.ImageProxy
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.BarcodeFormat
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer

/** Android-side bridges between camera/gallery frames and [QrCodec]. */
object QrAndroid {

    private val cameraHints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(
            BarcodeFormat.QR_CODE,
            BarcodeFormat.EAN_13,
            BarcodeFormat.EAN_8,
            BarcodeFormat.UPC_A,
            BarcodeFormat.UPC_E,
            BarcodeFormat.CODE_128,
            BarcodeFormat.CODE_39,
            BarcodeFormat.CODE_93,
            BarcodeFormat.ITF,
            BarcodeFormat.CODABAR,
            BarcodeFormat.DATA_MATRIX,
            BarcodeFormat.AZTEC,
            BarcodeFormat.PDF_417
        )
    )

    fun matrixToBitmap(matrix: BitMatrix): Bitmap {
        val pixels = QrCodec.matrixToPixels(matrix)
        val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
        return bitmap
    }

    /** Decode a gallery bitmap; downscales very large images first. */
    fun decodeBitmap(original: Bitmap): DecodedCode? {
        val maxDim = 1600
        val scale = maxOf(original.width, original.height).toFloat() / maxDim
        val bitmap = if (scale > 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width / scale).toInt(),
                (original.height / scale).toInt(),
                true
            )
        } else {
            original
        }
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return QrCodec.decodeFromPixels(pixels, bitmap.width, bitmap.height)
    }

    /**
     * Decode one camera analysis frame (YUV_420_888). QR codes decode at
     * any rotation natively; for 1D barcodes the rotated variants of the
     * frame are tried as fallbacks so portrait-held barcodes still read.
     */
    fun decodeImageProxy(image: ImageProxy): DecodedCode? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val bytes = ByteArray(width * height)
        val row = ByteArray(rowStride)
        for (y in 0 until height) {
            buffer.position(y * rowStride)
            val toRead = minOf(rowStride, buffer.remaining())
            if (toRead <= 0) break
            buffer.get(row, 0, toRead)
            System.arraycopy(row, 0, bytes, y * width, minOf(width, toRead))
        }
        var source: LuminanceSource =
            PlanarYUVLuminanceSource(bytes, width, height, 0, 0, width, height, false)
        val reader = MultiFormatReader().apply { setHints(cameraHints) }
        try {
            for (attempt in 0..3) {
                try {
                    val result = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
                    return DecodedCode(result.text, result.barcodeFormat?.name ?: "QR_CODE")
                } catch (e: Exception) {
                    // rotate 90 degrees and try again
                } finally {
                    reader.reset()
                }
                source = source.rotateCounterClockwise()
            }
        } finally {
            reader.reset()
        }
        return null
    }
}
