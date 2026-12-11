package app.interpay.ui

import androidx.lifecycle.ViewModel
import app.interpay.domain.Amount
import app.interpay.domain.CodeFormat
import app.interpay.domain.Iban
import app.interpay.domain.PaymentData
import app.interpay.parser.FailureReason
import app.interpay.parser.ParseResult
import app.interpay.parser.PaymentCodeParser
import app.interpay.scan.ScannedCodes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One-line messages the screens can show. */
enum class Notice {
    NOT_SUPPORTED,
    MALFORMED,
    INVALID_IBAN,
    UNSUPPORTED_CURRENCY,
    NO_CODE_IN_IMAGE,
    IMAGE_UNREADABLE,
    REVOLUT_MISSING,
    SAVE_FAILED,
}

/** The editable fields on the review screen, all as text. */
data class FormState(
    val format: CodeFormat,
    val name: String,
    val iban: String,
    val amount: String,
    val reference: String,
    val description: String,
) {
    /** The payment as it stands. An amount that cannot be read becomes 0, which fails validation. */
    fun toPayment(): PaymentData = PaymentData(
        format = format,
        recipientName = name.trim(),
        iban = Iban.normalize(iban),
        amountCents = if (amount.isBlank()) null else Amount.parse(amount) ?: 0L,
        reference = reference.trim(),
        description = description.trim(),
    )

    companion object {
        fun from(payment: PaymentData) = FormState(
            format = payment.format,
            name = payment.recipientName,
            iban = Iban.format(payment.iban),
            amount = payment.amountCents?.let(Amount::formatPlain).orEmpty(),
            reference = payment.reference,
            description = payment.description,
        )
    }
}

/** The review screen shows while [form] is set, the scanner otherwise. */
data class UiState(
    val form: FormState? = null,
    val notice: Notice? = null,
)

class MainViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var imageCleanupPending = false

    /** Camera frames and shared images both arrive here. Takes the first code that parses. */
    fun onCodes(codes: ScannedCodes) {
        if (_state.value.form != null) return
        val results = codes.map { PaymentCodeParser.parseFirst(it) }
        val success = results.filterIsInstance<ParseResult.Success>().firstOrNull()
        if (success != null) {
            _state.value = UiState(form = FormState.from(success.payment))
            return
        }
        val reason = results.filterIsInstance<ParseResult.Failure>()
            .map { it.reason }
            .firstOrNull { it != FailureReason.UNSUPPORTED_FORMAT }
        _state.update { it.copy(notice = reason?.toNotice() ?: Notice.NOT_SUPPORTED) }
    }

    /** Result of scanning a picture: null if it could not be read. */
    fun onImageResult(codes: ScannedCodes?) {
        when {
            codes == null -> showNotice(Notice.IMAGE_UNREADABLE)
            codes.isEmpty() -> showNotice(Notice.NO_CODE_IN_IMAGE)
            else -> onCodes(codes)
        }
    }

    fun edit(change: (FormState) -> FormState) {
        _state.update { state -> state.form?.let { state.copy(form = change(it)) } ?: state }
    }

    fun showNotice(notice: Notice?) {
        _state.update { it.copy(notice = notice) }
    }

    fun backToScanner() {
        imageCleanupPending = false
        _state.value = UiState()
    }

    /** Call once the QR image is in the gallery, so it can be deleted when the user returns. */
    fun markImageSaved() {
        imageCleanupPending = true
    }

    /** True once after [markImageSaved]. The caller then deletes the image. */
    fun consumeImageCleanup(): Boolean = imageCleanupPending.also { imageCleanupPending = false }

    private fun FailureReason.toNotice() = when (this) {
        FailureReason.UNSUPPORTED_FORMAT -> Notice.NOT_SUPPORTED
        FailureReason.MALFORMED -> Notice.MALFORMED
        FailureReason.INVALID_IBAN -> Notice.INVALID_IBAN
        FailureReason.UNSUPPORTED_CURRENCY -> Notice.UNSUPPORTED_CURRENCY
    }
}
