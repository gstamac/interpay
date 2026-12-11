package app.interpay.parser

import app.interpay.domain.Amount
import app.interpay.domain.CodeFormat
import app.interpay.domain.Iban
import app.interpay.domain.PaymentData

/**
 * Parses the Croatian HUB3 payload carried in a PDF417 barcode.
 *
 * Lines are separated by line feeds (0-based):
 * 0 `HRVHUB30`, 1 currency, 2 amount (15 digits, cents), 3 payer name, 4 payer address,
 * 5 payer city, 6 recipient name, 7 recipient address, 8 recipient city, 9 recipient IBAN,
 * 10 payment model (for example `HR00`), 11 reference number, 12 purpose code, 13 description.
 */
internal object Hub3Parser {
    const val HEADER = "HRVHUB30"

    private const val CURRENCY = 1
    private const val AMOUNT = 2
    private const val RECIPIENT_NAME = 6
    private const val RECIPIENT_IBAN = 9
    private const val MODEL = 10
    private const val REFERENCE_NUMBER = 11
    private const val DESCRIPTION = 13
    private const val MIN_LINES = 10

    fun parse(text: String): ParseResult {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        if (lines.size < MIN_LINES) return ParseResult.Failure(FailureReason.MALFORMED)

        fun field(index: Int) = lines.getOrNull(index)?.trim().orEmpty()

        val currency = field(CURRENCY).uppercase().ifEmpty { "EUR" }
        if (currency != "EUR") return ParseResult.Failure(FailureReason.UNSUPPORTED_CURRENCY)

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
                format = CodeFormat.HUB3,
                recipientName = field(RECIPIENT_NAME),
                iban = iban,
                amountCents = amountCents?.takeIf { it > 0 },
                reference = reference(model = field(MODEL), number = field(REFERENCE_NUMBER)),
                description = field(DESCRIPTION),
            ),
        )
    }

    /** `HR99` means "no reference". Otherwise the model and number are shown together. */
    private fun reference(model: String, number: String): String {
        val cleanNumber = number.replace(Regex("\\s+"), " ")
        return when {
            cleanNumber.isEmpty() -> ""
            model.isEmpty() -> cleanNumber
            else -> "$model $cleanNumber"
        }
    }
}
