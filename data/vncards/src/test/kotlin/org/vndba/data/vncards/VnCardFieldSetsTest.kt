package org.vndba.data.vncards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.vndba.data.vncards.remote.RANK_CARD

class VnCardFieldSetsTest {
    @Test
    fun rankCardEqualsTheDocumentedString() {
        assertEquals(
            "id,title,alttitle,olang,image.thumbnail,image.sexual,image.violence," +
                "released,rating,votecount,length_minutes,length",
            RANK_CARD.value,
        )
        assertFalse(RANK_CARD.value.any { it.isWhitespace() })
        assertFalse(RANK_CARD.value.split(',').any { it.isEmpty() })
    }
}
