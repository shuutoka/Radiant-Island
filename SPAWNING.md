# Natural hostile spawning
Balanced is the default for worlds using the Radiant Isles chunk generator. Vanilla limits scale with eligible chunks and per-player category counts; this includes eligible chunks that offer little habitable ground. Our generation-time call to Minecraft's spawn routine only populates the CREATURE category. No extra hostile pass was introduced.

The additional rule runs only inside NaturalSpawner.spawnForChunk, for MONSTER, after the vanilla spawn predicate. It counts existing non-persistent hostiles from the loaded entity index within a horizontal radius and a narrow vertical range (six blocks either way). It chooses the island by its closest valid surface/rock interval and checks loaded floors and headroom on a sparse 5×5 grid at approximately the attempted spawn altitude. Smaller islands have lower ceilings, confined caves allow fewer mobs and nearby stacked islands may use separate ceilings. Biome spawn tables, light, distance, Peaceful/Easy/Normal/Hard and global caps are preserved. Lush Caves and Deep Dark receive a modest local ceiling reduction when the vanilla attempt is otherwise eligible. No chunks are force-loaded for this rule; no entities are removed.

| JVM property | Default | Effect |
|---|---:|---|
| `radiant_isles.hostileMode` | balanced | Set to `vanilla` to skip this rule. |
| `radiant_isles.hostileDensity` | 100 | Scale island and habitat ceilings by this percentage (10–400). |
| `radiant_isles.hostileLocalMax` | 8 | Absolute local ceiling (1–32). |
| `radiant_isles.hostileRadius` | 20 | Horizontal count radius in blocks (8–32). |

Example JVM arguments: `-Dradiant_isles.hostileMode=vanilla` or `-Dradiant_isles.hostileDensity=75 -Dradiant_isles.hostileLocalMax=6`. Restart the game or dedicated server after changing the JVM arguments. Client settings do not override the dedicated server.

Existing mobs, spawners, trial spawners, raids, bosses, commands, breeding, water mobs and passive mobs retain their own spawning routes. Hostiles already nearby can still contribute to the natural cap if they are not persistent. Farms that rely on natural hostile spawns may produce fewer mobs; switching to Vanilla mode restores the original route without replacing the world's terrain.
