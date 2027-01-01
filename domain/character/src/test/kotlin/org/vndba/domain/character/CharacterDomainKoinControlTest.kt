package org.vndba.domain.character

import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/** The negative control of `QUAL-2`: a Koin module that does not include what its classes need must fail. */
class CharacterDomainKoinControlTest {
    @Test
    fun negativeControlAModuleWithoutItsIncludesFailsToResolve() {
        val withoutIncludes =
            module {
                factoryOf(::ObserveCharacterPageUseCase)
                factoryOf(::RefreshCharacterPageUseCase)
            }
        val koin = koinApplication { modules(withoutIncludes) }.koin

        val failures =
            listOf(
                runCatching { koin.get<ObserveCharacterPageUseCase>() }.exceptionOrNull(),
                runCatching { koin.get<RefreshCharacterPageUseCase>() }.exceptionOrNull(),
            )

        assertTrue("get() must fail without the includes, got $failures", failures.all { it != null })
        koin.close()
    }
}
