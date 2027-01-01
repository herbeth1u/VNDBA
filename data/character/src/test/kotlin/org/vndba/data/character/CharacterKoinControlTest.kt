package org.vndba.data.character

import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.vndba.data.character.database.CharacterDatabaseDataSource

/**
 * QUAL-2: negative controls of the includes. A module that does not include what its classes need must fail.
 * `Module.verify()` ignores a class whose constructor is internal (errata E9 of lot L2), and every class of this module
 * that needs an include has an internal constructor, so both controls resolve with `get()` (ARCH-MOD-12).
 */
class CharacterKoinControlTest {
    @Test
    fun negativeControlTheDatabaseSourceWithoutItsDaoFailsToResolve() {
        // `CharacterDatabaseDataSource` needs `CharacterDao` and `Clock`, which only the app defines.
        val withoutDao = module { singleOf(::CharacterDatabaseDataSource) }
        val koin = koinApplication { modules(withoutDao) }.koin

        val failure = runCatching { koin.get<CharacterDatabaseDataSource>() }.exceptionOrNull()

        assertTrue("get() must fail without the DAO, got $failure", failure != null)
        koin.close()
    }

    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToResolve() {
        // The constructor is internal (`L2-I16`): only this module can name it.
        val withoutIncludes = module { singleOf(::CharacterRepository) }
        val koin = koinApplication { modules(withoutIncludes) }.koin

        val failure = runCatching { koin.get<CharacterRepository>() }.exceptionOrNull()

        assertTrue("get() must fail without the includes, got $failure", failure != null)
        koin.close()
    }
}
