package dev.dimension.flare.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.data.datasource.bluesky.kagariIsBluesky
import dev.dimension.flare.data.model.appearance.AppearanceKeys
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.AccountsPresenter
import dev.dimension.flare.ui.presenter.settings.MxgaSettingsPresenter
import dev.dimension.flare.ui.route.KagariModerationSectionKind
import dev.dimension.flare.ui.theme.first
import dev.dimension.flare.ui.theme.item
import dev.dimension.flare.ui.theme.last
import dev.dimension.flare.ui.theme.single
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun KagariHideSettingsScreen(
    onBack: () -> Unit,
    toLocalFilter: () -> Unit,
    toMxga: () -> Unit,
    toModeration: (MicroBlogKey, KagariModerationSectionKind) -> Unit,
) {
    val state by producePresenter { appearancePresenter() }
    val mxga by producePresenter("kagari_hide_mxga") { remember { MxgaSettingsPresenter() }.invoke() }
    val accounts by producePresenter("kagari_hide_accounts") { remember { AccountsPresenter() }.invoke() }
    val timelineAppearance = LocalTimelineAppearance.current
    val showWarnedLabels = LocalGlobalAppearance.current.kagariShowWarnedLabels
    val showSensitive = timelineAppearance.showSensitiveContent
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_set_hide),
        onBack = onBack,
    ) {
        KagariSettingsGroup(title = R.string.kagari_set_hide_posts) {
            KagariSensitiveMediaItem(
                showSensitive = showSensitive,
                showWarnedLabels = showSensitive && showWarnedLabels,
                onSelected = { show ->
                    state.update(AppearanceKeys.ShowSensitiveContent, show)
                    state.update(AppearanceKeys.KagariShowWarnedLabels, show)
                },
            )
            KagariSwitchItem(
                title = R.string.kagari_set_content_warning,
                checked = timelineAppearance.expandContentWarning,
                onCheckedChange = { state.update(AppearanceKeys.ExpandContentWarning, it) },
                shapes = ListItemDefaults.last(),
            )
        }
        KagariSettingsGroup(title = R.string.kagari_set_hide_words_group) {
            KagariLinkItem(
                title = stringResource(id = R.string.kagari_set_hide_words),
                supporting = stringResource(id = R.string.kagari_set_hide_words_desc),
                onClick = toLocalFilter,
                shapes = if (mxga.hasXQtAccount) ListItemDefaults.first() else ListItemDefaults.single(),
            )
            if (mxga.hasXQtAccount) {
                KagariLinkItem(
                    title = stringResource(id = R.string.settings_mxga_filter_title),
                    supporting = "Twitter",
                    value = stringResource(id = if (mxga.isEnabled) R.string.kagari_set_on else R.string.kagari_set_off),
                    onClick = toMxga,
                    shapes = ListItemDefaults.last(),
                )
            }
        }
        val blueskyAccounts =
            accounts.accounts
                .takeSuccess()
                .orEmpty()
                .filter { kagariIsBluesky(it.account.platformId) }
        blueskyAccounts.forEachIndexed { index, item ->
            KagariSettingsGroup(title = R.string.kagari_set_hide_bluesky.takeIf { index == 0 }) {
                if (blueskyAccounts.size > 1) {
                    item.profile.takeSuccess()?.let { profile ->
                        Text(
                            text = profile.handle.display,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                        )
                    }
                }
                val open: (KagariModerationSectionKind) -> Unit = { toModeration(item.account.accountKey, it) }
                KagariLinkItem(
                    title = stringResource(id = R.string.kagari_set_hide_labels),
                    supporting = stringResource(id = R.string.kagari_set_hide_labels_desc),
                    onClick = { open(KagariModerationSectionKind.Labels) },
                    shapes = ListItemDefaults.first(),
                )
                KagariLinkItem(
                    title = stringResource(id = R.string.kagari_moderation_section_mute),
                    supporting = stringResource(id = R.string.kagari_set_hide_mutes_desc),
                    onClick = { open(KagariModerationSectionKind.Mutes) },
                    shapes = ListItemDefaults.item(),
                )
                KagariLinkItem(
                    title = stringResource(id = R.string.kagari_moderation_section_mod_lists),
                    onClick = { open(KagariModerationSectionKind.Lists) },
                    shapes = ListItemDefaults.item(),
                )
                KagariLinkItem(
                    title = stringResource(id = R.string.kagari_moderation_section_labelers),
                    onClick = { open(KagariModerationSectionKind.Labelers) },
                    shapes = ListItemDefaults.last(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KagariSensitiveMediaItem(
    showSensitive: Boolean,
    showWarnedLabels: Boolean,
    onSelected: (Boolean) -> Unit,
) {
    val cover = stringResource(id = R.string.kagari_set_sensitive_cover)
    val show = stringResource(id = R.string.kagari_set_sensitive_show)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = stringResource(id = R.string.kagari_set_sensitive), style = MaterialTheme.typography.bodyLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showSensitive,
                    onClick = { onSelected(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text(text = cover)
                }
                SegmentedButton(
                    selected = showSensitive && showWarnedLabels,
                    onClick = { onSelected(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text(text = show)
                }
            }
            KagariSensitiveMediaRow(stringResource(id = R.string.kagari_set_sensitive_others), if (showSensitive) show else cover)
            KagariSensitiveMediaRow(stringResource(id = R.string.kagari_set_sensitive_warned), if (showWarnedLabels) show else cover)
            KagariSensitiveMediaRow(
                stringResource(id = R.string.kagari_set_sensitive_hidden),
                stringResource(id = R.string.kagari_set_sensitive_never),
            )
        }
    }
}

@Composable
private fun KagariSensitiveMediaRow(
    label: String,
    value: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun KagariMxgaSettingsScreen(onBack: () -> Unit) {
    val state by producePresenter("kagari_mxga") { remember { MxgaSettingsPresenter() }.invoke() }
    KagariSettingsPage(
        title = stringResource(id = R.string.settings_mxga_filter_title),
        onBack = onBack,
    ) {
        MxgaSettingsSection(state)
    }
}

@Composable
internal fun KagariImageTranslationSettingsScreen(onBack: () -> Unit) {
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_set_ai_images),
        onBack = onBack,
    ) {
        KagariSettingsGroup {
            ImageTranslationSettingsSection()
        }
    }
}

@Composable
internal fun KagariNetworkSettingsScreen(
    onBack: () -> Unit,
    toProxy: () -> Unit,
    toPlugins: () -> Unit,
) {
    KagariSettingsPage(
        title = stringResource(id = R.string.kagari_set_network),
        onBack = onBack,
    ) {
        KagariSettingsGroup {
            KagariLinkItem(
                title = stringResource(id = R.string.proxy_title),
                onClick = toProxy,
                shapes = ListItemDefaults.first(),
            )
            KagariLinkItem(
                title = stringResource(id = R.string.settings_plugins_title),
                onClick = toPlugins,
                shapes = ListItemDefaults.last(),
            )
        }
    }
}
