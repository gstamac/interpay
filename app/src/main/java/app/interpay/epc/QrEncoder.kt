package app.interpay.epc

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Encodes text as a QR code. Pure JVM, so it can be unit tested. */
object QrEncoder {
    /** Quiet zone in modules. The QR standard asks for four. */
    private const val QUIET_ZONE_MODULES = 4

    /**
     * Encodes [content] with error correction level M, as the EPC QR guidelines allow.
     *
     * The text goes in as UTF-8 bytes without an ECI header. EPC QR generators normally do this,
     * and decoders then read the bytes as UTF-8. ZXing writes ISO-8859-1 by default, so the UTF-8
     * bytes are passed through as ISO-8859-1 characters, one per byte.
     *
     * @param sizePx requested width and height. The result may be larger, in whole-pixel modules.
     */
    fun encode(content: String, sizePx: Int): BitMatrix {
        val utf8AsLatin1 = String(content.toByteArray(Charsets.UTF_8), Charsets.ISO_8859_1)
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to QUIET_ZONE_MODULES,
        )
        return QRCodeWriter().encode(utf8AsLatin1, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    }
}
