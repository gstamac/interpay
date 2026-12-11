package app.interpay.parser

/** Entry point for turning scanned text into [app.interpay.domain.PaymentData]. */
object PaymentCodeParser {
    private val BYTE_ORDER_MARK = Char(0xFEFF)

    fun parse(text: String): ParseResult {
        val trimmed = text.trimStart(BYTE_ORDER_MARK, ' ', '\n', '\r', '\t')
        return when {
            trimmed.startsWith(UpnParser.HEADER) -> UpnParser.parse(trimmed)
            trimmed.startsWith(Hub3Parser.HEADER) -> Hub3Parser.parse(trimmed)
            else -> ParseResult.Failure(FailureReason.UNSUPPORTED_FORMAT)
        }
    }

    /**
     * Tries each candidate text in turn and returns the first result that is not
     * [FailureReason.UNSUPPORTED_FORMAT]. Scanners can give the same code decoded with different
     * character sets, so callers pass every version they have.
     */
    fun parseFirst(candidates: List<String>): ParseResult {
        var last: ParseResult = ParseResult.Failure(FailureReason.UNSUPPORTED_FORMAT)
        for (candidate in candidates) {
            val result = parse(candidate)
            if (result is ParseResult.Success) return result
            if ((result as ParseResult.Failure).reason != FailureReason.UNSUPPORTED_FORMAT) last = result
        }
        return last
    }
}
