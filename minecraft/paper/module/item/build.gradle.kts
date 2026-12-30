/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

dependencies {
    api(project(":minecraft:paper"))
    api(project(":api:module:item"))
}

sourceSets.main.get().java.srcDir(rootProject.file("minecraft/module/item/src/mojang/java"))

val testplugin = sourceSets.create("testplugin") {
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().output + sourceSets.main.get().runtimeClasspath
}
testplugin.java.srcDir(rootProject.file("minecraft/module/item/src/mojangTest/java"))

tasks.register<Jar>("itemTestJar") {
    archiveClassifier.set("item-test")
    from(testplugin.output)
    from(sourceSets.main.get().output)
}
