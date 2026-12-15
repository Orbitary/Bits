/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

import org.gradle.api.tasks.SourceSetContainer
import xyz.bitsquidd.util.providedApi
import xyz.bitsquidd.util.shade

val velocityMc = providers.gradleProperty("velocityMc").orNull ?: "26.3"

allprojects {
    group = "xyz.orbitary.bits.velocity"
    version = "${rootProject.version}-$velocityMc"

    java {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    repositories {
        maven { url = uri("https://repo.papermc.io/repository/maven-public/") }
    }

    val verJava = file("release/$velocityMc/src/main/java")
    if (verJava.exists()) {
        extensions.getByType<SourceSetContainer>().getByName("main").java.srcDir(verJava)
    }
    val verResources = file("release/$velocityMc/src/main/resources")
    if (verResources.exists()) {
        extensions.getByType<SourceSetContainer>().getByName("main").resources.srcDir(verResources)
    }
}

providedApi(velocityLibs.velocity.api)

dependencies {
    api(project(":minecraft"))

    annotationProcessor(velocityLibs.velocity.api)

    shade(velocityLibs.bstats, transitive = true)
}

tasks {
    shadowJar {
        relocate("org.bstats", project.group.toString())
    }
}