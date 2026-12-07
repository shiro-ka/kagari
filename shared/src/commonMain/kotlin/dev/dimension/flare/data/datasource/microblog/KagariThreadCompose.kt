package dev.dimension.flare.data.datasource.microblog

import kotlinx.serialization.Serializable

@Serializable
public data class KagariPostedRef(
    val id: String,
    val cid: String? = null,
    val rootId: String? = null,
    val rootCid: String? = null,
)

internal fun ComposeData.kagariThreadItems(): List<ComposeData> {
    val first = copy(kagariThread = emptyList())
    return listOf(first) +
        kagariThread.map { post ->
            first.copy(
                content = post.content,
                language = post.language,
                medias = post.medias,
                sensitive = post.sensitive,
                spoilerText = post.spoilerText,
                kagariNoLinkCard = post.kagariNoLinkCard,
                poll = null,
                referenceStatus = null,
                kagariTokimekiPoll = null,
            )
        }
}

internal fun ComposeData.kagariAllMedias(): List<ComposeData.Media> = medias + kagariThread.flatMap { it.medias }

internal fun ComposeData.kagariWithAllMedias(all: List<ComposeData.Media>): ComposeData =
    kagariSplitMedias(all, kagariThread.map { it.medias.size })

internal fun ComposeData.kagariSplitMedias(
    all: List<ComposeData.Media>,
    threadCounts: List<Int>,
): ComposeData {
    require(threadCounts.size == kagariThread.size)
    var rest = all.drop(all.size - threadCounts.sum())
    return copy(
        medias = all.take(all.size - rest.size),
        kagariThread =
            kagariThread.zip(threadCounts) { post, count ->
                val own = rest.take(count)
                rest = rest.drop(count)
                post.copy(medias = own)
            },
    )
}
