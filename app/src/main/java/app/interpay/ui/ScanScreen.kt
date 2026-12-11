package app.interpay.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.interpay.R
import app.interpay.scan.ScannedCodes
import kotlinx.coroutines.delay

private const val NOTICE_MILLIS = 3_500L

private val pickableTypes = arrayOf("application/pdf", "image/*")

@Composable
fun ScanScreen(
    notice: Notice?,
    busy: Boolean,
    onCameraCodes: (ScannedCodes) -> Unit,
    onFilePicked: (Uri) -> Unit,
    onNoticeShown: () -> Unit,
) {
    val context = LocalContext.current
    var cameraAllowed by remember { mutableStateOf(hasCameraPermission(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        cameraAllowed = it
    }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onFilePicked(uri)
    }

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(NOTICE_MILLIS)
            onNoticeShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (cameraAllowed) {
            CameraScanner(Modifier.fillMaxSize(), onCameraCodes)
        } else {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.camera_permission_needed), textAlign = TextAlign.Center)
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.padding(top = 16.dp),
                ) { Text(stringResource(R.string.camera_allow)) }
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Text(
                stringResource(R.string.scan_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }

        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    busy -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                        Text(stringResource(R.string.reading_file), style = MaterialTheme.typography.bodyMedium)
                    }
                    notice != null -> Text(
                        stringResource(notice.messageRes()),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    else -> Text(stringResource(R.string.scan_hint), style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(
                    onClick = { fileLauncher.launch(pickableTypes) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.scan_choose_file)) }
            }
        }
    }
}

private fun hasCameraPermission(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

internal fun Notice.messageRes(): Int = when (this) {
    Notice.NOT_SUPPORTED -> R.string.notice_not_supported
    Notice.MALFORMED -> R.string.notice_malformed
    Notice.INVALID_IBAN -> R.string.notice_invalid_iban
    Notice.UNSUPPORTED_CURRENCY -> R.string.notice_unsupported_currency
    Notice.NO_CODE_FOUND -> R.string.notice_no_code_found
    Notice.FILE_UNREADABLE -> R.string.notice_file_unreadable
    Notice.REVOLUT_MISSING -> R.string.notice_revolut_missing
    Notice.SAVE_FAILED -> R.string.notice_save_failed
}
