package org.vndba.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.feature.vndetails.VnDetailsKey
import org.vndba.support.vndbmodel.VnId

/** Which addresses of VNDB are pages of the app (ARCH-NAV-15). */
class DeepLinksTest {
    /** `LP-I7`. */
    @Test
    fun onlyThePagesOfVisualNovelsHaveAKey() {
        val pagesOfV17 =
            listOf(
                "https://vndb.org/v17",
                "http://vndb.org/v17",
                "HTTPS://VNDB.ORG/v17",
                "https://www.vndb.org/v17",
                "http://www.vndb.org/v17",
                "https://vndb.org/v17/",
                "https://vndb.org/v17?view=1#top",
                "https://vndb.org/v17#staff",
            )
        for (link in pagesOfV17) assertEquals(link, VnDetailsKey(VnId(17)), deepLinkKey(link))

        val others =
            listOf(
                "https://vndb.org/v17/chars",
                "https://vndb.org/v17/tags",
                "https://vndb.org/v17.3",
                "https://vndb.org/v17//",
                "https://vndb.org/c17",
                "https://vndb.org/v",
                "https://vndb.org/v0",
                "https://vndb.org/v017",
                "https://vndb.org/V17",
                "https://vndb.org/",
                // Over `Int.MAX_VALUE`.
                "https://vndb.org/v99999999999",
                "https://beta.vndb.org/v17",
                "https://vndb.org.example/v17",
                "ftp://vndb.org/v17",
                "/v17",
            )
        for (link in others) assertNull(link, deepLinkKey(link))
    }
}
