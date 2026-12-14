import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/**
 * The JDK version of the whole build (BUILD-3). `gradle/gradle-daemon-jvm.properties` is the single source of truth;
 * `providers.fileContents` keeps the read safe for the configuration cache.
 */
internal val Project.jdkVersion: Int
    get() =
        providers
            .fileContents(rootProject.layout.projectDirectory.file("gradle/gradle-daemon-jvm.properties"))
            .asText
            .map { text ->
                Regex("^toolchainVersion=(\\d+)\\s*$", RegexOption.MULTILINE)
                    .find(text)
                    ?.groupValues
                    ?.get(1)
                    ?.toInt()
                    ?: error("gradle/gradle-daemon-jvm.properties has no line 'toolchainVersion=<number>'")
            }.get()
