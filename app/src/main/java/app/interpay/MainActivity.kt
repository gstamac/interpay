package app.interpay

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.interpay.revolut.RevolutHandoff
import app.interpay.scan.BarcodeScan
import app.interpay.storage.QrImageStore
import app.interpay.ui.InterPayApp
import app.interpay.ui.InterPayTheme
import app.interpay.ui.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val store by lazy { QrImageStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            // A cold start: drop any QR image left behind if the app was killed while in Revolut.
            store.delete()
            handleSharedImage(intent)
        }

        val handoff = RevolutHandoff(applicationContext, store)
        setContent {
            InterPayTheme {
                InterPayApp(viewModel, handoff)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSharedImage(intent)
    }

    override fun onStart() {
        super.onStart()
        // Back from Revolut: the QR image has done its job and holds payment details.
        if (viewModel.consumeImageCleanup()) store.delete()
    }

    /** A picture shared to InterPay is scanned as if it had been chosen in the app. */
    private fun handleSharedImage(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("image/") != true) return
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        } ?: return
        BarcodeScan.scanImage(applicationContext, uri, viewModel::onImageResult)
    }
}
