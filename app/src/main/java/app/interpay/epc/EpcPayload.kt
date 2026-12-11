package app.interpay.epc

import app.interpay.domain.Amount
import app.interpay.domain.Iban
import app.interpay.domain.PaymentData

/**
 * Builds the text of an EPC QR code ("GiroCode"), version 002, for a SEPA credit transfer.
 *
 * Revolut's scanner accepts header `BCD` with version `001` or `002`, reads the name from line 6,
 * the IBAN from line 7, the amount as `EUR12.34` from line 8 and the references from lines 10 and 11.
 * Revolut takes the reference from line 11 when it is filled and from line 10 otherwise. A plain
 * reference such as `SI00 1234-56` goes in line 11 alone. Only an ISO 11649 `RF` reference uses line 10,
 * and then line 11 stays empty. The description is used as the reference only if there is none.
 */
object EpcPayload {
    const val MAX_NAME = 70
    const val MAX_STRUCTURED_REFERENCE = 35
    const val MAX_REMITTANCE = 140

    private val rfReference = Regex("RF[0-9]{2}[A-Z0-9]{1,21}")

    /** Reasons a payment cannot be turned into an EPC QR. Empty means it can. */
    fun problems(payment: PaymentData): List<Problem> = buildList {
        if (payment.recipientName.isBlank()) add(Problem.MISSING_NAME)
        if (!Iban.isValid(payment.iban)) add(Problem.INVALID_IBAN)
        val amount = payment.amountCents
        if (amount != null && (amount < 1 || amount > Amount.MAX_CENTS)) add(Problem.INVALID_AMOUNT)
        if (payment.currency != "EUR") add(Problem.UNSUPPORTED_CURRENCY)
    }

    /** Lines 1 to 11 of the EPC QR, joined by line feeds. Call only when [problems] is empty. */
    fun build(payment: PaymentData): String {
        val reference = payment.reference.compact()
        val structuredReference = reference.replace(" ", "").uppercase()
            .takeIf { isRfReference(it) }
            .orEmpty()
        // The reference reaches the recipient, who often matches payments on it, so it is sent exactly as
        // the code has it: nothing is added before or after. The description is only a fallback for
        // codes that carry no reference at all.
        val remittance = when {
            structuredReference.isNotEmpty() -> ""
            reference.isNotEmpty() -> reference
            else -> payment.description.compact()
        }

        val lines = listOf(
            "BCD", // service tag
            "002", // version
            "1", // character set: UTF-8
            "SCT", // SEPA credit transfer
            "", // BIC, optional in version 002
            payment.recipientName.compact().take(MAX_NAME),
            Iban.normalize(payment.iban),
            payment.amountCents?.let { "EUR" + Amount.formatPlain(it) }.orEmpty(),
            "", // purpose code
            structuredReference,
            remittance.take(MAX_REMITTANCE),
        )
        return lines.joinToString("\n")
    }

    private fun isRfReference(candidate: String): Boolean {
        if (candidate.length > MAX_STRUCTURED_REFERENCE || !rfReference.matches(candidate)) return false
        // ISO 11649: move the first four characters to the end and check mod 97 == 1.
        return mod97(candidate.substring(4) + candidate.substring(0, 4)) == 1
    }

    private fun mod97(text: String): Int {
        var remainder = 0
        for (ch in text) {
            remainder = if (ch in '0'..'9') {
                (remainder * 10 + (ch - '0')) % 97
            } else {
                (remainder * 100 + (ch - 'A' + 10)) % 97
            }
        }
        return remainder
    }

    /** Trims and collapses whitespace, including line breaks, which would break the line format. */
    private fun String.compact(): String = trim().replace(Regex("\\s+"), " ")

    enum class Problem { MISSING_NAME, INVALID_IBAN, INVALID_AMOUNT, UNSUPPORTED_CURRENCY }
}
