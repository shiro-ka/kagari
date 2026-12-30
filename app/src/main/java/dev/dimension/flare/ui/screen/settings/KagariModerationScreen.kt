package dev.dimension.flare.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Plus
import compose.icons.fontawesomeicons.solid.Shield
import compose.icons.fontawesomeicons.solid.UserSlash
import compose.icons.fontawesomeicons.solid.VolumeXmark
import dev.dimension.flare.R
import dev.dimension.flare.data.datasource.bluesky.KagariContentLabel
import dev.dimension.flare.data.datasource.bluesky.KagariLabelVisibility
import dev.dimension.flare.data.datasource.microblog.KAGARI_BLUESKY_MODERATION_DID
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.AvatarComponentDefaults
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.toUiImage
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.profile.KagariContentFiltersPresenter
import dev.dimension.flare.ui.presenter.profile.KagariModListsPresenter
import dev.dimension.flare.ui.route.KagariModListRoute
import dev.dimension.flare.ui.route.KagariModerationSectionKind
import dev.dimension.flare.ui.route.toUri
import dev.dimension.flare.ui.screen.KagariLoadingBox
import dev.dimension.flare.ui.screen.KagariMessageBox
import dev.dimension.flare.ui.screen.kagariToast
import dev.dimension.flare.ui.screen.profile.KagariStarterPackEditDialog
import moe.tlaster.precompose.molecule.producePresenter

private val KagariModerationSectionKind.titleRes: Int
    get() =
        when (this) {
            KagariModerationSectionKind.Labels -> R.string.kagari_set_hide_labels
            KagariModerationSectionKind.Mutes -> R.string.kagari_moderation_section_mute
            KagariModerationSectionKind.Lists -> R.string.kagari_moderation_section_mod_lists
            KagariModerationSectionKind.Labelers -> R.string.kagari_moderation_section_labelers
        }

private val KagariContentLabel.titleRes: Int
    get() =
        when (this) {
            KagariContentLabel.Porn -> R.string.kagari_moderation_label_porn
            KagariContentLabel.Sexual -> R.string.kagari_moderation_label_sexual
            KagariContentLabel.GraphicMedia -> R.string.kagari_moderation_label_graphic_media
            KagariContentLabel.Nudity -> R.string.kagari_moderation_label_nudity
        }

private val KagariContentLabel.descriptionRes: Int
    get() =
        when (this) {
            KagariContentLabel.Porn -> R.string.kagari_moderation_label_porn_desc
            KagariContentLabel.Sexual -> R.string.kagari_moderation_label_sexual_desc
            KagariContentLabel.GraphicMedia -> R.string.kagari_moderation_label_graphic_media_desc
            KagariContentLabel.Nudity -> R.string.kagari_moderation_label_nudity_desc
        }

internal val KagariLabelVisibility.labelRes: Int
    get() =
        when (this) {
            KagariLabelVisibility.Show -> R.string.kagari_moderation_show
            KagariLabelVisibility.Warn -> R.string.kagari_moderation_warn
            KagariLabelVisibility.Hide -> R.string.kagari_moderation_hide
        }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KagariModerationScreen(
    accountKey: MicroBlogKey,
    onBack: () -> Unit,
    toModerationList: (KagariModerationListKind) -> Unit,
    toMuteWords: () -> Unit,
    toLabeler: (String) -> Unit,
    section: KagariModerationSectionKind,
) {
    val context = LocalContext.current
    val state by producePresenter(key = "KagariModeration_$accountKey") {
        remember(accountKey) { KagariContentFiltersPresenter(accountKey) }.invoke()
    }
    val modLists by producePresenter(key = "KagariModLists_$accountKey") {
        remember(accountKey) { KagariModListsPresenter(accountKey) }.invoke()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { modLists.refresh() }
    var creating by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val failed = stringResource(R.string.kagari_moderation_failed)
    val loadFailed = stringResource(R.string.kagari_load_failed)
    val onResult: (Boolean) -> Unit = { ok -> if (!ok) kagariToast(context, failed) }

    if (creating) {
        KagariStarterPackEditDialog(
            title = stringResource(R.string.kagari_mod_list_create),
            confirmText = stringResource(R.string.kagari_mod_list_create_confirm),
            saving = modLists.saving,
            onConfirm = { name, description ->
                modLists.create(name, description) { uri ->
                    if (uri == null) {
                        kagariToast(context, failed)
                    } else {
                        creating = false
                        uriHandler.openUri(KagariModListRoute(accountKey = accountKey, uri = uri).toUri())
                    }
                }
            },
            onDismissRequest = { creating = false },
        )
    }

    FlareScaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(section.titleRes)) },
                navigationIcon = { BackButton(onBack = onBack) },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (section == KagariModerationSectionKind.Mutes) {
                item {
                    ListItem(
                        leadingContent = { FAIcon(imageVector = FontAwesomeIcons.Solid.VolumeXmark, contentDescription = null) },
                        modifier = Modifier.clickable(onClick = toMuteWords),
                    ) {
                        Text(text = stringResource(R.string.kagari_mute_words_title))
                    }
                }
                item {
                    ListItem(
                        leadingContent = { FAIcon(imageVector = FontAwesomeIcons.Solid.VolumeXmark, contentDescription = null) },
                        modifier = Modifier.clickable { toModerationList(KagariModerationListKind.Muted) },
                    ) {
                        Text(text = stringResource(R.string.kagari_moderation_muted_title))
                    }
                }
                item {
                    ListItem(
                        leadingContent = { FAIcon(imageVector = FontAwesomeIcons.Solid.UserSlash, contentDescription = null) },
                        modifier = Modifier.clickable { toModerationList(KagariModerationListKind.Blocked) },
                    ) {
                        Text(text = stringResource(R.string.kagari_moderation_blocked_title))
                    }
                }
            }
            if (section == KagariModerationSectionKind.Lists) {
                item {
                    ListItem(
                        leadingContent = { FAIcon(imageVector = FontAwesomeIcons.Solid.Plus, contentDescription = null) },
                        modifier = Modifier.clickable { creating = true },
                    ) {
                        Text(text = stringResource(R.string.kagari_mod_list_create))
                    }
                }
                when (val lists = modLists.lists) {
                    is UiState.Loading -> item { KagariLoadingBox(padding = PaddingValues(16.dp)) }
                    is UiState.Error ->
                        item {
                            KagariMessageBox(message = loadFailed, padding = PaddingValues(16.dp), onRetry = { modLists.refresh() })
                        }
                    is UiState.Success ->
                        if (lists.data.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.kagari_moderation_mod_lists_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        } else {
                            items(lists.data, key = { "modlist_${it.uri}" }) { list ->
                                val status =
                                    listOfNotNull(
                                        "@${list.creatorHandle}",
                                        stringResource(R.string.kagari_mod_list_mine).takeIf { list.mine },
                                        stringResource(R.string.kagari_mod_list_muted).takeIf { list.muted },
                                        stringResource(R.string.kagari_mod_list_blocked).takeIf { list.blocked },
                                    ).joinToString(stringResource(R.string.kagari_separator))
                                ListItem(
                                    leadingContent = { AvatarComponent(data = list.avatar.toUiImage()) },
                                    supportingContent = { Text(text = status) },
                                    modifier =
                                        Modifier.clickable {
                                            uriHandler.openUri(KagariModListRoute(accountKey = accountKey, uri = list.uri).toUri())
                                        },
                                ) {
                                    Text(text = list.name)
                                }
                            }
                        }
                }
            }
            if (section == KagariModerationSectionKind.Labelers) {
                item {
                    Text(
                        text = stringResource(R.string.kagari_moderation_labelers_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                val subscribedLabelers =
                    (state.filters as? UiState.Success)?.data?.let { value ->
                        val order = listOf(KAGARI_BLUESKY_MODERATION_DID) + value.subscribedLabelers
                        order.mapNotNull { state.labelers[it] }
                    }.orEmpty()
                items(subscribedLabelers, key = { "labeler_${it.did}" }) { labeler ->
                    ListItem(
                        leadingContent = {
                            if (labeler.avatar != null) {
                                AvatarComponent(data = labeler.avatar.toUiImage())
                            } else {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.Shield,
                                    contentDescription = null,
                                    modifier =
                                        Modifier
                                            .size(AvatarComponentDefaults.size)
                                            .background(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape)
                                            .padding(10.dp),
                                )
                            }
                        },
                        supportingContent = { Text(text = "@${labeler.handle}") },
                        modifier = Modifier.clickable { toLabeler(labeler.did) },
                    ) {
                        Text(text = labeler.name)
                    }
                }
            }
            if (section == KagariModerationSectionKind.Labels) {
                item {
                    Text(
                        text = stringResource(R.string.kagari_moderation_filters_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                when (val filters = state.filters) {
                    is UiState.Loading -> {
                        item { KagariLoadingBox(padding = PaddingValues(16.dp)) }
                    }

                    is UiState.Error -> {
                        item { KagariMessageBox(message = loadFailed, padding = PaddingValues(16.dp), onRetry = { state.retry() }) }
                    }

                    is UiState.Success -> {
                        val value = filters.data
                        item {
                            ListItem(
                                modifier =
                                    Modifier.toggleable(
                                        value = value.adultContentEnabled,
                                        enabled = !state.saving,
                                        role = Role.Switch,
                                        onValueChange = { state.setAdultContentEnabled(it, onResult) },
                                    ),
                                supportingContent =
                                    if (value.adultContentEnabled) {
                                        null
                                    } else {
                                        { Text(text = stringResource(R.string.kagari_moderation_adult_off)) }
                                    },
                                trailingContent = {
                                    Switch(
                                        checked = value.adultContentEnabled,
                                        enabled = !state.saving,
                                        onCheckedChange = null,
                                    )
                                },
                            ) {
                                Text(text = stringResource(R.string.kagari_moderation_adult))
                            }
                        }
                        items(KagariContentLabel.entries) { label ->
                            val locked = label.adultOnly && !value.adultContentEnabled
                            val current = value.visibility(label)
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(text = stringResource(label.titleRes), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = stringResource(label.descriptionRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    KagariLabelVisibility.entries.forEach { visibility ->
                                        FilterChip(
                                            selected = current == visibility,
                                            enabled = !locked && !state.saving,
                                            onClick = { state.setLabelVisibility(label, visibility, onResult) },
                                            label = { Text(text = stringResource(visibility.labelRes)) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KagariModerationSection(title: Int) {
    KagariSectionHeading(stringResource(title))
}

@Composable
internal fun KagariSectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}
