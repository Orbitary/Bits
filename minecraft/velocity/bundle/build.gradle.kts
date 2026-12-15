/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

import xyz.bitsquidd.util.shade

tasks.processResources {
    inputs.property("version", project.version)

    filesMatching("velocity-plugin.json") {
        expand("version" to project.version)
    }
}

dependencies {
    api(project(":minecraft:velocity"))
    api(project(":minecraft:velocity:module:command"))
    api(project(":minecraft:velocity:module:sendable"))

    shade(project(":minecraft:velocity"), transitive = true)
    shade(project(":minecraft:velocity:module:command"), transitive = true)
    shade(project(":minecraft:velocity:module:sendable"), transitive = true)
}
