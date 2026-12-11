package app.interpay.domain

/** Which national payment code a [PaymentData] was read from. */
enum class CodeFormat {
    /** Slovenian UPN QR. */
    UPN_QR,

    /** Croatian HUB3 PDF417. */
    HUB3,
}

/**
 * Credit transfer details read from a national payment code.
 *
 * @property iban normalised IBAN: upper case, no spaces.
 * @property amountCents amount in euro cents, or null if the code carries none.
 * @property reference payment reference including its model, for example `SI00 1234-5678`.
 *   Empty if there is none.
 */
data class PaymentData(
    val format: CodeFormat,
    val recipientName: String,
    val iban: String,
    val amountCents: Long?,
    val currency: String = "EUR",
    val reference: String = "",
    val description: String = "",
)
