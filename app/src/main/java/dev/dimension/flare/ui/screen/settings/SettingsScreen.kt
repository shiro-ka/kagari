package dev.dimension.flare.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Bell
import compose.icons.fontawesomeicons.solid.CircleInfo
import compose.icons.fontawesomeicons.solid.CircleUser
import compose.icons.fontawesomeicons.solid.Database
import compose.icons.fontawesomeicons.solid.Gear
import compose.icons.fontawesomeicons.solid.Heart
import compose.icons.fontawesomeicons.solid.House
import compose.icons.fontawesomeicons.solid.Language
import compose.icons.fontawesomeicons.solid.Newspaper
import compose.icons.fontawesomeicons.solid.Palette
import compose.icons.fontawesomeicons.solid.PhotoFilm
import compose.icons.fontawesomeicons.solid.PuzzlePiece
import compose.icons.fontawesomeicons.solid.Shield
import compose.icons.fontawesomeicons.solid.Sliders
import dev.dimension.flare.BuildConfig
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.ThemeIconData
import dev.dimension.flare.ui.component.ThemedIcon
import dev.dimension.flare.ui.theme.first
import dev.dimension.flare.ui.theme.item
import dev.dimension.flare.ui.theme.last
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import dev.dimension.flare.ui.theme.single

@Composable
internal fun SettingsDetailPlaceholder(modifier: Modifier = Modifier) {
    FlareScaffold(
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(it),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(
                    8.dp,
                    alignment = Alignment.CenterVertically,
                ),
        ) {
            FAIcon(
                FontAwesomeIcons.Solid.Gear,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsScreen(
    toAccounts: () -> Unit,
    toNotifications: () -> Unit,
    toLook: () -> Unit,
    toHome: () -> Unit,
    toPost: () -> Unit,
    toButtons: () -> Unit,
    toMedia: () -> Unit,
    toHide: () -> Unit,
    toLinks: () -> Unit,
    toAi: () -> Unit,
    toData: () -> Unit,
    toNetwork: () -> Unit,
    toAbout: () -> Unit,
    toColorSpace: () -> Unit,
    onBack: () -> Unit,
) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.settings_title))
                },
                scrollBehavior = topAppBarScrollBehavior,
                navigationIcon = {
                    BackButton(onBack)
                },
            )
        },
        modifier =
            Modifier
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
    ) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(it)
                    .padding(horizontal = screenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            KagariSettingsGroup {
                KagariSettingsTopItem(
                    title = R.string.settings_accounts_title,
                    subtitle = R.string.kagari_set_accounts_sub,
                    icon = FontAwesomeIcons.Solid.CircleUser,
                    color = ThemeIconData.Color.ImperialMagenta,
                    onClick = toAccounts,
                    shapes = ListItemDefaults.first(),
                )
                KagariSettingsTopItem(
                    title = R.string.kagari_settings_group_notification,
                    subtitle = R.string.kagari_set_notification_sub,
                    icon = FontAwesomeIcons.Solid.Bell,
                    color = ThemeIconData.Color.DarkAmber,
                    onClick = toNotifications,
                    shapes = ListItemDefaults.last(),
                )
            }
            KagariSettingsGroup {
                KagariSettingsTopItem(
                    title = R.string.kagari_set_look,
                    subtitle = R.string.kagari_set_look_sub,
                    icon = FontAwesomeIcons.Solid.Palette,
                    color = ThemeIconData.Color.RoyalPurple,
                    onClick = toLook,
                    shapes = ListItemDefaults.first(),
                )
                KagariSettingsTopItem(
                    title = R.string.kagari_set_home,
                    subtitle = R.string.kagari_set_home_sub,
                    icon = FontAwesomeIcons.Solid.House,
                    color = ThemeIconData.Color.SapphireBlue,
                    onClick = toHome,
                    shapes = ListItemDefaults.item(),
                )
                KagariSettingsTopItem(
                    title = R.string.kagari_settings_group_post,
                    subtitle = R.string.kagari_set_post_sub,
                    icon = FontAwesomeIcons.Solid.Newspaper,
                    color = ThemeIconData.Color.DeepTeal,
                    onClick = toPost,
                    shapes = ListItemDefaults.item(),
                )
                KagariSettingsTopItem(
                    title = R.string.kagari_set_buttons,
                    subtitle = R.string.kagari_set_buttons_sub,
                    icon = FontAwesomeIcons.Solid.Heart,
                    color = ThemeIconData.Color.ImperialMagenta,
                    onClick = toButtons,
                    shapes = ListItemDefaults.item(),
                )
                KagariSettingsTopItem(
                    title = R.string.kagari_set_media,
                    subtitle = R.string.kagari_set_media_sub,
                    icon = FontAwesomeIcons.Solid.PhotoFilm,
                    color = ThemeIconData.Color.ForestGreen,
                    onClick = toMedia,
                    shapes = ListItemDefaults.item(),
                )
                KagariSettingsTopItem(
                    title = R.string.kagari_set_hide,
                    subtitle = R.string.kagari_set_hide_sub,
                    icon = FontAwesomeIcons.Solid.Shield,
                    color = ThemeIconData.Color.CharcoalGrey,
                    onClick = toHide,
                    shapes = ListItemDefaults.last(),
                )
            }
            KagariSettingsGroup {
                KagariSettingsTopItem(
                    title = R.string.kagari_set_links,
                    subtitle = R.string.kagari_set_links_sub,
                    icon = FontAwesomeIcons.Solid.Sliders,
                    color = ThemeIconData.Color.SapphireBlue,
                    onClick = toLinks,
                    shapes = ListItemDefaults.first(),
                )
                KagariSettingsTopItem(
                    title = R.string.kagari_set_ai,
                    subtitle = R.string.kagari_set_ai_sub,
                    icon = FontAwesomeIcons.Solid.Language,
                    color = ThemeIconData.Color.RoyalPurple,
                    onClick = toAi,
                    shapes = ListItemDefaults.last(),
                )
            }
            KagariSettingsGroup {
                KagariSettingsTopItem(
                    title = R.string.kagari_set_data,
                    subtitle = R.string.kagari_set_data_sub,
                    icon = FontAwesomeIcons.Solid.Database,
                    color = ThemeIconData.Color.ForestGreen,
                    onClick = toData,
                    shapes = ListItemDefaults.first(),
                )
                KagariSettingsTopItem(
                    title = R.string.kagari_set_network,
                    subtitle = R.string.kagari_set_network_sub,
                    icon = FontAwesomeIcons.Solid.PuzzlePiece,
                    color = ThemeIconData.Color.DeepTeal,
                    onClick = toNetwork,
                    shapes = ListItemDefaults.item(),
                )
                KagariSettingsTopItem(
                    title = R.string.settings_about_title,
                    subtitle = R.string.kagari_set_about_sub,
                    icon = FontAwesomeIcons.Solid.CircleInfo,
                    color = ThemeIconData.Color.CharcoalGrey,
                    onClick = toAbout,
                    shapes = ListItemDefaults.last(),
                )
            }
            if (BuildConfig.DEBUG) {
                SegmentedListItem(
                    onClick = toColorSpace,
                    shapes = ListItemDefaults.single(),
                    content = { Text(text = "Color Space") },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KagariSettingsTopItem(
    title: Int,
    subtitle: Int,
    icon: ImageVector,
    color: ThemeIconData.Color,
    onClick: () -> Unit,
    shapes: ListItemShapes,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        content = { Text(text = stringResource(id = title)) },
        leadingContent = {
            ThemedIcon(
                imageVector = icon,
                contentDescription = null,
                color = color,
            )
        },
        supportingContent = { Text(text = stringResource(id = subtitle)) },
    )
}
