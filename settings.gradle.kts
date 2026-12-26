pluginManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
    }
}

rootProject.name = "Zenkai-Video-Editor"

include(
    ":app",
    ":core:project",
    ":core:timeline",
    ":core:media",
    ":core:ingest",
    ":core:decode",
    ":core:preview",
    ":core:render",
    ":core:recovery",
    ":platform:android",
    ":integrations:zenkai-ecosystem",
)
