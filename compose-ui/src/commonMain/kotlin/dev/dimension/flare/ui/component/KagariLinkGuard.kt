package dev.dimension.flare.ui.component

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.AnnotatedString

public fun interface KagariLinkGuard {
    public fun open(
        label: String,
        url: String,
        open: () -> Unit,
    )
}

public val LocalKagariLinkGuard: ProvidableCompositionLocal<KagariLinkGuard> =
    staticCompositionLocalOf { KagariLinkGuard { _, _, open -> open() } }

internal fun AnnotatedString.kagariLinkLabel(link: AnnotatedString.Range<String>): String {
    val links = getStringAnnotations(TAG_URL, 0, length).filter { it.item == link.item }.sortedBy { it.start }
    val index = links.indexOfFirst { it.start == link.start && it.end == link.end }
    if (index < 0) return substring(link.start, link.end)
    var first = index
    var last = index
    while (first > 0 && links[first - 1].end == links[first].start) first--
    while (last < links.lastIndex && links[last].end == links[last + 1].start) last++
    return substring(links[first].start, links[last].end)
}
