package dev.dimension.flare.ui.render

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KagariLinkCheckTest {
    private fun same(
        label: String,
        url: String,
    ) = assertEquals(false, kagariLinkMismatch(label, url), "$label -> $url")

    private fun different(
        label: String,
        url: String,
    ) = assertEquals(true, kagariLinkMismatch(label, url), "$label -> $url")

    @Test
    fun theSameSiteWrittenAnotherWayIsTheSame() {
        same("https://example.com/a", "https://example.com/a")
        same("example.com", "https://example.com/")
        same("Example.COM/path", "http://example.com/other")
        same("www.example.com", "https://example.com")
        same("example.com", "https://www.example.com/")
        same("https://example.com:443/a", "https://example.com/a")
        same("日本語.jp", "https://xn--wgv71a119e.jp/")
        same("https://xn--wgv71a119e.jp", "https://日本語.jp/")
        same("münchen.de", "https://xn--mnchen-3ya.de/")
    }

    @Test
    fun shortenedLabelsAreComparedUpToTheCut() {
        same("news.example.jp/article/12345…", "https://news.example.jp/article/1234567890")
        same("example.com/abc...", "https://example.com/abcdef")
        same("a-very-long-subdomain.exam…", "https://a-very-long-subdomain.example.com/")
        different("a-very-long-subdomain.exam…", "https://other.example.com/")
        same("pic.twitter.com/abc", "https://x.com/user/status/1/photo/1")
        same("twitter.com/user/status/1…", "https://x.com/user/status/1")
    }

    @Test
    fun anotherSiteIsDifferent() {
        different("https://example.com/news", "https://example.org/login")
        different("example.com", "https://evil.example.com/")
        different("evil.example.com", "https://example.com/")
        different("www.example.com", "https://example.com.evil.net/")
        different("詳しくは https://example.com へ", "https://evil.net/")
        different("https://example.com", "https://t.co/abc")
    }

    @Test
    fun misleadingLabelsAreDifferent() {
        different("example.com@evil.com", "https://evil.com/")
        different("https://example.com@evil.com/", "https://example.com@evil.com/")
        different("example.com", "https://exаmple.com/")
        different("https://example.com https://evil.com", "https://evil.com/")
        different("https://example.com https://evil.com", "https://example.com/")
        different("https://example.com\\@evil.com", "https://evil.com/")
    }

    @Test
    fun wordsAreNotSites() {
        same("こちら", "https://example.com/")
        same("Node.js", "https://nodejs.org/")
        same("README.md", "https://github.com/a/b")
        same("v1.2.3", "https://github.com/a/b/releases")
        same("@user.bsky.social", "https://bsky.app/profile/user.bsky.social")
        same("#example.com", "https://bsky.app/hashtag/example.com")
        same("続きを読む…", "https://example.com/")
        same("終わり。次へ", "https://example.com/")
        same("example.com", "mailto:info@example.org")
        same("example.com", "kagari://Something")
    }

    @Test
    fun theTargetIsSplitAroundItsHost() {
        assertEquals(KagariLinkTarget("https://", "example.org", "/login", null), kagariLinkTarget("https://example.org/login"))
        assertEquals(
            KagariLinkTarget("https://example.com@", "evil.com", "/", null),
            kagariLinkTarget("https://example.com@evil.com/"),
        )
        assertEquals("xn--exmple-4nf.com", kagariLinkTarget("https://exаmple.com/")?.asciiHost)
        assertNull(kagariLinkTarget("mailto:a@example.com"))
    }
}
