package dev.dimension.flare.ui.model.mapper

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KagariWebLinkTest {
    @Test
    fun onlyWebLinksAreLinked() {
        assertTrue("https://example.com/a".kagariIsWebLink())
        assertTrue("HTTP://example.com".kagariIsWebLink())
        assertFalse("flare-event://0a0b".kagariIsWebLink())
        assertFalse("kagari://pin".kagariIsWebLink())
        assertFalse("javascript:alert(1)".kagariIsWebLink())
    }
}
