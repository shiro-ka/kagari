package dev.dimension.flare.ui.render

import kotlin.native.HiddenFromObjC

@HiddenFromObjC
public data class KagariLinkTarget(
    val before: String,
    val host: String,
    val after: String,
    val asciiHost: String?,
)

@HiddenFromObjC
public fun kagariLinkMismatch(
    label: String,
    url: String,
): Boolean {
    val target = kagariAuthority(url)?.host?.kagariComparableHost() ?: return false
    return kagariShownAuthorities(label).any { shown ->
        shown.pretendsToBeAnotherSite || !shown.pointsTo(target)
    }
}

@HiddenFromObjC
public fun kagariLinkTarget(url: String): KagariLinkTarget? {
    val authority = kagariAuthority(url) ?: return null
    val start = url.indexOf(authority.host, startIndex = url.indexOf("//") + 2 + authority.userInfoLength)
    if (start < 0) return null
    val ascii = authority.host.kagariAsciiHost()
    return KagariLinkTarget(
        before = url.substring(0, start),
        host = authority.host,
        after = url.substring(start + authority.host.length),
        asciiHost = ascii.takeIf { it != authority.host.lowercase() },
    )
}

private class KagariAuthority(
    val host: String,
    val userInfoLength: Int,
    val pretendsToBeAnotherSite: Boolean,
    val truncated: Boolean,
) {
    fun pointsTo(target: String): Boolean {
        val shown = host.kagariComparableHost()
        return if (truncated) target.startsWith(shown) else target == shown
    }
}

private val kagariScheme = Regex("^https?://", RegexOption.IGNORE_CASE)
private val kagariShownUrl = Regex("(?:https?://|(?<![\\p{L}\\p{N}.@/-])www\\.)[^\\s<>\"'「」『』（）()【】、。]+", RegexOption.IGNORE_CASE)
private val kagariBareDomain = Regex("^[\\p{L}\\p{N}-]+(?:\\.[\\p{L}\\p{N}-]+)*\\.(?:\\p{L}{2,}|xn--[a-z0-9-]+)$", RegexOption.IGNORE_CASE)
private val kagariTwitterHosts = setOf("x.com", "twitter.com", "mobile.twitter.com", "pic.twitter.com", "pic.x.com")
private val kagariFileExtensions =
    setOf("js", "ts", "tsx", "jsx", "md", "py", "rs", "sh", "kt", "go", "cs", "html", "htm", "css", "json", "txt", "pdf", "zip", "png", "jpg", "jpeg", "gif", "webp", "mp3", "mp4", "mov")

private fun kagariAuthority(url: String): KagariAuthority? {
    val scheme = kagariScheme.find(url.trim()) ?: return null
    return kagariParseAuthority(url.trim().substring(scheme.range.last + 1))
}

private fun kagariParseAuthority(text: String): KagariAuthority? {
    val authority = text.takeWhile { it !in "/?#\\" }
    val userInfo = authority.substringBeforeLast('@', missingDelimiterValue = "")
    val hostAndPort = authority.substringAfterLast('@')
    val truncated = authority.length == text.length && (hostAndPort.endsWith("…") || hostAndPort.endsWith("..."))
    val host = hostAndPort.trimEnd('…').let { if (truncated) it.trimEnd('.') else it }.substringBefore(':')
    if (host.isBlank()) return null
    return KagariAuthority(
        host = host,
        userInfoLength = if ('@' in authority) userInfo.length + 1 else 0,
        pretendsToBeAnotherSite = '.' in userInfo,
        truncated = truncated,
    )
}

private fun kagariShownAuthorities(label: String): List<KagariAuthority> {
    val shown = label.trim()
    val urls =
        kagariShownUrl
            .findAll(shown)
            .mapNotNull { kagariParseAuthority(it.value.replace(kagariScheme, "")) }
            .toList()
    if (urls.isNotEmpty()) return urls
    if (shown.isEmpty() || shown.first() in "@#!" || shown.any { it.isWhitespace() }) return emptyList()
    val authority = kagariParseAuthority(shown) ?: return emptyList()
    val host = authority.host
    if (!authority.truncated && !kagariBareDomain.matches(host)) return emptyList()
    if (authority.truncated && !Regex("[\\p{L}\\p{N}-]+\\.[\\p{L}\\p{N}.-]+").matches(host)) return emptyList()
    val hasPath = shown.any { it in "/?#" }
    if (!hasPath && host.substringAfterLast('.').lowercase() in kagariFileExtensions) return emptyList()
    return listOf(authority)
}

private fun String.kagariComparableHost(): String {
    val host = kagariAsciiHost().removePrefix("www.")
    return if (host in kagariTwitterHosts) "x.com" else host
}

private fun String.kagariAsciiHost(): String =
    lowercase()
        .replace('。', '.')
        .replace('．', '.')
        .replace('｡', '.')
        .trimEnd('.')
        .split('.')
        .joinToString(".") { part -> if (part.all { it.code < 128 }) part else "xn--" + kagariPunycode(part) }

private fun kagariPunycode(text: String): String {
    val points = mutableListOf<Int>()
    var index = 0
    while (index < text.length) {
        val high = text[index++]
        if (high.isHighSurrogate() && index < text.length && text[index].isLowSurrogate()) {
            points += 0x10000 + ((high.code - 0xD800) shl 10) + (text[index++].code - 0xDC00)
        } else {
            points += high.code
        }
    }
    val output = StringBuilder()
    points.filter { it < 128 }.forEach { output.append(it.toChar()) }
    val basic = output.length
    if (basic > 0) output.append('-')
    var next = 128
    var delta = 0
    var bias = 72
    var handled = basic
    while (handled < points.size) {
        val smallest = points.filter { it >= next }.min()
        delta += (smallest - next) * (handled + 1)
        next = smallest
        for (point in points) {
            if (point < next) delta++
            if (point != next) continue
            var rest = delta
            var base = 36
            while (true) {
                val threshold = (base - bias).coerceIn(1, 26)
                if (rest < threshold) break
                output.append(kagariPunycodeDigit(threshold + (rest - threshold) % (36 - threshold)))
                rest = (rest - threshold) / (36 - threshold)
                base += 36
            }
            output.append(kagariPunycodeDigit(rest))
            bias = kagariPunycodeBias(delta, handled + 1, first = handled == basic)
            delta = 0
            handled++
        }
        delta++
        next++
    }
    return output.toString()
}

private fun kagariPunycodeDigit(value: Int): Char = if (value < 26) 'a' + value else '0' + (value - 26)

private fun kagariPunycodeBias(
    delta: Int,
    count: Int,
    first: Boolean,
): Int {
    var rest = if (first) delta / 700 else delta / 2
    rest += rest / count
    var bias = 0
    while (rest > 455) {
        rest /= 35
        bias += 36
    }
    return bias + 36 * rest / (rest + 38)
}
