# Radiant Isles — compatibilité des structures (Generation 0.5.5 / Radiant 0.6.1)

## Pourquoi les villages supplémentaires étaient rares
Le générateur d’îles remplaçait les placements d’une liste de clés minecraft fixes. Un nouveau structure_set chargé depuis un datapack restait sur sa grille normale même si toutes ses entrées étaient des villages. Sa grille pouvait donc tomber dans le vide. Remplacer au contraire le contenu d’un set vanilla déjà reconnu conservait l’adaptation ; changer le set et changer ses pièces ne sont pas équivalents.

Le générateur parcourt désormais les sets du registre dynamique. Pour les nouveaux random_spread homogènes : tag de structure minecraft:village ou pool Jigsaw contenant « village » → politique village ; types pyramide du désert/temple de jungle → politique temple. Les poids, biomes, sel et fréquence du fournisseur sont conservés. Le spacing est plafonné par famille, la séparation est redimensionnée proportionnellement. Les ensembles mixtes non reconnus, exclusions externes et placements propriétaires sont conservés. JVM : -Dradiant_isles.villageSpacing=14 (chunks ; plage 4–64). Le choix et le cache restent locaux au générateur Radiant. Un mod utilisant des templates étrangers n’hérite pas automatiquement des fondations indexées par empreinte vanilla. Aucun JAR tiers requis.

## Recherche
Même choix de cellule pour le placement et la recherche, cache borné existant ; Minecraft valide le start. Dans le latest(1).log de la 0.5.4 avec CTOV 4.2.2a, recherche village_plains aboutie en 20 270 ms, 188 lectures de starts sauvegardés, 88 prédictions, deux chargements. Pour ctov:large/village_christmas, l’échantillon à quatre secondes montre le thread actif dans la validation de collisions d’îles. Cela indique du calcul et ne prouve ni interblocage ni cause du crash. Pas de promesse de temps maximum pour une structure impossible.

## Rares
Manoir : cumul du biome compatible, de l’espace intérieur (55 blocs de retrait au point de sélection), des vérifications vanilla et du support des pièces. La forêt sombre figure bien dans les biomes disponibles des grandes catégories. Monuments : profondeur locale de 12 blocs requise. Strongholds : priorité aux hôtes immenses ; chambres : épaisseur >58 au sondage puis vérification des pièces. Cités antiques : le Deep Dark souterrain n’est pas le biome principal de l’île ; une simple recherche par biome de surface n’est pas adéquate. Aucun filtre de roche supprimé. Voir le relevé serveur ci-dessous ; zéro dans cette zone ne démontre ni l'absence mondiale ni la faisabilité.

## Terralith, CTOV et Lios
Pas de lancement avec leurs distributions réelles. Le preset Radiant emploie radiant_isles:volume_islands, sa propre densité de relief et une sélection de biomes par île. Il référence aussi le preset multi_noise Overworld et la densité noodle vanilla. Le terrain Overworld de Terralith et le générateur des îles ne se composent pas automatiquement. Le journal fourni démontre que le générateur Radiant est actif dans la session CTOV ; il ne démontre aucun remplacement précis par Terralith. Pour isoler le problème, créer deux mondes de même seed et preset avec/sans Terralith, comparer les ressources de dimension/preset/densité effectives et la ligne « Radiant Isles worldgen ». Aucun remplacement global de ressources vanilla ajouté. CTOV/Lios non certifiés ; la fixture externe utilise une structure Jigsaw vanilla réenregistrée dans un autre namespace, pas leurs bâtiments.

## Radiant
Cache et son miroir : omission des quinze cellules grass_block de la couche de base (le terrain existant reste en place). Air intérieur, coffre et loot conservés. Secret : tirage seedé à chaque candidat, avant validation. Paramètres JVM radiant_isles.secretUnderground (50) et radiant_isles.secretSemi (30) ; le reste correspond à la surface. Ce sont les poids des tentatives, pas des garanties sur les structures acceptées.

## Tests réels
JDK 25, Minecraft 26.3, Loader 0.20.1, Fabric API 0.168.0+26.3 ; compilation et assemblage directs au JDK. Aucun changement de plugin Gradle ni ajout de modImplementation. Mesures de proximité calculées uniquement parmi les villages observés, sensibles aux bords de la zone. La cible 400–800 n'est pas validée statistiquement. Pas de certification des îles partagées entre plusieurs sets de villages indépendants, des mods externes, ni d’un ordre exhaustif de chargement des chunks.
.b54/gen55.log:Live seed 0: locate structure 832 ms
.b54/gen55.log:DECK expected=55 same_material=55 posts=6
.b54/gen55.log:VILLAGE pieces=57 templates={homes=3, other=35, roads=19} villagers=6
.b54/r61.log:SITE cache -560, 0, -224 box=BoundingBox{minX=-560, minY=35, minZ=-216, maxX=-555, maxY=39, maxZ=-209} containers=1 gravel=0 water=0 dispenser=0
.b54/r61.log:SITE drypond -320, 0, 368 box=BoundingBox{minX=-316, minY=33, minZ=371, maxX=-308, maxY=39, maxZ=380} containers=0 gravel=14 water=0 dispenser=0
.b54/r61.log:SITE igloopond -208, 0, 1504 box=BoundingBox{minX=-203, minY=93, minZ=1499, maxX=-188, maxY=107, maxZ=1516} containers=1 gravel=0 water=0 dispenser=0
.b54/r61.log:SITE pond -16, 0, 544 box=BoundingBox{minX=-8, minY=80, minZ=544, maxX=1, maxY=86, maxZ=552} containers=1 gravel=0 water=38 dispenser=0
.b54/r61.log:SITE secret -1104, 0, -16 box=BoundingBox{minX=-1101, minY=76, minZ=-23, maxX=-1082, maxY=83, maxZ=-2} containers=2 gravel=0 water=0 dispenser=1
.b54/survey55.log:NEIGHBORS seed=1 n=2 meanXZ=561 medianXZ=561 mean3D=565 closestInSurveyToSpawn=244 housesBySize={MEDIUM=[3], SMALL=[3]}
.b54/survey55.log:FAMILY seed=1 type=village_plains probes=25 land=14 accepted=2 pieces=66 nearest=562
.b54/ext55.log:NEIGHBORS seed=0 n=2 meanXZ=1027 medianXZ=1027 mean3D=1027 closestInSurveyToSpawn=391 housesBySize={MEDIUM=[3, 2]}
.b54/ext55.log:FAMILY seed=0 type=village_test probes=25 land=11 accepted=2 pieces=73 nearest=1018
.b54/ext55.log:NEIGHBORS seed=0 n=4 meanXZ=362 medianXZ=349 mean3D=367 closestInSurveyToSpawn=326 housesBySize={IMMENSE=[6], LARGE=[4, 2], MEDIUM=[3]}
.b54/ext55.log:FAMILY seed=0 type=village_plains probes=25 land=15 accepted=4 pieces=198 nearest=225
FAMILY seed=0 type=abandoned_camp_bamboo_jungle probes=9 land=2 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=ancient_city probes=16 land=9 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=buried_treasure probes=144 land=54 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=desert_pyramid probes=36 land=13 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=igloo probes=36 land=15 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=jungle_pyramid probes=36 land=17 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=mineshaft probes=144 land=54 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=monument probes=9 land=4 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=ocean_ruin_cold probes=36 land=20 accepted=3 pieces=24 nearest=45
FAMILY seed=0 type=pillager_outpost probes=36 land=26 accepted=0 pieces=0 nearest=Infinity
FAMILY seed=0 type=ruined_portal probes=25 land=18 accepted=12 pieces=12 nearest=137
FAMILY seed=0 type=shipwreck probes=36 land=19 accepted=1 pieces=1 nearest=Infinity
FAMILY seed=0 type=stronghold probes=4 land=3 accepted=1 pieces=191 nearest=Infinity
FAMILY seed=0 type=swamp_hut probes=36 land=14 accepted=1 pieces=1 nearest=Infinity
FAMILY seed=0 type=trail_ruins probes=36 land=17 accepted=1 pieces=17 nearest=Infinity
FAMILY seed=0 type=trial_chambers probes=36 land=30 accepted=1 pieces=199 nearest=Infinity
NEIGHBORS seed=0 n=6 meanXZ=346 medianXZ=329 mean3D=349 closestInSurveyToSpawn=326 housesBySize={IMMENSE=[6], LARGE=[4, 2], MEDIUM=[3, 3, 2]}
FAMILY seed=0 type=village_plains probes=25 land=15 accepted=6 pieces=271 nearest=225
FAMILY seed=0 type=mansion probes=4 land=1 accepted=0 pieces=0 nearest=Infinity
.b54/r61.log:SITE secret -1104, 0, -16 box=BoundingBox{minX=-1101, minY=76, minZ=-23, maxX=-1082, maxY=83, maxZ=-2} containers=2 gravel=0 water=0 dispenser=1
.b54/r61.log:[23:13:37] [main/INFO]: [STDOUT]: SECRET trap fired
.b54/surface.log:SITE secret 1328, 0, -528 box=BoundingBox{minX=1326, minY=51, minZ=-531, maxX=1345, maxY=58, maxZ=-510} containers=2 gravel=0 water=0 dispenser=3
.b54/surface.log:[23:15:11] [main/INFO]: [STDOUT]: SECRET trap fired
.b54/semi.log:SITE secret -1664, 0, 48 box=BoundingBox{minX=-1672, minY=129, minZ=50, maxX=-1651, maxY=136, maxZ=69} containers=2 gravel=0 water=0 dispenser=3
.b54/semi.log:[23:15:08] [main/INFO]: [STDOUT]: SECRET trap fired
