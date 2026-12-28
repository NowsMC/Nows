pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://repo.spongepowered.org/repository/maven-public/")
    }
    includeBuild("../../repos/NowsGradlePlugin")
}

rootProject.name = "nows_consumer_fixture"

// Resolve the Nows artifacts that the plugin adds by coordinate from the working tree, without publishing.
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

        // The separately released Gradle plugin still uses these legacy coordinates
        // until its independent release is updated to the 12.x Maven catalog.
        substituteNows("space.nows", "nows-core", ":core")
        substituteNows("space.nows", "nows-minecraft", ":minecraft")
        substituteNows("space.nows", "nows-runtime", ":runtime")
        substituteNows("space.nows", "nows-integration-kdl", ":integrations:kdl")
        substituteNows("space.nows", "nows-integration-geb", ":integrations:geb")
        substituteNows("space.nows", "nows-integration-logging", ":integrations:logging")
        substituteNows("space.nows", "nows-integration-network", ":integrations:network")
        substituteNows("space.nows", "nows-integration-mixin", ":integrations:mixin")
        substituteNows("space.nows.modded.integration", "kdl", ":integrations:kdl")
        substituteNows("space.nows.modded.integration", "geb", ":integrations:geb")
        substituteNows("space.nows.modded.integration", "logging", ":integrations:logging")
        substituteNows("space.nows.modded.integration", "network", ":integrations:network")
        substituteNows("space.nows.modded.integration", "mixin", ":integrations:mixin")
        listOf("26.2", "26.1.2", "1.21.11", "1.21.1", "1.20.6", "1.20.1", "1.19.4", "1.19.2", "1.18.2", "1.17.1", "1.16.5", "1.16.4")
            .forEach {
                substituteNows("space.nows.modded.minecraft", "adapter-$it", ":mc:$it")
                substituteNows("space.nows", "nows-mc-$it", ":mc:$it")
            }
    }
}
