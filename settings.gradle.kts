pluginManagement {
    includeBuild("build-logic")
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
}

rootProject.name = "VNDBA"

include(":app")
include(":feature:vnlist")
include(":domain:designsystem")
include(":data:vnlist")
include(":core:common")
