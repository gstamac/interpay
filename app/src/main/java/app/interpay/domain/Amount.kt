package app.interpay.domain

/** Conversions between euro cents and the text forms people type or codes contain. */
object Amount {

    /** Largest amount an EPC QR can carry: 999,999,999.99. */
    const val MAX_CENTS: Long = 99_999_999_999L

    /** `1234` cents becomes `12.34`. Always uses a dot and two decimals, as the EPC QR requires. */
    fun formatPlain(cents: Long): String {
        require(cents >= 0) { "Negative amount" }
        return "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"
    }

    /**
     * Reads what a person typed, such as `12,34`, `12.34`, `1.234,56` or `1 234.56`.
     *
     * A lone separator followed by exactly three digits is a thousands separator, so `1.234` is 1234.
     * Returns null for anything else that is not an amount with at most two decimals.
     */
    fun parse(input: String): Long? {
        val text = input.filterNot { it.isWhitespace() || it == ' ' }
            .removePrefix("EUR").removeSuffix("EUR").removeSuffix("€").removePrefix("€")
        if (text.isEmpty() || text.any { it !in '0'..'9' && it != '.' && it != ',' }) return null

        val lastDot = text.lastIndexOf('.')
        val lastComma = text.lastIndexOf(',')
        val decimalAt = when {
            lastDot >= 0 && lastComma >= 0 -> {
                // Both appear: the later one is the decimal separator and may occur only once.
                val decimalChar = if (lastDot > lastComma) '.' else ','
                if (text.count { it == decimalChar } != 1) return null
                maxOf(lastDot, lastComma)
            }
            lastDot >= 0 -> lastDot.takeIf { text.count { c -> c == '.' } == 1 && text.length - it - 1 != 3 }
            lastComma >= 0 -> lastComma.takeIf { text.count { c -> c == ',' } == 1 && text.length - it - 1 != 3 }
            else -> -1
        }

        val whole: String
        val fraction: String
        if (decimalAt == null) {
            // Only thousands separators, for example 1.234 or 1,234,567.
            whole = text.filter { it in '0'..'9' }
            fraction = ""
        } else if (decimalAt < 0) {
            whole = text
            fraction = ""
        } else {
            whole = text.substring(0, decimalAt).filter { it in '0'..'9' }
            fraction = text.substring(decimalAt + 1)
            if (fraction.isEmpty() || fraction.length > 2 || fraction.any { it !in '0'..'9' }) return null
        }
        if (whole.isEmpty() || whole.length > 12) return null

        val cents = whole.toLong() * 100 + fraction.padEnd(2, '0').toLong()
        return cents.takeIf { it in 0..MAX_CENTS }
    }
}
