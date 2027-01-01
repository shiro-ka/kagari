package dev.dimension.flare.web.shared

import dev.dimension.flare.data.repository.LoginExpiredException
import dev.dimension.flare.data.repository.RequireReLoginException
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal fun kagariReloginJson(error: Throwable): JsonElement {
    val target =
        generateSequence(error) { it.cause }
            .take(8)
            .firstNotNullOfOrNull { cause ->
                when (cause) {
                    is LoginExpiredException -> cause.accountKey to cause.platformId
                    is RequireReLoginException -> cause.accountKey to cause.platformId
                    else -> null
                }
            } ?: return JsonNull
    val (accountKey: MicroBlogKey, platformId: String) = target
    return buildJsonObject {
        put("id", accountKey.id)
        put("host", accountKey.host)
        put("platformId", platformId)
    }
}
