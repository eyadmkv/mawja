pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Mawja"

include(":app")
include(":core:model")
include(":core:data")
include(":core:network")
include(":core:podcast")
include(":core:database")
include(":core:datastore")
include(":core:playback")
include(":core:ui")
include(":feature:home")
include(":feature:explore")
include(":feature:podcasts")
include(":feature:search")
include(":feature:favorites")
include(":feature:player")
include(":feature:settings")
