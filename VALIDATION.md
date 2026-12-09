# Radiant Isles — Release candidate validation
Vanilla 0.5.6 and Chocolate 0.6.2 were built for Minecraft 26.3, Java 25, Fabric Loader 0.20.1 and Fabric API 0.168.0+26.3. Neither edition is certified for public release yet.

## Build and environment
The Gradle Wrapper attempted to download Gradle 9.7.1 three times; the Java process received `java.net.SocketException: Network is unreachable`. Source archives include the original wrapper and keep the existing Loom/dependency configuration. All production Java and mod metadata/resources were compiled and packaged with the JDK 25 against the complete Minecraft/Fabric classpath. Fabric loaded both resulting JARs and created worlds using `radiant_isles:floating_islands`. This is a tested direct JDK build, not a Loom build.

No client rendering or multiplayer session with human players was tested. The mod metadata's existing licensing string is unchanged. The owner should confirm the public license and run the complete local Gradle build before posting.

## Natural spawning
The test with already loaded zombies at the starting island allowed attempts with one, two or three nearby mobs and blocked an attempt with four to eight. Moving the same mobs to Y+32 removed that local block. The test also verified that no mob was removed and that a smaller island and a confined cave lower the ceiling.

Normal difficulty, seed 0, same Vanilla 0.5.6 JAR in both modes: the headless harness ran 480 rounds of Minecraft's actual per-chunk monster spawning in the same 49 loaded chunks. A Fabric fake player provided the distance checks; the test replaced the per-player chunk eligibility gate to make the experiment run without a network client. It counted entities during controlled attempts rather than playing 480 regular game ticks. One run per mode; Minecraft rolls were not fixed across processes. At round 480: **Balanced 6 active hostiles (2 within 64 blocks), Vanilla 25 (4 within 64 blocks)**. Observed loop time was 260 vs 399 ms; this is not a TPS or overhead benchmark. Longer first nights, farms, villages and multi-player interactions remain to be tested. See SPAWNING.md for tuning and the opt-out.

## World generation
The region test passed on 5 seeds, 45 regions and 3,029 islands; it checked the starting floor, size range, spacing, overlaps, water-plan invariants and reverse/parallel processing of regions. The sample contained 1,205 satellites, 169 lakes and 13 ocean basins. The release keeps the same island layout rules in both editions. This does not certify every structure order or renderer.

The new cave routine found and verified an exposed air opening in generated chunks on seed 0 at **(-25, 32, 823)** and on seed 1 at **(-656, 74, 535)**. These are spot checks of the openings, not a census of through-caves, arches or aquatic leaks. Selected vanilla vegetation placements can test the lower terrain of stacked islands; no player-side visual survey verified its coverage. Surface material rules were unchanged. River planning now rejects banks with an abrupt nearby wall; no global surface or water rewrite was made.

## Rare structures and progression
- **Woodland mansion, seed 0**: located at X=1488, Z=-1952; 542 pieces. Reading the generated blocks found 15,989 dark oak planks, 2,629 carpets and 53 chests inside the bounding box. The support rule checks the ground floor over a single island. The observed cold search was 7.85 s and the repeat was under the millisecond clock resolution. The previous compat.2 bounded scan on this seed returned no mansion. This is proof of generation, not a general frequency guarantee.
- **Stronghold, seed 0**: the Eye of Ender locate path and the command returned the start at X=-1040, Z=-96. A generated portal room had all 12 frames; the scripted test placed the missing eyes and observed the active 3×3 portal. A human journey to the room and a complete Survival playthrough were not performed.
- See the end of this report for the bounded structure set census. Acceptance of a start at structure generation status does not establish that its blocks or loot were inspected. No blanket verification of ancient cities, ocean monuments or all rare structures is claimed.

## Chocolate structure tests
The five natural sites were located and their generated blocks inspected in separate seed-0 runs. Cache at X=-848, Z=-128 had its chest; Drypond had all 14 brushable gravel positions and a brush action completed. Igloopond had its chest; the lower approach was not playtested. The generated Pond had a barrel and 38 blocks with fluid; no long-term containment or full enchanted loot frequency test was run. Secret generated in all three modes under tests that select each placement mode: twelve stairs underground, seven semi-buried, one on the surface; the opening had two free blocks of headroom and the trapped chest fired the dispenser in all three trials. The V2 loot tables and all five primary NBT templates and mirror are unchanged byte for byte from the previous compat.2 JAR.

| Cache census, fixed square ±96 chunks | Before: Chocolate predecessor 0.6.1+compat.2 | Chocolate 0.6.2 |
|---|---:|---:|
| Seed 0 | 54 valid starts | 21 |
| Seed 1 | 57 valid starts | 23 |
| Total | 111 | 44 |

That is a **60.4% reduction** in the measured window. The spacing changed from 19 to 32 chunks; the geometric density ratio before suitability checks is (19/32)² ≈ 35.3%, i.e. about 65% fewer candidate cells. Actual cache suitability depends on the seed.

## Dedicated server packs and locate
Each real pack was tested separately on a fresh seed-0 world with the Radiant preset. Times include a cold search and may vary with the hardware, data fixing and the workload. Previous entries are the recorded compat.2 runs, not controlled benchmark medians.

| Pack | First locate, compat.2 | First locate, 0.5.6 | Result in 0.5.6 |
|---|---:|---:|---|
| CTOV 4.2.2a, Lithostitched 2.0.8, Cloth Config | 32.79 s | 37.98 s | #ctov:village → CTOV swamp at 1,134 blocks; 104 saved checks, 3,021 detailed checks and three chunk loads. |
| Lios 0.1.2 | 23.35 s | 21.90 s | #minecraft:village → taiga village at 691 blocks. |
| Terralith 2.6.5 + Lithostitched 2.0.8 | 3.35 s | 3.45 s | The islands generator remained active; vanilla taiga village at 253 blocks. |

No speedup was demonstrated for CTOV. The new bounded cache reuses the candidate biome set rather than rescanning the same raw island footprints once per village variant; it does not alter saved starts or replace the vanilla jigsaw generation. The timing shows that cold searches can still be slow; the Christmas variant was not re-certified. No pack combination and no Sodium, Iris or Distant Horizons behavior was verified. Coexistence with Terralith leaves the terrain and biomes separate. The 400–800 block village target is not established by single nearest-village observations.

## Publication gates still open
Run a full Gradle build on a network-enabled setup, play survival through the first night and later exploration on multiple seeds, verify rare structures and rendering in-game, and confirm the licence. MODRINTH-DRAFT.md contains the English public draft. Nothing was published.

## Supplemental checks
- Balanced mode night harness (same methods, one run each) also produced spawn activity on Easy (5 active, 2 within 64) and Hard (17 active, 9 within 64) after 480 rounds. The samples are not a difficulty calibration or a TPS result.
- The seed-0 waterfall at (844, 84, 324) still flowed into its intended pool after 100 server ticks; the fixture reported no new sideways spill in the monitored dry positions. This covers one waterfall only.
- The seed-0 vanilla plains village at X=192, Z=352 had 57 pieces and 55 of 55 planned foundation blocks confirmed in generated chunks. The bounded seed-0 village census found six starts; the mean distance to the nearest other sampled village was 346 blocks, sensitive to the window and below the long-term 400–800 target.

### Bounded structure start census, Vanilla 0.5.6, seed 0

| Set (first entry) | Candidates sampled | Valid starts |
|---|---:|---:|
| abandoned_camp_bamboo_jungle | 9 | 0 |
| ancient_city | 16 | 0 |
| buried_treasure | 144 | 0 |
| desert_pyramid | 36 | 0 |
| igloo | 36 | 0 |
| jungle_pyramid | 36 | 0 |
| mineshaft | 144 | 0 |
| monument | 9 | 0 |
| ocean_ruin_cold | 36 | 3 |
| pillager_outpost | 36 | 0 |
| ruined_portal | 25 | 12 |
| shipwreck | 36 | 1 |
| stronghold | 4 | 1 |
| swamp_hut | 36 | 1 |
| trail_ruins | 36 | 1 |
| trial_chambers | 36 | 1 |
| village_plains | 25 | 6 |
| mansion | 4 | 0 |

This is a fixed window rather than a global search. Hence the zero mansion count in this table and the verified mansion outside the window are consistent.
