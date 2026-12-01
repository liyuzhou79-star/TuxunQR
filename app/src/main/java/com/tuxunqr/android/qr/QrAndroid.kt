package com.tuxunqr.android.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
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

    fun matrixToBitmap(
        matrix: BitMatrix,
        foreground: Int = 0xFF000000.toInt(),
        background: Int = 0xFFFFFFFF.toInt()
    ): Bitmap {
        val pixels = QrCodec.matrixToPixels(matrix, foreground, background)
        val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
        return bitmap
    }

    /**
     * Draw [icon] in the centre of a QR bitmap (used with higher error
     * correction so the covered modules still decode). A white rounded
     * pad sits behind the icon so it never touches the code directly.
     */
    fun drawCenterIcon(qr: Bitmap, icon: Bitmap): Bitmap {
        val result = qr.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val iconSize = (qr.width * 0.20f)
        val pad = iconSize * 0.14f
        val left = (qr.width - iconSize) / 2f
        val top = (qr.height - iconSize) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawRoundRect(
            left - pad, top - pad, left + iconSize + pad, top + iconSize + pad,
            pad, pad, paint
        )
        val scaled = Bitmap.createScaledBitmap(icon, iconSize.toInt(), iconSize.toInt(), true)
        canvas.drawBitmap(scaled, left, top, null)
        return result
    }

    /** Decode a gallery bitmap; downscales very large images first. */
    fun decodeBitmap(original: Bitmap): DecodedCode? {
        return try {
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
            QrCodec.decodeFromPixels(pixels, bitmap.width, bitmap.height)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Decode one camera analysis frame (YUV_420_888).
     *
     * Crash-safety contract: this runs on the camera analyzer thread,
     * where an escaping exception kills the process. The whole body is
     * guarded; any failure (odd buffer geometry, a decoder edge case)
     * simply means "nothing decoded in this frame" and returns null.
     *
     * Attempts follow [DecodePlan]: most frames only try the plain
     * orientation (2D symbologies do not care about rotation), every
     * fourth frame also tries the rotated orientations for sideways
     * 1D barcodes and a centre-crop pass for distant small codes,
     * and the inverted pass runs when [tryInverted] is on so
     * white-on-black codes read. [onLuminance], when given,
     * receives the frame's average luminance for the low-light hint.
     */
    fun decodeImageProxy(
        image: ImageProxy,
        tryInverted: Boolean = true,
        frameIndex: Long = 0L,
        onLuminance: ((Int) -> Unit)? = null
    ): DecodedCode? {
        return try {
            decodeFrame(image, tryInverted, frameIndex, onLuminance)
        } catch (e: Exception) {
            null
        }
    }

    private fun decodeFrame(
        image: ImageProxy,
        tryInverted: Boolean,
        frameIndex: Long,
        onLuminance: ((Int) -> Unit)?
    ): DecodedCode? {
        val plane = image.planes.firstOrNull() ?: return null
        val width = image.width
        val height = image.height
        if (width <= 0 || height <= 0) return null
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        if (rowStride <= 0 || pixelStride <= 0) return null

        // Copy the Y plane into a tight width*height array. The buffer
        // is duplicated and every read is bounds-checked: some devices
        // hand out buffers shorter than rowStride * height (the last
        // row's padding is trimmed), and position()/get() past the
        // limit throws — that was the v1.0.0 open-camera crash.
        val buffer = plane.buffer.duplicate()
        val bytes = ByteArray(width * height)
        if (pixelStride == 1) {
            val row = ByteArray(rowStride)
            for (y in 0 until height) {
                val pos = y * rowStride
                if (pos >= buffer.limit()) break
                buffer.position(pos)
                val toRead = minOf(rowStride, buffer.remaining())
                if (toRead <= 0) break
                buffer.get(row, 0, toRead)
                System.arraycopy(row, 0, bytes, y * width, minOf(width, toRead))
            }
        } else {
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val pos = y * rowStride + x * pixelStride
                    if (pos >= buffer.limit()) return null
                    bytes[y * width + x] = buffer.get(pos)
                }
            }
        }

        if (onLuminance != null) {
            try {
                onLuminance(averageLuminance(bytes))
            } catch (e: Exception) {
                // luminance reporting is best-effort only
            }
        }

        val reader = MultiFormatReader().apply { setHints(cameraHints) }
        fun tryDecode(source: LuminanceSource): DecodedCode? {
            return try {
                val result = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
                DecodedCode(
                    result.text,
                    result.barcodeFormat?.name ?: "QR_CODE",
                    QrCodec.metadataOf(result)
                )
            } catch (e: Exception) {
                null
            } finally {
                reader.reset()
            }
        }
        try {
            for (attempt in DecodePlan.attemptsFor(frameIndex, tryInverted)) {
                when (attempt) {
                    DecodePlan.Attempt.NORMAL -> {
                        val source = PlanarYUVLuminanceSource(
                            bytes, width, height, 0, 0, width, height, false
                        )
                        tryDecode(source)?.let { return it }
                    }
                    DecodePlan.Attempt.ROTATED -> {
                        // The plain orientation already failed; try the
                        // other three for sideways 1D barcodes. The
                        // rotation is done on the bytes themselves
                        // (FrameRotation): PlanarYUVLuminanceSource
                        // cannot rotate — its inherited
                        // rotateCounterClockwise() always throws,
                        // which used to kill the whole frame here and
                        // silently swallow the CENTER_CROP and
                        // INVERTED attempts behind this one (v1.0.85).
                        // The whole attempt is guarded like
                        // CENTER_CROP, so one bad orientation can
                        // never take the remaining attempts with it.
                        try {
                            var rotated = FrameRotation.Rotated(bytes, width, height)
                            repeat(3) {
                                rotated = FrameRotation.rotateCounterClockwise(
                                    rotated.bytes, rotated.width, rotated.height
                                )
                                val source = PlanarYUVLuminanceSource(
                                    rotated.bytes, rotated.width, rotated.height,
                                    0, 0, rotated.width, rotated.height, false
                                )
                                tryDecode(source)?.let { return it }
                            }
                        } catch (e: Exception) {
                            // best-effort attempt; the frame goes on
                            // to the remaining attempts
                        }
                    }
                    DecodePlan.Attempt.CENTER_CROP -> {
                        // Distant small code: decode the frame
                        // centre (where the viewfinder sits) on
                        // its own. Rect geometry is clamped by
                        // CenterCropLogic; construction is still
                        // guarded so a bad rect only skips this
                        // pass, never the whole frame.
                        val rect = CenterCropLogic.centerRect(width, height)
                        if (rect.width in 1 until width || rect.height in 1 until height) {
                            val cropped = try {
                                PlanarYUVLuminanceSource(
                                    bytes, width, height,
                                    rect.left, rect.top, rect.width, rect.height,
                                    false
                                )
                            } catch (e: Exception) {
                                null
                            }
                            if (cropped != null) {
                                tryDecode(cropped)?.let { return it }
                                if (tryInverted) {
                                    tryDecode(cropped.invert())?.let { return it }
                                }
                            }
                        }
                    }
                    DecodePlan.Attempt.INVERTED -> {
                        val inverted = PlanarYUVLuminanceSource(
                            bytes, width, height, 0, 0, width, height, false
                        ).invert()
                        tryDecode(inverted)?.let { return it }
                    }
                }
            }
        } finally {
            reader.reset()
        }
        return null
    }
}
