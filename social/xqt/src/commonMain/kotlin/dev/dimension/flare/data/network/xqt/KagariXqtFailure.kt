package dev.dimension.flare.data.network.xqt

import dev.dimension.flare.common.decodeJson
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable

@Serializable
private data class XqtErrors(
    val errors: List<Detail> = emptyList(),
) {
    @Serializable
    data class Detail(
        val code: Int? = null,
        val message: String? = null,
    )
}

internal const val XQT_ALREADY_REQUESTED_TO_FOLLOW = 160
internal const val XQT_BLOCKED_FROM_FOLLOWING = 162
internal const val XQT_NOT_MUTING = 272

private val forbiddenActions =
    setOf(XQT_ALREADY_REQUESTED_TO_FOLLOW, XQT_BLOCKED_FROM_FOLLOWING, XQT_NOT_MUTING).map { it.toLong() }

internal fun isXqtLoginExpired(
    status: HttpStatusCode,
    code: Long?,
): Boolean = code == 215L || (status == HttpStatusCode.Forbidden && code !in forbiddenActions)

internal class XqtRequestException(
    val codes: List<Int?>,
    message: String,
) : IllegalStateException(message)

internal fun HttpClientConfig<*>.failOnXqtError() {
    HttpResponseValidator {
        validateResponse { response ->
            if (response.status.isSuccess()) return@validateResponse
            val errors = runCatching { response.bodyAsText().decodeJson<XqtErrors>().errors }.getOrDefault(emptyList())
            throw XqtRequestException(
                codes = errors.map { it.code },
                message = errors.firstNotNullOfOrNull { it.message } ?: "Twitter: ${response.status}",
            )
        }
    }
}
