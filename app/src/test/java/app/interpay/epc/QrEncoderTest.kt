package app.interpay.epc

import app.interpay.domain.CodeFormat
import app.interpay.domain.PaymentData
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrEncoderTest {

    /** Reads a QR code back the way a scanner would, from black and white pixels. */
    private fun decode(matrix: BitMatrix): String {
        val pixels = IntArray(matrix.width * matrix.height) { i ->
            if (matrix[i % matrix.width, i / matrix.width]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val source = RGBLuminanceSource(matrix.width, matrix.height, pixels)
        val hints = mapOf(DecodeHintType.CHARACTER_SET to "UTF-8")
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), hints).text
    }

    @Test
    fun `an EPC payload survives encoding and decoding`() {
        val payload = EpcPayload.build(
            PaymentData(CodeFormat.UPN_QR, "Podjetje d.o.o.", "SI56263300012039086", 1234, "EUR", "SI00 42-2026", "Račun 42"),
        )
        assertEquals(payload, decode(QrEncoder.encode(payload, 512)))
    }

    @Test
    fun `accented names come back as UTF-8`() {
        val payload = EpcPayload.build(
            PaymentData(CodeFormat.HUB3, "Čačić Šuštar Žagar Đurđević", "HR1210010051863000160", 99, "EUR", "HR00 1", "Plaćanje računa"),
        )
        val decoded = decode(QrEncoder.encode(payload, 512))
        assertEquals(payload, decoded)
        assertTrue(decoded.contains("Čačić Šuštar Žagar Đurđević"))
    }

    @Test
    fun `the code has a quiet zone and is at least the requested size`() {
        val matrix = QrEncoder.encode("BCD\n002\n1\nSCT", 400)
        assertTrue(matrix.width >= 400)
        assertEquals(matrix.width, matrix.height)
        // The outermost rows and columns are quiet zone, so all white.
        for (i in 0 until matrix.width) {
            assertTrue(!matrix[i, 0] && !matrix[0, i] && !matrix[i, matrix.height - 1] && !matrix[matrix.width - 1, i])
        }
    }
}
