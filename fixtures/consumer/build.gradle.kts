plugins {
    id("space.nows.gradle")
}

group = "space.nows.fixture"
version = providers.gradleProperty("mod_version").get()

nows {
    minecraftVersion.set(providers.gradleProperty("minecraft_version"))
    modProperties.put("modId", "nows_consumer_fixture")
    modProperties.put("modName", "Nows Consumer Fixture")
    modProperties.put("modVersion", version.toString())
    modProperties.put("nowsVersion", providers.gradleProperty("nows_version"))
}

repositories {
    maven("https://repo.spongepowered.org/repository/maven-public/")
    maven("https://jitpack.io") { content { includeGroup("com.github.kdl-org") } }
}

dependencies {
    val nows = providers.gradleProperty("nows_version").get()
    val adapter = providers.gradleProperty("minecraft_version").get()
    compileOnly("space.nows.nows-loader:core:$nows")
    compileOnly("space.nows.nows-loader:minecraft:$nows")
    compileOnly("space.nows.nows-loader.minecraft:adapter-$adapter:$nows")
    listOf("kdl", "geb", "logging", "network").forEach {
        compileOnly("space.nows.nows-loader.integration:$it:$nows")
    }
    annotationProcessor("foo.zaaarf.geb:processor:0.4.9")
}

sourceSets.main {
    java.srcDir("src/verification/java")
}
