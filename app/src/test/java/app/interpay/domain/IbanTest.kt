package app.interpay.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IbanTest {
    @Test
    fun `registry examples are valid`() {
        assertTrue(Iban.isValid("SI56 2633 0001 2039 086"))
        assertTrue(Iban.isValid("HR12 1001 0051 8630 0016 0"))
        assertTrue(Iban.isValid("DE89 3704 0044 0532 0130 00"))
    }

    @Test
    fun `lower case and spacing are accepted`() {
        assertTrue(Iban.isValid(" si56 2633 0001 2039 086 "))
        assertEquals("SI56263300012039086", Iban.normalize(" si56 2633 0001 2039 086\n"))
    }

    @Test
    fun `a changed digit fails the check`() {
        assertFalse(Iban.isValid("SI56 2633 0001 2039 087"))
        assertFalse(Iban.isValid("HR12 1001 0051 8630 0016 1"))
    }

    @Test
    fun `wrong length for the country fails`() {
        assertFalse(Iban.isValid("SI56 2633 0001 2039 0860"))
        assertFalse(Iban.isValid("HR12 1001 0051 8630 0016"))
    }

    @Test
    fun `junk fails`() {
        assertFalse(Iban.isValid(""))
        assertFalse(Iban.isValid("1234"))
        assertFalse(Iban.isValid("SI56-2633-0001-2039-086"))
        assertFalse(Iban.isValid("SIXX 2633 0001 2039 086"))
    }

    @Test
    fun `format groups by four`() {
        assertEquals("SI56 2633 0001 2039 086", Iban.format("SI56263300012039086"))
    }
}
