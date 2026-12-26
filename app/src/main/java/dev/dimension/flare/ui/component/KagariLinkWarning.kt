package dev.dimension.flare.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.ui.render.KagariLinkTarget
import dev.dimension.flare.ui.render.kagariLinkMismatch
import dev.dimension.flare.ui.render.kagariLinkTarget

private class PendingLink(
    val target: KagariLinkTarget,
    val open: () -> Unit,
)

@Composable
internal fun KagariLinkWarning(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    var pending by remember { mutableStateOf<PendingLink?>(null) }
    val guard =
        remember(enabled) {
            KagariLinkGuard { label, url, open ->
                val target = if (enabled && kagariLinkMismatch(label, url)) kagariLinkTarget(url) else null
                if (target == null) open() else pending = PendingLink(target, open)
            }
        }
    CompositionLocalProvider(LocalKagariLinkGuard provides guard, content = content)
    pending?.let { link ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.kagari_link_warning_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.kagari_link_warning_target))
                    Text(
                        text =
                            buildAnnotatedString {
                                append(link.target.before)
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
                                    append(link.target.host)
                                }
                                append(link.target.after)
                            },
                        maxLines = 6,
                    )
                    link.target.asciiHost?.let {
                        Text(text = it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending = null
                        link.open()
                    },
                ) {
                    Text(stringResource(R.string.kagari_link_warning_open))
                }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
