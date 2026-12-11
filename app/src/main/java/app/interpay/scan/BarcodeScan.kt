package app.interpay.scan

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.IOException

/** What a scanner saw: for each code found, the texts it could stand for, best first. */
typealias ScannedCodes = List<List<String>>

object BarcodeScan {

    /** UPN is a QR code and HUB3 is a PDF417 barcode. */
    fun newScanner(): BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE, Barcode.FORMAT_PDF417)
            .build(),
    )

    fun toScannedCodes(barcodes: List<Barcode>): ScannedCodes =
        barcodes.map { ScannedText.candidates(it.rawBytes, it.rawValue) }.filter { it.isNotEmpty() }

    /**
     * Scans a picture from storage. [onResult] gets null if the picture cannot be read, otherwise the
     * codes found, which may be none. Runs on the main thread.
     */
    fun scanImage(context: Context, uri: Uri, onResult: (ScannedCodes?) -> Unit) {
        val image = try {
            InputImage.fromFilePath(context, uri)
        } catch (e: IOException) {
            onResult(null)
            return
        }
        val scanner = newScanner()
        scanner.process(image)
            .addOnSuccessListener { onResult(toScannedCodes(it)) }
            .addOnFailureListener { onResult(null) }
            .addOnCompleteListener { scanner.close() }
    }
}

/** Feeds camera frames to ML Kit and reports every frame in which a code was found. */
class BarcodeAnalyzer(
    private val scanner: BarcodeScanner,
    private val onCodes: (ScannedCodes) -> Unit,
) : ImageAnalysis.Analyzer {

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val codes = BarcodeScan.toScannedCodes(barcodes)
                if (codes.isNotEmpty()) onCodes(codes)
            }
            .addOnCompleteListener { imageProxy.close() }
    }
}
