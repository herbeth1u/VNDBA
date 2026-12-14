package org.vndba.app

import org.koin.dsl.module

/**
 * The root Koin module. `:app` includes only the top-level modules of the others (ARCH-MOD-9); each Gradle module
 * owns one Koin module and `includes` what it needs.
 */
val appModule = module {}
