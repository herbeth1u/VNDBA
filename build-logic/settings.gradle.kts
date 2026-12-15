// The kotlin-dsl plugin marker exists on the Gradle Plugin Portal only (ADR 0017). The Portal is
// restricted to the Gradle-owned group: everything else comes from Google Maven and Maven Central.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal {
            content { includeGroupByRegex("org\\.gradle(\\..*)?") }
        }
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
