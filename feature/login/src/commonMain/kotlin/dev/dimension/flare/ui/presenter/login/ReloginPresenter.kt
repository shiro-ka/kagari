package dev.dimension.flare.ui.presenter.login

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import dev.dimension.flare.data.model.IconType
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.ui.presenter.PresenterBase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

public class ReloginPresenter(
    private val target: ReloginTarget,
    private val onSuccess: () -> Unit,
) : PresenterBase<ReloginState>() {
    private val loginPlatformRegistry: LoginPlatformRegistry by koinInject()

    @Composable
    override fun body(): ReloginState {
        val reloginMethodState =
            remember(target) {
                loginPlatformRegistry.require(target.platformId).reloginMethodFlow(target.accountKey)
            }.collectAsState(null)
        return object : ReloginState {
            override val target: ReloginTarget = this@ReloginPresenter.target
            override val methods: List<LoginMethodSpec> = loginPlatformRegistry.methods(target.platformId)
            override val reloginMethod: LoginMethodType? = reloginMethodState.value

            override fun platformIcon(): IconType = loginPlatformRegistry.require(target.platformId).metadata.icon

            override fun agreementUrl(): String? =
                loginPlatformRegistry
                    .require(target.platformId)
                    .agreementUrl(target.accountKey.host)

            override fun createLoginHandler(methodType: LoginMethodType): LoginMethodHandler =
                loginPlatformRegistry.require(target.platformId).createHandler(
                    LoginContext(
                        host = target.accountKey.host,
                        methodType = methodType,
                        onSuccess = {
                            withContext(Dispatchers.Main) {
                                onSuccess()
                            }
                        },
                        reloginTarget = target,
                    ),
                )
        }
    }
}

@Immutable
public interface ReloginState {
    public val target: ReloginTarget
    public val methods: List<LoginMethodSpec>
    public val reloginMethod: LoginMethodType?
        get() = null

    public fun platformIcon(): IconType

    public fun agreementUrl(): String?

    public fun createLoginHandler(methodType: LoginMethodType): LoginMethodHandler
}
