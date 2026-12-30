/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

pluginManagement {
    repositories {
        mavenLocal()

        maven { url = uri("https://repo.bitsquidd.xyz/repository/bit/") }
        maven { url = uri("https://maven.fabricmc.net/") }

        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    versionCatalogs {
        create("fabricLibs") {
            from(files("minecraft/fabric/gradle/libs.versions.toml"))
        }
        create("paperLibs") {
            from(files("minecraft/paper/gradle/libs.versions.toml"))
        }
        create("velocityLibs") {
            from(files("minecraft/velocity/gradle/libs.versions.toml"))
        }

        create("discordLibs") {
            from(files("discord/gradle/libs.versions.toml"))
        }
    }
}



rootProject.name = "Bits"

include("api")
include("api:module:command")
include("api:module:event")
include("api:module:gui")
include("api:module:item")

include("minecraft")
include("minecraft:module:command")
include("minecraft:module:sendable")

include("minecraft:paper")
include("minecraft:paper:module:command")
include("minecraft:paper:module:sendable")
include("minecraft:paper:module:effect")
include("minecraft:paper:module:gui")
include("minecraft:paper:module:item")
include("minecraft:paper:bundle")

include("minecraft:velocity")
include("minecraft:velocity:module:command")
include("minecraft:velocity:module:sendable")
include("minecraft:velocity:bundle")


include("minecraft:fabric")
include("minecraft:fabric:module:sendable")




include("discord:module:command")
include("discord")