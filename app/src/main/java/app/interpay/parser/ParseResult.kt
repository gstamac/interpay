package app.interpay.parser

import app.interpay.domain.PaymentData

sealed interface ParseResult {
    data class Success(val payment: PaymentData) : ParseResult

    data class Failure(val reason: FailureReason) : ParseResult
}

enum class FailureReason {
    /** The text is not a UPN QR or HUB3 code. */
    UNSUPPORTED_FORMAT,

    /** The header matched but the fields are missing or unreadable. */
    MALFORMED,

    /** The recipient IBAN failed validation. */
    INVALID_IBAN,

    /** The code asks for a currency other than euro, which a SEPA transfer cannot carry. */
    UNSUPPORTED_CURRENCY,
}
