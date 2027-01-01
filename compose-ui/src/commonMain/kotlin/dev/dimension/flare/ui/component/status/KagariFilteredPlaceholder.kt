package dev.dimension.flare.ui.component.status

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.dimension.flare.compose.ui.Res
import dev.dimension.flare.compose.ui.kagari_embed_separator
import dev.dimension.flare.compose.ui.kagari_label_graphic_media
import dev.dimension.flare.compose.ui.kagari_label_hidden
import dev.dimension.flare.compose.ui.kagari_label_moderator_hide
import dev.dimension.flare.compose.ui.kagari_label_moderator_warn
import dev.dimension.flare.compose.ui.kagari_label_nudity
import dev.dimension.flare.compose.ui.kagari_label_porn
import dev.dimension.flare.compose.ui.kagari_label_sexual
import dev.dimension.flare.compose.ui.kagari_label_warn
import dev.dimension.flare.compose.ui.kagari_muted_word_hidden
import dev.dimension.flare.compose.ui.kagari_muted_word_show
import dev.dimension.flare.ui.component.platform.PlatformText
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.theme.PlatformTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun KagariFilteredPlaceholder(
    text: String,
    onShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onShow)
                .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlatformText(
            text = text,
            style = PlatformTheme.typography.caption,
            color = PlatformTheme.colorScheme.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        PlatformText(
            text = stringResource(Res.string.kagari_muted_word_show),
            style = PlatformTheme.typography.caption,
        )
    }
}

@Composable
internal fun kagariFilteredText(item: UiTimelineV2.Post): String? {
    item.kagariMutedWord?.let { return stringResource(Res.string.kagari_muted_word_hidden, it) }
    item.kagariHiddenLabel?.let { label ->
        val text =
            when (label) {
                "!hide" -> stringResource(Res.string.kagari_label_moderator_hide)
                else -> stringResource(Res.string.kagari_label_hidden, kagariLabelName(label))
            }
        return kagariWithLabeler(text, item.kagariHiddenLabelBy)
    }
    val warn = item.kagariWarnLabel ?: return null
    return kagariWithLabeler(kagariLabelWarningText(warn), item.kagariWarnLabelBy)
}

@Composable
internal fun kagariLabelWarningText(label: String): String =
    when (label) {
        "!warn" -> stringResource(Res.string.kagari_label_moderator_warn)
        else -> stringResource(Res.string.kagari_label_warn, kagariLabelName(label))
    }

@Composable
internal fun kagariWithLabeler(
    text: String,
    labeler: String?,
): String = if (labeler.isNullOrBlank()) text else text + stringResource(Res.string.kagari_embed_separator) + labeler

@Composable
internal fun kagariLabelName(label: String): String =
    when (label) {
        "porn" -> stringResource(Res.string.kagari_label_porn)
        "sexual" -> stringResource(Res.string.kagari_label_sexual)
        "graphic-media" -> stringResource(Res.string.kagari_label_graphic_media)
        "nudity" -> stringResource(Res.string.kagari_label_nudity)
        else -> label
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KagariLabelBadges(
    badges: List<String>,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        badges.forEach { badge ->
            PlatformText(
                text = badge,
                style = PlatformTheme.typography.caption,
                color = PlatformTheme.colorScheme.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .background(PlatformTheme.colorScheme.cardAlt, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}
