pluginManagement {
    val nowsMavenBaseUrl = providers.gradleProperty("nows_maven_base_url")
        .orElse("https://files.nows.space/maven")
        .get()
    val nowsGradlePluginVersion = providers.gradleProperty("nows_gradle_plugin_version").get()

    repositories {
        maven { url = uri(nowsMavenBaseUrl) }
        gradlePluginPortal()
        mavenCentral()
        maven("https://repo.spongepowered.org/repository/maven-public/")
    }

    plugins {
        id("space.nows.gradle") version "${nowsGradlePluginVersion}"
    }
}

rootProject.name = "Nows"

include(
    "core",
    "minecraft",
    "mc:26.2",
    "mc:26.1.2",
    "mc:1.21.11",
    "mc:1.21.1",
    "mc:1.20.6",
    "mc:1.20.1",
    "mc:1.19.4",
    "mc:1.19.2",
    "mc:1.18.2",
    "mc:1.17.1",
    "mc:1.16.5",
    "mc:1.16.4",
    "integrations:kdl",
    "integrations:geb",
    "integrations:logging",
    "integrations:network",
    "integrations:mixin",
    "runtime"
)
