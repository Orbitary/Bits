/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

import org.gradle.api.tasks.SourceSetContainer
import xyz.bitsquidd.util.shade

/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

plugins {
    alias(paperLibs.plugins.paperweight.userdev)
}

val paperweightPlugin = paperLibs.plugins.paperweight.userdev.get().pluginId
val paperMc = providers.gradleProperty("paperMc").orNull ?: "26.3"
val paperApiVersion = providers.gradleProperty("paperApi").orNull
    ?: paperLibs.versions.paper.api.get()

allprojects {
    group = "xyz.orbitary.bits.paper"
    version = "${rootProject.version}-$paperMc"

    plugins.apply(paperweightPlugin)

    // Paperweight errors in javadoc creation quite often. We suppress these
    tasks.withType<Javadoc>().configureEach {
        enabled = false
    }

    java {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    repositories {
        maven { url = uri("https://repo.papermc.io/repository/maven-public/") }
    }

    dependencies {
        paperweight.paperDevBundle(paperApiVersion)
    }

    val verJava = file("release/$paperMc/src/main/java")
    if (verJava.exists()) {
        extensions.getByType<SourceSetContainer>().getByName("main").java.srcDir(verJava)
    }
    val verResources = file("release/$paperMc/src/main/resources")
    if (verResources.exists()) {
        extensions.getByType<SourceSetContainer>().getByName("main").resources.srcDir(verResources)
    }
}

dependencies {
    api(project(":minecraft"))

    shade(paperLibs.bstats, transitive = true)

    testImplementation(platform(rootProject.libs.junit.bom))
    testImplementation(rootProject.libs.junit.jupiter)
    testRuntimeOnly(rootProject.libs.junit.launcher)
}

tasks.test {
    useJUnitPlatform()
}

tasks {
    shadowJar {
        relocate("org.bstats", project.group.toString())
    }
}
