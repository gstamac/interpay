package app.interpay.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfPageSizeTest {
    @Test
    fun `an A4 page is scaled to the target width`() {
        // A4 is 595 x 842 points.
        val size = PdfPageSize.fit(595, 842, 2000, maxPixels = 14_000_000)
        assertEquals(2000, size.width)
        assertEquals(2830, size.height)
    }

    @Test
    fun `proportions are kept`() {
        val size = PdfPageSize.fit(300, 600, 1500, maxPixels = 100_000_000)
        assertEquals(1500, size.width)
        assertEquals(3000, size.height)
    }

    @Test
    fun `a very long page is shrunk to fit the pixel budget`() {
        val size = PdfPageSize.fit(595, 5000, 3000, maxPixels = 14_000_000)
        assertTrue(size.width.toLong() * size.height <= 14_000_000)
        // Still the same shape, within a pixel of rounding.
        assertEquals(5000.0 / 595.0, size.height.toDouble() / size.width, 0.01)
    }

    @Test
    fun `never returns an empty size`() {
        val size = PdfPageSize.fit(10_000, 1, 1, maxPixels = 1)
        assertTrue(size.width >= 1 && size.height >= 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a page with no size`() {
        PdfPageSize.fit(0, 842, 2000, maxPixels = 14_000_000)
    }
}
