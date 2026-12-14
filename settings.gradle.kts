pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // One node per version group and loader: "<group>-<loader>", built against the Minecraft version given.
        fun node(group: String, loader: String, version: String = group) =
            version("$group-$loader", version).buildscript("build.$loader.gradle.kts")
        // Fabric 26.3 only for now; the other versions and NeoForge come later (copy the node lines from osmium-utils).
        node("26.3", "fabric")
        vcsVersion = "26.3-fabric"
    }
}

rootProject.name = "osmium-pvp-utils"
