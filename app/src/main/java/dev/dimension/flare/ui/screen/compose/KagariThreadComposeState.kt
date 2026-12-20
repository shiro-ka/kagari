package dev.dimension.flare.ui.screen.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Image
import compose.icons.fontawesomeicons.solid.Plus
import compose.icons.fontawesomeicons.solid.Xmark
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.theme.screenHorizontalPadding

internal data class KagariThreadSlot(
    val text: String,
    val medias: ComposeMediaState.Parked?,
    val spoilerText: String?,
    val language: List<String>,
    val noLinkCard: Boolean,
) {
    val hasContent get() = text.isNotBlank() || !medias?.entries.isNullOrEmpty()
}

@Stable
internal class KagariThreadComposeState {
    var posts by mutableStateOf(listOf<KagariThreadSlot?>(null))
    var active by mutableIntStateOf(0)

    val enabled get() = posts.size > 1

    val before get() = posts.withIndex().filter { it.index < active }.mapNotNull { (index, slot) -> slot?.let { index to it } }

    val after get() = posts.withIndex().filter { it.index > active }.mapNotNull { (index, slot) -> slot?.let { index to it } }

    val othersHaveContent get() = posts.any { it?.hasContent == true }

    val othersHaveMedia get() = posts.any { !it?.medias?.entries.isNullOrEmpty() }
}

@Composable
internal fun KagariThreadPostList(
    posts: List<Pair<Int, KagariThreadSlot>>,
    canSwitch: Boolean,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    if (posts.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        posts.forEach { (index, slot) ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = canSwitch) { onSelect(index) }
                        .padding(start = screenHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = slot.text.ifBlank { stringResource(R.string.kagari_thread_next_hint) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val mediaCount = slot.medias?.entries?.size ?: 0
                    if (mediaCount > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FAIcon(
                                imageVector = FontAwesomeIcons.Solid.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = stringResource(R.string.kagari_thread_media_count, mediaCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { onRemove(index) },
                    enabled = canSwitch,
                ) {
                    FAIcon(
                        imageVector = FontAwesomeIcons.Solid.Xmark,
                        contentDescription = stringResource(R.string.kagari_thread_remove),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
internal fun KagariThreadAddButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
    ) {
        FAIcon(
            imageVector = FontAwesomeIcons.Solid.Plus,
            contentDescription = stringResource(R.string.kagari_thread_add),
        )
    }
}
