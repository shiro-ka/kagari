package dev.dimension.flare.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.data.datasource.bluesky.KagariLabelVisibility
import dev.dimension.flare.data.datasource.microblog.KAGARI_BLUESKY_MODERATION_DID
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.toUiImage
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.profile.KagariContentFiltersPresenter
import dev.dimension.flare.ui.screen.KagariLoadingBox
import dev.dimension.flare.ui.screen.KagariMessageBox
import dev.dimension.flare.ui.screen.kagariToast
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KagariLabelerScreen(
    accountKey: MicroBlogKey,
    labelerDid: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state by producePresenter(key = "KagariLabeler_${accountKey}_$labelerDid") {
        remember(accountKey) { KagariContentFiltersPresenter(accountKey) }.invoke()
    }
    LaunchedEffect(labelerDid) {
        state.loadLabeler(labelerDid)
    }
    val failed = stringResource(R.string.kagari_moderation_failed)
    val onResult: (Boolean) -> Unit = { ok -> if (!ok) kagariToast(context, failed) }
    val labeler = state.labelers[labelerDid]

    FlareScaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = labeler?.name ?: stringResource(R.string.kagari_labeler_open)) },
                navigationIcon = { BackButton(onBack = onBack) },
            )
        },
    ) { padding ->
        val filters = state.filters
        when {
            filters is UiState.Error || (labeler == null && state.labelerFailed) ->
                KagariMessageBox(
                    message = stringResource(R.string.kagari_load_failed),
                    padding = padding,
                    onRetry = { state.retry() },
                )
            filters !is UiState.Success || labeler == null -> KagariLoadingBox(padding = padding)
            else -> {
                val value = filters.data
                val subscribed = value.isSubscribed(labelerDid)
                val fixed = labelerDid == KAGARI_BLUESKY_MODERATION_DID
                LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                    item {
                        ListItem(
                            leadingContent = { AvatarComponent(data = labeler.avatar.toUiImage()) },
                            supportingContent = { Text(text = "@${labeler.handle}") },
                        ) {
                            Text(text = labeler.name)
                        }
                    }
                    labeler.description?.let { description ->
                        item {
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    item {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            when {
                                fixed ->
                                    Text(
                                        text = stringResource(R.string.kagari_labeler_fixed),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                subscribed ->
                                    OutlinedButton(
                                        enabled = !state.saving,
                                        onClick = { state.setLabelerSubscribed(labelerDid, false, onResult) },
                                    ) {
                                        Text(text = stringResource(R.string.kagari_labeler_unsubscribe))
                                    }

                                else ->
                                    Button(
                                        enabled = !state.saving,
                                        onClick = { state.setLabelerSubscribed(labelerDid, true, onResult) },
                                    ) {
                                        Text(text = stringResource(R.string.kagari_labeler_subscribe))
                                    }
                            }
                        }
                    }
                    item { KagariModerationSection(R.string.kagari_labeler_labels) }
                    if (labeler.definitions.isEmpty()) {
                        item {
                            KagariMessageBox(
                                message = stringResource(R.string.kagari_labeler_no_labels),
                                padding = PaddingValues(16.dp),
                            )
                        }
                    } else if (!subscribed) {
                        item {
                            Text(
                                text = stringResource(R.string.kagari_labeler_subscribe_first),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    items(labeler.definitions, key = { it.identifier }) { definition ->
                        val locked = definition.adultOnly && !value.adultContentEnabled
                        val current = value.visibility(labelerDid, definition)
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(text = definition.name, style = MaterialTheme.typography.bodyLarge)
                            if (definition.description.isNotBlank()) {
                                Text(
                                    text = definition.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (locked) {
                                Text(
                                    text = stringResource(R.string.kagari_labeler_adult_locked),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KagariLabelVisibility.entries.forEach { visibility ->
                                    FilterChip(
                                        selected = current == visibility,
                                        enabled = subscribed && !locked && !state.saving,
                                        onClick = {
                                            state.setLabelerLabelVisibility(labelerDid, definition.identifier, visibility, onResult)
                                        },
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
