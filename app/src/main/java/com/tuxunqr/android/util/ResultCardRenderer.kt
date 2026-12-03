package com.tuxunqr.android.util

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.tuxunqr.android.qr.ResultCardModel

/**
 * Draws a [ResultCardModel] into a shareable PNG-ready bitmap.
 * Fixed light colour scheme on purpose: the card lands in other
 * apps (chats, galleries) where it must stay readable regardless of
 * the viewer's theme. All layout decisions live in ResultCardLogic;
 * this file only measures and paints.
 */
object ResultCardRenderer {

    private const val WIDTH = 1080
    private const val PADDING = 72

    private fun paint(size: Float, color: Int, bold: Boolean = false): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

    fun render(
        model: ResultCardModel,
        language: String = LanguageLogic.TRADITIONAL
    ): Bitmap? {
        return try {
            val contentWidth = WIDTH - PADDING * 2
            val badgePaint = paint(58f, Color.rgb(17, 17, 17), bold = true)
            val labelPaint = paint(38f, Color.rgb(110, 110, 110))
            val valuePaint = paint(50f, Color.rgb(17, 17, 17))
            val bodyPaint = paint(50f, Color.rgb(17, 17, 17))
            val rawPaint = paint(38f, Color.rgb(110, 110, 110))
            // Footer grey matches the label grey: the old 150 grey
            // only reached ~3:1 on white, below WCAG AA; 110 grey
            // reaches ~5:1 (asserted in AuditTest).
            val footerPaint = paint(36f, Color.rgb(110, 110, 110))
            val brandPaint = paint(40f, Color.rgb(110, 110, 110), bold = true)

            data class Block(val layout: StaticLayout, val gapAfter: Int)

            fun block(text: String, p: TextPaint, gap: Int): Block? {
                if (text.isBlank()) return null
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, p, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.15f)
                    .build()
                return Block(layout, gap)
            }

            val blocks = mutableListOf<Block>()
            block(tr("TuxunQR 掃描結果", language), brandPaint, 10)?.let { blocks += it }
            block(model.badge, badgePaint, 36)?.let { blocks += it }
            for ((label, value) in model.fields) {
                block(label, labelPaint, 4)?.let { blocks += it }
                block(value, valuePaint, 22)?.let { blocks += it }
            }
            model.body?.let { block(it, bodyPaint, 28)?.let { b -> blocks += b } }
            model.rawText?.let { block(it, rawPaint, 28)?.let { b -> blocks += b } }
            block(model.footer, footerPaint, 0)?.let { blocks += it }

            val contentHeight = blocks.sumOf { it.layout.height + it.gapAfter }
            val height = PADDING * 2 + contentHeight
            val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            var y = PADDING.toFloat()
            for (b in blocks) {
                canvas.save()
                canvas.translate(PADDING.toFloat(), y)
                b.layout.draw(canvas)
                canvas.restore()
                y += b.layout.height + b.gapAfter
            }
            bitmap
        } catch (e: Exception) {
            null
        }
    }
}
