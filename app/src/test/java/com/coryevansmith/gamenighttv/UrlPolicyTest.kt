package com.coryevansmith.gamenighttv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlPolicyTest {
    @Test
    fun `decide allows same host https and http`() {
        assertEquals(
            UrlPolicy.Action.AllowInApp,
            UrlPolicy.decide("https://coryevansmith.github.io/family-christmas-jeopardy/")
        )
        assertEquals(
            UrlPolicy.Action.AllowInApp,
            UrlPolicy.decide("http://coryevansmith.github.io/family-christmas-jeopardy/jeopardy.html")
        )
    }

    @Test
    fun `decide allows subdomains of allowed host`() {
        assertEquals(
            UrlPolicy.Action.AllowInApp,
            UrlPolicy.decide("https://sub.coryevansmith.github.io/page")
        )
    }

    @Test
    fun `decide opens external http and https urls`() {
        assertEquals(
            UrlPolicy.Action.OpenExternal,
            UrlPolicy.decide("https://www.walmart.com/ip/12345")
        )
        assertEquals(
            UrlPolicy.Action.OpenExternal,
            UrlPolicy.decide("https://evilcoryevansmith.github.io/phish")
        )
    }

    @Test
    fun `decide blocks non-http schemes, blank, and malformed urls`() {
        assertEquals(UrlPolicy.Action.Block, UrlPolicy.decide("javascript:alert(1)"))
        assertEquals(UrlPolicy.Action.Block, UrlPolicy.decide("file:///etc/passwd"))
        assertEquals(UrlPolicy.Action.Block, UrlPolicy.decide("data:text/html,hi"))
        assertEquals(UrlPolicy.Action.Block, UrlPolicy.decide(""))
        assertEquals(UrlPolicy.Action.Block, UrlPolicy.decide("   "))
        assertEquals(UrlPolicy.Action.Block, UrlPolicy.decide(null))
        assertEquals(UrlPolicy.Action.Block, UrlPolicy.decide("ht tp://bad url"))
        assertEquals(UrlPolicy.Action.Block, UrlPolicy.decide("https:///no-host"))
    }

    @Test
    fun `isHubRoot matches root and test mode with or without trailing slash and index`() {
        assertTrue(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy"))
        assertTrue(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/"))
        assertTrue(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/index.html"))
        assertTrue(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/test"))
        assertTrue(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/test/"))
        assertTrue(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/test/index.html"))
        assertTrue(UrlPolicy.isHubRoot(null))
        assertTrue(UrlPolicy.isHubRoot(""))
    }

    @Test
    fun `isHubRoot rejects game pages, fragments, and query params`() {
        assertFalse(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/jeopardy.html"))
        assertFalse(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/test/feud.html"))
        assertFalse(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/#section"))
        assertFalse(UrlPolicy.isHubRoot("https://coryevansmith.github.io/family-christmas-jeopardy/?mode=test"))
        assertFalse(UrlPolicy.isHubRoot("ht tp://bad url"))
    }
}
