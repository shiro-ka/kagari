package dev.dimension.flare.data.network.bluesky

import dev.dimension.flare.data.model.ProxyRef
import dev.dimension.flare.data.platform.BlueskyCredential
import dev.dimension.flare.data.platform.toStored
import sh.christian.ozone.oauth.OAuthApi
import sh.christian.ozone.oauth.OAuthClient
import kotlin.time.Clock

internal suspend fun OAuthApi.requestBlueskyOAuthCredential(
    issuer: String,
    oauthClient: OAuthClient,
    code: String,
    nonce: String,
    codeVerifier: String,
    proxy: ProxyRef,
    loggedInAtMillis: Long = Clock.System.now().toEpochMilliseconds(),
): BlueskyCredential.OAuthCredential {
    val token =
        requestToken(
            oauthClient = oauthClient,
            code = code,
            nonce = nonce,
            codeVerifier = codeVerifier,
        ).toStored()
            .withResolvedPds(issuer, proxy)
    return BlueskyCredential.OAuthCredential(
        baseUrl = issuer,
        oAuthToken = token,
        pdsUrlVerified = true,
        loggedInAtMillis = loggedInAtMillis,
    )
}
