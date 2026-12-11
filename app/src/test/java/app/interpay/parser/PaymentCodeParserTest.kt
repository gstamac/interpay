package app.interpay.parser

import app.interpay.domain.CodeFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentCodeParserTest {

    private val siIban = "SI56263300012039086"
    private val hrIban = "HR1210010051863000160"

    private fun upn(
        iban: String = siIban,
        amount: String = "00000012345",
        reference: String = "SI00 42-2026",
        name: String = "Podjetje d.o.o.",
        purpose: String = "Plačilo računa 42",
        lineEnd: String = "\n",
    ) = listOf(
        "UPNQR", "", "", "", "", "Janez Horvat", "Cesta 1", "1000 Ljubljana", amount, "", "",
        "OTHR", purpose, "31.12.2026", iban, reference, name, "Ulica 2", "2000 Maribor", "123",
    ).joinToString(lineEnd, postfix = lineEnd)

    private fun hub3(
        currency: String = "EUR",
        amount: String = "000000000012345",
        iban: String = hrIban,
        model: String = "HR00",
        reference: String = "123-456",
        description: String = "Račun 42",
        lineEnd: String = "\n",
    ) = listOf(
        "HRVHUB30", currency, amount, "Ivan Horvat", "Ilica 1", "10000 Zagreb", "Tvrtka d.o.o.",
        "Ulica 2", "21000 Split", iban, model, reference, "OTHR", description,
    ).joinToString(lineEnd, postfix = lineEnd)

    private fun success(text: String) = (PaymentCodeParser.parse(text) as ParseResult.Success).payment

    private fun failure(text: String) = (PaymentCodeParser.parse(text) as ParseResult.Failure).reason

    @Test
    fun `reads a UPN QR`() {
        val payment = success(upn())
        assertEquals(CodeFormat.UPN_QR, payment.format)
        assertEquals("Podjetje d.o.o.", payment.recipientName)
        assertEquals(siIban, payment.iban)
        assertEquals(12345L, payment.amountCents)
        assertEquals("SI00 42-2026", payment.reference)
        assertEquals("Plačilo računa 42", payment.description)
    }

    @Test
    fun `UPN accepts Windows line endings and a formatted IBAN`() {
        val payment = success(upn(iban = "SI56 2633 0001 2039 086", lineEnd = "\r\n"))
        assertEquals(siIban, payment.iban)
        assertEquals("Podjetje d.o.o.", payment.recipientName)
    }

    @Test
    fun `UPN without an amount has none`() {
        assertNull(success(upn(amount = "")).amountCents)
        assertNull(success(upn(amount = "00000000000")).amountCents)
    }

    @Test
    fun `UPN no-reference model is dropped`() {
        assertEquals("", success(upn(reference = "SI99")).reference)
        assertEquals("SI12 1234", success(upn(reference = "SI12   1234")).reference)
    }

    @Test
    fun `UPN with a bad IBAN or truncated text fails`() {
        assertEquals(FailureReason.INVALID_IBAN, failure(upn(iban = "SI56263300012039087")))
        assertEquals(FailureReason.MALFORMED, failure("UPNQR\n\n\n"))
    }

    @Test
    fun `UPN with a garbled amount fails`() {
        assertEquals(FailureReason.MALFORMED, failure(upn(amount = "abc")))
    }

    @Test
    fun `reads a HUB3 barcode`() {
        val payment = success(hub3())
        assertEquals(CodeFormat.HUB3, payment.format)
        assertEquals("Tvrtka d.o.o.", payment.recipientName)
        assertEquals(hrIban, payment.iban)
        assertEquals(12345L, payment.amountCents)
        assertEquals("HR00 123-456", payment.reference)
        assertEquals("Račun 42", payment.description)
    }

    @Test
    fun `HUB3 reference rules`() {
        assertEquals("", success(hub3(model = "HR99", reference = "")).reference)
        assertEquals("123-456", success(hub3(model = "", reference = "123-456")).reference)
        assertEquals("", success(hub3(model = "HR00", reference = "")).reference)
    }

    @Test
    fun `HUB3 only supports euro`() {
        assertEquals(FailureReason.UNSUPPORTED_CURRENCY, failure(hub3(currency = "HRK")))
        assertEquals(hrIban, success(hub3(currency = "")).iban)
    }

    @Test
    fun `HUB3 with a bad IBAN fails`() {
        assertEquals(FailureReason.INVALID_IBAN, failure(hub3(iban = "HR1210010051863000161")))
    }

    @Test
    fun `other codes are unsupported`() {
        assertEquals(FailureReason.UNSUPPORTED_FORMAT, failure("https://example.com"))
        assertEquals(FailureReason.UNSUPPORTED_FORMAT, failure(""))
        assertEquals(FailureReason.UNSUPPORTED_FORMAT, failure("BCD\n002\n1\nSCT\n"))
    }

    @Test
    fun `a byte order mark in front is ignored`() {
        assertEquals(siIban, success("${Char(0xFEFF)}" + upn()).iban)
    }

    @Test
    fun `parseFirst skips unsupported candidates and returns the first success`() {
        val result = PaymentCodeParser.parseFirst(listOf("garbage", upn(), hub3()))
        assertEquals(CodeFormat.UPN_QR, (result as ParseResult.Success).payment.format)
    }

    @Test
    fun `parseFirst keeps the most informative failure`() {
        val result = PaymentCodeParser.parseFirst(listOf("garbage", upn(iban = "SI56263300012039087")))
        assertTrue(result is ParseResult.Failure)
        assertEquals(FailureReason.INVALID_IBAN, (result as ParseResult.Failure).reason)
    }
}
