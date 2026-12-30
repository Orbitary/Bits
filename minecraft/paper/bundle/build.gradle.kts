/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

import xyz.bitsquidd.util.shade

val paperMc = providers.gradleProperty("paperMc").orNull ?: "26.4"

tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("apiVersion", paperMc)

    filesMatching("paper-plugin.yml") {
        expand("version" to project.version, "apiVersion" to paperMc)
    }
}

dependencies {
    api(project(":minecraft:paper"))
    api(project(":minecraft:paper:module:command"))
    api(project(":minecraft:paper:module:sendable"))
    api(project(":minecraft:paper:module:effect"))
    api(project(":minecraft:paper:module:gui"))
    api(project(":minecraft:paper:module:item"))

    shade(project(":minecraft:paper"), transitive = true)
    shade(project(":minecraft:paper:module:command"), transitive = true)
    shade(project(":minecraft:paper:module:sendable"), transitive = true)
    shade(project(":minecraft:paper:module:effect"), transitive = true)
    shade(project(":minecraft:paper:module:gui"), transitive = true)
    shade(project(":minecraft:paper:module:item"), transitive = true)
}
