package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.bluesky.KagariStarterPackDetail
import dev.dimension.flare.data.datasource.bluesky.kagariCreateStarterPack
import dev.dimension.flare.data.datasource.bluesky.kagariDeleteStarterPack
import dev.dimension.flare.data.datasource.bluesky.kagariFollow
import dev.dimension.flare.data.datasource.bluesky.kagariLoadStarterPack
import dev.dimension.flare.data.datasource.bluesky.kagariUpdateStarterPack
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLoadState
import dev.dimension.flare.ui.presenter.rememberKagariBluesky
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

public class KagariStarterPackPresenter(
    private val accountKey: MicroBlogKey,
    private val uri: String,
) : PresenterBase<KagariStarterPackState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariStarterPackState {
        val bluesky = accountService.rememberKagariBluesky(AccountType.Specific(accountKey))
        var detail by remember { mutableStateOf<UiState<KagariStarterPackDetail>>(UiState.Loading()) }
        var followed by remember { mutableStateOf(emptySet<MicroBlogKey>()) }
        var following by remember { mutableStateOf(emptySet<MicroBlogKey>()) }
        var reload by remember { mutableStateOf(0) }
        var saving by remember { mutableStateOf(false) }
        LaunchedEffect(bluesky, uri, reload) {
            val source = bluesky ?: return@LaunchedEffect
            val loaded = kagariLoadState { source.pdsService().kagariLoadStarterPack(accountKey, uri) }
            loaded.takeSuccess()?.let { pack ->
                val listUri = pack.listUri
                if (pack.mine && listUri != null) {
                    runCatching { source.listMemberHandler.kagariReplaceMembers(listUri, pack.listProfiles) }
                }
            }
            detail = loaded
        }

        fun edit(
            onResult: (Boolean) -> Unit,
            block: suspend (BlueskyService) -> Unit,
        ) {
            val source = bluesky ?: return onResult(false)
            saving = true
            scope.launch {
                val ok = runCatching { block(source.pdsService()) }.isSuccess
                withContext(Dispatchers.Main) {
                    saving = false
                    onResult(ok)
                }
            }
        }

        fun followUsers(
            users: List<MicroBlogKey>,
            onResult: (Int) -> Unit,
        ) {
            val targets = users.filter { it !in following && it !in followed }
            if (targets.isEmpty()) return onResult(0)
            val source = bluesky ?: return onResult(targets.size)
            following = following + targets
            scope.launch {
                val service = source.pdsService()
                var failed = 0
                targets.forEach { user ->
                    val ok = runCatching { service.kagariFollow(accountKey, user) }.isSuccess
                    withContext(Dispatchers.Main) {
                        following = following - user
                        if (ok) followed = followed + user else failed++
                    }
                }
                withContext(Dispatchers.Main) {
                    onResult(failed)
                }
            }
        }

        val notFollowing =
            detail
                .takeSuccess()
                ?.members
                ?.filter { !it.following && it.profile.key !in followed && it.profile.key !in following }
                ?.map { it.profile.key }
                .orEmpty()

        return object : KagariStarterPackState {
            override val detail: UiState<KagariStarterPackDetail> = detail
            override val followed: Set<MicroBlogKey> = followed
            override val following: Set<MicroBlogKey> = following
            override val notFollowingCount: Int = notFollowing.size
            override val saving: Boolean = saving

            override fun refresh() {
                reload++
            }

            override fun update(
                name: String,
                description: String?,
                onResult: (Boolean) -> Unit,
            ) {
                edit({ ok ->
                    if (ok) reload++
                    onResult(ok)
                }) { it.kagariUpdateStarterPack(accountKey, uri, name, description) }
            }

            override fun delete(onResult: (Boolean) -> Unit) {
                edit(onResult) { it.kagariDeleteStarterPack(accountKey, uri) }
            }

            override fun follow(
                userKey: MicroBlogKey,
                onResult: (Int) -> Unit,
            ) {
                followUsers(listOf(userKey), onResult)
            }

            override fun followAll(onResult: (Int) -> Unit) {
                followUsers(notFollowing, onResult)
            }
        }
    }
}

@Immutable
public interface KagariStarterPackState {
    public val detail: UiState<KagariStarterPackDetail>
    public val followed: Set<MicroBlogKey>
    public val following: Set<MicroBlogKey>
    public val notFollowingCount: Int
    public val saving: Boolean

    public fun refresh()

    public fun update(
        name: String,
        description: String?,
        onResult: (Boolean) -> Unit,
    )

    public fun delete(onResult: (Boolean) -> Unit)

    public fun follow(
        userKey: MicroBlogKey,
        onResult: (Int) -> Unit,
    )

    public fun followAll(onResult: (Int) -> Unit)
}

public class KagariStarterPackCreatePresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariStarterPackCreateState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariStarterPackCreateState {
        val bluesky = accountService.rememberKagariBluesky(AccountType.Specific(accountKey))
        var saving by remember { mutableStateOf(false) }
        return object : KagariStarterPackCreateState {
            override val available: Boolean = bluesky != null
            override val saving: Boolean = saving

            override fun create(
                name: String,
                description: String?,
                onResult: (String?) -> Unit,
            ) {
                val source = bluesky ?: return onResult(null)
                saving = true
                scope.launch {
                    val uri = runCatching { source.pdsService().kagariCreateStarterPack(accountKey, name, description) }.getOrNull()
                    withContext(Dispatchers.Main) {
                        saving = false
                        onResult(uri)
                    }
                }
            }
        }
    }
}

@Immutable
public interface KagariStarterPackCreateState {
    public val available: Boolean
    public val saving: Boolean

    public fun create(
        name: String,
        description: String?,
        onResult: (String?) -> Unit,
    )
}
