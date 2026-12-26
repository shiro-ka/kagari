package dev.dimension.flare.data.network.misskey

import dev.dimension.flare.common.decodeJson
import dev.dimension.flare.data.network.misskey.api.model.MisskeyException
import dev.dimension.flare.data.platform.MISSKEY_PLATFORM_ID
import dev.dimension.flare.data.repository.RequireReLoginException
import dev.dimension.flare.model.MicroBlogKey
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

internal fun HttpClientConfig<*>.failOnMisskeyError(accountKey: MicroBlogKey?) {
    HttpResponseValidator {
        validateResponse { response ->
            val failure =
                runCatching { response.bodyAsText().decodeJson<MisskeyException>() }
                    .getOrNull()
                    ?.takeIf { it.error != null }
            if (failure != null) {
                if (failure.error?.code == "PERMISSION_DENIED" && accountKey != null) {
                    throw RequireReLoginException(
                        accountKey = accountKey,
                        platformId = MISSKEY_PLATFORM_ID,
                    )
                }
                throw failure
            }
            if (!response.status.isSuccess()) error("Misskey: ${response.status}")
        }
    }
}
