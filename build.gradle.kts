import org.gradle.api.internal.artifacts.dependencies.DependencyVariant
import org.jetbrains.dokka.gradle.DokkaTask
import org.jetbrains.gradle.ext.Gradle
import org.jetbrains.gradle.ext.compiler
import org.jetbrains.gradle.ext.runConfigurations
import org.jetbrains.gradle.ext.settings
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jlleitschuh.gradle.ktlint.KtlintExtension
import kotlin.reflect.KProperty

plugins {
    id("java")
    id("java-library")
    kotlin("jvm") version libs.versions.kotlin.get()
    id("maven-publish")
    id("eclipse")
    alias(libs.plugins.ideaExt)
    alias(libs.plugins.retrofuturaGradle)
    alias(libs.plugins.curseGradle)
    alias(libs.plugins.dokka)
    alias(libs.plugins.shadow)
    alias(libs.plugins.ktlint)
}

// region Gradle Properties

val Project.modGroup by StringDelegator()
val Project.modId by StringDelegator()
val Project.modName by StringDelegator()
val Project.modVersion by StringDelegator()

val Project.minecraftVersion: String by StringDelegator()
val Project.userName: String by StringDelegator()

val Project.usesMixins: String by StringDelegator()
val Project.usesAccessTransformer: String by StringDelegator()
val Project.usesCoreMod: String by StringDelegator()
val Project.includeMod: String by StringDelegator()
val Project.coreModPluginPath: String by StringDelegator()

val Project.generateTokenPath: String by StringDelegator()

class StringDelegator {
    operator fun getValue(thisRef: Project, property: KProperty<*>): String
        = thisRef.findProperty(property.name)?.toString() ?: error("Property '${property.name}' not found in gradle.properties")
}

// endregion

// region Repository

val embed = "embed"

group = modGroup
version = modVersion

@Suppress("UnstableApiUsage")
configurations {
    val embed = create(embed)
    implementation {
        extendsFrom(embed)
    }
}

// endregion

// region Java/Kotlin Toolchain

java {
    toolchain {
        // Jabel downgrades modern Java syntax to Java 8 bytecode, so javac must run on JDK 17+.
        languageVersion.set(JavaLanguageVersion.of(21))
        // Azul covers the most platforms for Java toolchains, crucially including MacOS arm64.
        vendor.set(JvmVendorSpec.AZUL)
    }
    // IDE source language level, the emitted classfiles are pinned to Java 8 by options.release below.
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_1_8
}

kotlin {
    // Kotlin compiler runs on Java 21, but targets Java 8.
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_1_8)
        freeCompilerArgs.add("-Xjdk-release=8")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // Jabel only activates with `--release 8`, RFG's Java 8 javac tasks cannot accept it.
    if (javaCompiler.get().metadata.languageVersion >= JavaLanguageVersion.of(9)) {
        options.release.set(8)
    }
}

sourceSets {
    main {
        java {
            srcDir("src/main/java")
        }
        kotlin {
            srcDir("src/main/kotlin")
        }
    }
}

// endregion

// region Minecraft

minecraft {
    mcVersion.set(minecraftVersion)

    mcpMappingChannel.set("stable")
    mcpMappingVersion.set("39")

    // Set username here, the UUID will be looked up automatically.
    username.set(userName)

    // Add various JVM arguments for runtime.
    val args = mutableListOf<String>()
    // Enable assertions for the mod group.
    args += "-ea:${modGroup}"
    // Initialize core mod and mixins when its enabled.
    if (usesCoreMod.toBoolean()) {
        args += "-Dfml.coreMods.load=$coreModPluginPath"
    }
    if (usesMixins.toBoolean()) {
        args += "-Dmixin.hotSwap=true"
        args += "-Dmixin.checks.interfaces=true"
        args += "-Dmixin.debug.export=true"
    }
    // Add colored line support for the terminal in development environment.
    args += "-Dterminal.jline=true"
    extraRunJvmArguments.addAll(args)

    // Include and use AT files in dependencies.
    useDependencyAccessTransformers.set(true)

    // Inner parameter name and value by RFG injectedTags task.
    injectedTags.put("MOD_VERSION", modVersion)
    injectedTags.put("MOD_ID", modId)
    injectedTags.put("MOD_NAME", modName)
}

// endregion

// region Repositories & Dependencies

repositories {
    maven {
        name = "CleanroomMC Maven"
        url = uri("https://maven.cleanroommc.com")
    }
    maven {
        name = "SpongePowered Maven"
        url = uri("https://repo.spongepowered.org/maven")
    }
    maven {
        name = "CurseMaven"
        url = uri("https://cursemaven.com")
        content {
            includeGroup("curse.maven")
        }
    }
    maven {
        name = "BlameJared Maven"
        url = uri("https://maven.blamejared.com")
    }
    maven {
        name = "GTCEu Maven"
        url = uri("https://maven.gtceu.com")
    }
    maven {
        name = "MorphismMC Maven"
        url = uri("https://repo.morphismmc.net/releases")
        content {
            includeGroup("net.morphismmc")
        }
    }
    mavenCentral()
}

dependencies {
    annotationProcessor(libs.jabel)

    if (usesMixins.toBoolean()) {
        annotationProcessor(libs.asm)
        annotationProcessor(libs.guava)
        annotationProcessor(libs.gson)
        val mixinBooter = modUtils.enableMixins(libs.mixinBooter, "mixins.${modId}.refmap.json") as Provider<*>
        api(mixinBooter) {
            isTransitive = false
        }
        annotationProcessor(mixinBooter) {
            isTransitive = false
        }
    }

    implementation(libs.forgelin) {
        exclude("net.minecraftforge")
    }

    implementation(libs.modularui) {
        isTransitive = false
    }

    api(libs.codeChickenLib) {
        isTransitive = false
    }

    api(libs.ctm)
    implementation(deobf(files("libs/morphismlib-1.12.2-1.0.0.jar")))
    implementation(deobf(files("libs/gregtech-1.12.2-master-#2901.jar")))

    implementation(deobf(libs.ae2ExtendedLife))
    implementation(deobf(libs.ae2fcr))

    implementation(deobf(libs.jei))
    implementation(libs.theOneProbe)

    compileOnly(libs.groovyScript) {
        isTransitive = false
    }

    compileOnly(libs.craftTweaker2) {
        exclude("com.google.code.gson", "gson")
        exclude("org.ow2.asm", "asm-debug-all")
    }

    compileOnly(libs.baubles)
    compileOnly(deobf(libs.enderutilities))

    runtimeOnly(deobf(libs.catalogue))

    compileOnlyApi(libs.jetbrainsAnnotations)
    annotationProcessor(libs.jetbrainsAnnotations)

    ktlintRuleset("gregtechlite.gtlitecore:ktlint-rules:1.0.0")
}

fun DependencyHandler.deobf(dependencyNotation: Any): Any {
    if (dependencyNotation is Provider<*>) {
        return deobf(dependencyNotation.get())
    }

    var depSpec = dependencyNotation
    if (dependencyNotation is Dependency) {
        depSpec = "${dependencyNotation.group}:${dependencyNotation.name}:${dependencyNotation.version}"
        if (dependencyNotation is DependencyVariant) {
            depSpec += ":${dependencyNotation.classifier}"
        }
    }
    return rfg.deobf(depSpec)
}

@Suppress("UnstableApiUsage")
configurations {
    compileOnly {
        // For collections, we use kotlin native or fastutil and guava but not trove4j.
        exclude(group = "net.sf.trove4j", module = "trove4j")
        // For java part, we use jetbrains annotations for nullability mark but not javax.annotation.
        exclude(group = "com.google.code.findbugs", module = "jsr305")
        // We don't use scala in this repository, so we just exclude those forge native groups.
        exclude(group = "org.scala-lang")
        exclude(group = "org.scala-lang.modules")
        exclude(group = "org.scala-lang.plugins")
    }
}

// endregion

// region AT & Core Mod

if (usesAccessTransformer.toBoolean()) {
    for (at in sourceSets.getByName("main").resources.files) {
        if (at.name.lowercase().endsWith("_at.cfg")) {
            tasks.deobfuscateMergedJarToSrg.get().accessTransformerFiles.from(at)
            tasks.srgifyBinpatchedJar.get().accessTransformerFiles.from(at)
        }
    }
}

tasks {
    injectTags {
        outputClassName.set(generateTokenPath)
    }

    processIdeaSettings {
        dependsOn(injectTags)
    }
}

tasks.register("processManuscriptalResources") {
    val resources = layout.projectDirectory.dir("src/main/resources")
    val manuscripts = layout.projectDirectory.dir("manuscripts")

    inputs.files(resources.asFileTree.matching {
        include("**/textures/**/*.sai2")
        include("**/textures/**/*.aseprite")
    })
    outputs.dir(manuscripts)

    doLast {
        inputs.files.files.forEach {
            val relPath = resources.asFile.toPath().relativize(it.toPath()).toString()
            val file = manuscripts.file(relPath).asFile
            file.parentFile.mkdirs()
            it.copyTo(file, overwrite = true)
            it.delete()
            logger.lifecycle("move  $relPath")
        }
    }
}

tasks.processResources {
    // Ensure that this task is redone when the versions change.
    val props = mutableMapOf<String, String>()
    props.put("mod_id"     , modId)
    props.put("mod_name"   , modName)
    props.put("mod_version", modVersion)
    props.put("mc_version" , minecraftVersion)
    inputs.properties(props)
    // Replace various properties in mcmod.info and pack.mcmeta if applicable.
    filesMatching(listOf("mcmod.info", "pack.mcmeta")) {
        expand(props)
    }

    // Make sure AT files are in correct folder ("META-INF/..." by default).
    if (usesAccessTransformer.toBoolean()) {
        rename("(.+_at.cfg)", "META-INF/$1")
    }

    dependsOn("processManuscriptalResources")
}

tasks.withType<Jar> {
    manifest {
        val attributes = mutableMapOf<String, String>()
        if (usesCoreMod.toBoolean()) {
            val taskName = project.gradle.startParameter.taskNames.getOrNull(0)
            attributes["FMLCorePlugin"] = coreModPluginPath
            if (includeMod.toBoolean()) {
                attributes["FMLCorePluginContainsFMLMod"] = true.toString()
                attributes["ForceLoadAsMod"] = (taskName == "build").toString()
            }
        }
        if (usesAccessTransformer.toBoolean()) {
            attributes["FMLAT"] = modId + "_at.cfg"
        }
        attributes(attributes)
    }
}

// endregion

// region Code Style

configure<KtlintExtension> {
    version.set(libs.versions.ktlintCli.get())
}

// Format Kotlin sources before compiling them.
tasks.named("compileKotlin") {
    dependsOn("ktlintMainSourceSetFormat")
}

tasks.named("compileTestKotlin") {
    dependsOn("ktlintTestSourceSetFormat")
}

// Keep checks after formatting when both are requested in one build.
tasks.named("ktlintMainSourceSetCheck") {
    mustRunAfter("ktlintMainSourceSetFormat")
}

tasks.named("ktlintTestSourceSetCheck") {
    mustRunAfter("ktlintTestSourceSetFormat")
}

// endregion

// region IDEA & Docs & Publication

tasks.withType<DokkaTask> {
    outputDirectory.set(projectDir.resolve("docs"))
    dokkaSourceSets.configureEach {
        sourceRoots.from(file("src/main/java"), file("src/main/kotlin"))
    }
}

idea {
    module {
        inheritOutputDirs = true
        // IDEA no longer automatically downloads source jars for dependencies, so we need to explicitly enable the behavior.
        isDownloadSources = true
        isDownloadJavadoc = true
    }
    project {
        settings {
            runConfigurations {
                add(Gradle("1. Run Client").apply {
                    setProperty("taskNames", listOf("runClient"))
                })
                add(Gradle("2. Run Server").apply {
                    setProperty("taskNames", listOf("runServer"))
                })
                add(Gradle("3. Run Obfuscated Client").apply {
                    setProperty("taskNames", listOf("runObfClient"))
                })
                add(Gradle("4. Run Obfuscated Server").apply {
                    setProperty("taskNames", listOf("runObfServer"))
                })
                add(Gradle("5. Build Jars").apply {
                    setProperty("taskNames", listOf("build"))
                })
                add(Gradle("6. Generate Docs").apply {
                    setProperty("taskNames", listOf("dokkaGfm"))
                })
            }
            compiler.javac {
                afterEvaluate {
                    javacAdditionalOptions = "-encoding utf8"
                    moduleJavacAdditionalOptions = mutableMapOf((project.name + ".main")
                        to tasks.compileJava.get().options.compilerArgs.joinToString(" ") { "\"$it\"" })
                }
            }
        }
    }
}

publishing.publications.register<MavenPublication>("mavenJava") {
    from(components["java"])
}

// endregion
