pluginManagement {
    includeBuild("build-logic")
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
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "Foldscape"

// Application shell: DI graph, manifest, launcher activity.
include(":app")

// Pure domain types and algorithms. No Android dependencies.
include(":core:model")
include(":core:astro")

// Shared Compose theme and components.
include(":core:designsystem")

// Persistence and network.
include(":data:settings")
include(":data:weather")

// The rendering engine, from platform-free maths up to the paper renderer.
include(":engine:core")
include(":engine:theme")
include(":engine:gl")
include(":engine:paper")

// Bundled themes: JSON manifests, vector artwork and palettes.
include(":themes")

// Live wallpaper service and the stage that drives the engine.
include(":wallpaper")

// User-facing screens.
include(":feature:studio")
