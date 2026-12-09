# Radiant Isles — validation Vanilla 0.5.7 / Chocolate 0.6.3

**Environnement.** Minecraft Java 26.3, Java 25, Fabric Loader 0.20.1 et Fabric API 0.168.0+26.3. Compilation javac et assemblage jar du JDK 25. Le wrapper a échoué au téléchargement de Gradle 9.7.1 après trois tentatives ; le build Loom n’est pas certifié. Aucun changement de dépendance Gradle. Les éditions partagent le même ID ; installer un seul JAR.

**Îles superposées.** La heightmap vanilla expose une hauteur par colonne. L’ancien correctif filtrait les noms des features et exigeait de la terre ; de plus le filtre de profondeur d’eau pouvait rejeter la colonne avant le placement par heightmap. La correction cible les surfaces extérieures sèches du bon biome, puis laisse agir les filtres vanilla. Les structures peuvent choisir une surface plus basse selon l’espace disponible et leur biome. Les structures sans projection compatible, les plafonds bas et la véritable ombre restent des limites. Il n’existe pas un démarrage indépendant par étage et par structure dans le même chunk.

| Contrôle | Résultat |
|---|---|
| Géométrie, cinq seeds, ordre inversé et parallèle | 45 régions, 3 032 îles, 1 206 satellites, sept catégories |
| Sous une autre île, seed 0 | 12 chunks superposés : 21 blocs de tronc et 38 blocs de fleurs/herbes dans les six blocs au-dessus du sol inférieur ; ancienne version : 0 et 38 (échantillons proches mais non identiques) |
| Deuxième seed, −583 | 16 chunks superposés : 8 blocs de tronc et 186 de fleurs/herbes ; ce ne sont pas des nombres d’arbres |
| Superposition triple, seed 0 | Chunk généré à X/Z −318/97 ; surfaces supérieures Y=16, 41 et 158. La décoration des trois étages de ce cas n’a pas été établie |
| Structures | Village de savane de 57 pièces, portion sous un surplomb à 817/86/302 ; Cache sous un surplomb à −338/36/352. Pas de confirmation d’un village CTOV ou Lios sous un surplomb |
| Stronghold | Seed 0, salle à proximité de −1040/−96 : 12 cadres et 9 blocs de portail activés |
| Chocolate | Les cinq sites trouvés ; 14 blocs de gravier archéologique pour Drypond, brossage réussi ; Secret : 12 blocs d’escalier, déclenchement du dispenser confirmé |
| Sulfur Caves | Seed 0, 615/7/−701 : palette minecraft:sulfur_caves ; trois blocs de soufre/cinabre dans le voisinage échantillonné |
| CTOV | Serveur dédié : /locate #ctov:village a trouvé un village alpin à −1200/−1104 en 22,4 s à froid. La recherche reste lente ; un test limité à 12 régions n’a donné aucun résultat |
| Profondeur échantillonnée (seed 1) | Micro 17, minuscule 6, petite 13, moyenne −8, grande −47, immense −60, gigantesque −62. Jusqu’à 32 îles par catégorie (19 gigantesques), neuf colonnes visées par île : minima de l’échantillon, pas limites universelles |
| Performances, dédié local, seed 42 | Quatre chunks forcés, sondage toutes les secondes : colonne de référence prête après 9,57 s (0.5.6) / 10,45 s (0.5.7). Pic RSS au sondage : 638 / 746 Mio. Sprint de 200 ticks sans joueur : 0,58 / 0,50 ms par tick. Une passe par version, machine partagée ; pas un benchmark multijoueur |

La plupart des essais ci-dessus précèdent le dernier ajustement isolé du référentiel de hauteur des minerais. Les essais de fumée sur les JAR livrés figurent ci-dessous. Aucun test visuel avec shaders, aucune certification d’une publication stable, aucune garantie de temps maximal de /locate. Les couches intermédiaires peuvent rester clairsemées si les filtres de lumière, de substrat ou de hauteur échouent.

**Reproduction locale.** Créer des mondes neufs du preset Radiant Isles, seeds 0, 1 et −583. Comparer les palettes (F3), le sol et les blocs générés autour des coordonnées ci-dessus. Tester BOP dans un profil séparé avec TerraBlender et GlitchCore. Sous Windows : Java 25 puis `.\gradlew.bat build` et `.\gradlew.bat worldgenChecks`. Conserver les anciens mondes séparément.

**JAR livré, lastVanilla**

`LIMIT min=-160 height=480 generator=-160/480`

`PALETTES [minecraft:beach, minecraft:birch_forest, minecraft:dappled_forest, minecraft:desert, minecraft:dripstone_caves, minecraft:forest, minecraft:jungle, minecraft:mangrove_swamp, minecraft:meadow, minecraft:ocean, minecraft:plains, minecraft:savanna, minecraft:savanna_plateau, minecraft:snowy_plains, minecraft:swamp, minecraft:taiga, minecraft:the_void]`

`SCAN chunks=26 stacked=12 triple=0 lowerLogs=21 lowerPlants=38 starts=0 mins={LARGE=-27, MEDIUM=89, MICRO=70, MINIATURE=4, SMALL=4}`

**JAR livré, bopLast**

`SULFUR actual 615 7 -701 sulfur/cinnabar=3`

`TARGET minima={GIGANTIC=106, IMMENSE=-44, LARGE=-7, MEDIUM=9, MICRO=12, MINIATURE=0, SMALL=3} triple=true sulfur=true originGrass=true external=[biomesoplenty:fir_clearing, biomesoplenty:marsh, biomesoplenty:mystic_grove, biomesoplenty:ominous_woods, biomesoplenty:origin_valley, biomesoplenty:prairie, biomesoplenty:rocky_rainforest, biomesoplenty:snowy_maple_woods, biomesoplenty:woodland]`

# Compatibilité des biomes externes

Test : Minecraft 26.3, Java 25, Fabric Loader 0.20.1, Fabric API 0.168.0+26.3, Biomes O’ Plenty 26.3.0.0.18 Fabric, TerraBlender 26.3.0.0.9 et GlitchCore 26.3.0.0.5. Aucune nouvelle dépendance obligatoire.

Le preset volumétrique lit le tag dynamique `#minecraft:is_overworld` après liaison des registres, trie les identifiants par famille et garde une sélection stable pour une même île. Une île ordinaire éligible a une chance sur cinq d’utiliser sa famille externe si elle contient des candidats. L’île de départ garde son biome vanilla. Les tags Nether, End et `radiant_isles:exclude` excluent un biome. Les tags reconnus de grotte, marais, océan, montagne, forêt, taïga, jungle, savane, désert, badlands, neige et plaine pilotent le classement ; le froid tient aussi compte de la température. Les biomes non classés restent à l’écart. Le tirage externe en grotte ne remplace ni le Deep Dark ni les Sulfur Caves.

Le terrain utilise le profil géologique de la famille ; le biome enregistré fournit ses propres features, listes de créatures et compatibilités de structures. Les sélecteurs climatiques et l’ensemble des material rules TerraBlender ne sont pas exécutés par le générateur. Un datapack peut choisir le bloc de surface avec le tag de biome `radiant_isles:surface/<namespace du bloc>/<chemin du bloc>` ; le bloc doit exister, être solide et sans block entity. Exemple livré : herbe Origin dans les deux variétés d’Origin Valley. Ces règles ne modifient pas un Overworld vanilla.

Preuves, seed 0 : Origin Valley (47, 17) : origin_grass_block et feuilles de chêne Origin ; Mystic Grove (−47, −81) : magic_log, magic_leaves, blue_hydrangea ; Marsh (−206, −207) : reed et watergrass ; Ominous Woods (102, 288) : umbran_log et umbran_leaves. Les positions sont en X/Z. Aucun certificat de compatibilité pour l’ensemble des mods de biomes, les biomes BOP non classés, leurs mobs spécifiques ou toute la distribution des minerais. Le moteur Terralith n’est pas fusionné.

# Hauteur, géologie et sauvegardes

Le nouvel Overworld du preset Radiant Isles volumétrique utilise son propre dimension type : minimum −160, maximum inclus 319, hauteur 480 (30 sections contre 24). Les autres dimensions, les mondes classiques et le vieux preset expérimental de comparaison ne sont pas agrandis. Le sampler de relief conserve son domaine source. Le cône volumétrique est dimensionné avant la construction du volume, selon le rayon le plus court, le profil précédent et la hauteur disponible au-dessus de −62. Les catégories et les satellites conservent leurs contraintes de placement historiques. Il n’y a aucun nouveau monde sous les îles ; des fluides ou des blocs posés par un joueur peuvent y descendre.

Les heightmaps restent celles de Minecraft. Les grottes travaillent dans des volumes rocheux. Les placements de minerais OreFeature/ScatteredOreFeature échantillonnent leur fournisseur de hauteur vanilla avec le référentiel géologique −64..319 : un diamant dont le placement est relatif au fond ne doit pas viser le vide à −160. Les autres features et structures gardent leurs propres règles ; les structures enterrées doivent toujours trouver un volume porteur. Aucun relevé statistique exhaustif des filons.

**Migration testée** : création, sauvegarde et arrêt d’un monde 0.5.6 (seed 1) ; copie ouverte en 0.5.7, chargée et sauvegardée. La tentative de poser un bloc à Y=−150 a été refusée dans les deux versions de cette sauvegarde. La dimension sérialisée garde son ancien type. Aucune conversion automatique de level.dat. Les anciens chunks ne sont pas régénérés ; les nouveaux peuvent présenter d’autres contours inférieurs, biomes et décorations. Pour obtenir −160, créer un nouveau monde. Conserver une copie complète avant de changer de version ou de liste de mods. Ce test n’établit pas la compatibilité de toutes les sauvegardes.

# Minecraft Java 26.3 — inventaire des biomes

67 définitions extraites du JAR serveur officiel. « Observé » signifie que l’identifiant a été lu dans un chunk généré. Échantillon ciblé : il ne mesure pas la fréquence. Les deux autres dimensions conservent leurs générateurs vanilla.

| Identifiant Minecraft | Rôle dans le preset | Observé sur les îles ou dans leur vide |
|---|---|---|
| `minecraft:badlands` | Biome principal éligible | Oui |
| `minecraft:bamboo_jungle` | Biome principal éligible | Oui |
| `minecraft:basalt_deltas` | Nether uniquement | Sans objet |
| `minecraft:beach` | Rivage | Oui |
| `minecraft:birch_forest` | Biome principal éligible | Oui |
| `minecraft:cherry_grove` | Biome principal éligible | Oui |
| `minecraft:cold_ocean` | Biome principal éligible | Oui |
| `minecraft:crimson_forest` | Nether uniquement | Sans objet |
| `minecraft:dappled_forest` | Biome principal éligible | Oui |
| `minecraft:dark_forest` | Biome principal éligible | Oui |
| `minecraft:deep_cold_ocean` | Biome principal éligible | Oui |
| `minecraft:deep_dark` | Région souterraine | Non observé |
| `minecraft:deep_frozen_ocean` | Biome principal éligible | Oui |
| `minecraft:deep_lukewarm_ocean` | Biome principal éligible | Oui |
| `minecraft:deep_ocean` | Biome principal éligible | Oui |
| `minecraft:desert` | Biome principal éligible | Oui |
| `minecraft:dripstone_caves` | Région souterraine | Oui |
| `minecraft:end_barrens` | End uniquement | Sans objet |
| `minecraft:end_highlands` | End uniquement | Sans objet |
| `minecraft:end_midlands` | End uniquement | Sans objet |
| `minecraft:eroded_badlands` | Biome principal éligible | Oui |
| `minecraft:flower_forest` | Biome principal éligible | Oui |
| `minecraft:forest` | Biome principal éligible | Oui |
| `minecraft:frozen_ocean` | Biome principal éligible | Oui |
| `minecraft:frozen_peaks` | Biome principal éligible | Oui |
| `minecraft:frozen_river` | Habitat aquatique local | Non observé |
| `minecraft:grove` | Biome principal éligible | Oui |
| `minecraft:ice_spikes` | Biome principal éligible | Oui |
| `minecraft:jagged_peaks` | Biome principal éligible | Oui |
| `minecraft:jungle` | Biome principal éligible | Oui |
| `minecraft:lukewarm_ocean` | Biome principal éligible | Oui |
| `minecraft:lush_caves` | Région souterraine | Oui |
| `minecraft:mangrove_swamp` | Biome principal éligible | Oui |
| `minecraft:meadow` | Biome principal éligible | Oui |
| `minecraft:mushroom_fields` | Biome principal éligible | Oui |
| `minecraft:nether_wastes` | Nether uniquement | Sans objet |
| `minecraft:ocean` | Biome principal éligible | Oui |
| `minecraft:old_growth_birch_forest` | Biome principal éligible | Oui |
| `minecraft:old_growth_pine_taiga` | Biome principal éligible | Oui |
| `minecraft:old_growth_spruce_taiga` | Biome principal éligible | Oui |
| `minecraft:pale_garden` | Biome principal éligible | Oui |
| `minecraft:plains` | Biome principal éligible | Oui |
| `minecraft:river` | Habitat aquatique local | Oui |
| `minecraft:savanna` | Biome principal éligible | Oui |
| `minecraft:savanna_plateau` | Biome principal éligible | Oui |
| `minecraft:small_end_islands` | End uniquement | Sans objet |
| `minecraft:snowy_beach` | Rivage | Oui |
| `minecraft:snowy_plains` | Biome principal éligible | Oui |
| `minecraft:snowy_slopes` | Biome principal éligible | Oui |
| `minecraft:snowy_taiga` | Biome principal éligible | Oui |
| `minecraft:soul_sand_valley` | Nether uniquement | Sans objet |
| `minecraft:sparse_jungle` | Biome principal éligible | Oui |
| `minecraft:stony_peaks` | Biome principal éligible | Oui |
| `minecraft:stony_shore` | Rivage | Non observé |
| `minecraft:sulfur_caves` | Région souterraine | Oui |
| `minecraft:sunflower_plains` | Biome principal éligible | Oui |
| `minecraft:swamp` | Biome principal éligible | Oui |
| `minecraft:taiga` | Biome principal éligible | Oui |
| `minecraft:the_end` | End uniquement | Sans objet |
| `minecraft:the_void` | Vide entre les îles | Oui |
| `minecraft:warm_ocean` | Biome principal éligible | Oui |
| `minecraft:warped_forest` | Nether uniquement | Sans objet |
| `minecraft:windswept_forest` | Biome principal éligible | Oui |
| `minecraft:windswept_gravelly_hills` | Biome principal éligible | Oui |
| `minecraft:windswept_hills` | Biome principal éligible | Oui |
| `minecraft:windswept_savanna` | Biome principal éligible | Oui |
| `minecraft:wooded_badlands` | Biome principal éligible | Non observé |
