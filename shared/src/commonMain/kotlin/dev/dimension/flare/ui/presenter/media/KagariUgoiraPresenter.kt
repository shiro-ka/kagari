package dev.dimension.flare.ui.presenter.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.microblog.capabilities
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.media.UgoiraMetadata
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CancellationException

@WebPresenter("kagariUgoira")
public class KagariUgoiraPresenter(
    private val accountKey: MicroBlogKey,
    private val statusKey: MicroBlogKey,
) : PresenterBase<KagariUgoiraPresenter.State>() {
    private val accountRepository by koinInject<AccountRepository>()

    @Immutable
    public interface State {
        public val metadata: UgoiraMetadata?
        public val failed: Boolean

        public fun retry()
    }

    @Composable
    override fun body(): State {
        var attempt by remember { mutableIntStateOf(0) }
        var metadata by remember { mutableStateOf<UgoiraMetadata?>(null) }
        var failed by remember { mutableStateOf(false) }
        LaunchedEffect(accountKey, statusKey, attempt) {
            failed = false
            try {
                val account = requireNotNull(accountRepository.find(accountKey))
                val gallery = requireNotNull(accountRepository.getOrCreateDataSource(account).capabilities.gallery)
                metadata = gallery.ugoiraMetadata(statusKey).also { it.validate() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                failed = true
            }
        }
        return object : State {
            override val metadata = metadata
            override val failed = failed

            override fun retry() {
                attempt++
            }
        }
    }
}
