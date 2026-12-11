package app.interpay.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountTest {
    @Test
    fun `formats cents with a dot and two decimals`() {
        assertEquals("0.05", Amount.formatPlain(5))
        assertEquals("12.34", Amount.formatPlain(1234))
        assertEquals("100.00", Amount.formatPlain(10000))
        assertEquals("999999999.99", Amount.formatPlain(Amount.MAX_CENTS))
    }

    @Test
    fun `parses common ways of writing an amount`() {
        assertEquals(1234L, Amount.parse("12,34"))
        assertEquals(1234L, Amount.parse("12.34"))
        assertEquals(123456L, Amount.parse("1.234,56"))
        assertEquals(123456L, Amount.parse("1,234.56"))
        assertEquals(123456L, Amount.parse("1 234.56"))
        assertEquals(150L, Amount.parse("1,5"))
        assertEquals(10000L, Amount.parse("100"))
        assertEquals(1234L, Amount.parse("EUR 12.34"))
        assertEquals(1234L, Amount.parse("12,34 €"))
    }

    @Test
    fun `a lone separator before three digits is a thousands separator`() {
        assertEquals(123400L, Amount.parse("1.234"))
        assertEquals(123456700L, Amount.parse("1.234.567"))
    }

    @Test
    fun `rejects what is not an amount`() {
        assertNull(Amount.parse(""))
        assertNull(Amount.parse("abc"))
        assertNull(Amount.parse("12.345,6789"))
        assertNull(Amount.parse("1.2.3,4.5"))
        assertNull(Amount.parse("12,"))
        assertNull(Amount.parse(",5"))
        assertNull(Amount.parse("-5"))
        assertNull(Amount.parse("1000000000"))
    }

    @Test
    fun `zero parses but is not a payable amount`() {
        assertEquals(0L, Amount.parse("0"))
        assertEquals(0L, Amount.parse("0,00"))
    }
}
