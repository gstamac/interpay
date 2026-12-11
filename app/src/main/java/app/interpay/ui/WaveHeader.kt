package app.interpay.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.interpay.R

private val WAVE_HEIGHT = 36.dp

/**
 * EU-blue header with a back button, a title and a subtitle. Its bottom edge is a wave with a thin EU-yellow stripe
 * along it. Below the wave the header is transparent, so it can sit over a camera preview.
 */
@Composable
fun WaveHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    Box(
        modifier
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
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
            extra()
        }
    }
}
