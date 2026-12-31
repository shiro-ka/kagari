package dev.dimension.flare.ui.screen.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.dimension.flare.R
import dev.dimension.flare.common.KagariNotificationPolling
import dev.dimension.flare.common.KagariPush
import dev.dimension.flare.data.datastore.model.AppSettings
import dev.dimension.flare.data.datastore.model.TimelineAutoRefreshInterval
import dev.dimension.flare.data.model.BottomBarBehavior
import dev.dimension.flare.data.model.BottomBarStyle
import dev.dimension.flare.data.model.KagariDeckButton
import dev.dimension.flare.data.model.KagariReactionLayout
import dev.dimension.flare.data.model.KagariRemoteReactionMode
import dev.dimension.flare.data.model.KagariVerifiedBadge
import dev.dimension.flare.data.model.PostActionStyle
import dev.dimension.flare.data.model.TimelineDisplayMode
import dev.dimension.flare.data.model.appearance.AppearanceKeys
import dev.dimension.flare.data.model.resolveBehavior
import dev.dimension.flare.data.model.supportedBehaviors
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.status.StatusItem
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.model.takeSuccessOr
import dev.dimension.flare.ui.presenter.SettingsPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.first
import dev.dimension.flare.ui.theme.item
import dev.dimension.flare.ui.theme.last
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import dev.dimension.flare.ui.theme.single
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import moe.tlaster.precompose.molecule.producePresenter
import org.unifiedpush.android.connector.UnifiedPush

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariSettingsPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = { Text(text = title) },
                navigationIcon = { BackButton(onBack = onBack) },
                scrollBehavior = topAppBarScrollBehavior,
            )
        },
        modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
    ) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(it)
                    .padding(horizontal = screenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariSettingsGroup(
    title: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        if (title != null) {
            KagariSettingsHeading(stringResource(id = title))
        }
        content()
    }
}

@Composable
internal fun KagariSettingsHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariLinkItem(
    title: String,
    onClick: () -> Unit,
    shapes: ListItemShapes,
    supporting: String? = null,
    value: String? = null,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        content = { Text(text = title) },
        supportingContent = supporting?.let { { Text(text = it) } },
        trailingContent = value?.let { { Text(text = it) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariSwitchItem(
    title: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: ListItemShapes,
    supporting: String? = null,
) {
    SegmentedListItem(
        onClick = { onCheckedChange(!checked) },
        shapes = shapes,
        content = { Text(text = stringResource(id = title)) },
        supportingContent = supporting?.let { { Text(text = it) } },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KagariSampleStatus(state: AppearanceSettingsUpdater) {
    state.sampleStatus.onSuccess { sample ->
        SegmentedListItem(
            onClick = {},
            shapes = ListItemDefaults.single(),
            contentPadding = PaddingValues(0.dp),
        ) {
            StatusItem(
                sample,
                modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariHomeSettingsScreen(
    onBack: () -> Unit,
) {
    val state by producePresenter { appearancePresenter() }
    val settingsState by producePresenter("kagari_home_settings") {
        remember { SettingsPresenter() }.invoke()
    }
    val appSettings = settingsState.appSettings.takeSuccessOr(AppSettings(version = ""))
    val globalAppearance = LocalGlobalAppearance.current
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_set_home),
        onBack = onBack,
    ) {
        KagariSettingsGroup(title = R.string.kagari_set_home_refresh) {
            KagariSwitchItem(
                title = R.string.kagari_settings_timeline_newest_at_bottom,
                checked = appSettings.timelineNewestAtBottom,
                onCheckedChange = { value -> settingsState.updateAppSettings { copy(timelineNewestAtBottom = value) } },
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.kagari_set_remember_position,
                checked = appSettings.rememberHomeTimelinePosition,
                onCheckedChange = settingsState::updateRememberHomeTimelinePosition,
                shapes = ListItemDefaults.item(),
            )
            KagariSwitchItem(
                title = R.string.kagari_set_refresh_on_launch,
                checked = appSettings.refreshHomeTimelineOnLaunch,
                onCheckedChange = settingsState::updateRefreshHomeTimelineOnLaunch,
                shapes = ListItemDefaults.item(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_set_auto_refresh)) },
                items =
                    persistentMapOf(
                        TimelineAutoRefreshInterval.DISABLED to stringResource(id = R.string.settings_auto_refresh_disabled),
                        TimelineAutoRefreshInterval.REALTIME to stringResource(id = R.string.kagari_settings_auto_refresh_realtime),
                        TimelineAutoRefreshInterval.ONE_MINUTE to stringResource(id = R.string.settings_auto_refresh_one_minute),
                        TimelineAutoRefreshInterval.FIVE_MINUTES to stringResource(id = R.string.settings_auto_refresh_five_minutes),
                        TimelineAutoRefreshInterval.FIFTEEN_MINUTES to stringResource(id = R.string.settings_auto_refresh_fifteen_minutes),
                        TimelineAutoRefreshInterval.THIRTY_MINUTES to stringResource(id = R.string.settings_auto_refresh_thirty_minutes),
                        TimelineAutoRefreshInterval.ONE_HOUR to stringResource(id = R.string.settings_auto_refresh_one_hour),
                    ),
                selected = appSettings.homeTimelineAutoRefreshInterval,
                onSelected = settingsState::updateHomeTimelineAutoRefreshInterval,
                shapes = ListItemDefaults.last(),
            )
        }
        KagariSettingsGroup(title = R.string.kagari_set_home_tabs) {
            KagariSwitchItem(
                title = R.string.settings_appearance_deck_mode,
                supporting = stringResource(id = R.string.kagari_set_deck_mode_desc),
                checked = globalAppearance.deckMode,
                onCheckedChange = { state.update(AppearanceKeys.DeckMode, it) },
                shapes = ListItemDefaults.first(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_settings_deck_button)) },
                items =
                    persistentMapOf(
                        KagariDeckButton.Auto to stringResource(id = R.string.kagari_settings_deck_button_auto),
                        KagariDeckButton.Always to stringResource(id = R.string.kagari_settings_deck_button_always),
                        KagariDeckButton.Never to stringResource(id = R.string.kagari_settings_deck_button_never),
                    ),
                selected = globalAppearance.kagariDeckButton,
                onSelected = { state.update(AppearanceKeys.KagariDeckButton, it) },
                shapes = ListItemDefaults.last(),
            )
        }
        KagariSettingsGroup(title = R.string.kagari_set_bottom_bar) {
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_set_bar_style)) },
                items =
                    persistentMapOf(
                        BottomBarStyle.Classic to stringResource(id = R.string.settings_appearance_bottombar_style_classic),
                        BottomBarStyle.Floating to stringResource(id = R.string.settings_appearance_bottombar_style_floating),
                        BottomBarStyle.FloatingCompact to stringResource(id = R.string.kagari_settings_appearance_bottombar_style_floating_compact),
                    ),
                selected = globalAppearance.bottomBarStyle,
                onSelected = { state.update(AppearanceKeys.BottomBarStyle, it) },
                shapes = ListItemDefaults.first(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_set_bar_scroll)) },
                items =
                    persistentMapOf(
                        BottomBarBehavior.AlwaysShow to stringResource(id = R.string.settings_appearance_bottombar_behavior_fixed),
                        BottomBarBehavior.MinimizeOnScroll to
                            stringResource(id = R.string.settings_appearance_bottombar_behavior_minimize_on_scroll),
                        BottomBarBehavior.HideOnScroll to
                            stringResource(id = R.string.settings_appearance_bottombar_behavior_hide_on_scroll),
                    ).filterKeys { it in globalAppearance.bottomBarStyle.supportedBehaviors }
                        .toPersistentMap(),
                selected = globalAppearance.bottomBarStyle.resolveBehavior(globalAppearance.bottomBarBehavior),
                onSelected = { state.update(AppearanceKeys.BottomBarBehavior, it) },
                shapes = ListItemDefaults.item(),
            )
            KagariSwitchItem(
                title = R.string.kagari_set_bar_labels,
                checked = globalAppearance.showBottomBarLabels,
                onCheckedChange = { state.update(AppearanceKeys.ShowBottomBarLabels, it) },
                shapes = ListItemDefaults.last(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariPostSettingsScreen(
    onBack: () -> Unit,
) {
    val state by producePresenter { appearancePresenter() }
    val timelineAppearance = LocalTimelineAppearance.current
    val globalAppearance = LocalGlobalAppearance.current
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_settings_group_post),
        onBack = onBack,
    ) {
        KagariSettingsGroup {
            KagariSampleStatus(state)
        }
        KagariSettingsGroup(title = R.string.kagari_set_post_shape) {
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_set_display_mode)) },
                items =
                    persistentMapOf(
                        TimelineDisplayMode.Card to stringResource(id = R.string.settings_appearance_timeline_display_mode_card),
                        TimelineDisplayMode.Plain to stringResource(id = R.string.settings_appearance_timeline_display_mode_plain),
                        TimelineDisplayMode.Gallery to stringResource(id = R.string.settings_appearance_timeline_display_mode_gallery),
                    ),
                selected = timelineAppearance.timelineDisplayMode,
                onSelected = { state.update(AppearanceKeys.TimelineDisplayMode, it) },
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.kagari_set_full_width,
                checked = timelineAppearance.fullWidthPost,
                onCheckedChange = { state.update(AppearanceKeys.FullWidthPost, it) },
                shapes = ListItemDefaults.last(),
            )
        }
        KagariSettingsGroup(title = R.string.kagari_set_post_name) {
            KagariSwitchItem(
                title = R.string.kagari_set_absolute_time,
                supporting = stringResource(id = R.string.kagari_set_absolute_time_desc),
                checked = timelineAppearance.absoluteTimestamp,
                onCheckedChange = { state.update(AppearanceKeys.AbsoluteTimestamp, it) },
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.kagari_set_platform_logo,
                checked = timelineAppearance.showPlatformLogo,
                onCheckedChange = { state.update(AppearanceKeys.ShowPlatformLogo, it) },
                shapes = ListItemDefaults.item(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_settings_verified_badge)) },
                items =
                    persistentMapOf(
                        KagariVerifiedBadge.Off to stringResource(id = R.string.kagari_settings_verified_badge_off),
                        KagariVerifiedBadge.Simple to stringResource(id = R.string.kagari_settings_verified_badge_simple),
                        KagariVerifiedBadge.On to stringResource(id = R.string.kagari_settings_verified_badge_on),
                    ),
                selected = globalAppearance.kagariVerifiedBadge,
                onSelected = { state.update(AppearanceKeys.KagariVerifiedBadge, it) },
                shapes = ListItemDefaults.last(),
            )
        }
        KagariSettingsGroup(title = R.string.kagari_set_post_links) {
            KagariSwitchItem(
                title = R.string.kagari_set_link_card,
                checked = timelineAppearance.showLinkPreview,
                onCheckedChange = { state.update(AppearanceKeys.ShowLinkPreview, it) },
                shapes = ListItemDefaults.first(),
            )
            AnimatedVisibility(visible = timelineAppearance.showLinkPreview) {
                KagariSwitchItem(
                    title = R.string.kagari_set_link_card_small,
                    checked = timelineAppearance.compatLinkPreview,
                    onCheckedChange = { state.update(AppearanceKeys.CompatLinkPreview, it) },
                    shapes = ListItemDefaults.item(),
                )
            }
            KagariSwitchItem(
                title = R.string.kagari_set_hidden_replies,
                supporting = stringResource(id = R.string.kagari_set_hidden_replies_desc),
                checked = globalAppearance.kagariShowHiddenReplies,
                onCheckedChange = { state.update(AppearanceKeys.KagariShowHiddenReplies, it) },
                shapes = ListItemDefaults.last(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariButtonSettingsScreen(
    onBack: () -> Unit,
    toPostActionLayout: () -> Unit,
) {
    val state by producePresenter { appearancePresenter() }
    val timelineAppearance = LocalTimelineAppearance.current
    val globalAppearance = LocalGlobalAppearance.current
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_set_buttons),
        onBack = onBack,
    ) {
        KagariSettingsGroup(title = R.string.kagari_set_buttons_group) {
            AnimatedVisibility(visible = timelineAppearance.postActionStyle != PostActionStyle.Hidden) {
                KagariLinkItem(
                    title = stringResource(id = R.string.kagari_set_buttons_choose),
                    onClick = toPostActionLayout,
                    shapes = ListItemDefaults.first(),
                )
            }
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_set_buttons_position)) },
                items =
                    persistentMapOf(
                        PostActionStyle.Hidden to stringResource(id = R.string.settings_appearance_post_action_style_hidden),
                        PostActionStyle.LeftAligned to stringResource(id = R.string.settings_appearance_post_action_style_left_aligned),
                        PostActionStyle.RightAligned to stringResource(id = R.string.settings_appearance_post_action_style_right_aligned),
                        PostActionStyle.Stretch to stringResource(id = R.string.settings_appearance_post_action_style_stretch),
                    ),
                selected = timelineAppearance.postActionStyle,
                onSelected = { state.update(AppearanceKeys.PostActionStyle, it) },
                shapes =
                    if (timelineAppearance.postActionStyle != PostActionStyle.Hidden) {
                        ListItemDefaults.item()
                    } else {
                        ListItemDefaults.single()
                    },
            )
            AnimatedVisibility(visible = timelineAppearance.postActionStyle != PostActionStyle.Hidden) {
                KagariSwitchItem(
                    title = R.string.kagari_set_buttons_counts,
                    checked = timelineAppearance.showNumbers,
                    onCheckedChange = { state.update(AppearanceKeys.ShowNumbers, it) },
                    shapes = ListItemDefaults.item(),
                )
            }
            AnimatedVisibility(visible = timelineAppearance.postActionStyle != PostActionStyle.Hidden) {
                KagariSwitchItem(
                    title = R.string.settings_post_action_fixed_width,
                    checked = timelineAppearance.postActionFixedWidth,
                    onCheckedChange = { state.update(AppearanceKeys.PostActionFixedWidth, it) },
                    shapes = ListItemDefaults.last(),
                )
            }
        }
        KagariSettingsGroup(title = R.string.kagari_set_reactions_group) {
            KagariSwitchItem(
                title = R.string.kagari_set_reactions_show,
                checked = timelineAppearance.showEmojiReactions,
                onCheckedChange = { state.update(AppearanceKeys.ShowEmojiReactions, it) },
                shapes = ListItemDefaults.first(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_set_reactions_amount)) },
                items =
                    persistentMapOf(
                        KagariReactionLayout.FirstSixteen to stringResource(id = R.string.kagari_settings_reaction_layout_first_sixteen),
                        KagariReactionLayout.TwoLines to stringResource(id = R.string.kagari_settings_reaction_layout_two_lines),
                        KagariReactionLayout.OneLineScroll to stringResource(id = R.string.kagari_settings_reaction_layout_one_line_scroll),
                    ),
                selected = globalAppearance.kagariReactionLayout,
                onSelected = { state.update(AppearanceKeys.KagariReactionLayout, it) },
                shapes = ListItemDefaults.item(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_set_reactions_remote)) },
                supporting = { Text(text = "Misskey") },
                items =
                    persistentMapOf(
                        KagariRemoteReactionMode.AsIs to stringResource(id = R.string.kagari_settings_remote_reactions_as_is),
                        KagariRemoteReactionMode.MergeIntoHeart to stringResource(id = R.string.kagari_settings_remote_reactions_merge_into_heart),
                        KagariRemoteReactionMode.Hidden to stringResource(id = R.string.kagari_settings_remote_reactions_hidden),
                    ),
                selected = globalAppearance.kagariRemoteReactionMode,
                onSelected = { state.update(AppearanceKeys.KagariRemoteReactionMode, it) },
                shapes = ListItemDefaults.item(),
            )
            KagariSwitchItem(
                title = R.string.kagari_set_reactions_available,
                supporting = "Misskey",
                checked = globalAppearance.kagariAvailableReactionsFirst,
                onCheckedChange = { state.update(AppearanceKeys.KagariAvailableReactionsFirst, it) },
                shapes = ListItemDefaults.last(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariLinkSettingsScreen(
    onBack: () -> Unit,
    toLinkOpenDefaults: () -> Unit,
) {
    val state by producePresenter { appearancePresenter() }
    val globalAppearance = LocalGlobalAppearance.current
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_set_links),
        onBack = onBack,
    ) {
        KagariSettingsGroup(title = R.string.kagari_set_links_post) {
            KagariSwitchItem(
                title = R.string.kagari_settings_compose_full_screen,
                checked = globalAppearance.kagariComposeFullScreen,
                onCheckedChange = { state.update(AppearanceKeys.KagariComposeFullScreen, it) },
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.kagari_set_links_shorten,
                supporting = "Bluesky",
                checked = globalAppearance.kagariShortenLinks,
                onCheckedChange = { state.update(AppearanceKeys.KagariShortenLinks, it) },
                shapes = ListItemDefaults.last(),
            )
        }
        KagariSettingsGroup(title = R.string.kagari_set_links_open) {
            KagariSwitchItem(
                title = R.string.kagari_set_links_in_app,
                checked = globalAppearance.inAppBrowser,
                onCheckedChange = { state.update(AppearanceKeys.InAppBrowser, it) },
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.kagari_set_links_mismatch,
                checked = globalAppearance.kagariWarnMismatchedLinks,
                onCheckedChange = { state.update(AppearanceKeys.KagariWarnMismatchedLinks, it) },
                shapes = ListItemDefaults.item(),
            )
            KagariLinkItem(
                title = stringResource(id = R.string.kagari_set_links_by_site),
                onClick = toLinkOpenDefaults,
                shapes = ListItemDefaults.last(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariNotificationSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var polling by remember { mutableStateOf(KagariNotificationPolling.enabled(context)) }
    var push by remember { mutableStateOf(KagariPush.enabled(context)) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    var canPost by remember { mutableStateOf(KagariNotificationPolling.canPost(context)) }
    var denied by remember { mutableStateOf(false) }
    val pushFailed by KagariPush.failed.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canPost = KagariNotificationPolling.canPost(context)
        KagariPush.refreshFailed(context)
    }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            canPost = granted
            denied = !granted
            if (granted) {
                pending?.invoke()
            }
            pending = null
        }
    val withPermission: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !KagariNotificationPolling.canPost(context)
        ) {
            pending = action
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_settings_group_notification),
        onBack = onBack,
    ) {
        KagariSettingsGroup {
            KagariSwitchItem(
                title = R.string.kagari_settings_notification_polling,
                checked = polling,
                onCheckedChange = { checked ->
                    if (checked) {
                        withPermission {
                            KagariNotificationPolling.setEnabled(context, true)
                            polling = true
                        }
                    } else {
                        KagariNotificationPolling.setEnabled(context, false)
                        polling = false
                    }
                },
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.kagari_settings_notification_push,
                supporting = stringResource(id = R.string.kagari_set_notification_push_desc),
                checked = push,
                onCheckedChange = { checked ->
                    if (checked) {
                        withPermission {
                            activity?.let { host ->
                                UnifiedPush.tryUseCurrentOrDefaultDistributor(host) { found ->
                                    if (found) {
                                        KagariPush.setEnabled(context, true)
                                        push = true
                                    } else {
                                        Toast
                                            .makeText(
                                                context,
                                                R.string.kagari_settings_notification_push_none,
                                                Toast.LENGTH_LONG,
                                            ).show()
                                    }
                                }
                            }
                        }
                    } else {
                        KagariPush.setEnabled(context, false)
                        push = false
                    }
                },
                shapes = ListItemDefaults.last(),
            )
        }
        if (!canPost && (denied || polling || push)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = stringResource(R.string.kagari_settings_notification_denied),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    },
                ) {
                    Text(text = stringResource(R.string.kagari_settings_notification_open_settings))
                }
            }
        }
        if (push && pushFailed) {
            Text(
                text = stringResource(R.string.kagari_settings_notification_push_failed),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}
