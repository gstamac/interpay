package app.interpay.parser

import app.interpay.domain.Amount
import app.interpay.domain.CodeFormat
import app.interpay.domain.Iban
import app.interpay.domain.PaymentData

/**
 * Parses the Slovenian UPN QR payload.
 *
 * The payload is 20 lines separated by line feeds (1-based):
 * 1 `UPNQR`, 2 payer IBAN, 3 deposit, 4 withdrawal, 5 payer reference, 6 payer name,
 * 7 payer address, 8 payer city, 9 amount (11 digits, euro cents), 10 payment date, 11 urgent,
 * 12 purpose code, 13 purpose text, 14 due date, 15 recipient IBAN, 16 recipient reference,
 * 17 recipient name, 18 recipient address, 19 recipient city, 20 control sum.
 *
 * The control sum is not checked, because some generators compute it differently and the user
 * reviews every field before anything is sent.
 */
internal object UpnParser {
    const val HEADER = "UPNQR"

    private const val RECIPIENT_IBAN = 14
    private const val AMOUNT = 8
    private const val PURPOSE_TEXT = 12
    private const val RECIPIENT_REFERENCE = 15
    private const val RECIPIENT_NAME = 16
    private const val MIN_LINES = 19

    fun parse(text: String): ParseResult {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        if (lines.size < MIN_LINES) return ParseResult.Failure(FailureReason.MALFORMED)

        fun field(index: Int) = lines[index].trim()

        val iban = Iban.normalize(field(RECIPIENT_IBAN))
        if (!Iban.isValid(iban)) return ParseResult.Failure(FailureReason.INVALID_IBAN)

        val amountText = field(AMOUNT)
        val amountCents = when {
            amountText.isEmpty() -> null
            amountText.all { it.isDigit() } -> amountText.toLongOrNull()
            else -> Amount.parse(amountText)
        }
        if (amountText.isNotEmpty() && (amountCents == null || amountCents > Amount.MAX_CENTS)) {
            return ParseResult.Failure(FailureReason.MALFORMED)
        }

        return ParseResult.Success(
            PaymentData(
                format = CodeFormat.UPN_QR,
                recipientName = field(RECIPIENT_NAME),
                iban = iban,
                amountCents = amountCents?.takeIf { it > 0 },
                reference = cleanReference(field(RECIPIENT_REFERENCE), noReferenceModel = "SI99"),
                description = field(PURPOSE_TEXT),
            ),
        )
    }
}

/** Collapses runs of spaces and drops a bare "no reference" model such as `SI99` or `HR99`. */
internal fun cleanReference(raw: String, noReferenceModel: String): String {
    val reference = raw.trim().replace(Regex("\\s+"), " ")
    return if (reference.equals(noReferenceModel, ignoreCase = true)) "" else reference
}
