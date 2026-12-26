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
import dev.dimension.flare.ui.model.isSuccess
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
private fun KagariSettingsPage(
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
private fun KagariSettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KagariSwitchItem(
    title: Int,
    description: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: ListItemShapes,
) {
    SegmentedListItem(
        onClick = { onCheckedChange(!checked) },
        shapes = shapes,
        content = { Text(text = stringResource(id = title)) },
        supportingContent = { Text(text = stringResource(id = description)) },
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
            shapes = ListItemDefaults.first(),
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
internal fun KagariFrameSettingsScreen(onBack: () -> Unit) {
    val state by producePresenter { appearancePresenter() }
    val globalAppearance = LocalGlobalAppearance.current
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_settings_group_frame),
        onBack = onBack,
    ) {
        KagariSettingsGroup {
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.settings_appearance_bottombar_style)) },
                supporting = { Text(text = stringResource(id = R.string.settings_appearance_bottombar_style_description)) },
                items =
                    persistentMapOf(
                        BottomBarStyle.Classic to stringResource(id = R.string.settings_appearance_bottombar_style_classic),
                        BottomBarStyle.Floating to stringResource(id = R.string.settings_appearance_bottombar_style_floating),
                        BottomBarStyle.FloatingCompact to
                            stringResource(id = R.string.kagari_settings_appearance_bottombar_style_floating_compact),
                    ),
                selected = globalAppearance.bottomBarStyle,
                onSelected = { state.update(AppearanceKeys.BottomBarStyle, it) },
                shapes = ListItemDefaults.first(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.settings_appearance_bottombar_behavior)) },
                supporting = { Text(text = stringResource(id = R.string.settings_appearance_bottombar_behavior_description)) },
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
                title = R.string.settings_appearance_show_bottom_bar_labels,
                description = R.string.settings_appearance_show_bottom_bar_labels_description,
                checked = globalAppearance.showBottomBarLabels,
                onCheckedChange = { state.update(AppearanceKeys.ShowBottomBarLabels, it) },
                shapes = ListItemDefaults.item(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_settings_deck_button)) },
                supporting = { Text(text = stringResource(id = R.string.kagari_settings_deck_button_description)) },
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
        KagariSettingsGroup {
            KagariSwitchItem(
                title = R.string.settings_appearance_deck_mode,
                description = R.string.settings_appearance_deck_mode_description,
                checked = globalAppearance.deckMode,
                onCheckedChange = { state.update(AppearanceKeys.DeckMode, it) },
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.kagari_settings_compose_full_screen,
                description = R.string.kagari_settings_compose_full_screen_description,
                checked = globalAppearance.kagariComposeFullScreen,
                onCheckedChange = { state.update(AppearanceKeys.KagariComposeFullScreen, it) },
                shapes = ListItemDefaults.last(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariTimelineSettingsScreen(onBack: () -> Unit) {
    val state by producePresenter { appearancePresenter() }
    val settingsState by producePresenter("kagari_timeline_settings") {
        remember { SettingsPresenter() }.invoke()
    }
    val appSettings = settingsState.appSettings.takeSuccessOr(AppSettings(version = ""))
    val timelineAppearance = LocalTimelineAppearance.current
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_settings_group_timeline),
        onBack = onBack,
    ) {
        KagariSettingsGroup {
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.settings_appearance_timeline_display_mode)) },
                supporting = { Text(text = stringResource(id = R.string.settings_appearance_timeline_display_mode_description)) },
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
                title = R.string.settings_appearance_full_width_post,
                description = R.string.settings_appearance_full_width_post_description,
                checked = timelineAppearance.fullWidthPost,
                onCheckedChange = { state.update(AppearanceKeys.FullWidthPost, it) },
                shapes = ListItemDefaults.item(),
            )
            KagariSwitchItem(
                title = R.string.kagari_settings_timeline_newest_at_bottom,
                description = R.string.kagari_settings_timeline_newest_at_bottom_description,
                checked = appSettings.timelineNewestAtBottom,
                onCheckedChange = { value -> settingsState.updateAppSettings { copy(timelineNewestAtBottom = value) } },
                shapes = ListItemDefaults.last(),
            )
        }
        KagariSettingsGroup {
            KagariSwitchItem(
                title = R.string.settings_refresh_home_timeline_on_launch,
                description = R.string.settings_refresh_home_timeline_on_launch_description,
                checked = appSettings.refreshHomeTimelineOnLaunch,
                onCheckedChange = settingsState::updateRefreshHomeTimelineOnLaunch,
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.settings_remember_home_timeline_position,
                description = R.string.settings_remember_home_timeline_position_description,
                checked = appSettings.rememberHomeTimelinePosition,
                onCheckedChange = settingsState::updateRememberHomeTimelinePosition,
                shapes = ListItemDefaults.item(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.settings_home_timeline_auto_refresh_interval)) },
                supporting = { Text(text = stringResource(id = R.string.settings_home_timeline_auto_refresh_interval_description)) },
                items =
                    persistentMapOf(
                        TimelineAutoRefreshInterval.DISABLED to stringResource(id = R.string.settings_auto_refresh_disabled),
                        TimelineAutoRefreshInterval.REALTIME to stringResource(id = R.string.kagari_settings_auto_refresh_realtime),
                        TimelineAutoRefreshInterval.ONE_MINUTE to stringResource(id = R.string.settings_auto_refresh_one_minute),
                        TimelineAutoRefreshInterval.FIVE_MINUTES to stringResource(id = R.string.settings_auto_refresh_five_minutes),
                        TimelineAutoRefreshInterval.FIFTEEN_MINUTES to
                            stringResource(id = R.string.settings_auto_refresh_fifteen_minutes),
                        TimelineAutoRefreshInterval.THIRTY_MINUTES to
                            stringResource(id = R.string.settings_auto_refresh_thirty_minutes),
                        TimelineAutoRefreshInterval.ONE_HOUR to stringResource(id = R.string.settings_auto_refresh_one_hour),
                    ),
                selected = appSettings.homeTimelineAutoRefreshInterval,
                onSelected = settingsState::updateHomeTimelineAutoRefreshInterval,
                shapes = ListItemDefaults.last(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariPostSettingsScreen(
    onBack: () -> Unit,
    toPostActionLayout: () -> Unit,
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
            KagariSwitchItem(
                title = R.string.settings_appearance_absolute_timestamp,
                description = R.string.settings_appearance_absolute_timestamp_description,
                checked = timelineAppearance.absoluteTimestamp,
                onCheckedChange = { state.update(AppearanceKeys.AbsoluteTimestamp, it) },
                shapes = if (state.sampleStatus.isSuccess) ListItemDefaults.item() else ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.settings_appearance_show_platform_logo,
                description = R.string.settings_appearance_show_platform_logo_description,
                checked = timelineAppearance.showPlatformLogo,
                onCheckedChange = { state.update(AppearanceKeys.ShowPlatformLogo, it) },
                shapes = ListItemDefaults.item(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_settings_verified_badge)) },
                supporting = { Text(text = stringResource(id = R.string.kagari_settings_verified_badge_description)) },
                items =
                    persistentMapOf(
                        KagariVerifiedBadge.Off to stringResource(id = R.string.kagari_settings_verified_badge_off),
                        KagariVerifiedBadge.Simple to stringResource(id = R.string.kagari_settings_verified_badge_simple),
                        KagariVerifiedBadge.On to stringResource(id = R.string.kagari_settings_verified_badge_on),
                    ),
                selected = globalAppearance.kagariVerifiedBadge,
                onSelected = { state.update(AppearanceKeys.KagariVerifiedBadge, it) },
                shapes = ListItemDefaults.item(),
            )
            KagariSwitchItem(
                title = R.string.kagari_settings_show_hidden_replies,
                description = R.string.kagari_settings_show_hidden_replies_description,
                checked = globalAppearance.kagariShowHiddenReplies,
                onCheckedChange = { state.update(AppearanceKeys.KagariShowHiddenReplies, it) },
                shapes = ListItemDefaults.last(),
            )
        }
        KagariSettingsGroup {
            KagariSwitchItem(
                title = R.string.kagari_settings_shorten_links,
                description = R.string.kagari_settings_shorten_links_description,
                checked = globalAppearance.kagariShortenLinks,
                onCheckedChange = { state.update(AppearanceKeys.KagariShortenLinks, it) },
                shapes = ListItemDefaults.first(),
            )
            KagariSwitchItem(
                title = R.string.kagari_settings_warn_mismatched_links,
                description = R.string.kagari_settings_warn_mismatched_links_description,
                checked = globalAppearance.kagariWarnMismatchedLinks,
                onCheckedChange = { state.update(AppearanceKeys.KagariWarnMismatchedLinks, it) },
                shapes = ListItemDefaults.item(),
            )
            KagariSwitchItem(
                title = R.string.settings_appearance_show_link_previews,
                description = R.string.settings_appearance_show_link_previews_description,
                checked = timelineAppearance.showLinkPreview,
                onCheckedChange = { state.update(AppearanceKeys.ShowLinkPreview, it) },
                shapes = if (timelineAppearance.showLinkPreview) ListItemDefaults.item() else ListItemDefaults.last(),
            )
            AnimatedVisibility(visible = timelineAppearance.showLinkPreview) {
                KagariSwitchItem(
                    title = R.string.settings_appearance_compat_link_previews,
                    description = R.string.settings_appearance_compat_link_previews_description,
                    checked = timelineAppearance.compatLinkPreview,
                    onCheckedChange = { state.update(AppearanceKeys.CompatLinkPreview, it) },
                    shapes = ListItemDefaults.last(),
                )
            }
        }
        KagariSettingsGroup {
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.settings_appearance_post_action_style)) },
                supporting = { Text(text = stringResource(id = R.string.settings_appearance_post_action_style_description)) },
                items =
                    persistentMapOf(
                        PostActionStyle.Hidden to stringResource(id = R.string.settings_appearance_post_action_style_hidden),
                        PostActionStyle.LeftAligned to
                            stringResource(id = R.string.settings_appearance_post_action_style_left_aligned),
                        PostActionStyle.RightAligned to
                            stringResource(id = R.string.settings_appearance_post_action_style_right_aligned),
                        PostActionStyle.Stretch to stringResource(id = R.string.settings_appearance_post_action_style_stretch),
                    ),
                selected = timelineAppearance.postActionStyle,
                onSelected = { state.update(AppearanceKeys.PostActionStyle, it) },
                shapes =
                    if (timelineAppearance.postActionStyle != PostActionStyle.Hidden) {
                        ListItemDefaults.first()
                    } else {
                        ListItemDefaults.single()
                    },
            )
            AnimatedVisibility(timelineAppearance.postActionStyle != PostActionStyle.Hidden) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                ) {
                    KagariSwitchItem(
                        title = R.string.settings_appearance_show_numbers,
                        description = R.string.settings_appearance_show_numbers_description,
                        checked = timelineAppearance.showNumbers,
                        onCheckedChange = { state.update(AppearanceKeys.ShowNumbers, it) },
                        shapes = ListItemDefaults.item(),
                    )
                    KagariSwitchItem(
                        title = R.string.settings_post_action_fixed_width,
                        description = R.string.settings_post_action_fixed_width_description,
                        checked = timelineAppearance.postActionFixedWidth,
                        onCheckedChange = { state.update(AppearanceKeys.PostActionFixedWidth, it) },
                        shapes = ListItemDefaults.item(),
                    )
                    SegmentedListItem(
                        onClick = toPostActionLayout,
                        shapes = ListItemDefaults.last(),
                        content = { Text(text = stringResource(id = R.string.settings_appearance_post_action_layout)) },
                        supportingContent = {
                            Text(text = stringResource(id = R.string.settings_appearance_post_action_layout_description))
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun KagariReactionSettingsScreen(onBack: () -> Unit) {
    val state by producePresenter { appearancePresenter() }
    val timelineAppearance = LocalTimelineAppearance.current
    val globalAppearance = LocalGlobalAppearance.current
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_settings_group_reactions),
        onBack = onBack,
    ) {
        KagariSettingsGroup {
            KagariSwitchItem(
                title = R.string.settings_appearance_show_reactions,
                description = R.string.settings_appearance_show_reactions_description,
                checked = timelineAppearance.showEmojiReactions,
                onCheckedChange = { state.update(AppearanceKeys.ShowEmojiReactions, it) },
                shapes = ListItemDefaults.first(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_settings_remote_reactions)) },
                supporting = { Text(text = stringResource(id = R.string.kagari_settings_remote_reactions_description)) },
                items =
                    persistentMapOf(
                        KagariRemoteReactionMode.AsIs to stringResource(id = R.string.kagari_settings_remote_reactions_as_is),
                        KagariRemoteReactionMode.MergeIntoHeart to
                            stringResource(id = R.string.kagari_settings_remote_reactions_merge_into_heart),
                        KagariRemoteReactionMode.Hidden to stringResource(id = R.string.kagari_settings_remote_reactions_hidden),
                    ),
                selected = globalAppearance.kagariRemoteReactionMode,
                onSelected = { state.update(AppearanceKeys.KagariRemoteReactionMode, it) },
                shapes = ListItemDefaults.item(),
            )
            SingleChoiceSettingsItem(
                headline = { Text(text = stringResource(id = R.string.kagari_settings_reaction_layout)) },
                supporting = { Text(text = stringResource(id = R.string.kagari_settings_reaction_layout_description)) },
                items =
                    persistentMapOf(
                        KagariReactionLayout.FirstSixteen to
                            stringResource(id = R.string.kagari_settings_reaction_layout_first_sixteen),
                        KagariReactionLayout.TwoLines to stringResource(id = R.string.kagari_settings_reaction_layout_two_lines),
                        KagariReactionLayout.OneLineScroll to
                            stringResource(id = R.string.kagari_settings_reaction_layout_one_line_scroll),
                    ),
                selected = globalAppearance.kagariReactionLayout,
                onSelected = { state.update(AppearanceKeys.KagariReactionLayout, it) },
                shapes = ListItemDefaults.item(),
            )
            KagariSwitchItem(
                title = R.string.kagari_settings_available_reactions_first,
                description = R.string.kagari_settings_available_reactions_first_description,
                checked = globalAppearance.kagariAvailableReactionsFirst,
                onCheckedChange = { state.update(AppearanceKeys.KagariAvailableReactionsFirst, it) },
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
                description = R.string.kagari_settings_notification_polling_description,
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
                description = R.string.kagari_settings_notification_push_description,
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
