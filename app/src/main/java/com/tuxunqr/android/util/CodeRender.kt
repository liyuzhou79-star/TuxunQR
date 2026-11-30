package com.tuxunqr.android.util

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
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
        ecLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): Bitmap? = try {
        when (format) {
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
                QrCodec.encodeBarcodeMatrix(payload, BarcodeFormat.valueOf(format))
            )
        }
    } catch (e: Exception) {
        null
    }
}
