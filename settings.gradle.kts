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

// Dependencies between modules are declared with typesafe project accessors (BUILD-13).
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "VNDBA"

include(":app")
include(":feature:vnlist")
include(":feature:vndetails")
include(":feature:search")
include(":feature:explore")
include(":feature:settings")
include(":feature:login")
include(":feature:preferences")
include(":feature:welcome")
include(":domain:descriptionparser")
include(":domain:designsystem")
include(":domain:session")
include(":domain:telemetry")
include(":domain:web")
include(":domain:vnlist")
include(":domain:vndetails")
include(":domain:character")
include(":domain:release")
include(":domain:vnformatting")
include(":data:vnlist")
include(":data:session")
include(":data:preferences")
include(":data:telemetry")
include(":data:config")
include(":data:stats")
include(":data:vncards")
include(":data:vndetails")
include(":data:character")
include(":data:release")
include(":core:common")
include(":core:info")
include(":core:logging")
include(":core:logging-posthog")
include(":core:network")
include(":core:media")
include(":core:testing")
include(":core:ui")
include(":core:uitesting")
include(":support:vndbmodel")
include(":support:vndbclient")
include(":support:vndbtesting")
