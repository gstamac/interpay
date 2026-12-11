package app.interpay.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.common.InputImage
import java.io.IOException
import java.util.concurrent.ExecutionException

/** Reads payment codes from a picture or a PDF chosen or shared by the user. */
object FileScanner {
    private const val MAX_PDF_PAGES = 10

    /** Bills are A4. 2000 px is about 240 dpi, enough for a bank barcode, and 3000 is a second try. */
    private val pdfWidths = intArrayOf(2000, 3000)
    private const val MAX_PDF_PIXELS = 14_000_000

    private val pdfMagic = "%PDF".toByteArray(Charsets.US_ASCII)

    /**
     * Scans [uri], which may be an image or a PDF. Blocks, so call it off the main thread.
     *
     * A PDF is scanned page by page and the scan stops as soon as [isPayment] accepts the codes found
     * on a page. Returns every code seen (none if the file has no barcode), or null if the file cannot
     * be read, for example because it is damaged or password protected.
     */
    fun scan(context: Context, uri: Uri, isPayment: (ScannedCodes) -> Boolean): ScannedCodes? = try {
        if (isPdf(context, uri)) scanPdf(context, uri, isPayment) else scanImage(context, uri)
    } catch (e: IOException) {
        null
    } catch (e: SecurityException) {
        null // PdfRenderer throws this for password-protected PDFs.
    } catch (e: ExecutionException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun isPdf(context: Context, uri: Uri): Boolean {
        // The MIME type is not always reliable, so read the file's first bytes.
        val header = context.contentResolver.openInputStream(uri)?.use { input ->
            ByteArray(pdfMagic.size).also { buffer -> if (input.readNBytesCompat(buffer) < buffer.size) return false }
        } ?: return false
        return header.contentEquals(pdfMagic)
    }

    private fun java.io.InputStream.readNBytesCompat(buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val read = read(buffer, total, buffer.size - total)
            if (read < 0) break
            total += read
        }
        return total
    }

    private fun scanImage(context: Context, uri: Uri): ScannedCodes {
        val scanner = BarcodeScan.newScanner()
        try {
            val image = InputImage.fromFilePath(context, uri)
            return BarcodeScan.toScannedCodes(Tasks.await(scanner.process(image)))
        } finally {
            scanner.close()
        }
    }

    private fun scanPdf(context: Context, uri: Uri, isPayment: (ScannedCodes) -> Boolean): ScannedCodes? {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        val scanner = BarcodeScan.newScanner()
        // PdfRenderer and its pages only implement AutoCloseable from Android 15, so no `use` here.
        val renderer = try {
            PdfRenderer(descriptor)
        } catch (e: Exception) {
            descriptor.close()
            scanner.close()
            throw e
        }
        try {
            val seen = mutableListOf<List<String>>()
            val pages = minOf(renderer.pageCount, MAX_PDF_PAGES)
            for (width in pdfWidths) {
                for (index in 0 until pages) {
                    val codes = scanPage(renderer, index, width, scanner)
                    if (codes.isEmpty()) continue
                    if (isPayment(codes)) return codes
                    seen += codes
                }
            }
            return seen.distinct()
        } finally {
            renderer.close()
            descriptor.close()
            scanner.close()
        }
    }

    private fun scanPage(renderer: PdfRenderer, index: Int, targetWidth: Int, scanner: BarcodeScanner): ScannedCodes {
        val page = renderer.openPage(index)
        val bitmap = try {
            val size = PdfPageSize.fit(page.width, page.height, targetWidth, MAX_PDF_PIXELS)
            Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888).also {
                it.eraseColor(Color.WHITE) // PDF pages are drawn on transparent pixels.
                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        } finally {
            page.close()
        }
        try {
            return BarcodeScan.toScannedCodes(Tasks.await(scanner.process(InputImage.fromBitmap(bitmap, 0))))
        } finally {
            bitmap.recycle()
        }
    }
}
