package dev.dimension.flare.ui.screen.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.common.AndroidMediaSaveLocationRepository
import dev.dimension.flare.common.MediaSaveLocationMode
import dev.dimension.flare.data.model.TimelineMediaLayout
import dev.dimension.flare.data.model.VideoAutoplay
import dev.dimension.flare.data.model.appearance.AppearanceKeys
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.status.StatusItem
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.theme.first
import dev.dimension.flare.ui.theme.item
import dev.dimension.flare.ui.theme.last
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import dev.dimension.flare.ui.theme.single
import kotlinx.collections.immutable.persistentMapOf
import moe.tlaster.precompose.molecule.producePresenter
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppearanceMediaScreen(onBack: () -> Unit) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val state by producePresenter { appearancePresenter() }
    val globalAppearance = LocalGlobalAppearance.current
    val timelineAppearance = LocalTimelineAppearance.current
    val mediaSaveLocationRepository = koinInject<AndroidMediaSaveLocationRepository>()
    val mediaSaveLocation by mediaSaveLocationRepository.state.collectAsState()
    var showMediaSaveLocationMenu by remember { mutableStateOf(false) }
    val mediaDirectoryLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree(),
            onResult = { uri ->
                uri?.let { mediaSaveLocationRepository.setCustomDirectory(it) }
            },
        )
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.kagari_set_media))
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            state.sampleStatus.onSuccess { sample ->
                SegmentedListItem(
                    onClick = {},
                    shapes = ListItemDefaults.single(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    StatusItem(
                        sample,
                        modifier =
                            Modifier
                                .background(MaterialTheme.colorScheme.surface),
                    )
                }
            }
            KagariSettingsGroup(title = R.string.kagari_set_media_list) {
                KagariSwitchItem(
                    title = R.string.kagari_set_media_show,
                    checked = timelineAppearance.showMedia,
                    onCheckedChange = { state.update(AppearanceKeys.ShowMedia, it) },
                    shapes = if (timelineAppearance.showMedia) ListItemDefaults.first() else ListItemDefaults.single(),
                )
                AnimatedVisibility(visible = timelineAppearance.showMedia) {
                    SingleChoiceSettingsItem(
                        headline = { Text(text = stringResource(id = R.string.kagari_set_media_many)) },
                        items =
                            persistentMapOf(
                                TimelineMediaLayout.Grid to stringResource(id = R.string.settings_appearance_media_layout_grid),
                                TimelineMediaLayout.Carousel to stringResource(id = R.string.settings_appearance_media_layout_carousel),
                            ),
                        selected = timelineAppearance.mediaLayout,
                        onSelected = { state.update(AppearanceKeys.MediaLayout, it) },
                        shapes = ListItemDefaults.item(),
                    )
                }
                AnimatedVisibility(visible = timelineAppearance.showMedia && timelineAppearance.mediaLayout == TimelineMediaLayout.Grid) {
                    KagariSwitchItem(
                        title = R.string.kagari_set_media_nine,
                        checked = timelineAppearance.limitMediaGridToNine,
                        onCheckedChange = { state.update(AppearanceKeys.LimitMediaGridToNine, it) },
                        shapes = ListItemDefaults.item(),
                    )
                }
                AnimatedVisibility(visible = timelineAppearance.showMedia) {
                    KagariSwitchItem(
                        title = R.string.kagari_set_media_uncropped,
                        checked = timelineAppearance.expandMediaSize,
                        onCheckedChange = { state.update(AppearanceKeys.ExpandMediaSize, it) },
                        shapes = ListItemDefaults.item(),
                    )
                }
                AnimatedVisibility(visible = timelineAppearance.showMedia && timelineAppearance.expandMediaSize) {
                    KagariSwitchItem(
                        title = R.string.kagari_set_media_tall,
                        checked = timelineAppearance.limitSingleMediaHeight,
                        onCheckedChange = { state.update(AppearanceKeys.LimitSingleMediaHeight, it) },
                        shapes = ListItemDefaults.item(),
                    )
                }
                AnimatedVisibility(visible = timelineAppearance.showMedia) {
                    SingleChoiceSettingsItem(
                        headline = { Text(text = stringResource(id = R.string.settings_appearance_video_autoplay)) },
                        items =
                            persistentMapOf(
                                VideoAutoplay.WIFI to stringResource(id = R.string.settings_appearance_video_autoplay_wifi),
                                VideoAutoplay.ALWAYS to stringResource(id = R.string.settings_appearance_video_autoplay_always),
                                VideoAutoplay.NEVER to stringResource(id = R.string.settings_appearance_video_autoplay_never),
                            ),
                        selected = timelineAppearance.videoAutoplay,
                        onSelected = { state.update(AppearanceKeys.VideoAutoplay, it) },
                        shapes = ListItemDefaults.last(),
                    )
                }
            }
            val mediaSaveLocationText =
                when (mediaSaveLocation.mode) {
                    MediaSaveLocationMode.DefaultDownloads -> {
                        stringResource(id = R.string.settings_media_save_location_downloads)
                    }

                    MediaSaveLocationMode.CustomDirectory -> {
                        mediaSaveLocation.displayName
                            ?: stringResource(id = R.string.settings_media_save_location_custom_folder)
                    }

                    MediaSaveLocationMode.AskEveryTime -> {
                        stringResource(id = R.string.settings_media_save_location_ask_every_time)
                    }
                }
            KagariSettingsGroup(title = R.string.kagari_set_media_open) {
                KagariSwitchItem(
                    title = R.string.kagari_set_media_with_post,
                    checked = globalAppearance.showPostInMediaViewer,
                    onCheckedChange = { state.update(AppearanceKeys.ShowPostInMediaViewer, it) },
                    shapes = ListItemDefaults.first(),
                )
                KagariSwitchItem(
                    title = R.string.kagari_set_media_pixiv,
                    checked = globalAppearance.kagariPixivOpenPostOnMediaClick,
                    onCheckedChange = { state.update(AppearanceKeys.KagariPixivOpenPostOnMediaClick, it) },
                    shapes = ListItemDefaults.item(),
                )
                SegmentedListItem(
                    onClick = {
                        showMediaSaveLocationMenu = true
                    },
                    shapes = ListItemDefaults.last(),
                    content = {
                        Text(text = stringResource(id = R.string.kagari_set_media_save))
                    },
                    trailingContent = {
                        Box {
                            TextButton(
                                onClick = {
                                    showMediaSaveLocationMenu = true
                                },
                            ) {
                                Text(text = mediaSaveLocationText)
                            }
                            FlareDropdownMenu(
                                expanded = showMediaSaveLocationMenu,
                                onDismissRequest = {
                                    showMediaSaveLocationMenu = false
                                },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(text = stringResource(id = R.string.settings_media_save_location_choose_folder))
                                    },
                                    onClick = {
                                        showMediaSaveLocationMenu = false
                                        mediaDirectoryLauncher.launch(null)
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(text = stringResource(id = R.string.settings_media_save_location_ask_every_time))
                                    },
                                    onClick = {
                                        showMediaSaveLocationMenu = false
                                        mediaSaveLocationRepository.setAskEveryTime()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(text = stringResource(id = R.string.settings_media_save_location_reset_downloads))
                                    },
                                    onClick = {
                                        showMediaSaveLocationMenu = false
                                        mediaSaveLocationRepository.setDefaultDownloads()
                                    },
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}
