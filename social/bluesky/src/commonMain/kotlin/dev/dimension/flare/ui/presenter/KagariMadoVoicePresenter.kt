package dev.dimension.flare.ui.presenter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import com.atproto.identity.ResolveHandleQueryParams
import dev.dimension.flare.data.network.bluesky.KagariMadoClient
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.model.KagariEmbed
import dev.dimension.flare.ui.model.KagariMadoVoice
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.web.shared.WebPresenter
import sh.christian.ozone.api.Handle

@WebPresenter(name = "kagariMadoVoice")
public class KagariMadoVoicePresenter(
    private val accountType: AccountType,
    handle: String,
    rkey: String,
    url: String,
    ownerDid: String?,
) : PresenterBase<KagariMadoVoiceState>() {
    public constructor(accountType: AccountType, embed: KagariEmbed.MadoVoice) : this(
        accountType,
        embed.handle,
        embed.rkey,
        embed.url,
        embed.ownerDid,
    )

    private val embed: KagariEmbed.MadoVoice = KagariEmbed.MadoVoice(handle, rkey, url, ownerDid)
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariMadoVoiceState {
        val dataSource = accountService.rememberKagariBluesky(accountType)
        val state =
            produceState<UiState<KagariMadoVoice>>(UiState.Loading(), dataSource) {
                val did =
                    embed.ownerDid
                        ?: embed.handle.takeIf { it.startsWith("did:") }
                        ?: dataSource?.let { source ->
                            runCatching {
                                source
                                    .pdsService()
                                    .resolveHandle(ResolveHandleQueryParams(Handle(embed.handle)))
                                    .requireSuccess()
                                    .did
                                    .did
                            }.getOrNull()
                        }
                if (did == null) {
                    if (dataSource != null) {
                        value = UiState.Error(IllegalStateException(embed.url))
                    }
                    return@produceState
                }
                value =
                    runCatching { KagariMadoClient.voice(dataSource?.accountKey, did, embed.handle, embed.rkey) }
                        .getOrNull()
                        ?.let { UiState.Success(it) }
                        ?: UiState.Error(IllegalStateException(embed.url))
            }.value
        return object : KagariMadoVoiceState {
            override val voice: UiState<KagariMadoVoice> = state
        }
    }
}

@Immutable
public interface KagariMadoVoiceState {
    public val voice: UiState<KagariMadoVoice>
}
