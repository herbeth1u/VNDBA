package org.vndba.domain.vnlist

import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/** QUAL-2: `AppModuleTest` resolves the real module; here, a module that does not include what it needs fails. */
class VnListDomainKoinControlTest {
    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToResolve() {
        val withoutIncludes = module { factoryOf(::SyncVnListUseCase) }
        val koin = koinApplication { modules(withoutIncludes) }.koin

        val failure = runCatching { koin.get<SyncVnListUseCase>() }.exceptionOrNull()

        assertTrue("get() must fail without the includes, got $failure", failure != null)
        koin.close()
    }
}
