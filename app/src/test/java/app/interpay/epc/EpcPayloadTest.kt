package app.interpay.epc

import app.interpay.domain.CodeFormat
import app.interpay.domain.PaymentData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EpcPayloadTest {
    private fun payment(
        name: String = "Podjetje d.o.o.",
        iban: String = "SI56263300012039086",
        amountCents: Long? = 1234,
        reference: String = "SI00 42-2026",
        description: String = "Račun 42",
        currency: String = "EUR",
    ) = PaymentData(CodeFormat.UPN_QR, name, iban, amountCents, currency, reference, description)

    private fun lines(payment: PaymentData) = EpcPayload.build(payment).split("\n")

    @Test
    fun `builds the eleven EPC lines`() {
        val lines = lines(payment())
        assertEquals(11, lines.size)
        assertEquals("BCD", lines[0])
        assertEquals("002", lines[1])
        assertEquals("1", lines[2])
        assertEquals("SCT", lines[3])
        assertEquals("", lines[4])
        assertEquals("Podjetje d.o.o.", lines[5])
        assertEquals("SI56263300012039086", lines[6])
        assertEquals("EUR12.34", lines[7])
        assertEquals("", lines[8])
        assertEquals("", lines[9])
        // Only the reference, exactly as in the code. The description is not appended.
        assertEquals("SI00 42-2026", lines[10])
    }

    @Test
    fun `no amount leaves the amount line empty`() {
        assertEquals("", lines(payment(amountCents = null))[7])
    }

    @Test
    fun `amount keeps two decimals`() {
        assertEquals("EUR0.05", lines(payment(amountCents = 5))[7])
        assertEquals("EUR100.00", lines(payment(amountCents = 10000))[7])
    }

    @Test
    fun `an ISO 11649 reference goes in the structured line`() {
        val lines = lines(payment(reference = "RF18 5390 0754 7034", description = "Račun 42"))
        assertEquals("RF18539007547034", lines[9])
        assertEquals("", lines[10])
    }

    @Test
    fun `an RF-looking reference with a bad check digit stays in the free text`() {
        val lines = lines(payment(reference = "RF19 5390 0754 7034"))
        assertEquals("", lines[9])
        assertEquals("RF19 5390 0754 7034", lines[10])
    }

    @Test
    fun `the description never changes the reference`() {
        assertEquals("SI00 1", lines(payment(reference = "SI00 1", description = "Zelo dolg opis"))[10])
        assertEquals("SI00 1", lines(payment(reference = "SI00 1", description = ""))[10])
    }

    @Test
    fun `the description is the reference only when the code has none`() {
        assertEquals("Račun", lines(payment(reference = "", description = "Račun"))[10])
        assertEquals("", lines(payment(reference = "", description = ""))[10])
    }

    @Test
    fun `line breaks in fields cannot break the format`() {
        val lines = lines(payment(name = "Janez\nNovak", reference = "SI00\r\n1"))
        assertEquals(11, lines.size)
        assertEquals("Janez Novak", lines[5])
        assertEquals("SI00 1", lines[10])
    }

    @Test
    fun `long text is cut to the EPC limits`() {
        val lines = lines(payment(name = "N".repeat(100), reference = "d".repeat(300)))
        assertEquals(EpcPayload.MAX_NAME, lines[5].length)
        assertEquals(EpcPayload.MAX_REMITTANCE, lines[10].length)
    }

    @Test
    fun `a formatted IBAN is normalised`() {
        assertEquals("SI56263300012039086", lines(payment(iban = "si56 2633 0001 2039 086"))[6])
    }

    @Test
    fun `finds what is wrong`() {
        assertTrue(EpcPayload.problems(payment()).isEmpty())
        assertEquals(listOf(EpcPayload.Problem.MISSING_NAME), EpcPayload.problems(payment(name = " ")))
        assertEquals(listOf(EpcPayload.Problem.INVALID_IBAN), EpcPayload.problems(payment(iban = "SI56263300012039087")))
        assertEquals(listOf(EpcPayload.Problem.INVALID_AMOUNT), EpcPayload.problems(payment(amountCents = 0)))
        assertEquals(listOf(EpcPayload.Problem.UNSUPPORTED_CURRENCY), EpcPayload.problems(payment(currency = "HRK")))
    }
}
