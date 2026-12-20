package dev.dimension.flare.ui.presenter.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.ClickContext
import dev.dimension.flare.ui.model.ClickEvent
import dev.dimension.flare.ui.model.UiPoll
import dev.dimension.flare.ui.model.UriLauncher
import dev.dimension.flare.ui.model.mapper.kagariPixivLongClickEvent
import dev.dimension.flare.ui.model.onClicked
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.route.isWebSupported
import dev.dimension.flare.ui.route.toUri
import dev.dimension.flare.ui.route.toWebLink
import dev.dimension.flare.ui.route.toWebPath
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.collections.immutable.toImmutableList

@WebPresenter("deepLink")
public class WebDeepLinkPresenter(
    private val onRoute: (String) -> Unit,
    private val onLink: (String) -> Unit,
) : PresenterBase<WebDeepLinkPresenter.State>() {
    public interface State {
        public fun handle(url: String)

        public fun performClickEvent(clickEvent: ClickEvent)

        public fun canHandle(clickEvent: ClickEvent): Boolean

        public fun performLongClick(
            accountType: AccountType,
            statusKey: MicroBlogKey,
            updateKey: String,
        ): Boolean

        public fun vote(
            poll: UiPoll,
            selectedOptions: List<Int>,
        )
    }

    @Composable
    override fun body(): State {
        val deepLinkState =
            remember {
                DeepLinkPresenter(
                    onRoute = { route ->
                        val path = route.toWebPath()
                        val link = route.toWebLink()
                        when {
                            path != null -> onRoute(path)
                            link != null -> onLink(link)
                            else -> onRoute(route.toUri())
                        }
                    },
                    onLink = onLink,
                )
            }.body()

        return object : State {
            override fun handle(url: String) {
                deepLinkState.handle(url)
            }

            override fun performClickEvent(clickEvent: ClickEvent) {
                clickEvent.onClicked.invoke(clickContext(deepLinkState))
            }

            override fun canHandle(clickEvent: ClickEvent): Boolean = clickEvent.isWebSupported()

            override fun performLongClick(
                accountType: AccountType,
                statusKey: MicroBlogKey,
                updateKey: String,
            ): Boolean {
                val event = kagariPixivLongClickEvent(accountType, statusKey, updateKey)?.takeIf { it.isWebSupported() } ?: return false
                event.onClicked.invoke(clickContext(deepLinkState))
                return true
            }

            override fun vote(
                poll: UiPoll,
                selectedOptions: List<Int>,
            ) {
                poll.onVote.invoke(clickContext(deepLinkState), selectedOptions.toImmutableList())
            }
        }
    }

    private fun clickContext(deepLinkState: DeepLinkPresenter.State): ClickContext =
        ClickContext(
            launcher =
                UriLauncher { url ->
                    deepLinkState.handle(url)
                },
        )
}
