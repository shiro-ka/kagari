package dev.dimension.flare.ui.presenter.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import dev.dimension.flare.common.deeplink.PlatformDeepLinkMatcher
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.model.PlatformRegistry
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.collectAsUiState
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.route.DeeplinkRoute
import dev.dimension.flare.ui.route.toWebLink
import dev.dimension.flare.ui.route.toWebPath
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.flow.map

@WebPresenter("kagariLinkPicker")
public class KagariWebLinkPickerPresenter(
    private val url: String,
    private val onRoute: (String) -> Unit,
    private val onLink: (String) -> Unit,
) : PresenterBase<KagariWebLinkPickerState>() {
    private val accountRepository: AccountRepository by koinInject()
    private val platformRegistry: PlatformRegistry by koinInject()

    @Composable
    override fun body(): KagariWebLinkPickerState {
        val matches by remember(url) {
            accountRepository.allAccounts.map { accounts ->
                val mapping =
                    accounts
                        .mapNotNull { account ->
                            platformRegistry
                                .get(account.platformId)
                                ?.let { spec -> account to spec.deepLinks(account.accountKey) }
                        }.toMap()
                PlatformDeepLinkMatcher
                    .matches(url, mapping)
                    .map { (account, match) -> account.accountKey to match.route }
            }
        }.collectAsUiState()
        val actions = remember(url) { LinkOpenDefaultsActionsPresenter(url) }.body()
        return object : KagariWebLinkPickerState {
            override val accountKeys: UiState<List<String>> = matches.map { list -> list.map { it.first.toString() } }

            override fun open(
                accountKey: String,
                saveDefault: Boolean,
            ) {
                val route =
                    matches
                        .takeSuccess()
                        ?.firstOrNull { it.first.toString() == accountKey }
                        ?.second
                        ?: return
                if (saveDefault) {
                    actions.setAccountDefault(MicroBlogKey.valueOf(accountKey))
                }
                openRoute(route)
            }

            override fun openBrowser(saveDefault: Boolean) {
                if (saveDefault) {
                    actions.setBrowserDefault()
                }
                onLink(url)
            }
        }
    }

    private fun openRoute(route: DeeplinkRoute) {
        val path = route.toWebPath()
        val link = route.toWebLink()
        when {
            path != null -> onRoute(path)
            link != null -> onLink(link)
            else -> onLink(url)
        }
    }
}

@Immutable
public interface KagariWebLinkPickerState {
    public val accountKeys: UiState<List<String>>

    public fun open(
        accountKey: String,
        saveDefault: Boolean,
    )

    public fun openBrowser(saveDefault: Boolean)
}

@WebPresenter("kagariLinkOpenDefaults")
public class KagariWebLinkOpenDefaultsPresenter : PresenterBase<KagariWebLinkOpenDefaultsState>() {
    @Composable
    override fun body(): KagariWebLinkOpenDefaultsState {
        val inner = remember { LinkOpenDefaultsPresenter() }
        val state = inner.body()
        val targets =
            remember(state.targets) {
                state.targets.map { list ->
                    list.map { target ->
                        KagariWebLinkOpenTarget(
                            host = target.id,
                            platformName = target.platformName,
                            accountKeys = target.options.mapNotNull { it.account?.accountKey?.toString() },
                            selected = target.selectedOption.webValue(),
                        )
                    }
                }
            }
        return object : KagariWebLinkOpenDefaultsState {
            override val targets: UiState<List<KagariWebLinkOpenTarget>> = targets

            override fun select(
                host: String,
                value: String,
            ) {
                val target = state.targets.takeSuccess()?.firstOrNull { it.id == host } ?: return
                val option = target.options.firstOrNull { it.webValue() == value } ?: return
                state.select(target, option)
            }
        }
    }
}

private fun LinkOpenDefaultsPresenter.Option.webValue(): String =
    when (this) {
        is LinkOpenDefaultsPresenter.Option.Account -> account.accountKey.toString()
        else -> id
    }

@Immutable
public data class KagariWebLinkOpenTarget(
    val host: String,
    val platformName: String,
    val accountKeys: List<String>,
    val selected: String,
)

@Immutable
public interface KagariWebLinkOpenDefaultsState {
    public val targets: UiState<List<KagariWebLinkOpenTarget>>

    public fun select(
        host: String,
        value: String,
    )
}
