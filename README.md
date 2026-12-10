# Radiant Isles

**Rediscover Minecraft in a world where continents have given way to thousands of floating islands.**

![Minecraft](https://img.shields.io/badge/Minecraft-26.3-62A744)
![Fabric](https://img.shields.io/badge/Mod%20Loader-Fabric-DBD0B4)
![Java](https://img.shields.io/badge/Java-25-E76F00)
![Vanilla](https://img.shields.io/badge/Vanilla-0.5.7-3979B8)
![Status](https://img.shields.io/badge/Vanilla-Stable-2E8B57)

[Download on GitHub](https://github.com/shuutoka/Radiant-Island/releases) · [Report an issue](https://github.com/shuutoka/Radiant-Island/issues)

Radiant Isles is a Fabric world generation mod for **Minecraft Java Edition**, loosely inspired by Tony Valente's manga *Radiant*. It transforms the Overworld into a vast, three-dimensional archipelago in the sky while preserving Minecraft's Survival experience.

Explore tiny rocky islands, enormous mountainous landscapes, floating oceans, forests, villages and underground caverns. Land can be found above and below you, making altitude as important as distance when travelling through the world.

**Vanilla 0.5.7 is the first stable release**, validated through in-game testing. It also serves as the technical foundation for the upcoming Chocolate edition.

<!-- Optional: add actual in-game screenshots here when they are uploaded to the repository. -->

## Table of Contents

- [Features](#features)
- [Mod Editions](#mod-editions)
- [Original Structures](#original-structures)
- [Installation](#installation)
- [Compatibility](#compatibility)
- [Known Issues](#known-issues)
- [Roadmap](#roadmap)
- [Development History](#development-history)
- [Development and Building](#development-and-building)
- [Contributing](#contributing)
- [License](#license)

## Features

### A World in the Sky

- A procedurally generated Overworld made of floating islands separated by the void.
- Seven island size categories: micro, miniature, small, medium, large, immense and gigantic.
- Isolated islands, satellites, archipelagos and vertically overlapping islands.
- Varied silhouettes and relief, from plains and plateaus to mountains and cliffs.
- Seed-based deterministic island generation and a guaranteed starting island designed for Survival.
- Extended world height: **Y=-160 to Y=319 inclusive (480 blocks)** in new Radiant Isles worlds.
- Independent vegetation and structure placement on lower islands, including beneath overlapping islands, where placement conditions allow it.

### Natural Environments

- Terrestrial, oceanic and underground Minecraft biomes, including rare Sulfur Caves.
- Floating oceans, beaches, swamps, lakes, river-like waterways and waterfalls.
- Vanilla vegetation, ores and creatures.
- Cave networks, winding tunnels, large chambers and natural openings along island cliffs.
- Dynamic integration of compatible third-party biomes, with successful Biomes O' Plenty gameplay tests.

### Exploration and Survival

Structure placement is adapted to the limited terrain of floating islands. Compatible village buildings and paths can receive wooden platforms and adaptive foundations to improve their integration with the terrain. The generator also adjusts the placement frequency of certain vanilla and external structure families.

The default **Balanced** spawning mode reduces excessive local concentrations of naturally spawning hostile mobs, particularly on small islands and inside confined caves. Vanilla rules for difficulty, light, spawning distance and biome still apply. Spawners, raids, passive animals and other independent spawning routes are not directly modified.

Players can adjust hostile density or restore vanilla natural spawning through JVM arguments. See [SPAWNING.md](SPAWNING.md) for configuration and potential effects on mob farms.

## Mod Editions

Radiant Isles is designed around a shared world generation engine, with alternative editions for different play styles.

| Edition | Status | Content |
| --- | --- | --- |
| **Vanilla** | **0.5.7 — Stable** | Floating island generation, adapted vanilla structures and Survival balancing, without new blocks, items or mobs. |
| **Chocolate** | 0.6.3 — Development | The same world generation foundation, plus original structures, loot tables and future gameplay additions using existing Minecraft content. |
| **Cinnamon** | Planned | Exclusive blocks, ores, items, creatures and original gameplay mechanics. |

### Radiant Isles — Vanilla

The stable edition for players who want a different world without adding exclusive content. It can be used on its own with Fabric API, or alongside compatible mods and datapacks.

### Radiant Isles — Chocolate

The expanded edition focuses on exploration and Survival using vanilla Minecraft elements. Its original structures are described below. Chocolate is still under development and has not received the same gameplay stability validation as Vanilla 0.5.7.

### Future Projects

Cinnamon is planned as the complete edition with original content. A standalone Radiant Structures datapack for ordinary Minecraft worlds is also proposed. Neither is included in Vanilla 0.5.7.

> [!IMPORTANT]
> Vanilla and Chocolate are alternative, standalone editions sharing the `radiant_isles` mod ID. Install only one edition at a time. Chocolate does not require the Vanilla JAR.

## Original Structures

These structures belong to **Chocolate only**. They are not included in Vanilla.

| Structure | Description |
| --- | --- |
| **Cache** | A small traveller's stash containing useful exploration supplies. |
| **Drypond** | A partially buried, dried-up pond with archaeological discoveries in suitable terrestrial biomes. |
| **Igloopond** | A cold-region structure featuring an underground room. |
| **Pond** | A natural pond containing a barrel with rewards, including enchanted items. |
| **Secret** | A hidden room with a trapped chest and a potion dispenser, designed for underground, semi-buried or surface placement. |

Chocolate uses hand-built NBT templates, biome-aware placement, rotations and custom V2 loot tables. Further structures and variants are planned.

## Installation

### Requirements

| Component | Reference version |
| --- | --- |
| Minecraft Java Edition | `26.3` |
| Java / JDK | `25` |
| Fabric Loader | `0.20.1` |
| Fabric API | `0.168.0+26.3` |

These are the reference versions used for Vanilla 0.5.7. No additional biome or structure mod is required.

### Installing the Mod

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.3.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for the same Minecraft version.
3. Download the Vanilla 0.5.7 JAR from [GitHub Releases](https://github.com/shuutoka/Radiant-Island/releases).
4. Place both JARs in your Minecraft instance's `mods` folder.
5. Launch Minecraft using the Fabric profile.
6. Create a new world and select the Radiant Isles / Floating Islands world preset.

For dedicated servers, install the mod and Fabric API on the server and use the same mod setup on connecting clients. Set `level-type=radiant_isles:floating_islands` in `server.properties` before creating a new world.

### Existing Worlds and Updates

> [!WARNING]
> Create a new world to benefit from the extended Y=-160 boundary. A tested 0.5.6 save retained its original dimension height when opened in 0.5.7. There is no automatic conversion to the new height. Previously generated chunks are not regenerated, and new terrain may create visible seams. Always back up saves before updating or switching editions.

The extended dimension applies to new worlds using the volumetric Radiant Isles preset. It does not extend ordinary vanilla worlds, the Nether or the End. The extra space below the islands is reserved for future development; no lower world has been added yet.

See [WORLD-HEIGHT-AND-SAVES.md](WORLD-HEIGHT-AND-SAVES.md) for technical details and migration test results.

## Compatibility

Radiant Isles supports compatible external biomes and adapts the placement rules of certain registered structure families. These changes apply to the Radiant Isles generator, not ordinary Minecraft worlds.

| Mod / pack | Test status |
| --- | --- |
| **Biomes O' Plenty** | Successfully tested with Vanilla 0.5.7, including in-game biome and vegetation generation. |
| ChoiceTheorem's Overhauled Villages (CTOV) | External villages observed in earlier compatibility tests; some `/locate` searches remain slow. |
| Lios Overhauled Villages | Village generation and adaptive foundations observed in earlier compatibility tests. |
| Terralith + Lithostitched | Coexistence observed in earlier tests; Terralith's terrain generator and biome distribution are not merged with Radiant Isles. |
| Sodium, Iris, Distant Horizons | Not validated by the documented headless test suite. |

Biomes O' Plenty was tested with version `26.3.0.0.18`, TerraBlender `26.3.0.0.9` and GlitchCore `26.3.0.0.5` in the documented test environment. Install its required dependencies if you choose to use it.

External Overworld biomes are selected using recognised biome tags and compatible island families. Not every registered biome is necessarily eligible, and custom climate selectors or surface rules from other generators may not be reproduced. Full compatibility with every mod or biome is not guaranteed.

See [COMPATIBILITY.md](COMPATIBILITY.md), [EXTERNAL-BIOMES.md](EXTERNAL-BIOMES.md), [BIOMES.md](BIOMES.md) and [FOUNDATIONS-VALIDATION.md](FOUNDATIONS-VALIDATION.md) for the scope of the tests.

## Known Issues

No major or moderate issues were detected during the latest Vanilla 0.5.7 gameplay tests. The following minor issue was observed:

- **Ocean island edges:** isolated floating blocks may occasionally appear along the outer edges of ocean islands. This has little impact on gameplay and is planned for a future maintenance update.

### Remaining Validation and Limitations

- The frequency of some rare structures, particularly woodland mansions, still needs broader statistical validation.
- Village frequency targets are not established across all external structure packs. Some third-party `/locate` searches can remain slow.
- Some modded biomes and custom placement rules may not be fully supported.
- Balanced hostile spawning can reduce the output of natural-spawn mob farms. The Vanilla spawning mode remains available.
- Stable status reflects the latest gameplay tests, not exhaustive validation of every seed, multiplayer setup or mod combination.

## Roadmap

### Phase 1 — World Generation Foundations (0.0.x–0.4.x) — Completed

- [x] Floating island preset and seven island size categories.
- [x] Guaranteed starting island, archipelagos and vertical overlaps.
- [x] Varied terrain, biomes, hydrology and vanilla structure integration.

### Phase 2 — Vanilla Stabilization (0.5.x) — Stable milestone reached

- [x] Underground generation and natural cave openings.
- [x] Adaptive village foundations and initial external structure support.
- [x] Adaptive hostile spawning.
- [x] Independent lower-island decoration and structure placement.
- [x] Extended world height and dynamic support for compatible external biomes.
- [x] Validate Vanilla 0.5.7 as the first stable version.
- [ ] Complete public distribution on GitHub and Modrinth.
- [ ] Fix minor ocean-edge anomalies in a maintenance release.
- [ ] Continue rare-structure validation, performance improvements and compatibility testing.

### Phase 3 — Chocolate (0.6.x) — In Development

- [x] Implement the first five original structure families and V2 loot tables.
- [ ] Validate Chocolate against the stable Vanilla foundation.
- [ ] Add new structures, ruins, variants and exploration rewards.
- [ ] Develop additional Survival features using vanilla content.
- [ ] Explore a standalone structure datapack for ordinary worlds.

### Phase 4 — Cinnamon — Planned

- [ ] New blocks, ores, resources, items and equipment.
- [ ] Original creatures and gameplay mechanics.
- [ ] Develop a lower world beneath the floating islands.

### Phase 5 — Version 1.0 — Long-term Goal

Complete and stabilize the intended editions, validate progression, optimize performance and finalize documentation. Future versions and release dates are subject to change.

## Development History

| Version | Major milestone |
| --- | --- |
| `0.0.x` | Initial generator, preset and island size categories. |
| `0.1.x` | Biomes and initial vanilla generation features. |
| `0.2.x` | Starting island, density, terrain and vertical overlaps. |
| `0.3.x` | Archipelagos, hydrology, structures and performance fixes. |
| `0.4.x` | Improved terrain, oceans and structure integration. |
| `0.5.0–0.5.3` | Underground generation, cave improvements and terrain cleanup. |
| `0.5.4` / `0.6.0` | Vanilla foundation and first expanded edition with original structures. |
| `0.5.5` / `0.6.1` | External structure compatibility and placement improvements. |
| `0.5.6` / `0.6.2` | Vanilla and Chocolate naming, hostile balancing, cave openings and Cache rarity adjustments. |
| **`0.5.7`** / `0.6.3` | Layered surfaces, deeper dimension and biome integration. **Vanilla 0.5.7 validated as stable.** |

See [CHANGELOG.md](CHANGELOG.md) for detailed development notes. Stable 0.x releases are possible; version 1.0 remains the long-term completion milestone.

## Development and Building

### Architecture

- **Mod ID:** `radiant_isles`
- **Language:** Java 25
- **Platform:** Fabric
- **Build system:** Gradle and Fabric Loom
- **World generation:** shared island engine for Vanilla and Chocolate
- **Chocolate structure resources:** NBT templates, placement rules and JSON loot tables

### Building from Source

Install JDK 25 and open the source directory containing the Gradle Wrapper.

On Windows (PowerShell):

```powershell
.\gradlew.bat build
```

On Linux or macOS:

```bash
chmod +x gradlew
./gradlew build
```

Successful Gradle builds normally place the JAR in `build/libs/`. Exact dependencies are defined in `gradle.properties` and `build.gradle`.

The supplied 0.5.7 validation report documents a JDK 25 build against the game classpath and Fabric runtime tests. A complete Gradle/Loom build was not certified in that test environment.

### Technical Documentation

- [Architecture](ARCHITECTURE.md)
- [Biome inventory](BIOMES.md)
- [External biome support](EXTERNAL-BIOMES.md)
- [Hostile spawning configuration](SPAWNING.md)
- [World height and save migration](WORLD-HEIGHT-AND-SAVES.md)
- [Foundations validation](FOUNDATIONS-VALIDATION.md)
- [Compatibility](COMPATIBILITY.md)

## Contributing

Feedback, suggestions and reproducible bug reports are welcome through [GitHub Issues](https://github.com/shuutoka/Radiant-Island/issues).

When reporting a problem, include the edition and exact version, Minecraft and Fabric versions, installed mods and datapacks, world seed, coordinates, reproduction steps and relevant screenshots or logs. Remove personal information from logs before sharing them.

Code contributions and new structure proposals can be discussed through Issues, subject to the project's licensing terms.

## License

The current mod metadata declares **All Rights Reserved**. No separate open-source license is specified in the repository. Public source availability does not itself grant permission to redistribute modified versions. Contact the project owner regarding permissions.

Minecraft and *Radiant* belong to their respective rights holders. Radiant Isles is an independent, unofficial project and is not affiliated with Mojang Studios or the creators of *Radiant*.

---

**Radiant Isles — A new world, beyond the horizon.**
