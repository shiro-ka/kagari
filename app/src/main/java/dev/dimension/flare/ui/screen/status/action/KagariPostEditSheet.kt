package dev.dimension.flare.ui.screen.status.action

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.dimension.flare.R
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostEditDetail
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostEditFailure
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.status.action.KagariPostEditPresenter
import dev.dimension.flare.ui.presenter.status.action.KagariPostEditState
import dev.dimension.flare.ui.screen.KagariMessageDialog
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun KagariPostEditSheet(
    statusKey: MicroBlogKey,
    accountType: AccountType,
    onBack: () -> Unit,
) {
    val state by producePresenter(key = "KagariPostEditPresenter_${accountType}_$statusKey") {
        kagariPostEditPresenter(statusKey = statusKey, accountType = accountType)
    }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = screenHorizontalPadding)
                .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.kagari_post_edit_title),
            style = MaterialTheme.typography.titleLarge,
        )
        when (val detail = state.detail) {
            is UiState.Success -> {
                KagariPostEditor(
                    detail = detail.data,
                    saving = state.saving,
                    onSave = { text, alts ->
                        state.save(text, alts) { ok ->
                            if (ok) onBack()
                        }
                    },
                )
            }

            is UiState.Error -> {
                Text(
                    text = stringResource(R.string.kagari_post_edit_load_failed),
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = state::retry) {
                    Text(stringResource(R.string.kagari_pixiv_bookmark_retry))
                }
            }

            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
    state.failure?.let { failure ->
        KagariMessageDialog(
            message =
                stringResource(
                    when (failure) {
                        KagariPostEditFailure.Expired -> R.string.kagari_post_edit_expired
                        KagariPostEditFailure.LinkChanged -> R.string.kagari_post_edit_link_changed
                        KagariPostEditFailure.Rejected -> R.string.kagari_post_edit_rejected
                        KagariPostEditFailure.Unconfirmed -> R.string.kagari_post_edit_unconfirmed
                        KagariPostEditFailure.RevertFailed -> R.string.kagari_post_edit_revert_failed
                        KagariPostEditFailure.Failed -> R.string.kagari_post_edit_failed
                    },
                ),
            onDismissRequest = {
                state.clearFailure()
                if (failure in KAGARI_POST_EDIT_ENDED) onBack()
            },
        )
    }
}

private val KAGARI_POST_EDIT_ENDED =
    setOf(
        KagariPostEditFailure.Expired,
        KagariPostEditFailure.Unconfirmed,
        KagariPostEditFailure.RevertFailed,
    )

@Composable
private fun KagariPostEditor(
    detail: KagariPostEditDetail,
    saving: Boolean,
    onSave: (String, List<String>) -> Unit,
) {
    var text by remember(detail) { mutableStateOf(detail.text) }
    val alts =
        remember(detail) {
            mutableStateListOf<String>().apply { addAll(detail.media.map { it.alt }) }
        }
    Text(
        text = stringResource(R.string.kagari_post_edit_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        enabled = !saving,
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
    var imageNumber = 0
    detail.media.forEachIndexed { index, media ->
        val label =
            if (media.isVideo) {
                stringResource(R.string.kagari_post_edit_video_alt)
            } else {
                imageNumber++
                stringResource(R.string.kagari_post_edit_image_alt, imageNumber)
            }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            media.previewUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp)),
                )
            }
            OutlinedTextField(
                value = alts[index],
                onValueChange = { alts[index] = it },
                label = { Text(label) },
                enabled = !saving,
                modifier = Modifier.weight(1f),
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Button(
            onClick = { onSave(text, alts.toList()) },
            enabled = !saving,
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Text(stringResource(R.string.kagari_post_edit_save))
            }
        }
    }
}

@Composable
private fun kagariPostEditPresenter(
    statusKey: MicroBlogKey,
    accountType: AccountType,
) = run {
    val state =
        remember(statusKey, accountType) {
            KagariPostEditPresenter(accountType = accountType, statusKey = statusKey)
        }.invoke()
    object : KagariPostEditState by state {
    }
}
