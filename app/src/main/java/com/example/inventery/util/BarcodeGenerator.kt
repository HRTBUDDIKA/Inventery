package com.example.inventery.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter

object BarcodeGenerator {

    /**
     * Generates a CODE_128 barcode bitmap with the product name beneath it.
     * @param content  The barcode string (e.g. product barcode number)
     * @param label    Label text printed below the bars (product name + price)
     * @param width    Bitmap width in pixels
     * @param height   Bitmap height in pixels (barcode portion only)
     */
    fun generateBitmap(
        content: String,
        label: String = "",
        width: Int = 600,
        height: Int = 200
    ): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val bitMatrix = MultiFormatWriter().encode(
            content, BarcodeFormat.CODE_128, width, height, hints
        )

        val labelHeight = if (label.isNotEmpty()) 60 else 0
        val totalHeight = height + labelHeight

        val bmp = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        // Draw barcode pixels
        for (x in 0 until width) {
            for (y in 0 until height) {
                bmp.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }

        // Draw label beneath bars
        if (label.isNotEmpty()) {
            val paint = Paint().apply {
                color = Color.BLACK
                textSize = 28f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            // Barcode number in monospace
            val monoFont = android.graphics.Typeface.MONOSPACE
            paint.typeface = monoFont
            paint.textSize = 26f
            canvas.drawText(content, width / 2f, height + 30f, paint)

            // Product label
            paint.typeface = android.graphics.Typeface.DEFAULT
            paint.textSize = 22f
            canvas.drawText(label, width / 2f, height + 56f, paint)
        }

        return bmp
    }

    /** Auto-generate a numeric barcode (EAN-13 style, starts with 4) */
    fun generateBarcode(): String {
        val digits = (1..11).map { (0..9).random() }.joinToString("")
        return "4$digits"
    }
}