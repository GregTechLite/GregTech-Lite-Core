// Ktlint 1.8 artifacts are compiled with Kotlin 2.2, so this included build uses a matching compiler.
plugins {
    kotlin("jvm") version "2.2.21"
}

group = "gregtechlite.gtlitecore"
version = "1.0.0"

kotlin {
    jvmToolchain(21)
}

repositories {
    mavenCentral()
}

// Keep this aligned with ktlintCli in the root version catalog.
val ktlintVersion = "1.8.0"

dependencies {
    implementation("com.pinterest.ktlint:ktlint-rule-engine-core:$ktlintVersion")
    implementation("com.pinterest.ktlint:ktlint-cli-ruleset-core:$ktlintVersion")

    testImplementation("com.pinterest.ktlint:ktlint-test:$ktlintVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:5.14.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.14.1")
    testRuntimeOnly("org.slf4j:slf4j-simple:2.0.17")
}

tasks.test {
    useJUnitPlatform()
}
