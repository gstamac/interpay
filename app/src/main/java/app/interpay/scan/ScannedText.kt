package app.interpay.scan

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/** Works out the text of a scanned code, whatever character set its generator used. */
object ScannedText {
    private val latin2: Charset = Charset.forName("ISO-8859-2")
    private val windows1250: Charset = Charset.forName("windows-1250")

    /**
     * Candidate texts, best first. The scanner's own string comes last, because it may have guessed
     * the wrong character set for names with č, š, ž or đ.
     */
    fun candidates(rawBytes: ByteArray?, rawValue: String?): List<String> = buildList {
        if (rawBytes != null && rawBytes.isNotEmpty()) add(decode(rawBytes))
        if (!rawValue.isNullOrEmpty()) add(rawValue)
    }.distinct()

    /**
     * Strict UTF-8 first. If that fails, UPN QR codes are ISO 8859-2 by specification, and anything
     * else (HUB3) is read as Windows-1250, the usual Croatian code page.
     */
    fun decode(bytes: ByteArray): String {
        strictUtf8(bytes)?.let { return it }
        val startsWithUpn = bytes.size >= UPN_HEADER.size &&
            UPN_HEADER.indices.all { bytes[it] == UPN_HEADER[it] }
        return String(bytes, if (startsWithUpn) latin2 else windows1250)
    }

    private fun strictUtf8(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (e: CharacterCodingException) {
        null
    }

    private val UPN_HEADER = "UPNQR".toByteArray(Charsets.US_ASCII)
}
