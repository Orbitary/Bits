![Header Image](https://cdn.modrinth.com/data/cached_images/16411084a54a15c3f4da5a619924a1072691fdea.png)

# Bits

Bits is a **multi-platform utility library for Minecraft developers**. It gives you one consistent API for building Paper plugins, Velocity proxies, and Fabric mods — so the command framework, messaging, and everyday gameplay utilities you write once work the same way on every platform.

> **Players:** Bits is a developer library. You only need to download it if another mod or plugin lists Bits as a required dependency. Developers: see the website/repository for full documentation and examples.

### Supported platforms

- **Paper** (including Folia) — Minecraft 26.1 – 26.4
- **Fabric** (client and server) — Minecraft 26.1 – 26.4
- **Velocity** — artifact suffix matches your players' Minecraft version

Each release is published per Minecraft version: pick the artifact whose suffix matches your game version (e.g. `0.2.0-26.3` is Bits 0.2.0 built for Minecraft 26.3). Minecraft 26.4 support is experimental.

Requires **Java 25**. On Fabric it also requires the Fabric API.

### Features

- **Annotation-based Brigadier command API** for Paper, Velocity and Fabric — declare commands with annotations and let Bits generate the Brigadier tree, including argument parsers for players, entities, locations, biomes, components, particles and more, with vanilla-style suggestions and errors.
- **Sendable lifecycle builders** — actionbars, sidebars, bossbars, titles, tablists and waypoints with a fluent builder API.
- **Automatic text formatting** with Adventure/MiniMessage support.
- **Everyday gameplay APIs** — Color, Sound, Location, Item, Math, Permission, cooldown and effect utilities.
- **Configuration helpers** with YAML/JSON loading built in.
- **One core API** shared across platforms, so logic written against the core carries over between Paper, Velocity and Fabric.

### For developers

```kotlin
repositories {
    maven("https://repo.bitsquidd.xyz/repository/bit/")
}

dependencies {
    // Core API (required on every platform)
    implementation("xyz.orbitary.bits:api:0.2.0")

    // Pick the platform implementation for your target Minecraft version
    implementation("xyz.orbitary.bits.paper:paper:0.2.0-26.3")      // Paper
    implementation("xyz.orbitary.bits.velocity:velocity:0.2.0-26.3") // Velocity
    implementation("xyz.orbitary.bits.fabric:fabric:0.2.0-26.3")     // Fabric

    // Optional modules
    implementation("xyz.orbitary.bits.paper:sendable:0.2.0-26.3")
    implementation("xyz.orbitary.bits.velocity:sendable:0.2.0-26.3")
    implementation("xyz.orbitary.bits.paper:command:0.2.0-26.3")
    implementation("xyz.orbitary.bits.velocity:command:0.2.0-26.3")
}
```

Source code, documentation and issue tracker: [github.com/Orbitary/Bits](https://github.com/Orbitary/Bits)

Licensed under the LGPL-3.0.

---
Made with 🦑 by [BitSquidd](https://modrinth.com/user/BitSquidd)
