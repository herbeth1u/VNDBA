// Plugins resolve from Google Maven and Maven Central only. The Gradle Plugin Portal is not a repository of this
// build (ADR 0018, which replaces ADR 0017): `build-logic` does not apply `kotlin-dsl`, the only plugin that needed it.
pluginManagement {
    repositories {
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"

include(":convention")
