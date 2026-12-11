package app.interpay.scan

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.charset.Charset

class ScannedTextTest {
    private val latin2 = Charset.forName("ISO-8859-2")
    private val windows1250 = Charset.forName("windows-1250")

    @Test
    fun `UTF-8 is read as UTF-8`() {
        val text = "HRVHUB30\nČačić\n"
        assertEquals(text, ScannedText.decode(text.toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun `a UPN QR that is not UTF-8 is read as ISO 8859-2`() {
        val text = "UPNQR\nPlačilo računa Šmarje\n"
        assertEquals(text, ScannedText.decode(text.toByteArray(latin2)))
    }

    @Test
    fun `other non UTF-8 text is read as Windows-1250`() {
        val text = "HRVHUB30\nŠibenik Čačić\n"
        assertEquals(text, ScannedText.decode(text.toByteArray(windows1250)))
    }

    @Test
    fun `plain ASCII needs no guessing`() {
        assertEquals("UPNQR\nabc", ScannedText.decode("UPNQR\nabc".toByteArray(Charsets.US_ASCII)))
    }

    @Test
    fun `candidates put the decoded bytes first and drop duplicates`() {
        val bytes = "UPNQR\nabc".toByteArray(Charsets.US_ASCII)
        assertEquals(listOf("UPNQR\nabc"), ScannedText.candidates(bytes, "UPNQR\nabc"))
        assertEquals(listOf("UPNQR\nčabc", "UPNQR\nèabc"), ScannedText.candidates("UPNQR\nčabc".toByteArray(latin2), "UPNQR\nèabc"))
    }

    @Test
    fun `candidates cope with missing parts`() {
        assertEquals(listOf("x"), ScannedText.candidates(null, "x"))
        assertEquals(listOf("x"), ScannedText.candidates(byteArrayOf(), "x"))
        assertEquals(emptyList<String>(), ScannedText.candidates(null, null))
    }
}
