package app.interpay.epc

import android.graphics.Bitmap
import android.graphics.Color

object QrBitmap {
    /** Black modules on an opaque white background, which is what scanners decode best. */
    fun render(content: String, sizePx: Int): Bitmap {
        val matrix = QrEncoder.encode(content, sizePx)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                pixels[row + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).also {
            // Every pixel is opaque. Saying so makes PNG compression write a plain RGB image
            // instead of RGBA, which is what every QR image Revolut was tested with used.
            it.setHasAlpha(false)
        }
    }
}
