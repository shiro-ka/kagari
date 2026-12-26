package dev.dimension.flare.data.network.pixiv

import dev.dimension.flare.common.decodeJson
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class PixivErrorResponse(
    val error: Error? = null,
) {
    @Serializable
    data class Error(
        @SerialName("user_message")
        val userMessage: String? = null,
        val message: String? = null,
    )
}

internal fun HttpClientConfig<*>.failOnPixivError() {
    HttpResponseValidator {
        validateResponse { response ->
            if (response.status.isSuccess()) return@validateResponse
            val detail = runCatching { response.bodyAsText().decodeJson<PixivErrorResponse>().error }.getOrNull()
            error(
                detail?.userMessage?.takeIf { it.isNotBlank() }
                    ?: detail?.message?.takeIf { it.isNotBlank() }
                    ?: "pixiv: ${response.status}",
            )
        }
    }
}
