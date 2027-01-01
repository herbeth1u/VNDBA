package org.vndba.data.release

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.vndba.core.network.NetworkJson
import org.vndba.core.testing.fixture
import org.vndba.data.release.remote.ReleaseDto
import org.vndba.support.vndbclient.VndbPage

/**
 * Every DTO of `:data:release` decodes a fixture in which each declared-nullable value is `null` and each nullable element is `null`
 * (L3-I21, `docs/api/dto-nullability.md`). `NetworkJson` coerces an explicit `null` of a property that has a default, so
 * every assertion checks that the decoded value is `null` and not a substitute.
 */
class DtoNullabilityTest {
    private fun release(): ReleaseDto = NetworkJson.decodeFromString<VndbPage<ReleaseDto>>(fixture("edge-releases-nulls.json")).results.single()

    @Test
    fun aReleaseDecodesWithEveryNullableValueNull() {
        val release = release()

        assertNull(release.alttitle)
        assertNull(release.released)
        assertNull(release.minage)
        assertNull(release.patch)
        assertNull(release.freeware)
        assertNull(release.uncensored)
        assertNull(release.official)
        assertNull(release.hasEro)
        assertNull(release.voiced)
        assertNull(release.resolution)
        assertNull(release.engine)
        assertNull(release.gtin)
        assertNull(release.catalog)
        assertNull(release.notes)
        val language = release.languages.single()
        assertNull(language.title)
        assertNull(language.latin)
        assertNull(language.mtl)
        assertNull(language.main)
        assertNull(release.media.single().qty)
        assertNull(release.vns.single().rtype)
        val producer = release.producers.single()
        assertNull(producer.name)
        assertNull(producer.original)
        assertNull(producer.developer)
        assertNull(producer.publisher)
        val link = release.extlinks.single()
        assertNull(link.label)
        assertNull(link.name)
        assertNull(link.id)
        val image = release.images.single()
        assertNull(image.id)
        assertNull(image.url)
        assertNull(image.thumbnail)
        assertNull(image.dims)
        assertNull(image.thumbnailDims)
        assertNull(image.sexual)
        assertNull(image.violence)
        assertNull(image.votecount)
        assertNull(image.type)
        assertNull(image.photo)
        assertNull(image.vn)
        assertEquals("a null list is an empty list", emptyList<String>(), image.languages)
    }
}
