package dev.dimension.flare.ui.screen.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Pen
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.KagariLinkLongPress
import dev.dimension.flare.ui.route.DeeplinkRoute
import dev.dimension.flare.ui.route.KagariComposeWithTextRoute
import dev.dimension.flare.ui.route.KagariHashtagMenuSheetRoute
import dev.dimension.flare.ui.route.Route

private val kagariSingleHashtagRegex = Regex("^[#＃][^\\s#＃]+$")

internal fun String.kagariSingleHashtagOrNull(): String? = trim().takeIf { kagariSingleHashtagRegex.matches(it) }

internal fun kagariPostWithTagRoute(tag: String): Route = KagariComposeWithTextRoute(text = "$tag ")

@Composable
internal fun KagariPostWithTagButton(
    query: String,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tag = query.kagariSingleHashtagOrNull() ?: return
    FilledTonalButton(
        onClick = { onClick(tag) },
        modifier = modifier.padding(bottom = 4.dp),
    ) {
        FAIcon(
            imageVector = FontAwesomeIcons.Solid.Pen,
            contentDescription = null,
        )
        Text(
            text = stringResource(R.string.kagari_post_with_tag, tag),
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
internal fun rememberKagariHashtagLongPress(navigate: (Route) -> Unit): KagariLinkLongPress {
    val haptic = LocalHapticFeedback.current
    val currentNavigate by rememberUpdatedState(navigate)
    return remember(haptic) {
        KagariLinkLongPress { uri ->
            val tag =
                uri
                    .takeIf { DeeplinkRoute.isDeeplink(it) }
                    ?.let { DeeplinkRoute.parse(it) as? DeeplinkRoute.Search }
                    ?.query
                    ?.kagariSingleHashtagOrNull()
            tag?.let { found ->
                {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentNavigate(KagariHashtagMenuSheetRoute(tag = found))
                }
            }
        }
    }
}

@Composable
internal fun KagariHashtagMenuSheet(
    tag: String,
    onBack: () -> Unit,
    navigate: (Route) -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        headlineContent = {
            Text(text = stringResource(R.string.kagari_post_with_tag, tag))
        },
        leadingContent = {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.Pen,
                contentDescription = null,
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier =
            modifier
                .clickable {
                    onBack()
                    navigate(kagariPostWithTagRoute(tag))
                }.padding(bottom = 8.dp),
    )
}
