package dev.dimension.flare.data.datasource.xqt

import de.jensklingenberg.ktorfit.Response
import dev.dimension.flare.data.network.xqt.XqtRequestException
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

internal suspend fun ignoringXqtErrors(
    vararg alreadyDone: Int,
    request: suspend () -> Unit,
) {
    try {
        request()
    } catch (failure: XqtRequestException) {
        if (failure.codes.isEmpty() || failure.codes.any { it !in alreadyDone.toList() }) throw failure
    }
}
