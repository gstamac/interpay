package app.interpay.storage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException

/**
 * Keeps one QR image in the gallery for Revolut's scanner to import.
 *
 * The image contains an IBAN and payment details, so there is only ever one file with a fixed name.
 * It is replaced on every save and removed once the user comes back from Revolut.
 */
class QrImageStore(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    /** Saves [bitmap] as PNG in Pictures/InterPay. Returns the new image's Uri, or null on failure. */
    fun save(bitmap: Bitmap): Uri? {
        delete()
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, FILE_NAME)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$FOLDER")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                @Suppress("DEPRECATION")
                val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER)
                if (!directory.exists() && !directory.mkdirs()) return null
                @Suppress("DEPRECATION")
                put(MediaStore.Images.Media.DATA, File(directory, FILE_NAME).absolutePath)
            }
        }
        val uri = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        } catch (e: SecurityException) {
            null
        } ?: return null

        return try {
            val stream = resolver.openOutputStream(uri) ?: throw IOException("No output stream")
            stream.use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) { "PNG compression failed" } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            uri
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            null
        } catch (e: IllegalStateException) {
            resolver.delete(uri, null, null)
            null
        }
    }

    /** Removes the saved image, and the one earlier versions saved, if there are any. Never throws. */
    fun delete() {
        for (name in listOf(FILE_NAME, LEGACY_FILE_NAME)) {
            try {
                resolver.delete(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    "${MediaStore.Images.Media.DISPLAY_NAME} = ?",
                    arrayOf(name),
                )
            } catch (e: SecurityException) {
                // The file belongs to an earlier installation, which this app may not delete.
            }
        }
    }

    private companion object {
        /** No spaces, like the test images Revolut accepted. Whether spaces were the problem is unconfirmed. */
        const val FILE_NAME = "interpay-payment-qr.png"
        const val LEGACY_FILE_NAME = "InterPay payment QR.png"
        const val FOLDER = "InterPay"
    }
}
