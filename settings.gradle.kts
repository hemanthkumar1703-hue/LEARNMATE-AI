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

rootProject.name = "LearnMateAI"

include(":app")
include(":core:model")
include(":core:designsystem")
include(":core:datastore")
include(":core:database")
include(":core:data")
include(":core:ai")
include(":feature:onboarding")
include(":feature:home")
include(":feature:tutor")
include(":feature:pathways")
include(":feature:assessments")
include(":feature:analytics")
include(":feature:notes")
