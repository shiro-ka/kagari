package dev.dimension.flare.data.datastore

import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Single
import kotlin.native.HiddenFromObjC

@Single
@HiddenFromObjC
public class KagariModerationStore internal constructor(
    private val appDataStore: AppDataStore,
) {
    public suspend fun load(): Map<String, String> = appDataStore.kagariModerationStore.data.first().accounts

    public suspend fun save(
        accountKey: MicroBlogKey,
        value: String,
    ) {
        appDataStore.kagariModerationStore.updateData { it.copy(accounts = it.accounts + (accountKey.toString() to value)) }
    }
}
