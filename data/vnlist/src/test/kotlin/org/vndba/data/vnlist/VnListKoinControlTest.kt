package org.vndba.data.vnlist

import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.verify

/**
 * QUAL-2: negative controls of the includes. A module that does not include what its classes need must fail, by
 * `verify()` and by `get()` (errata E9).
 *
 * `Module.verify()` does not look at a class whose constructor is internal (measured: `VnListRepository` passes
 * without its DataSource, `VnListDataSource` does not pass without its DAO). So the verify control uses the public
 * constructor of [VnListDataSource], and the resolve control uses the internal one of [VnListRepository].
 */
class VnListKoinControlTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToVerify() {
        // `VnListDataSource` needs `VnListDao`, which only the app defines: here nothing provides it.
        val withoutIncludes = module { singleOf(::VnListDataSource) }

        val failure = runCatching { withoutIncludes.verify() }.exceptionOrNull()

        assertTrue("verify() must fail without the includes, got $failure", failure != null)
    }

    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToResolve() {
        // The constructor is internal (`L2-I16`): only this module can name it.
        val withoutIncludes = module { singleOf(::VnListRepository) }
        val koin = koinApplication { modules(withoutIncludes) }.koin

        val failure = runCatching { koin.get<VnListRepository>() }.exceptionOrNull()

        assertTrue("get() must fail without the includes, got $failure", failure != null)
        koin.close()
    }
}
