package com.tuxunqr.android.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.StaticLayout
import android.text.TextPaint
import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.qr.CaptionLogic
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.QrCodec
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * The one place a payload becomes a code bitmap. The create page,
 * the history code viewer and the result page's "生成同款码" all
 * render through here so sizes and quiet zones never drift apart.
 * Returns null when the payload cannot be encoded as [format].
 */
object CodeRender {

    fun render(
        payload: String,
        format: String,
        ecLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M,
        heightTier: String = com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_HEIGHT_TIER
    ): Bitmap? = try {
        when (format) {
            "NOISE" -> {
                // The payload text stands for the noise payload
                // (v1.0.108): an envelope text is the encrypted
                // form, anything else is the plain form's text.
                val (bytes, encrypted) =
                    com.tuxunqr.android.qr.NoiseCode
                        .payloadBytesFor(payload)
                        ?: return null
                val grid = com.tuxunqr.android.qr.NoiseCode
                    .encode(bytes, encrypted) ?: return null
                QrAndroid.noiseToBitmap(grid, modulePx = 16)
            }
            "QR_CODE" -> QrAndroid.matrixToBitmap(
                QrCodec.encodeQrMatrix(payload, size = 320, ecLevel = ecLevel)
            )
            "DATA_MATRIX", "AZTEC" -> QrAndroid.matrixToBitmap(
                QrCodec.encodeMatrix(payload, BarcodeFormat.valueOf(format), 480, 480)
            )
            "PDF_417" -> QrAndroid.matrixToBitmap(
                QrCodec.encodeMatrix(payload, BarcodeFormat.valueOf(format), 960, 480)
            )
            else -> QrAndroid.matrixToBitmap(
                QrCodec.encodeBarcodeMatrix(
                    payload,
                    BarcodeFormat.valueOf(format),
                    com.tuxunqr.android.qr.ImageSizeLogic.BARCODE_NATIVE_WIDTH,
                    com.tuxunqr.android.qr.ImageSizeLogic.nativeHeight(heightTier)
                )
            )
        }
    } catch (e: Exception) {
        null
    }

    /**
     * Returns [code] with a one-line caption band appended below it
     * (white background, dark centred text), or [code] itself when
     * the caption normalizes to blank. All geometry comes from
     * CaptionLogic; the band only extends the image downward and
     * never touches the code or its quiet zone. The caption is a
     * print-time decoration only — nothing persists it.
     */
    fun withCaption(code: Bitmap, rawCaption: String): Bitmap {
        val caption = CaptionLogic.normalize(rawCaption)
        if (caption.isEmpty()) return code
        val width = code.width
        val textSize = CaptionLogic.textSizePx(width)
        val band = CaptionLogic.bandHeightPx(width, textSize)
        val out = Bitmap.createBitmap(
            width,
            CaptionLogic.outputHeightPx(code.height, width, caption),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(code, 0f, 0f, null)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1B1B1B.toInt()
            this.textSize = textSize
        }
        val sideMargin = CaptionLogic.padPx(width) * 2
        val layout = StaticLayout.Builder
            .obtain(caption, 0, caption.length, paint, (width - sideMargin).coerceAtLeast(1))
            .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(1)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(sideMargin / 2f, code.height + CaptionLogic.padPx(width).toFloat())
        layout.draw(canvas)
        canvas.restore()
        return out
    }

    /**
     * The one exit geometry for code images (v1.0.133): every
     * save / share / print of a code bitmap goes through here,
     * so no exit can privately change the aspect ratio or drop
     * below the save-size floor. The native render is scaled to
     * [ImageSizeLogic.targetDimensions] for [format] at [size]
     * (the page's chosen save size, or the default where the
     * page has no size choice), then the optional caption band
     * is appended below — downward extension, never a stretch.
     * Print callers pass no caption (print carries none, the
     * standing rule); the print framework scales the result to
     * the page proportionally.
     */
    fun exitBitmap(
        code: Bitmap,
        format: String,
        size: Int,
        heightTier: String =
            com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_HEIGHT_TIER,
        caption: String = ""
    ): Bitmap {
        val (w, h) = com.tuxunqr.android.qr.ImageSizeLogic
            .targetDimensions(format, size, heightTier)
        val scaled = if (code.width == w && code.height == h) {
            code
        } else {
            Bitmap.createScaledBitmap(code, w, h, false)
        }
        return withCaption(scaled, caption)
    }
}
