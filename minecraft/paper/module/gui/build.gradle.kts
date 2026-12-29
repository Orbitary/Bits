/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

val paperMc = providers.gradleProperty("paperMc").orNull ?: "26.4"

dependencies {
    api(project(":minecraft:paper"))
    api(project(":api:module:gui"))
}

sourceSets.main.get().java.srcDir(rootProject.file("minecraft/module/gui/src/mojang/java"))
sourceSets.main.get().java.srcDir(rootProject.file("minecraft/module/gui/release/$paperMc/java"))
