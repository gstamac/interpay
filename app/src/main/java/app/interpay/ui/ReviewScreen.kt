package app.interpay.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.interpay.R
import app.interpay.domain.CodeFormat
import app.interpay.epc.EpcPayload
import app.interpay.epc.QrBitmap

private const val PREVIEW_QR_PX = 700

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    form: FormState,
    notice: Notice?,
    onEdit: ((FormState) -> FormState) -> Unit,
    onOpenInRevolut: () -> Unit,
    onGetRevolut: () -> Unit,
    onBack: () -> Unit,
) {
    val payment = form.toPayment()
    val problems = EpcPayload.problems(payment)
    val payload = if (problems.isEmpty()) EpcPayload.build(payment) else null
    val qr = remember(payload) { payload?.let { QrBitmap.render(it, PREVIEW_QR_PX).asImageBitmap() } }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.review_title)) }) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(if (form.format == CodeFormat.UPN_QR) R.string.source_upn else R.string.source_hub3),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            OutlinedTextField(
                value = form.name,
                onValueChange = { v -> onEdit { it.copy(name = v) } },
                label = { Text(stringResource(R.string.field_recipient)) },
                isError = EpcPayload.Problem.MISSING_NAME in problems,
                supportingText = errorIf(EpcPayload.Problem.MISSING_NAME in problems, R.string.error_name_required),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.iban,
                onValueChange = { v -> onEdit { it.copy(iban = v) } },
                label = { Text(stringResource(R.string.field_iban)) },
                isError = EpcPayload.Problem.INVALID_IBAN in problems,
                supportingText = errorIf(EpcPayload.Problem.INVALID_IBAN in problems, R.string.error_iban_invalid),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            val amountInvalid = EpcPayload.Problem.INVALID_AMOUNT in problems
            OutlinedTextField(
                value = form.amount,
                onValueChange = { v -> onEdit { it.copy(amount = v) } },
                label = { Text(stringResource(R.string.field_amount)) },
                isError = amountInvalid,
                supportingText = {
                    Text(stringResource(if (amountInvalid) R.string.error_amount_invalid else R.string.amount_optional))
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.reference,
                onValueChange = { v -> onEdit { it.copy(reference = v) } },
                label = { Text(stringResource(R.string.field_reference)) },
                supportingText = { Text(stringResource(R.string.reference_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.description,
                onValueChange = { v -> onEdit { it.copy(description = v) } },
                label = { Text(stringResource(R.string.field_description)) },
                supportingText = { Text(stringResource(R.string.description_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )

            if (qr != null) {
                Image(
                    bitmap = qr,
                    contentDescription = stringResource(R.string.qr_preview_description),
                    modifier = Modifier.size(220.dp).align(Alignment.CenterHorizontally),
                )
                Text(
                    stringResource(R.string.qr_preview_caption),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            if (notice != null) {
                Text(stringResource(notice.messageRes()), color = MaterialTheme.colorScheme.error)
                if (notice == Notice.REVOLUT_MISSING) {
                    OutlinedButton(onClick = onGetRevolut) { Text(stringResource(R.string.get_revolut)) }
                }
            }

            Text(stringResource(R.string.revolut_steps), style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = onOpenInRevolut,
                enabled = problems.isEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.open_in_revolut)) }
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.scan_another))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun errorIf(show: Boolean, message: Int): (@Composable () -> Unit)? =
    if (show) ({ Text(stringResource(message)) }) else null
