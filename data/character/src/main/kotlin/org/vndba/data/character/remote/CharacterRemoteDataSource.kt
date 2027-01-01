package org.vndba.data.character.remote

import kotlinx.coroutines.flow.Flow
import org.vndba.support.vndbclient.CharacterIdFilter
import org.vndba.support.vndbclient.CharacterSort
import org.vndba.support.vndbclient.VnOfFilter
import org.vndba.support.vndbclient.VndbApi
import org.vndba.support.vndbclient.VndbPage
import org.vndba.support.vndbclient.characterQuery
import org.vndba.support.vndbmodel.CharacterId
import org.vndba.support.vndbmodel.VnId

private const val PAGE_SIZE = 100

internal class CharacterRemoteDataSource(
    private val api: VndbApi,
) {
    /** [CHARACTER_DETAILS], filter `["vn","=",["id","=",id]]`, sort `id`, 100 results per page. */
    fun characterPages(id: VnId): Flow<VndbPage<CharacterDto>> =
        api.pages<CharacterDto>(
            characterQuery(CHARACTER_DETAILS, VnOfFilter(id), CharacterSort.Id, false, PAGE_SIZE, 1),
        )

    /** [CHARACTER_DETAILS], filter `["id","=",id]`, 1 result; null when `results` is empty. */
    suspend fun fetchCharacter(id: CharacterId): CharacterDto? =
        api
            .query<CharacterDto>(
                characterQuery(CHARACTER_DETAILS, CharacterIdFilter(id), CharacterSort.Id, false, 1, 1),
            ).results
            .firstOrNull()
}
