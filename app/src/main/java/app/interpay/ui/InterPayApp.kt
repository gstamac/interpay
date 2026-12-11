package app.interpay.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.interpay.R
import app.interpay.revolut.RevolutHandoff
import app.interpay.revolut.RevolutLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InterPayApp(viewModel: MainViewModel, handoff: RevolutHandoff) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    fun hand() {
        val form = state.form ?: return
        scope.launch {
            val prepared = withContext(Dispatchers.IO) { handoff.prepare(form.toPayment()) }
            if (prepared != RevolutHandoff.Result.SUCCESS) {
                viewModel.showNotice(prepared.toNotice())
                return@launch
            }
            viewModel.markImageSaved()
            val launched = handoff.launch()
            viewModel.showNotice(if (launched == RevolutHandoff.Result.SUCCESS) null else launched.toNotice())
        }
    }

    // Android 8 and 9 need permission to write to shared storage. Later versions do not.
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            hand()
        } else {
            Toast.makeText(context, R.string.storage_permission_denied, Toast.LENGTH_LONG).show()
        }
    }
    fun openInRevolut() {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (needsPermission) storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else hand()
    }

    val form = state.form
    if (form == null) {
        ScanScreen(
            notice = state.notice,
            busy = state.busy,
            onCameraCodes = viewModel::onCameraCodes,
            onFilePicked = { uri -> viewModel.importFile(context, uri) },
            onNoticeShown = { viewModel.showNotice(null) },
            onBack = { activity?.finish() },
        )
    } else {
        BackHandler(onBack = viewModel::backToScanner)
        ReviewScreen(
            form = form,
            notice = state.notice,
            onEdit = viewModel::edit,
            onOpenInRevolut = ::openInRevolut,
            onGetRevolut = { RevolutLauncher.openPlayStore(context) },
            onBack = viewModel::backToScanner,
        )
    }
}

private fun RevolutHandoff.Result.toNotice(): Notice? = when (this) {
    RevolutHandoff.Result.SUCCESS -> null
    RevolutHandoff.Result.REVOLUT_MISSING -> Notice.REVOLUT_MISSING
    RevolutHandoff.Result.SAVE_FAILED -> Notice.SAVE_FAILED
}
