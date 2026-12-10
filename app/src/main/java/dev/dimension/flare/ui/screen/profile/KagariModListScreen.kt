package dev.dimension.flare.ui.screen.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.dimension.flare.R
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.toUiImage
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.profile.KagariModListPresenter
import dev.dimension.flare.ui.route.DeeplinkRoute
import dev.dimension.flare.ui.route.toUri
import dev.dimension.flare.ui.screen.KagariConfirmDialog
import dev.dimension.flare.ui.screen.KagariLoadingBox
import dev.dimension.flare.ui.screen.KagariMessageBox
import dev.dimension.flare.ui.screen.kagariToast
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KagariModListScreen(
    accountKey: MicroBlogKey,
    uri: String,
    onBack: () -> Unit,
    onEditMembers: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val state by producePresenter(key = "KagariModList_${accountKey}_$uri") {
        remember(accountKey, uri) { KagariModListPresenter(accountKey, uri) }.invoke()
    }
    var confirmBlock by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var membersOpened by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (membersOpened) {
            membersOpened = false
            state.refresh()
        }
    }
    val failed = stringResource(R.string.kagari_moderation_failed)
    val onResult: (Boolean) -> Unit = { ok -> if (!ok) kagariToast(context, failed) }
    val openProfile: (MicroBlogKey) -> Unit = { userKey ->
        uriHandler.openUri(
            DeeplinkRoute.Profile
                .User(
                    accountType = AccountType.Specific(accountKey),
                    userKey = userKey,
                ).toUri(),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.kagari_mod_list_title)) },
                navigationIcon = { BackButton(onBack = onBack) },
            )
        },
    ) { padding ->
        when (val detail = state.detail) {
            is UiState.Loading -> {
                KagariLoadingBox(padding = padding)
            }

            is UiState.Error -> {
                KagariMessageBox(message = stringResource(R.string.kagari_mod_list_failed), padding = padding)
            }

            is UiState.Success -> {
                val list = detail.data
                LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                    item {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AvatarComponent(data = list.avatar.toUiImage())
                                Text(text = list.name, style = MaterialTheme.typography.titleLarge)
                            }
                            Text(
                                text = stringResource(R.string.kagari_mod_list_by, list.creator.handle.display),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { openProfile(list.creator.key) },
                            )
                            list.description?.let { Text(text = it) }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (list.muted) {
                                    OutlinedButton(enabled = !state.saving, onClick = { state.setMuted(false, onResult) }) {
                                        Text(text = stringResource(R.string.kagari_mod_list_unmute))
                                    }
                                } else {
                                    Button(enabled = !state.saving, onClick = { state.setMuted(true, onResult) }) {
                                        Text(text = stringResource(R.string.kagari_mod_list_mute))
                                    }
                                }
                                if (list.blocked) {
                                    OutlinedButton(enabled = !state.saving, onClick = { state.setBlocked(false, onResult) }) {
                                        Text(text = stringResource(R.string.kagari_mod_list_unblock))
                                    }
                                } else {
                                    OutlinedButton(enabled = !state.saving, onClick = { confirmBlock = true }) {
                                        Text(text = stringResource(R.string.kagari_mod_list_block))
                                    }
                                }
                            }
                            if (list.mine) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(enabled = !state.saving, onClick = { editing = true }) {
                                        Text(text = stringResource(R.string.kagari_starter_pack_edit))
                                    }
                                    OutlinedButton(
                                        enabled = !state.saving,
                                        onClick = {
                                            membersOpened = true
                                            onEditMembers(list.uri)
                                        },
                                    ) {
                                        Text(text = stringResource(R.string.kagari_starter_pack_edit_members))
                                    }
                                    OutlinedButton(enabled = !state.saving, onClick = { confirmDelete = true }) {
                                        Text(text = stringResource(R.string.kagari_starter_pack_delete))
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                        Text(
                            text = stringResource(R.string.kagari_mod_list_members, list.memberCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                        )
                    }
                    items(list.members, key = { it.key.toString() }) { profile ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { openProfile(profile.key) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarComponent(data = profile.avatar)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name.innerText,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = profile.handle.display,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    val loaded = (state.detail as? UiState.Success)?.data
    if (editing && loaded != null) {
        KagariStarterPackEditDialog(
            title = stringResource(R.string.kagari_starter_pack_edit),
            confirmText = stringResource(R.string.kagari_starter_pack_save),
            saving = state.saving,
            initialName = loaded.name,
            initialDescription = loaded.description.orEmpty(),
            onConfirm = { name, description ->
                state.update(name, description) { ok ->
                    if (ok) editing = false else kagariToast(context, failed)
                }
            },
            onDismissRequest = { editing = false },
        )
    }
    if (confirmDelete) {
        KagariConfirmDialog(
            text = stringResource(R.string.kagari_mod_list_delete_confirm),
            confirmText = stringResource(R.string.kagari_starter_pack_delete),
            confirmEnabled = !state.saving,
            onConfirm = {
                state.delete { ok ->
                    confirmDelete = false
                    if (ok) onBack() else kagariToast(context, failed)
                }
            },
            onDismissRequest = { confirmDelete = false },
        )
    }
    if (confirmBlock) {
        KagariConfirmDialog(
            confirmText = stringResource(R.string.kagari_mod_list_block),
            text = stringResource(R.string.kagari_mod_list_block_confirm),
            onConfirm = {
                confirmBlock = false
                state.setBlocked(true, onResult)
            },
            onDismissRequest = { confirmBlock = false },
        )
    }
}
