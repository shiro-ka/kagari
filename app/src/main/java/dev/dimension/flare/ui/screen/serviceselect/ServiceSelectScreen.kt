package dev.dimension.flare.ui.screen.serviceselect

import android.widget.Toast
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import dev.dimension.flare.R
import dev.dimension.flare.ui.common.AppUriHandler
import dev.dimension.flare.ui.common.OnNewIntent
import dev.dimension.flare.ui.common.isLoginCallbackDeepLink
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.FlareTopAppBar
import dev.dimension.flare.ui.presenter.login.LoginCookieSnapshot
import dev.dimension.flare.ui.presenter.login.LoginEffect
import dev.dimension.flare.ui.presenter.login.ReloginTarget
import dev.dimension.flare.ui.screen.login.ReloginScreenContent
import dev.dimension.flare.ui.screen.login.ServiceSelectionScreenContent

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ServiceSelectScreen(
    onWebViewLogin: (
        request: LoginEffect.OpenWebCookieLogin,
        cookieCallback: suspend (LoginCookieSnapshot) -> Boolean,
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = rememberLoginUriHandler()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    FlareScaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            FlareTopAppBar(
                title = {
                },
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        ServiceSelectionScreenContent(
            onWebViewLogin = onWebViewLogin,
            contentPadding = contentPadding,
            openUri = uriHandler::openUri,
            registerDeeplinkCallback = { callback ->
                OnNewIntent {
                    val url = it.dataString.orEmpty()
                    if (url.isLoginCallbackDeepLink()) {
                        callback.invoke(url)
                    }
                }
            },
            onBack = onBack,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ReloginScreen(
    target: ReloginTarget,
    onWebViewLogin: (
        request: LoginEffect.OpenWebCookieLogin,
        cookieCallback: suspend (LoginCookieSnapshot) -> Boolean,
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = rememberLoginUriHandler()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    FlareScaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            FlareTopAppBar(
                title = {
                },
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        ReloginScreenContent(
            target = target,
            onWebViewLogin = onWebViewLogin,
            contentPadding = contentPadding,
            openUri = uriHandler::openUri,
            registerDeeplinkCallback = { callback ->
                OnNewIntent {
                    val url = it.dataString.orEmpty()
                    if (url.isLoginCallbackDeepLink()) {
                        callback.invoke(url)
                    }
                }
            },
            onBack = onBack,
        )
    }
}

@Composable
private fun rememberLoginUriHandler(): UriHandler {
    val context = LocalContext.current
    val fallback = LocalUriHandler.current
    return remember(context, fallback) {
        AppUriHandler(context, fallback, inAppBrowser = true) {
            Toast.makeText(context, R.string.unable_to_open_link, Toast.LENGTH_SHORT).show()
        }
    }
}
