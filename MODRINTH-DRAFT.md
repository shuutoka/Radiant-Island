# Radiant Isles — Vanilla
**Short summary:** Turn the Overworld into a skyborne archipelago with floating oceans, caves, villages, and seven island sizes.

**Suggested categories:** World Generation, Adventure. **Project type:** Mod. **Release:** 0.5.7 alpha candidate. **Game version:** Minecraft Java 26.3. **Loader:** Fabric 0.20.1. **Java:** 25. **Required dependency:** [Fabric API](https://modrinth.com/mod/fabric-api), tested with 0.168.0+26.3. **Environments:** singleplayer and dedicated servers; install on both sides for the supported multiplayer setup.

## Project description
Radiant Isles turns the Overworld into a skyborne archipelago. Start on a guaranteed island and explore seven island sizes, from tiny rock fragments to expansive islands with cliffs, cave networks, villages and floating oceans. The Vanilla edition uses Minecraft's blocks, items, creatures and vanilla structures. Village placement is adapted to the terrain; supported buildings can gain floors, stairs and bridges. Natural hostile spawns keep their vanilla conditions and use a local cap designed for islands. A JVM option restores the original spawning behavior.

### Installation
Install Fabric Loader and Fabric API, then add the Vanilla JAR to your instance's mods folder. Create a new world and choose the Radiant Isles floating islands world type. On a dedicated server use the world preset `radiant_isles:floating_islands`. Vanilla and Chocolate are alternative editions with the same mod ID; use only one.

### Before exploring
This is a release candidate. Some third-party structure packs can make /locate slow. Terralith's terrain and biomes do not merge with the island generator. Several rare structures still need broader validation, and terrain changes can show seams between existing and new chunks. Back up your world before changing editions or versions. See the included compatibility report for test results and limitations.

## Vanilla 0.5.7 / Chocolate 0.6.3 — WorldGen Foundations

- Select an eligible lower exterior surface for vegetation by the real biome’s decoration step. Handle the water-depth filter before heightmap projection; retain downstream survival, space and light checks. At most one extra surface per placement attempt.
- Choose usable structure hosts across vertical layers. Scope structure height projection to the candidate; use it for generation and locate predictions. Check overhead rock. Chocolate sites consider lower dry surfaces.
- Introduce the preset-specific −160..319 dimension; shorten very deep volumetric envelopes before masking. Preserve geological height anchors for ore placement.
- Add native Overworld variants, shoreline habitats and rare sulfur cave regions with vanilla sulfur-gradient bands at cavity walls.
- Read optional external biome families from tags and allow datapack-defined surface materials; no new required mods. No changes to Chocolate templates or loot tables.

### Previous 0.5.6 changelog
- Balanced mode for natural hostile spawns, with an opt-out.
- More coherent cave mouths and lower vegetation placement in selected overlapping-island cases.
- Ground-floor support checks for mansions and cached village biome checks.
- Improved screening for river banks.
- Renamed Generation to Vanilla.

## Publication checklist for the owner
Confirm the license; keep the existing rights metadata until that decision. Add verified game screenshots when available. Run the independent Gradle build, validate survival and rare structures, then publish the intended JAR and link the public source repository. This draft has not been published.
