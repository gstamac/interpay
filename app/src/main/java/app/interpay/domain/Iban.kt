package app.interpay.domain

/** IBAN normalisation and validation (ISO 13616, mod 97). */
object Iban {

    /** Total IBAN length per SEPA country. Countries missing here only get the generic length check. */
    private val lengthByCountry = mapOf(
        "AD" to 24, "AT" to 20, "BE" to 16, "BG" to 22, "CH" to 21, "CY" to 28, "CZ" to 24,
        "DE" to 22, "DK" to 18, "EE" to 20, "ES" to 24, "FI" to 18, "FR" to 27, "GB" to 22,
        "GR" to 27, "HR" to 21, "HU" to 28, "IE" to 22, "IS" to 26, "IT" to 27, "LI" to 21,
        "LT" to 20, "LU" to 20, "LV" to 21, "MC" to 27, "MT" to 31, "NL" to 18, "NO" to 15,
        "PL" to 28, "PT" to 25, "RO" to 24, "SE" to 24, "SI" to 19, "SK" to 24, "SM" to 27,
        "VA" to 22,
    )

    private val shape = Regex("[A-Z]{2}[0-9]{2}[A-Z0-9]+")

    /** Removes whitespace and upper-cases. Does not validate. */
    fun normalize(raw: String): String = raw.filterNot { it.isWhitespace() }.uppercase()

    fun isValid(raw: String): Boolean {
        val iban = normalize(raw)
        if (iban.length !in 15..34 || !shape.matches(iban)) return false
        val expected = lengthByCountry[iban.substring(0, 2)]
        if (expected != null && expected != iban.length) return false
        return mod97(iban.substring(4) + iban.substring(0, 4)) == 1
    }

    /** Groups of four characters separated by spaces, for display. */
    fun format(raw: String): String = normalize(raw).chunked(4).joinToString(" ")

    private fun mod97(rearranged: String): Int {
        var remainder = 0
        for (ch in rearranged) {
            remainder = if (ch in '0'..'9') {
                (remainder * 10 + (ch - '0')) % 97
            } else {
                // Letters expand to two digits: A = 10 ... Z = 35.
                (remainder * 100 + (ch - 'A' + 10)) % 97
            }
        }
        return remainder
    }
}
