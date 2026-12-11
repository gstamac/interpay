package app.interpay.scan

import kotlin.math.max
import kotlin.math.sqrt

/** Works out how large to draw a PDF page so a barcode on it is still readable. */
object PdfPageSize {

    data class Size(val width: Int, val height: Int)

    /**
     * Scales a page to [targetWidth] pixels wide, keeping its proportions, then shrinks it further if it
     * would hold more than [maxPixels] pixels, so a long page cannot exhaust memory.
     *
     * @param pageWidth page width in PDF points (1/72 inch)
     * @param pageHeight page height in PDF points
     */
    fun fit(pageWidth: Int, pageHeight: Int, targetWidth: Int, maxPixels: Int): Size {
        require(pageWidth > 0 && pageHeight > 0 && targetWidth > 0 && maxPixels > 0) { "Sizes must be positive" }
        val scale = targetWidth.toDouble() / pageWidth
        var width = targetWidth.toDouble()
        var height = pageHeight * scale
        if (width * height > maxPixels) {
            val shrink = sqrt(maxPixels / (width * height))
            width *= shrink
            height *= shrink
        }
        return Size(max(1, width.toInt()), max(1, height.toInt()))
    }
}
