/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */


dependencies {
    api(project(":minecraft:module:sendable"))
}

sourceSets.main.get().java.srcDir(project(":minecraft:module:sendable").file("src/mojang/java"))
