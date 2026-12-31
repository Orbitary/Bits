/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

import xyz.bitsquidd.util.providedApi


plugins {
    alias(fabricLibs.plugins.fabric.loom)
}

val fabricMc = providers.gradleProperty("fabricMc").orNull ?: "26.4"
val fabricMcVersion = providers.gradleProperty("fabricMcVersion").orNull ?: fabricMc
val fabricApi = providers.gradleProperty("fabricApi").orNull
val adventureFabric = when (fabricMc) {
    "26.1" -> "6.9.0"
    "26.2" -> "7.1.1"
    "26.3" -> "7.2.0"
    else -> "7.3.0"
}
version = "${rootProject.version}-$fabricMc"

loom {
    splitEnvironmentSourceSets()

    mods {
        create("bits") {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets["client"])
        }
    }
}

val transitiveInclude: Configuration by configurations.creating {
    exclude(group = "com.mojang")
    exclude(group = "net.fabricmc")
    exclude(group = "net.kyori")
    exclude(group = "io.netty")
    exclude(group = "com.google.guava")
    exclude(group = "org.joml")
    exclude(group = "org.jspecify")
    exclude(group = "org.slf4j")
    exclude(group = "org.jetbrains")
}

providedApi(fabricLibs.fabric.loader)
configurations.configureEach { resolutionStrategy.force(fabricLibs.fabric.loader.get()) }
if (fabricApi == null) {
    providedApi(fabricLibs.fabric.api)
}

for (sourceSetName in listOf("main", "client", "test")) {
    val verJava = file("release/$fabricMc/src/$sourceSetName/java")
    if (verJava.exists()) {
        sourceSets[sourceSetName].java.srcDir(verJava)
    }
    val verResources = file("release/$fabricMc/src/$sourceSetName/resources")
    if (verResources.exists()) {
        sourceSets[sourceSetName].resources.srcDir(verResources)
    }
}

repositories {
    maven { url = uri("https://maven.fabricmc.net/") }
}

dependencies {
    group = "xyz.orbitary.bits.fabric"

    minecraft("com.mojang:minecraft:$fabricMcVersion")

    if (fabricApi != null) {
        compileOnly("net.fabricmc.fabric-api:fabric-api:$fabricApi")
    }

    api(project(":minecraft"))
    api(project(":minecraft:module:command"))
    api(project(":minecraft:fabric:module:sendable"))
    api(project(":api:module:gui"))
    api(project(":api:module:item"))
    transitiveInclude(project(":minecraft"))
    transitiveInclude(project(":minecraft:module:command"))
    transitiveInclude(project(":minecraft:module:sendable"))
    transitiveInclude(project(":minecraft:fabric:module:sendable"))
    transitiveInclude(project(":api:module:gui"))
    transitiveInclude(project(":api:module:item"))

    api("net.kyori:adventure-platform-fabric:$adventureFabric")
    api("me.lucko:fabric-permissions-api:0.7.2")

    testImplementation(platform(rootProject.libs.junit.bom))
    testImplementation(rootProject.libs.junit.jupiter)
    testRuntimeOnly(rootProject.libs.junit.launcher)
}

tasks.test {
    useJUnitPlatform()
}

tasks {
    shadowJar {
        enabled = false
    }

    processResources {
        filteringCharset = "UTF-8"
        inputs.property("version", project.version)
        inputs.property("minecraftVersion", fabricMc)

        filesMatching("fabric.mod.json") {
            expand("version" to project.version, "minecraftVersion" to fabricMc)
        }

        val (major, minor) = fabricMc.split('.').map { it.toInt() }
        if (major < 26 || (major == 26 && minor < 3)) {
            filesMatching("bits.mixins.json") {
                filter { line -> line.takeUnless { "ItemLeftClickMixin" in it } }
            }
        }
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

sourceSets.main.get().java.srcDir(rootProject.file("minecraft/module/gui/src/mojang/java"))
sourceSets.main.get().java.srcDir(rootProject.file("minecraft/module/item/src/mojang/java"))
sourceSets.main.get().java.srcDir(rootProject.file("minecraft/module/gui/release/$fabricMc/java"))

afterEvaluate {
    dependencies {
        transitiveInclude.resolvedConfiguration.resolvedArtifacts.forEach {
            val id = it.id.componentIdentifier
            if (id is ProjectComponentIdentifier) include(project(id.projectPath))
            else include(it.moduleVersion.id.toString())
        }
    }
}

val gametest = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().output + sourceSets.main.get().runtimeClasspath
}
gametest.java.srcDir(rootProject.file("minecraft/module/item/src/mojangTest/java"))

dependencies {
    if (fabricApi == null) "gametestRuntimeOnly"(fabricLibs.fabric.api)
    else "gametestRuntimeOnly"("net.fabricmc.fabric-api:fabric-api:$fabricApi")
}

loom {
    mods.create("bits-gametest") { sourceSet(gametest) }
    runs.create("gameTest") {
        server()
        source(gametest)
        vmArgs("-Dfabric-api.gametest", "-Dfabric-api.gametest.report-file=${layout.buildDirectory.file("gametest.xml").get().asFile}")
        runDir("build/run/gametest")
    }
}
