package dev.dimension.flare.data.platform

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

internal val BLUESKY_OAUTH_SESSION_LIFETIME: Duration = 14.days

internal val BLUESKY_OAUTH_EXTEND_WINDOW: Duration = 3.days

internal fun BlueskyCredential.oAuthDaysLeftToExtend(nowMillis: Long): Int? {
    if (this !is BlueskyCredential.OAuthCredential) return null
    val loggedInAt = loggedInAtMillis ?: return null
    val remainingMillis = loggedInAt + BLUESKY_OAUTH_SESSION_LIFETIME.inWholeMilliseconds - nowMillis
    if (remainingMillis > BLUESKY_OAUTH_EXTEND_WINDOW.inWholeMilliseconds) return null
    if (remainingMillis <= 0L) return 0
    val dayMillis = 1.days.inWholeMilliseconds
    return ((remainingMillis + dayMillis - 1) / dayMillis).toInt()
}
