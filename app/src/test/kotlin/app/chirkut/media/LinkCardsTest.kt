package app.chirkut.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkCardsTest {
    @Test
    fun theFirstLinkOfAMessageIsFoundWithoutItsClosingDot() {
        assertEquals(
            "https://example.org/a?b=1",
            firstLink("See https://example.org/a?b=1. Then call me")
        )
    }

    @Test
    fun aMessageWithoutALinkHasNone() {
        assertNull(firstLink("The lift works again"))
    }

    @Test
    fun openGraphTagsGiveTheTitleSiteAndPicture() {
        val html = """
            <html><head>
            <meta property="og:title" content="Water off on Friday &amp; Saturday">
            <meta property="og:site_name" content="City News">
            <meta property="og:image" content="/pictures/pipe.jpg">
            <title>Ignored</title>
            </head></html>
        """.trimIndent()

        val facts = pageFacts(html, "https://news.example.org/story/1")

        assertEquals(
            PageFacts(
                "Water off on Friday & Saturday",
                "City News",
                "https://news.example.org/pictures/pipe.jpg"
            ),
            facts
        )
    }

    @Test
    fun withoutOpenGraphThePageTitleAndHostAreUsed() {
        val facts = pageFacts("<title> Market hours </title>", "https://www.example.org/")

        assertEquals(PageFacts("Market hours", "example.org", null), facts)
    }

    @Test
    fun aPageWithoutAnyTitleGetsNoCard() {
        assertNull(pageFacts("<html><body>hi</body></html>", "https://example.org/"))
    }
}
