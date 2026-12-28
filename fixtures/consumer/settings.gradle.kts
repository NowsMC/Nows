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

rootProject.name = "nows_consumer_fixture"

includeBuild("../..") {
    dependencySubstitution {
        val nowsVersion = providers.gradleProperty("nows_version").get()
        fun substituteNows(group: String, artifactId: String, projectPath: String) {
            substitute(module("$group:$artifactId:$nowsVersion")).using(project(projectPath))
            substitute(module("$group:$artifactId")).using(project(projectPath))
        }
        substituteNows("space.nows.modded", "core", ":core")
        substituteNows("space.nows.modded", "minecraft", ":minecraft")
        substituteNows("space.nows.modded", "runtime", ":runtime")
        substituteNows("space.nows", "nows-core", ":core")
        substituteNows("space.nows.modded.integration", "kdl", ":integrations:kdl")
        substituteNows("space.nows.modded.integration", "geb", ":integrations:geb")
        substituteNows("space.nows.modded.integration", "logging", ":integrations:logging")
        substituteNows("space.nows.modded.integration", "network", ":integrations:network")
        substituteNows("space.nows.modded.integration", "mixin", ":integrations:mixin")
        listOf("26.2", "26.1.2", "1.21.11", "1.21.1", "1.20.6", "1.20.1", "1.19.4", "1.19.2", "1.18.2", "1.17.1", "1.16.5", "1.16.4")
            .forEach {
                substituteNows("space.nows.modded.minecraft", "adapter-$it", ":mc:$it")
            }
    }
}
