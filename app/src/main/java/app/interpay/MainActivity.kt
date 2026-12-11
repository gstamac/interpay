package app.interpay

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.interpay.revolut.RevolutHandoff
import app.interpay.storage.QrImageStore
import app.interpay.ui.InterPayApp
import app.interpay.ui.InterPayTheme
import app.interpay.ui.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val store by lazy { QrImageStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        // White status bar icons: both screens have a dark top, the camera view or the EU-blue header.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            // A cold start: drop any QR image left behind if the app was killed while in Revolut.
            store.delete()
            handleIncomingFile(intent)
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
        handleIncomingFile(intent)
    }

    override fun onStart() {
        super.onStart()
        // Back from Revolut: the QR image has done its job and holds payment details.
        if (viewModel.consumeImageCleanup()) store.delete()
    }

    /**
     * A picture or PDF sent to InterPay is read as if it had been chosen in the app. It arrives either
     * shared (an attachment in EXTRA_STREAM) or opened (the file in the intent's data), for example when
     * the user taps a PDF in an email and picks InterPay.
     */
    private fun handleIncomingFile(intent: Intent?) {
        val type = intent?.type ?: return
        if (!type.startsWith("image/") && type != "application/pdf") return
        val uri = when (intent.action) {
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            Intent.ACTION_VIEW -> intent.data
            else -> null
        } ?: return
        viewModel.importFile(applicationContext, uri)
    }
}
