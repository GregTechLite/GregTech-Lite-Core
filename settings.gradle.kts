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
    }
}

plugins {
    // Automatic toolchain provisioning
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}

rootProject.name = rootProject.projectDir.name

includeBuild("ktlint-rules") {
    dependencySubstitution {
        substitute(module("gregtechlite.gtlitecore:ktlint-rules")).using(project(":"))
    }
}

require(JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_21)) {
    "This repository must be built with JDK 21 (current Gradle JVM: ${JavaVersion.current()})."
}
