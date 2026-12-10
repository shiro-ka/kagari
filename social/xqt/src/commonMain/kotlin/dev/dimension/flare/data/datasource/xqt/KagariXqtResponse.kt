package dev.dimension.flare.data.datasource.xqt

import de.jensklingenberg.ktorfit.Response
import dev.dimension.flare.data.network.xqt.model.Error

internal fun <T> Response<T>.requireSuccess(): Response<T> {
    check(isSuccessful) { "X request failed with HTTP $code" }
    return this
}

internal fun List<Error>?.requireNone(
    operation: String,
    tolerated: (Error) -> Boolean = { false },
) {
    val errors = orEmpty().filterNot(tolerated)
    check(errors.isEmpty()) { "X $operation failed: ${errors.first().message}" }
}
