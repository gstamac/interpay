package app.interpay.epc

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.createBitmap

object QrBitmap {
    private const val EU_BLUE = 0xFF003399.toInt()
    private const val EU_YELLOW = 0xFFFFCC00.toInt()

    /**
     * The QR code with the app's EU-blue wave and yellow stripe below it, so the user can spot it in the gallery.
     * Revolut 10.159 reads this layout from an upload. The wave stays outside the code's white quiet zone.
     *
     * If Revolut was left on a payment screen, its scanner rejects every uploaded image, this one and a plain code
     * alike, until the user goes back to Revolut's home screen. A failed upload is no evidence against the image.
     */
    fun renderWithWave(content: String, sizePx: Int): Bitmap {
        val qr = render(content, sizePx)
        val w = qr.width.toFloat()
        val band = w * 0.16f
        val wave = w * 0.06f
        val stripe = w * 0.022f
        val height = (w + band).toInt()
        val out = createBitmap(qr.width, height)
        Canvas(out).apply {
            drawColor(Color.WHITE)
            drawBitmap(qr, 0f, 0f, null)
            // The screens' header turned upside down: the yellow reaches higher on the right, so it shows as a
            // stripe above the blue that thins out to the left.
            fun waveBand(rightLift: Float) = Path().apply {
                moveTo(0f, height.toFloat())
                lineTo(w, height.toFloat())
                lineTo(w, w - rightLift)
                cubicTo(w * 0.6f, w - rightLift, w * 0.4f, w + wave, 0f, w + wave)
                close()
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = EU_YELLOW
            drawPath(waveBand(stripe), paint)
            paint.color = EU_BLUE
            drawPath(waveBand(0f), paint)
        }
        qr.recycle()
        // See render(): opaque pixels make PNG compression write plain RGB.
        out.setHasAlpha(false)
        return out
    }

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
