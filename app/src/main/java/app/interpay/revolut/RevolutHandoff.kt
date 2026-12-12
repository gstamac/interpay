package app.interpay.revolut

import android.content.Context
import app.interpay.domain.PaymentData
import app.interpay.epc.EpcPayload
import app.interpay.epc.QrBitmap
import app.interpay.storage.QrImageStore

/** Turns a reviewed payment into an EPC QR image in the gallery and opens Revolut's scanner. */
class RevolutHandoff(private val context: Context, private val store: QrImageStore) {

    enum class Result { SUCCESS, REVOLUT_MISSING, SAVE_FAILED }

    /** Slow part: draws the QR and writes the PNG. Call off the main thread. */
    fun prepare(payment: PaymentData): Result {
        if (!RevolutLauncher.isInstalled(context)) return Result.REVOLUT_MISSING
        if (EpcPayload.problems(payment).isNotEmpty()) return Result.SAVE_FAILED
        val bitmap = QrBitmap.renderWithWave(EpcPayload.build(payment), QR_SIZE_PX)
        return if (store.save(bitmap) != null) Result.SUCCESS else Result.SAVE_FAILED
    }

    /** Opens Revolut's scanner. Call on the main thread after [prepare] succeeded. */
    fun launch(): Result {
        if (RevolutLauncher.openScanner(context)) return Result.SUCCESS
        store.delete()
        return Result.REVOLUT_MISSING
    }

    private companion object {
        const val QR_SIZE_PX = 1024
    }
}
