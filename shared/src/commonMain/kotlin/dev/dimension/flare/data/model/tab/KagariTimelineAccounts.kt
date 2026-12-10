package dev.dimension.flare.data.model.tab

import dev.dimension.flare.di.koinGet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

public fun UiTimelineTabItem.kagariHasMultipleAccounts(): Boolean =
    runCatching { koinGet<TimelineResolver>().accountKeys(this).size > 1 }.getOrDefault(false)

public fun UiTimelineTabItem.kagariRealtimeSignal(): Flow<Unit> =
    runCatching { koinGet<TimelineResolver>().kagariRealtimeSignal(this) }.getOrDefault(emptyFlow())
