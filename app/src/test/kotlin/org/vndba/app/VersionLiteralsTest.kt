package org.vndba.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * BUILD-7: `versionName` and `versionCode` are literals of `app/build.gradle.kts`, found by regular expressions
 * modelled on the ones of fdroidserver (`vnsearch_g`, `vcsearch_g`), and `versionCode = major * 10000 + minor * 100
 * + patch`. The same rules run in the Gradle task `checkVersionTag`, which also compares the release tag.
 */
class VersionLiteralsTest {
    // A unit test of `:app` runs in the module folder.
    private val buildFile = File("build.gradle.kts").readLines().filterNot { it.trim().startsWith("//") }

    private val versionName =
        buildFile
            .mapNotNull { Regex("""[Vv]ersionName[ \t]*=?[ \t]*(["'])(.*?)\1""").find(it)?.groupValues?.get(2) }
            .single()

    private val versionCode =
        buildFile
            .mapNotNull {
                Regex("""[Vv]ersionCode[ \t]*=?[ \t]*([0-9]+)""")
                    .find(it)
                    ?.groupValues
                    ?.get(1)
                    ?.toInt()
            }.single()

    @Test
    fun versionNameIsAThreePartLiteral() {
        assertEquals(true, Regex("""\d+\.\d+\.\d+""").matches(versionName))
    }

    @Test
    fun versionCodeFollowsTheFormula() {
        val (major, minor, patch) = versionName.split('.').map { it.toInt() }
        assertEquals(major * 10_000 + minor * 100 + patch, versionCode)
    }
}
