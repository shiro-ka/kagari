package dev.dimension.flare.ui.screen.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Minus
import compose.icons.fontawesomeicons.solid.Plus
import dev.dimension.flare.BuildConfig
import dev.dimension.flare.R
import dev.dimension.flare.data.model.AvatarShape
import dev.dimension.flare.data.model.Theme
import dev.dimension.flare.data.model.appearance.AppearanceKeys
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.theme.first
import dev.dimension.flare.ui.theme.item
import dev.dimension.flare.ui.theme.last
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.collections.immutable.persistentMapOf
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppearanceThemeScreen(
    onBack: () -> Unit,
    toColorPicker: () -> Unit,
) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val state by producePresenter { appearancePresenter() }
    val hapticFeedback = LocalHapticFeedback.current
    val globalAppearance = LocalGlobalAppearance.current
    val timelineAppearance = LocalTimelineAppearance.current
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.kagari_set_look))
                },
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
                scrollBehavior = topAppBarScrollBehavior,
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
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.settings_appearance_theme)) },
                items =
                    persistentMapOf(
                        Theme.LIGHT to stringResource(id = R.string.settings_appearance_theme_light),
                        Theme.SYSTEM to stringResource(id = R.string.settings_appearance_theme_auto),
                        Theme.DARK to stringResource(id = R.string.settings_appearance_theme_dark),
                    ),
                selected = globalAppearance.theme,
                onSelected = {
                    state.update(AppearanceKeys.Theme, it)
                },
                shapes = ListItemDefaults.first(),
            )
            SegmentedListItem(
                onClick = {
                    state.update(AppearanceKeys.PureColorMode, !globalAppearance.pureColorMode)
                },
                shapes = ListItemDefaults.item(),
                content = {
                    Text(text = stringResource(id = R.string.kagari_set_high_contrast))
                },
                trailingContent = {
                    Switch(
                        checked = globalAppearance.pureColorMode,
                        onCheckedChange = {
                            state.update(AppearanceKeys.PureColorMode, it)
                        },
                    )
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SegmentedListItem(
                    onClick = {
                        state.update(AppearanceKeys.DynamicTheme, !globalAppearance.dynamicTheme)
                    },
                    shapes = ListItemDefaults.item(),
                    content = {
                        Text(text = stringResource(id = R.string.kagari_set_wallpaper_color))
                    },
                    trailingContent = {
                        Switch(
                            checked = globalAppearance.dynamicTheme,
                            onCheckedChange = {
                                state.update(AppearanceKeys.DynamicTheme, it)
                            },
                        )
                    },
                )
            }
            AnimatedVisibility(visible = !globalAppearance.dynamicTheme || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                SegmentedListItem(
                    onClick = {
                        toColorPicker.invoke()
                    },
                    shapes = ListItemDefaults.item(),
                    content = {
                        Text(text = stringResource(id = R.string.settings_appearance_theme_color))
                    },
                    trailingContent = {
                        Box(
                            modifier =
                                Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape,
                                    ).size(36.dp),
                        )
                    },
                )
            }
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.settings_appearance_avatar_shape)) },
                items =
                    persistentMapOf(
                        AvatarShape.CIRCLE to stringResource(id = R.string.settings_appearance_avatar_shape_round),
                        AvatarShape.SQUARE to stringResource(id = R.string.settings_appearance_avatar_shape_square),
                    ),
                selected = timelineAppearance.avatarShape,
                onSelected = {
                    state.update(AppearanceKeys.AvatarShape, it)
                },
                shapes = ListItemDefaults.item(),
            )

            val fontSizeState =
                rememberSliderState(
                    value = globalAppearance.fontSizeDiff,
                    steps = 7,
                    trackRange = -4f..4f,
                )
            SegmentedListItem(
                onClick = {},
                shapes =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ListItemDefaults.item()
                    } else {
                        ListItemDefaults.last()
                    },
                content = {
                    Column {
                        Text(
                            text = stringResource(id = R.string.kagari_set_font_size),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                supportingContent = {
                    Column {
                        Row {
                            IconButton(
                                onClick = {
                                    if (fontSizeState.value > -4f) {
                                        fontSizeState.value -= 1f
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        state.updateFontScale(fontSizeState.value)
                                    }
                                },
                                enabled = fontSizeState.value > -4f,
                            ) {
                                FAIcon(
                                    FontAwesomeIcons.Solid.Minus,
                                    contentDescription = stringResource(R.string.settings_appearance_font_size_diff_decrease),
                                )
                            }
                            Slider(
                                state = fontSizeState,
                                onValueChange = {
                                    fontSizeState.value = it
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                },
                                onValueChangeFinished = {
                                    state.updateFontScale(fontSizeState.value)
                                },
                                modifier =
                                    Modifier
                                        .weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    if (fontSizeState.value < 4f) {
                                        fontSizeState.value += 1f
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        state.updateFontScale(fontSizeState.value)
                                    }
                                },
                                enabled = fontSizeState.value < 4f,
                            ) {
                                FAIcon(
                                    FontAwesomeIcons.Solid.Plus,
                                    contentDescription = stringResource(R.string.settings_appearance_font_size_diff_increase),
                                )
                            }
                        }
                    }
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val context = LocalContext.current
                val configuration = LocalConfiguration.current
                KagariLinkItem(
                    title = stringResource(id = R.string.settings_language_title),
                    value = configuration.locales[0].let { it.getDisplayLanguage(it) },
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                                    data = "package:${BuildConfig.APPLICATION_ID}".toUri()
                                },
                            )
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    },
                    shapes = ListItemDefaults.last(),
                )
            }
        }
    }
}
