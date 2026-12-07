package app.snackable

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiscoverUrlTest {
    @Test fun defaultTermUrls() {
        assertEquals("https://m.youtube.com/results?search_query=Rezept+shorts", searchUrl(SearchTarget.YOUTUBE, "Rezept"))
        assertEquals("https://www.tiktok.com/search?q=Rezept", searchUrl(SearchTarget.TIKTOK, "Rezept"))
        assertEquals("https://www.instagram.com/explore/tags/rezept/", searchUrl(SearchTarget.INSTAGRAM, "Rezept"))
    }

    @Test fun termIsTrimmedAndEncoded() {
        assertEquals("https://www.tiktok.com/search?q=schnelle+Pasta+%26+K%C3%A4se", searchUrl(SearchTarget.TIKTOK, "  schnelle Pasta & Käse "))
        assertEquals("https://m.youtube.com/results?search_query=schnelle+Pasta+shorts", searchUrl(SearchTarget.YOUTUBE, "schnelle Pasta"))
    }

    @Test fun instagramTagHasNoSpacesOrSymbols() {
        assertEquals("schnellepasta", instagramTag("Schnelle Pasta"))
        assertEquals("käsespätzle_2", instagramTag(" Käse-Spätzle #_2 "))
        assertEquals("https://www.instagram.com/explore/tags/k%C3%A4sesp%C3%A4tzle/", searchUrl(SearchTarget.INSTAGRAM, "Käse Spätzle"))
    }

    @Test fun nothingToSearchGivesNull() {
        for (t in SearchTarget.entries) {
            assertNull(searchUrl(t, ""))
            assertNull(searchUrl(t, "   "))
            assertNull(searchUrl(t, "!!! ---"))
        }
    }
}
