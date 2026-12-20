package org.vndba.data.vnlist.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class UlistFieldSetsTest {
    @Test
    fun listCardEqualsTheDocumentedString() {
        assertEquals(
            "id,added,lastmod,voted,vote,labels.id,labels.label,notes," +
                "vn.title,vn.alttitle,vn.titles.lang,vn.titles.title,vn.titles.latin,vn.titles.official," +
                "vn.titles.main,vn.olang,vn.image.thumbnail,vn.image.sexual,vn.image.violence,vn.image.dims," +
                "vn.released,vn.length,vn.length_minutes,vn.length_votes,vn.rating,vn.votecount",
            LIST_CARD.value,
        )
        assertFalse(LIST_CARD.value.any { it.isWhitespace() })
        assertFalse(LIST_CARD.value.split(',').any { it.isEmpty() })
    }

    @Test
    fun listSweepEqualsTheDocumentedString() {
        assertEquals("id,lastmod", LIST_SWEEP.value)
    }
}
