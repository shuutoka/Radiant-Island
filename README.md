# Radiant Isles

**Vanilla 0.5.7 · Release candidate**

**Rediscover Minecraft in a world where continents have given way to thousands of floating islands.**

![Minecraft](https://img.shields.io/badge/Minecraft-26.3-62A744)
![Fabric](https://img.shields.io/badge/Mod%20Loader-Fabric-DBD0B4)
![Java](https://img.shields.io/badge/Java-25-E76F00)
![Vanilla](https://img.shields.io/badge/Vanilla-0.5.7-3979B8)
![Chocolate](https://img.shields.io/badge/Chocolate-0.6.3-8957C5)
![Status](https://img.shields.io/badge/Status-Alpha-E0A52B)

Radiant Isles is a world generation mod for **Minecraft Java Edition**, developed for Fabric. Loosely inspired by the world of the manga *Radiant*, it transforms the Overworld into a vast skyborne archipelago while preserving the spirit of Minecraft and its Survival mode.

From tiny fragments of rock to enormous mountainous islands, each island has its own identity. Players explore a three-dimensional world where land can be found both above and below them, with forests, floating oceans, villages, caves, and treasures waiting to be discovered.

This is an independent project and is not an official Minecraft or Radiant product.

<!-- Add a representative screenshot of the world here:
![Radiant Isles panorama](docs/images/panorama.png)
-->

## Table of Contents

- [Features](#features)
- [Mod Editions](#mod-editions)
- [Original Structures](#original-structures)
- [Installation](#installation)
- [Compatibility](#compatibility)
- [Roadmap](#roadmap)
- [Development History](#development-history)
- [Development and Building](#development-and-building)
- [Known Issues](#known-issues)
- [Contributing](#contributing)
- [License](#license)

## Features

### A World in the Sky

- An Overworld made entirely of floating islands separated by the void.
- Seven island size categories: micro, miniature, small, medium, large, immense, and gigantic.
- Isolated islands, satellite islands, and archipelagos of varying densities.
- Vertically overlapping islands, allowing exploration in all three dimensions.
- Diverse terrain, silhouettes, and depths, including plains, plateaus, mountains, and cliffs.
- Deterministic procedural generation based on the world seed.
- A guaranteed starting island designed to provide a viable start in Survival mode.

### Vanilla-Inspired Environments

- Minecraft's terrestrial and underground biomes.
- Forests, jungles, deserts, badlands, mountains, and snowy regions.
- Floating oceans, beaches, swamps, and mangrove swamps.
- Lakes, river-like waterways, and waterfalls adapted to the geography of the islands.
- Vanilla vegetation, ores, and mobs.
- Caves, winding tunnels, large chambers, ravines, and crevices.

### Exploration Reimagined

Structure placement rules are adapted to a world where much of the available space is occupied by the void. The goal is to preserve Minecraft's Survival progression while making discoveries rewarding and reasonably accessible.

Villages feature an adaptive foundation system that can add floors, supports, and wooden platforms to compatible buildings and paths. The generation engine takes available terrain and island size into account to reduce poorly positioned structures.

The placement frequency of certain structures is adjusted within the Radiant Isles world preset. Rare structures and compatibility with third-party packs remain active areas of development.

<!-- Add screenshots of villages, caves, and ocean islands here. -->

## Mod Editions

Radiant Isles is built around a shared world generation engine. Two alternative editions are currently being developed, offering a choice between a purely vanilla experience and an expanded one.

| | **Vanilla** | **Chocolate** |
| --- | :---: | :---: |
| Development version | `0.5.7` | `0.6.3` |
| Floating island generation | Yes | Yes |
| Vanilla biomes, ores, and mobs | Yes | Yes |
| Adapted vanilla structures | Yes | Yes |
| Adaptive village foundations | Yes | Yes |
| Original structures and variants | No | Yes |
| Custom structure loot tables | No | Yes |
| Exclusive new blocks, ores, and items | No | No |
| Exclusive mobs and gameplay mechanics | No | No |

### Radiant Isles — Vanilla

Designed for players who simply want to transform their world generation without introducing new blocks, items, ores, mobs, or Radiant Isles-specific structures.

This edition also serves as the technical foundation of the project and can be used alongside a personal selection of mods, subject to compatibility.

### Radiant Isles — Chocolate

The expanded edition of Radiant Isles. It uses the same world generation engine and gradually introduces original content, starting with exploration structures built from vanilla elements and featuring their own loot tables.

Chocolate builds on existing Minecraft blocks, items and mobs. Exclusive content is reserved for the future Cinnamon edition.

> [!IMPORTANT]
> Vanilla and Chocolate are alternative editions, not complementary mods. They share the `radiant_isles` mod ID. Install **only one of the two JAR files** at a time. Chocolate does not require Vanilla to work.

### Future editions

Cinnamon is planned as a separate edition for original content. A standalone structure datapack for the regular Overworld is also proposed. Neither is included in this release.

## Original Structures

The Chocolate edition introduces five initial families of structures, built by hand and integrated into the world generation system using NBT templates.

| Structure | Description |
| --- | --- |
| **Cache** | A small traveler's stash containing supplies and resources useful for exploration. |
| **Drypond** | A partially buried, dried-up pond with archaeological discoveries. Found in suitable terrestrial biomes, excluding wet, cold, and ocean biomes. |
| **Igloopond** | A structure associated with cold and snowy regions, featuring an underground section to explore. |
| **Pond** | A natural pond containing a barrel and rewards, including enchanted items. |
| **Secret** | A hidden room featuring a trapped chest and a potion dispenser. It can generate underground, partially buried, or on the surface. |

The V2 loot tables were adjusted following in-game testing to make exploration more rewarding. Structures use placement conditions adapted to the biome and available terrain. Rotations and variants add variety to discoveries.

## Installation

### Requirements

| Component | Reference version |
| --- | --- |
| Minecraft Java Edition | `26.3` |
| Java / JDK | `25` |
| Fabric Loader | `0.20.1` |
| Fabric API | `0.168.0+26.3` |

These are the reference versions for this release. The mod must be installed on a dedicated server and, for the supported setup, on clients connecting to it.

### Installing the Mod

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.3.
2. Download a compatible version of [Fabric API](https://modrinth.com/mod/fabric-api).
3. Obtain the JAR file for your preferred edition from the project's distribution files (the repository's **Releases** section when a release is available).
4. Place Fabric API and the Radiant Isles JAR in your Minecraft instance's `mods` folder.
5. Launch Minecraft using the Fabric profile.
6. Create a new world and select the **Radiant Isles / Floating Islands** world type in the world creation options.

The world preset uses the identifier `radiant_isles:floating_islands`.

> [!WARNING]
> The mod is still in development. Creating a new world for each major world generation update is recommended. Back up your worlds before switching versions or editions. Previously generated chunks are not automatically regenerated, and save compatibility is not guaranteed.

## WorldGen Foundations

New Radiant Isles worlds span Y = −160 through 319. Existing worlds retain their saved dimension type. Create a fresh world to try the deeper void. Lower islands can support vegetation and structures. Sulfur Caves and optional tagged Overworld biomes can generate; Biomes O’ Plenty is optional. See [field tests](FOUNDATIONS-VALIDATION.md), [biome inventory](BIOMES.md), [external biome support](EXTERNAL-BIOMES.md) and [save migration](WORLD-HEIGHT-AND-SAVES.md).

## Compatibility

Radiant Isles aims to remain compatible with the Fabric ecosystem, particularly structure mods. It does not require CTOV, Lios Overhauled Villages, or Terralith to function.

The engine adapts the placement rules of certain structure families registered by Minecraft, mods, and datapacks. Provider-specific rules are preserved when they cannot be safely adapted. These adjustments are limited to the Radiant Isles generator.

#### Compatibility Testing — previous `compat.2` revision

| Mod / pack | Observed results |
| --- | --- |
| ChoiceTheorem's Overhauled Villages (CTOV) 4.2.2a | Generation and successful location of an external village observed on a dedicated server. `/locate` remains slow, particularly for certain large variants. |
| Lios Overhauled Villages 0.1.2 | A village was located using the Radiant preset; adaptive foundations were observed on replacement templates. Broader validation is needed. |
| Terralith 2.6.5 + Lithostitched 2.0.8 | Coexistence observed with the Radiant preset active. Terralith's own terrain generation and biomes are not integrated into the islands. |

The packs were tested separately. See [COMPATIBILITY.md](COMPATIBILITY.md) for the scope of the tests and any new results.

## Roadmap

This roadmap outlines the main development goals of the project. It may change depending on test results and Minecraft updates. Future version numbers and release dates are not final.

### Phase 1 — World Generation Foundations (0.0.x to 0.4.x)

- [x] Create the floating island world preset.
- [x] Introduce seven island size categories with varied shapes and terrain.
- [x] Guarantee a starting island.
- [x] Add archipelagos, satellite islands, and vertical overlaps.
- [x] Introduce vanilla-like biomes, vegetation, ores, and hydrology.
- [x] Initial integration of vanilla structures.

### Phase 2 — Survival and Stabilization (0.5.x / Vanilla)

- [x] Reintroduce caves and underground biomes.
- [x] Implement the first adaptive village foundations.
- [x] Separate the Vanilla and Chocolate editions.
- [x] Implement initial generic adaptation of external structure placement rules.
- [ ] Improve actual village frequency, targeting an average horizontal distance of 400 to 800 blocks.
- [ ] Verify the generation of woodland mansions, ocean monuments, ancient cities, and other rare structures across more seeds.
- [ ] Verify that vanilla progression remains accessible, particularly strongholds.
- [ ] Optimize `/locate`, performance, and compatibility with third-party mods.
- [ ] Fix remaining terrain issues and validate a stable Vanilla foundation.

### Phase 3 — Vanilla+ Exploration (0.6.x / Chocolate)

- [x] Integrate the first five families of original structures.
- [x] Introduce V2 loot tables and initial structure variants.
- [x] Implement Secret's mechanisms and multiple placement modes.
- [ ] Add new structures, ruins, and exploration sites.
- [ ] Expand structure variants, placement conditions, and rewards.
- [ ] Develop gameplay features suited to Survival on floating islands.
- [ ] Explore a standalone datapack distribution of structures for standard Minecraft worlds.

### Phase 4 — Original Content (0.7.x and Beyond, Tentative)

- [ ] New blocks, ores, and resources.
- [ ] New items and equipment.
- [ ] Original mobs and new interactions.
- [ ] Radiant Isles-specific gameplay mechanics and progression.
- [ ] Develop the mod's visual identity and fictional world.

### Phase 5 — Version 1.0

- [ ] Stabilize the selected editions.
- [ ] Validate Survival progression and balancing.
- [ ] Optimize world generation and expand compatibility testing.
- [ ] Complete documentation and prepare a stable public release.

## Development History

| Version | Major milestone |
| --- | --- |
| `0.0.x` | Generator prototypes, world preset, and island size categories. |
| `0.1.x` | Biomes and initial vanilla generation features. |
| `0.2.x` | Starting island, island density, terrain, and vertical overlaps. |
| `0.3.x` | Archipelagos, hydrology, structures, and initial performance fixes. |
| `0.4.x` | Migration to Minecraft 26.3 and improvements to terrain, oceans, and structures. |
| `0.4.8` | World generation milestone with satisfactory in-game test results. |
| `0.5.0–0.5.3` | Reintroduction of underground generation, cave improvements, and terrain cleanup. |
| `0.5.4` | Vanilla foundation and adaptive village foundations. |
| `0.6.0` | First Radiant edition featuring original structures. |
| `0.5.5+compat.2` / `0.6.1+compat.2` | External structure adaptation, placement improvements, Cache and Secret updates, and compatibility testing. |

| `0.5.7` / `0.6.3` | Layered surfaces, deeper dimension and biome integration. |
| `0.5.6` / `0.6.2` | Vanilla / Chocolate naming, hostile balancing, cave openings and fewer Caches. |

Every testable revision receives a distinct version identifier. Versions `0.x` are development releases; `1.0` will mark the first milestone considered complete.

## Development and Building

### Architecture

- **Mod ID:** `radiant_isles`
- **Language:** Java
- **Platform:** Fabric
- **Build system:** Gradle and Fabric Loom
- **World generation engine:** shared by the Vanilla and Chocolate editions
- **Structure resources:** NBT templates, placement rules, and JSON loot tables

The shared engine allows both editions to benefit from world generation improvements without maintaining two independent generators. Chocolate-specific features and resources are kept separate from the Vanilla foundation.

### Building from Source

Install JDK 25 and open the source directory of your chosen edition containing the Gradle Wrapper.

On Windows (PowerShell):

```powershell
.\gradlew.bat build
```

On Linux or macOS:

```bash
chmod +x gradlew
./gradlew build
```

JAR files produced by a successful build are normally located in `build/libs/`.

The exact dependencies are in Gradle. The delivered JARs were built directly with JDK 25 against the full game classpath and exercised under Fabric. The distribution could not be fetched by the Gradle Wrapper in this environment, so the complete Loom build is not certified here.

### Testing World Generation

Create a new world using the Radiant Isles preset and record its seed. Enable commands if necessary, then use Spectator mode to explore islands at different altitudes.

```mcfunction
/locate structure #minecraft:village
/locate structure minecraft:stronghold
/locate structure minecraft:mansion
```

Island generation determinism was checked across five seeds and 45 regions, using different region processing orders. This check does not cover every possible structure generation order.

## Natural hostile spawning

Balanced mode is active by default on Radiant Isles worlds and limits local concentrations while keeping the vanilla rules for light, difficulty, spawning distance and biome. See [SPAWNING.md](SPAWNING.md) for adjustments, including a Vanilla mode for comparing results or running natural spawn farms.

## Known Issues

- Certain rare structures, particularly woodland mansions, remain difficult to find; their actual generation frequency has not yet been validated.
- The village frequency target has not yet been demonstrated across all structure mods.
- The `/locate` command can be slow with certain external packs, particularly CTOV.
- Minor terrain anomalies have been reported: rectangular patches of materials, sparse vegetation beneath overlapping islands, and small holes in some cave walls. Their status still needs to be verified in the latest revisions.
- Mods that replace Overworld generation may conflict with the Radiant Isles preset.
- Generator updates may create visible transitions between old and newly generated chunks.

## Contributing

Testing feedback, suggestions, and bug reports are welcome in the repository's **Issues** section.

To make a problem easier to reproduce, please include the following whenever possible:

- The edition and exact version of Radiant Isles.
- Your Minecraft, Java, Fabric Loader, and Fabric API versions.
- A list of other installed mods and datapacks.
- The world seed and coordinates of the issue (X, Y, Z).
- Steps to reproduce the issue.
- A screenshot, `latest.log` file, or crash report, with any personal information removed.

Proposed code contributions and new structures can also be discussed through Issues, subject to the project's licensing terms.

## License

No public license is established in the supplied documents. The inherited mod metadata declares All Rights Reserved. The owner should confirm the publication license before uploading to Modrinth or GitHub.

Minecraft belongs to its respective rights holders. *Radiant* is a work by Tony Valente. Radiant Isles is an independent, unaffiliated project.

---

**Radiant Isles — A new world, beyond the horizon.**
