package dev.dimension.flare.ui.screen.status.action

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostVersion
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.status.action.KagariPostVersionsPresenter
import dev.dimension.flare.ui.presenter.status.action.KagariPostVersionsState
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun KagariPostVersionsSheet(
    statusKey: MicroBlogKey,
    accountType: AccountType,
) {
    val state by producePresenter(key = "KagariPostVersionsPresenter_${accountType}_$statusKey") {
        kagariPostVersionsPresenter(statusKey = statusKey, accountType = accountType)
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
            text = stringResource(R.string.kagari_post_versions_title),
            style = MaterialTheme.typography.titleLarge,
        )
        when (val versions = state.versions) {
            is UiState.Success -> {
                versions.data.forEachIndexed { index, version ->
                    if (index > 0) {
                        HorizontalDivider()
                    }
                    KagariPostVersionItem(version)
                }
            }

            is UiState.Error -> {
                Text(
                    text = stringResource(R.string.kagari_post_versions_load_failed),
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
}

@Composable
private fun KagariPostVersionItem(version: KagariPostVersion) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text =
                stringResource(
                    if (version.edited) R.string.kagari_post_versions_edited else R.string.kagari_post_versions_original,
                ) + stringResource(R.string.kagari_separator) + version.time.full,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (version.text.isNotEmpty()) {
            SelectionContainer {
                Text(
                    text = version.text,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun kagariPostVersionsPresenter(
    statusKey: MicroBlogKey,
    accountType: AccountType,
) = run {
    val state =
        remember(statusKey, accountType) {
            KagariPostVersionsPresenter(accountType = accountType, statusKey = statusKey)
        }.invoke()
    object : KagariPostVersionsState by state {
    }
}
