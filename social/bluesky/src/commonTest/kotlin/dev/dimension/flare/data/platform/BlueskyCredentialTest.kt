package dev.dimension.flare.data.platform

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import sh.christian.ozone.BlueskyJson
import sh.christian.ozone.api.Did
import sh.christian.ozone.oauth.DpopKeyPair
import sh.christian.ozone.oauth.OAuthScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class BlueskyCredentialTest {
    @Test
    fun legacyOAuthCredentialDefaultsToUnverifiedPdsAndUnknownNonce() =
        runTest {
            val credential: BlueskyCredential =
                BlueskyCredential.OAuthCredential(
                    baseUrl = "https://auth.example",
                    oAuthToken =
                        StoredOAuthToken(
                            accessToken = "access-old",
                            refreshToken = "refresh-old",
                            keyPair = DpopKeyPair.generateKeyPair().toStored(),
                            expiresIn = 10.minutes,
                            scopes = listOf(OAuthScope.AtProto),
                            subject = Did("did:plc:alice"),
                            nonce = "nonce-old",
                            clientId = "https://client.example/metadata.json",
                            pdsUrl = "https://auth.example",
                        ),
                    pdsUrlVerified = true,
                    pdsNonce = "pds-nonce",
                )
            val currentJson =
                BlueskyJson
                    .encodeToJsonElement(BlueskyCredential.serializer(), credential)
                    .jsonObject
            assertEquals(JsonPrimitive(true), currentJson["pdsUrlVerified"])
            assertEquals(JsonPrimitive("pds-nonce"), currentJson["pdsNonce"])

            val legacyJson = JsonObject(currentJson - "pdsUrlVerified" - "pdsNonce")
            val decoded =
                BlueskyJson.decodeFromJsonElement(
                    BlueskyCredential.serializer(),
                    legacyJson,
                ) as BlueskyCredential.OAuthCredential

            assertEquals(false, decoded.pdsUrlVerified)
            assertNull(decoded.pdsNonce)
            assertEquals("nonce-old", decoded.oAuthToken.nonce)
        }

    @Test
    fun oauthCredentialWithoutLoginTimeDecodesAsUnknown() =
        runTest {
            val credential: BlueskyCredential = oauthCredential(loggedInAtMillis = 1_700_000_000_000L)
            val currentJson =
                BlueskyJson
                    .encodeToJsonElement(BlueskyCredential.serializer(), credential)
                    .jsonObject
            assertEquals(JsonPrimitive(1_700_000_000_000L), currentJson["loggedInAtMillis"])

            val legacyJson = JsonObject(currentJson - "loggedInAtMillis")
            val decoded =
                BlueskyJson.decodeFromJsonElement(
                    BlueskyCredential.serializer(),
                    legacyJson,
                ) as BlueskyCredential.OAuthCredential

            assertNull(decoded.loggedInAtMillis)
            assertEquals("access-old", decoded.accessToken)
            assertNull(decoded.oAuthDaysLeftToExtend(nowMillis = 1_800_000_000_000L))
        }

    @Test
    fun oauthDaysLeftToExtendStartsThreeDaysBeforeExpiry() =
        runTest {
            val loggedInAt = 1_700_000_000_000L
            val credential = oauthCredential(loggedInAtMillis = loggedInAt)
            val expiresAt = loggedInAt + 14.days.inWholeMilliseconds

            assertNull(credential.oAuthDaysLeftToExtend(nowMillis = loggedInAt))
            assertNull(credential.oAuthDaysLeftToExtend(nowMillis = expiresAt - 3.days.inWholeMilliseconds - 1L))
            assertEquals(3, credential.oAuthDaysLeftToExtend(nowMillis = expiresAt - 3.days.inWholeMilliseconds))
            val twoDaysAndAnHourLeft = expiresAt - 2.days.inWholeMilliseconds - 1.hours.inWholeMilliseconds
            assertEquals(3, credential.oAuthDaysLeftToExtend(nowMillis = twoDaysAndAnHourLeft))
            assertEquals(1, credential.oAuthDaysLeftToExtend(nowMillis = expiresAt - 1.hours.inWholeMilliseconds))
            assertEquals(0, credential.oAuthDaysLeftToExtend(nowMillis = expiresAt))
            assertEquals(0, credential.oAuthDaysLeftToExtend(nowMillis = expiresAt + 1.days.inWholeMilliseconds))
        }

    @Test
    fun passwordCredentialNeverAsksToExtend() {
        val credential: BlueskyCredential =
            BlueskyCredential.Password(
                baseUrl = "https://bsky.social",
                accessToken = "access",
                refreshToken = "refresh",
            )

        assertNull(credential.oAuthDaysLeftToExtend(nowMillis = 1_800_000_000_000L))
    }

    private suspend fun oauthCredential(loggedInAtMillis: Long?): BlueskyCredential =
        BlueskyCredential.OAuthCredential(
            baseUrl = "https://auth.example",
            oAuthToken =
                StoredOAuthToken(
                    accessToken = "access-old",
                    refreshToken = "refresh-old",
                    keyPair = DpopKeyPair.generateKeyPair().toStored(),
                    expiresIn = 10.minutes,
                    scopes = listOf(OAuthScope.AtProto),
                    subject = Did("did:plc:alice"),
                    nonce = "nonce-old",
                    clientId = "https://client.example/metadata.json",
                    pdsUrl = "https://auth.example",
                ),
            pdsUrlVerified = true,
            loggedInAtMillis = loggedInAtMillis,
        )
}
