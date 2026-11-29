pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven {
            name = "GTNH Maven"
            url = uri("https://nexus.gtnewhorizons.com/repository/public/")
            mavenContent {
                includeGroup("com.gtnewhorizons")
                includeGroup("com.gtnewhorizons.retrofuturagradle")
            }
        }
        maven {
            name = "MorphismMC Maven"
            url = uri("https://repo.morphismmc.net/releases")
            mavenContent {
                includeGroup("net.morphismmc")
                includeGroup("net.morphismmc.jabel")
            }
        }
    }
}

plugins {
    // Automatic toolchain provisioning
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}

rootProject.name = rootProject.projectDir.name

require(JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_17)) {
    "This repository must be built with JDK 17 (current Gradle JVM: ${JavaVersion.current()})."
}
