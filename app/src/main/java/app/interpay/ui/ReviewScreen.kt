package app.interpay.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import app.interpay.R
import app.interpay.domain.CodeFormat
import app.interpay.domain.Iban
import app.interpay.epc.EpcPayload
import app.interpay.epc.QrBitmap
import kotlinx.coroutines.delay

private const val PREVIEW_QR_PX = 700
private val MAX_QR_SIZE = 240.dp

/** Below this the QR preview is too small to be useful, so only the instructions are shown. */
private val MIN_QR_SIZE = 96.dp
private val WAVE_HEIGHT = 36.dp
private const val COPIED_MILLIS = 1_500L

private enum class Field { NAME, IBAN, REFERENCE, AMOUNT, DESCRIPTION }

/**
 * Review screen, built after docs/confirmation-screen.png. Everything fits on one screen: the details at the top,
 * the QR code in whatever height is left, the buttons at the bottom. Tapping a detail opens a dialog to change it.
 */
@Composable
fun ReviewScreen(
    form: FormState,
    notice: Notice?,
    onEdit: ((FormState) -> FormState) -> Unit,
    onOpenInRevolut: () -> Unit,
    onGetRevolut: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val payment = form.toPayment()
    val problems = EpcPayload.problems(payment)
    val payload = if (problems.isEmpty()) EpcPayload.build(payment) else null
    val qr = remember(payload) { payload?.let { QrBitmap.render(it, PREVIEW_QR_PX).asImageBitmap() } }
    var editing by rememberSaveable { mutableStateOf<Field?>(null) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Header(format = form.format, onBack = onBack)

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DetailCard(
                icon = Icons.Outlined.Person,
                label = stringResource(R.string.field_recipient),
                value = form.name,
                error = errorOrNull(EpcPayload.Problem.MISSING_NAME in problems, R.string.error_name_required),
                onClick = { editing = Field.NAME },
            )
            DetailCard(
                icon = Icons.Outlined.AccountBalance,
                label = stringResource(R.string.field_iban),
                value = form.iban,
                error = errorOrNull(EpcPayload.Problem.INVALID_IBAN in problems, R.string.error_iban_invalid),
                onCopy = { copyToClipboard(context, "IBAN", Iban.normalize(form.iban)) },
                onClick = { editing = Field.IBAN },
            )
            DetailCard(
                icon = Icons.Outlined.Sell,
                label = stringResource(R.string.field_reference),
                value = form.reference.ifBlank { stringResource(R.string.not_set) },
                muted = form.reference.isBlank(),
                onCopy = if (form.reference.isBlank()) null else ({ copyToClipboard(context, "Reference", form.reference) }),
                onClick = { editing = Field.REFERENCE },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailCard(
                    icon = Icons.Outlined.Payments,
                    label = stringResource(R.string.field_amount),
                    value = if (form.amount.isBlank()) stringResource(R.string.amount_not_set) else "${form.amount} EUR",
                    muted = form.amount.isBlank(),
                    accent = Accent.GREEN,
                    error = errorOrNull(EpcPayload.Problem.INVALID_AMOUNT in problems, R.string.error_amount_invalid),
                    onClick = { editing = Field.AMOUNT },
                    modifier = Modifier.weight(0.42f),
                )
                DetailCard(
                    icon = Icons.Outlined.Description,
                    label = stringResource(R.string.field_description),
                    value = form.description.ifBlank { stringResource(R.string.not_set) },
                    muted = form.description.isBlank(),
                    onClick = { editing = Field.DESCRIPTION },
                    modifier = Modifier.weight(0.58f),
                )
            }

            Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.review_note), style = MaterialTheme.typography.bodySmall)
            }

            if (notice != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(notice.messageRes()),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    if (notice == Notice.REVOLUT_MISSING) {
                        TextButton(onClick = onGetRevolut) { Text(stringResource(R.string.get_revolut)) }
                    }
                }
            }

            // All the height that is left. The QR card is a square sized to fit it, beside the instructions.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val availableHeight = maxHeight
                val side = minOf(availableHeight, maxWidth * 0.5f, MAX_QR_SIZE)
                val shownQr = qr?.takeIf { side >= MIN_QR_SIZE }
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (shownQr != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(side),
                        ) {
                            Image(
                                bitmap = shownQr,
                                contentDescription = stringResource(R.string.qr_preview_description),
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                    InstructionsCard(Modifier.weight(1f).height(if (shownQr != null) side else availableHeight))
                }
            }

            Button(
                onClick = onOpenInRevolut,
                enabled = problems.isEmpty(),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.open_in_revolut),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(12.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
            }
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.scan_another),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    editing?.let { field ->
        EditDialog(
            field = field,
            form = form,
            onSave = { value ->
                onEdit { current ->
                    when (field) {
                        Field.NAME -> current.copy(name = value)
                        Field.IBAN -> current.copy(iban = value)
                        Field.REFERENCE -> current.copy(reference = value)
                        Field.AMOUNT -> current.copy(amount = value)
                        Field.DESCRIPTION -> current.copy(description = value)
                    }
                }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

/** EU-blue header with a wave at the bottom edge and a thin EU-yellow stripe along it. */
@Composable
private fun Header(format: CodeFormat, onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val wave = WAVE_HEIGHT.toPx()
                val stripe = 9.dp.toPx()
                fun bottomEdge(rightDrop: Float) = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height - wave + rightDrop)
                    cubicTo(
                        size.width * 0.6f, size.height - wave + rightDrop,
                        size.width * 0.4f, size.height,
                        0f, size.height,
                    )
                    close()
                }
                // The yellow reaches lower on the right only, so it shows as a stripe that thins out to the left.
                drawPath(bottomEdge(rightDrop = stripe), EuColors.Yellow)
                drawPath(bottomEdge(rightDrop = 0f), EuColors.Blue)
            },
    ) {
        Column(Modifier.statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = WAVE_HEIGHT)) {
            Row(verticalAlignment = Alignment.Top) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White,
                    )
                }
                Column(Modifier.padding(top = 4.dp)) {
                    Text(
                        stringResource(R.string.review_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        stringResource(R.string.review_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            // EU-yellow chip naming the code that was read, with the country's flag. Dark text: yellow cannot carry white.
            Surface(
                color = EuColors.Yellow,
                contentColor = Color(0xFF1A1A1A),
                shape = RoundedCornerShape(50),
                modifier = Modifier.padding(start = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(flagEmoji(if (format == CodeFormat.UPN_QR) "SI" else "HR"))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(if (format == CodeFormat.UPN_QR) R.string.source_upn else R.string.source_hub3),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private enum class Accent { BLUE, GREEN }

/** One payment detail: an icon tile, a small label and the value in bold. Tapping it opens the edit dialog. */
@Composable
private fun DetailCard(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
    accent: Accent = Accent.BLUE,
    error: String? = null,
    onCopy: (() -> Unit)? = null,
) {
    val dark = isSystemInDarkTheme()
    val green = accent == Accent.GREEN
    val cardColor = when {
        green && dark -> Color(0xFF16261A)
        green -> Color(0xFFF0F8F1)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val tileColor = when {
        green && dark -> Color(0xFF1F3A25)
        green -> Color(0xFFDDF0E1)
        dark -> Color(0xFF1E2A55)
        else -> Color(0xFFE8ECFF)
    }
    val iconColor = when {
        green && dark -> Color(0xFF81C784)
        green -> Color(0xFF2E7D32)
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cardColor,
        border = BorderStroke(
            1.dp,
            if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tileColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconColor)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (muted) FontWeight.Normal else FontWeight.Bold,
                    color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (error != null) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            if (onCopy != null) {
                var showCopied by remember { mutableStateOf(false) }
                LaunchedEffect(showCopied) {
                    if (showCopied) {
                        delay(COPIED_MILLIS)
                        showCopied = false
                    }
                }
                Box {
                    IconButton(onClick = {
                        onCopy()
                        showCopied = true
                    }) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.copy_value, label),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (showCopied) CopiedBubble()
                }
            }
        }
    }
}

@Composable
private fun InstructionsCard(modifier: Modifier) {
    val dark = isSystemInDarkTheme()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (dark) Color(0xFF1A2448) else Color(0xFFE9EEFF),
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxHeight().padding(16.dp), verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.revolut_steps), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun EditDialog(field: Field, form: FormState, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    @StringRes val label = when (field) {
        Field.NAME -> R.string.field_recipient
        Field.IBAN -> R.string.field_iban
        Field.REFERENCE -> R.string.field_reference
        Field.AMOUNT -> R.string.field_amount
        Field.DESCRIPTION -> R.string.field_description
    }
    val initial = when (field) {
        Field.NAME -> form.name
        Field.IBAN -> form.iban
        Field.REFERENCE -> form.reference
        Field.AMOUNT -> form.amount
        Field.DESCRIPTION -> form.description
    }
    var text by rememberSaveable(field) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(label)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = field != Field.DESCRIPTION,
                suffix = if (field == Field.AMOUNT) ({ Text("EUR") }) else null,
                supportingText = if (field == Field.AMOUNT) ({ Text(stringResource(R.string.amount_optional_hint)) }) else null,
                keyboardOptions = when (field) {
                    Field.AMOUNT -> KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    Field.IBAN -> KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                    else -> KeyboardOptions.Default
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun errorOrNull(show: Boolean, @StringRes message: Int): String? = if (show) stringResource(message) else null

/** The flag emoji for a two-letter country code, built from Unicode regional indicator letters. */
private fun flagEmoji(countryCode: String): String = buildString {
    for (letter in countryCode.uppercase()) appendCodePoint(0x1F1E6 + (letter - 'A'))
}

/** The card's copy button shows a "Copied" bubble, so no toast is needed here. */
private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

/** A small "Copied" bubble just left of the copy button, vertically centred on it. Screen readers announce it. */
@Composable
private fun CopiedBubble() {
    val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
    val leftOfAnchor = remember(gap) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ) = IntOffset(
                x = anchorBounds.left - popupContentSize.width - gap,
                y = anchorBounds.top + (anchorBounds.height - popupContentSize.height) / 2,
            )
        }
    }
    Popup(popupPositionProvider = leftOfAnchor) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 2.dp,
        ) {
            Text(
                stringResource(R.string.copied),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}
