package dev.dimension.flare.ui.presenter.login

import dev.dimension.flare.common.decodeJson
import dev.dimension.flare.common.encodeJson
import dev.dimension.flare.data.platform.BlueskyCredential
import dev.dimension.flare.data.platform.StoredOAuthToken
import dev.dimension.flare.data.platform.toStored
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import sh.christian.ozone.api.Did
import sh.christian.ozone.oauth.DpopKeyPair
import sh.christian.ozone.oauth.OAuthScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

class BlueskyReloginMethodTest {
    private fun stored(json: String) = flowOf(json).map { it.decodeJson(BlueskyCredential.serializer()) }

    private fun saved(credential: BlueskyCredential) = credential.encodeJson(BlueskyCredential.serializer())

    @Test
    fun oauthAccountReopensTheOAuthTab() =
        runTest {
            val credential =
                BlueskyCredential.OAuthCredential(
                    baseUrl = "https://auth.example",
                    oAuthToken =
                        StoredOAuthToken(
                            accessToken = "access",
                            refreshToken = "refresh",
                            keyPair = DpopKeyPair.generateKeyPair().toStored(),
                            expiresIn = 10.minutes,
                            scopes = listOf(OAuthScope.AtProto),
                            subject = Did("did:plc:alice"),
                            nonce = "nonce",
                            clientId = "https://client.example/metadata.json",
                            pdsUrl = "https://auth.example",
                        ),
                    loggedInAtMillis = 1_700_000_000_000L,
                )
            assertEquals(LoginMethodType.OAuth, blueskyReloginMethodFlow(stored(saved(credential))).first())
        }

    @Test
    fun passwordAccountReopensThePasswordTab() =
        runTest {
            val credential = BlueskyCredential.Password("https://pds.example", "access", "refresh")
            assertEquals(LoginMethodType.Password, blueskyReloginMethodFlow(stored(saved(credential))).first())
        }

    @Test
    fun unreadableCredentialLeavesTheDefaultTab() =
        runTest {
            assertNull(blueskyReloginMethodFlow(stored("{\"type\":\"unknown\"}")).first())
        }
}
