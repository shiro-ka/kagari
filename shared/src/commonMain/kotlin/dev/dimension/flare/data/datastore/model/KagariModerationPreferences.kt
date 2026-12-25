package dev.dimension.flare.data.datastore.model

import kotlinx.serialization.Serializable

@Serializable
internal data class KagariModerationPreferences(
    val accounts: Map<String, String> = emptyMap(),
)
