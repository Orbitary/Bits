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
group = "xyz.orbitary.bits.fabric"
val adventureFabric = when (fabricMc) {
    "26.1" -> "6.9.0"
    "26.2" -> "7.1.1"
    "26.3" -> "7.2.0"
    else -> "7.3.0"
}
version = "${rootProject.version}-$fabricMc"

loom {
    accessWidenerPath.set(file("fabric-sendable.accesswidener"))
}

repositories {
    maven { url = uri("https://maven.fabricmc.net/") }
}

dependencies {
    minecraft("com.mojang:minecraft:$fabricMcVersion")

    providedApi(fabricLibs.fabric.loader)
    if (fabricApi == null) {
        providedApi(fabricLibs.fabric.api)
    } else {
        compileOnly("net.fabricmc.fabric-api:fabric-api:$fabricApi")
    }

    api("net.kyori:adventure-platform-fabric:$adventureFabric")
    api(project(":minecraft"))
    api(project(":minecraft:module:sendable"))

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
}

sourceSets.main.get().java.srcDir(project(":minecraft:module:sendable").file("src/mojang/java"))
