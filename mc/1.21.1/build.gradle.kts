plugins {
    `java-library`
    id("space.nows.gradle")
}

val javaRelease = 21

val minecraftVersion = project.name

nows {
    minecraftVersion.set(project.name)
    loader.set(false)
}

dependencies {
    val mixin = "org.spongepowered:mixin:${providers.gradleProperty("mixin_version").get()}"
    compileOnly(project(":core"))
    compileOnly(project(":minecraft"))
    compileOnly(mixin)
    annotationProcessor(mixin)
    annotationProcessor("com.google.code.gson:gson:2.14.0")
    annotationProcessor("com.google.guava:guava:33.4.8-jre")
    listOf("asm", "asm-tree", "asm-commons", "asm-util").forEach { annotationProcessor("org.ow2.asm:$it:9.8") }
    api("com.squareup.moshi:moshi:${providers.gradleProperty("moshi_version").get()}")
    compileOnly("org.jspecify:jspecify:${providers.gradleProperty("jspecify_version").get()}")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaRelease)
}

tasks.jar {
    archiveBaseName.set("adapter-$minecraftVersion")
}
