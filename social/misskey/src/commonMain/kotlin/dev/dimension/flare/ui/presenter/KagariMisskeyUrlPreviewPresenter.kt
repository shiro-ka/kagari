package dev.dimension.flare.ui.presenter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import dev.dimension.flare.data.network.misskey.KagariMisskeyUrlPreviewClient
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.model.KagariEmbed
import dev.dimension.flare.ui.model.UiCard
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.web.shared.WebPresenter

public interface KagariMisskeyUrlPreviewState {
    public val card: UiState<UiCard>
}

@WebPresenter(name = "kagariMisskeyUrlPreview")
public class KagariMisskeyUrlPreviewPresenter(
    private val accountType: AccountType,
    private val url: String,
) : PresenterBase<KagariMisskeyUrlPreviewState>() {
    public constructor(accountType: AccountType, embed: KagariEmbed.MisskeyUrlPreview) : this(accountType, embed.url)

    @Composable
    override fun body(): KagariMisskeyUrlPreviewState {
        val state by produceState<UiState<UiCard>>(UiState.Loading(), accountType, url) {
            val accountKey = (accountType as? AccountType.Specific)?.accountKey
            value =
                accountKey
                    ?.let { KagariMisskeyUrlPreviewClient.preview(it, url) }
                    ?.let { UiState.Success(it) }
                    ?: UiState.Error(IllegalStateException(url))
        }
        return object : KagariMisskeyUrlPreviewState {
            override val card: UiState<UiCard> = state
        }
    }
}
