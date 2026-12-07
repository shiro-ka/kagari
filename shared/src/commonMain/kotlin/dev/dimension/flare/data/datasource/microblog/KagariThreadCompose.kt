package dev.dimension.flare.data.datasource.microblog

import kotlinx.serialization.Serializable

@Serializable
public data class KagariPostedRef(
    val id: String,
    val cid: String? = null,
    val rootId: String? = null,
    val rootCid: String? = null,
)
