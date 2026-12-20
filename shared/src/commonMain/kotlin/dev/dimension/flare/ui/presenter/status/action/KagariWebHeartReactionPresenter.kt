package dev.dimension.flare.ui.presenter.status.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.dimension.flare.data.datasource.microblog.PostEvent
import dev.dimension.flare.data.datasource.microblog.accountKeyOrNull
import dev.dimension.flare.data.datasource.microblog.capabilities
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.data.repository.accountServiceProvider
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@WebPresenter("kagariHeartReaction")
public class KagariWebHeartReactionPresenter(
    private val accountType: AccountType,
    private val statusKey: MicroBlogKey,
) : PresenterBase<KagariWebHeartReactionState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountRepository: AccountRepository by koinInject()

    @Composable
    override fun body(): KagariWebHeartReactionState {
        val dataSource = accountServiceProvider(accountType = accountType, repository = accountRepository).takeSuccess()
        val postDataSource = dataSource?.capabilities?.post
        val accountKey = dataSource?.accountKeyOrNull
        return object : KagariWebHeartReactionState {
            override val ready: Boolean = postDataSource != null && accountKey != null

            override fun react(count: Int) {
                if (postDataSource == null || accountKey == null) return
                scope.launch {
                    postDataSource.postEventHandler.handleEvent(
                        PostEvent.Misskey.React(
                            postKey = statusKey,
                            hasReacted = false,
                            reaction = "❤",
                            count = count.toLong(),
                            accountKey = accountKey,
                        ),
                    )
                }
            }
        }
    }
}

@Immutable
public interface KagariWebHeartReactionState {
    public val ready: Boolean

    public fun react(count: Int)
}
