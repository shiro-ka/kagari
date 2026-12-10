package dev.dimension.flare.ui.screen.profile

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.data.datasource.microblog.KagariProfileListKind
import dev.dimension.flare.ui.component.uiListItemComponent
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.profile.KagariProfileListPresenter
import dev.dimension.flare.ui.presenter.profile.kagariItemUrl
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.presenter.profile.KagariStarterPackCreatePresenter
import dev.dimension.flare.ui.route.KagariStarterPackRoute
import dev.dimension.flare.ui.route.toUri
import dev.dimension.flare.ui.screen.kagariToast
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun KagariProfileListTab(
    id: String,
    presenter: KagariProfileListPresenter,
    bottomPadding: Dp,
    mine: Boolean = false,
) {
    val uriHandler = LocalUriHandler.current
    val items by producePresenter(key = "KagariProfileList_$id") {
        presenter.invoke().items
    }
    val canCreate = mine && presenter.kind == KagariProfileListKind.StarterPacks
    LazyColumn(
        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp + bottomPadding),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (canCreate) {
            item {
                KagariStarterPackCreateButton(
                    accountKey = presenter.accountKey,
                    onCreated = { uri ->
                        uriHandler.openUri(KagariStarterPackRoute(accountKey = presenter.accountKey, uri = uri).toUri())
                    },
                )
            }
        }
        if (items is PagingState.Empty) {
            item {
                Text(
                    text =
                        stringResource(
                            when (presenter.kind) {
                                KagariProfileListKind.Feeds -> R.string.kagari_profile_list_empty_feeds
                                KagariProfileListKind.StarterPacks -> R.string.kagari_profile_list_empty_starter_packs
                                KagariProfileListKind.Lists -> R.string.kagari_profile_list_empty_lists
                            },
                        ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                )
            }
        } else {
            uiListItemComponent(
                items = items,
                onClicked = { item -> uriHandler.openUri(presenter.kagariItemUrl(item)) },
            )
        }
    }
}

@Composable
private fun KagariStarterPackCreateButton(
    accountKey: MicroBlogKey,
    onCreated: (String) -> Unit,
) {
    val context = LocalContext.current
    val state by producePresenter(key = "KagariStarterPackCreate_$accountKey") {
        remember(accountKey) { KagariStarterPackCreatePresenter(accountKey) }.invoke()
    }
    var editing by remember { mutableStateOf(false) }
    val failed = stringResource(R.string.kagari_starter_pack_save_failed)
    OutlinedButton(
        enabled = state.available,
        onClick = { editing = true },
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Text(text = stringResource(R.string.kagari_starter_pack_create))
    }
    if (editing) {
        KagariStarterPackEditDialog(
            title = stringResource(R.string.kagari_starter_pack_create),
            confirmText = stringResource(R.string.kagari_starter_pack_create_confirm),
            saving = state.saving,
            onConfirm = { name, description ->
                state.create(name, description) { uri ->
                    if (uri == null) {
                        kagariToast(context, failed)
                    } else {
                        editing = false
                        onCreated(uri)
                    }
                }
            },
            onDismissRequest = { editing = false },
        )
    }
}
