package dev.dimension.flare.data.network.bluesky

import sh.christian.ozone.api.response.AtpResponse

internal fun <T : Any> AtpResponse<T>.requireSuccess(): T =
    when (this) {
        is AtpResponse.Success -> response
        is AtpResponse.Failure -> throw IllegalArgumentException(error?.message ?: error?.error ?: "Request failed: $statusCode")
    }
