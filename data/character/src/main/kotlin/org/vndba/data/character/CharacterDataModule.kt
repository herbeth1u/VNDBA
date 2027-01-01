package org.vndba.data.character

import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.vndba.data.character.database.CharacterDatabaseDataSource
import org.vndba.data.character.remote.CharacterRemoteDataSource
import org.vndba.support.vndbclient.vndbClientModule

/**
 * The Koin module of `:data:character` (ARCH-MOD-9). `CharacterDao`, `Clock`, `AppDispatchers` and `ErrorReporter` are
 * provided by `:app`, which owns the database. Nothing here makes a request when it is created (`PROD-7`).
 */
val characterDataModule: Module =
    module {
        includes(vndbClientModule)
        singleOf(::CharacterDatabaseDataSource)
        singleOf(::CharacterRemoteDataSource)
        singleOf(::CharacterRepository)
    }
