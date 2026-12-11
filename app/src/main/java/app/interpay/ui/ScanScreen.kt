package app.interpay.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.interpay.R
import app.interpay.scan.ScannedCodes
import kotlinx.coroutines.delay

private const val NOTICE_MILLIS = 3_500L
private val MAX_FRAME_SIZE = 280.dp
private val PillColor = Color(0xB3202124)

/**
 * Scan screen, built after docs/qr-scanner-screen.png: the wave header over a full-screen camera preview, a yellow
 * frame to aim with, a flashlight button, and a sheet at the bottom to import a picture or a PDF instead.
 * The frame is only a guide: codes are read from the whole camera picture.
 */
@Composable
fun ScanScreen(
    notice: Notice?,
    busy: Boolean,
    onCameraCodes: (ScannedCodes) -> Unit,
    onFilePicked: (Uri) -> Unit,
    onNoticeShown: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var cameraAllowed by remember { mutableStateOf(hasCameraPermission(context)) }
    var torchAvailable by remember { mutableStateOf(false) }
    var torchOn by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        cameraAllowed = it
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onFilePicked(uri)
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onFilePicked(uri)
    }

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(NOTICE_MILLIS)
            onNoticeShown()
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF15192B))) {
        if (cameraAllowed) {
            CameraScanner(
                modifier = Modifier.fillMaxSize(),
                torchOn = torchOn,
                onTorchAvailable = { torchAvailable = it },
                onCodes = onCameraCodes,
            )
        }

        Column(Modifier.fillMaxSize()) {
            WaveHeader(
                title = stringResource(R.string.scan_title),
                subtitle = stringResource(R.string.scan_subtitle),
                onBack = onBack,
            )

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (cameraAllowed) {
                    BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = 72.dp), contentAlignment = Alignment.Center) {
                        ScanFrame(Modifier.size(minOf(maxWidth * 0.68f, maxHeight * 0.85f, MAX_FRAME_SIZE)))
                    }
                    if (torchAvailable) {
                        IconButton(
                            onClick = { torchOn = !torchOn },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = if (torchOn) EuColors.Yellow else PillColor,
                                contentColor = if (torchOn) Color(0xFF1A1A1A) else Color.White,
                            ),
                            modifier = Modifier.align(Alignment.TopEnd).padding(end = 16.dp).size(52.dp),
                        ) {
                            Icon(
                                if (torchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                                contentDescription = stringResource(if (torchOn) R.string.torch_off else R.string.torch_on),
                            )
                        }
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            stringResource(R.string.camera_permission_needed),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.padding(top = 16.dp),
                        ) { Text(stringResource(R.string.camera_allow)) }
                    }
                }

                StatusPill(
                    notice = notice,
                    busy = busy,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }

            ImportSheet(
                enabled = !busy,
                onGallery = {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPdf = { pdfLauncher.launch(arrayOf("application/pdf")) },
            )
        }
    }
}

/** Four rounded EU-yellow corner brackets. */
@Composable
private fun ScanFrame(modifier: Modifier) {
    Canvas(modifier) {
        val stroke = 5.dp.toPx()
        val radius = 22.dp.toPx()
        val arm = size.minDimension * 0.24f
        val inset = stroke / 2
        val box = Rect(Offset(inset, inset), Size(size.width - stroke, size.height - stroke))
        val corners = listOf(
            Triple(box.topLeft, 1f, 1f),
            Triple(box.topRight, -1f, 1f),
            Triple(box.bottomLeft, 1f, -1f),
            Triple(box.bottomRight, -1f, -1f),
        )
        for ((corner, dx, dy) in corners) {
            val path = Path().apply {
                moveTo(corner.x, corner.y + dy * arm)
                lineTo(corner.x, corner.y + dy * radius)
                quadraticTo(corner.x, corner.y, corner.x + dx * radius, corner.y)
                lineTo(corner.x + dx * arm, corner.y)
            }
            drawPath(path, EuColors.Yellow, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
    }
}

/** Dark pill under the frame: the aiming hint, or that a file is being read, or why the last code was refused. */
@Composable
private fun StatusPill(notice: Notice?, busy: Boolean, modifier: Modifier) {
    val isError = notice != null && !busy
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isError) MaterialTheme.colorScheme.error else PillColor,
        contentColor = if (isError) MaterialTheme.colorScheme.onError else Color.White,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            when {
                busy -> CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
                isError -> Icon(Icons.Outlined.ErrorOutline, contentDescription = null)
                else -> Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                when {
                    busy -> stringResource(R.string.reading_file)
                    notice != null -> stringResource(notice.messageRes())
                    else -> stringResource(R.string.scan_frame_hint)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ImportSheet(enabled: Boolean, onGallery: () -> Unit, onPdf: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.import_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ImportButton(Icons.Outlined.Image, R.string.import_gallery, enabled, onGallery, Modifier.weight(1f))
                ImportButton(Icons.AutoMirrored.Outlined.InsertDriveFile, R.string.import_pdf, enabled, onPdf, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ImportButton(icon: ImageVector, label: Int, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.38f)),
        modifier = modifier.height(56.dp),
    ) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
