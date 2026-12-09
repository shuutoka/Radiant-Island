## Vanilla 0.5.7 / Chocolate 0.6.3 — WorldGen Foundations

- Select an eligible lower exterior surface for vegetation by the real biome’s decoration step. Handle the water-depth filter before heightmap projection; retain downstream survival, space and light checks. At most one extra surface per placement attempt.
- Choose usable structure hosts across vertical layers. Scope structure height projection to the candidate; use it for generation and locate predictions. Check overhead rock. Chocolate sites consider lower dry surfaces.
- Introduce the preset-specific −160..319 dimension; shorten very deep volumetric envelopes before masking. Preserve geological height anchors for ore placement.
- Add native Overworld variants, shoreline habitats and rare sulfur cave regions with vanilla sulfur-gradient bands at cavity walls.
- Read optional external biome families from tags and allow datapack-defined surface materials; no new required mods. No changes to Chocolate templates or loot tables.

# 0.5.3 — Cleaning Pass

- Silhouette : les lobes déformés pouvaient rester épais jusqu’à la limite elliptique de réservation : au bloc suivant, toute la colonne disparaissait. Le masque et la profondeur s’atténuent désormais à l’approche de cette limite. Aucun déplacement de centre, aucun changement des décisions de collision.
- Océans : un intervalle de Y autour de l’altitude de référence suffisait à produire du sable sec, même loin d’un rivage. La plage sèche est désormais marquée par le raster des cinq premières colonnes de berge, si elles reposent sur assez de roche. Les sédiments du fond ne constituent plus jusqu’à six blocs superposés de sable ou de gravier. Les faces sèches hors plage montrent la roche.
- Marais et mangroves : l’ancien raster relevait aussi les sols secs éloignés jusqu’au niveau du bassin. Son interpolation, prévue pour douze blocs, se terminait brutalement après huit blocs dans les marais ; elle sautait également les colonnes minces. La nouvelle berge retrouve la hauteur native à la fin de sa portée et les zones sèches hors bande restent intactes. L’amplitude est comprimée uniquement sur les îles marécageuses du preset volumétrique.
- Neige : la feature vanilla consulte seulement la hauteur MOTION_BLOCKING la plus haute par X/Z, y compris si plusieurs îles se superposent. Une finition après décoration examine aussi le dessus extérieur de chaque île. Elle vérifie l’air disponible, le biome réel et Biome.shouldSnow (température, lumière et support), évite les plafonds proches et applique le drapeau snowy si le support le possède.
- Géodes : les quelques points que vérifie la feature vanilla ne garantissent pas la présence d’une île autour de sa coque. Un contrôle préalable vérifie toutes les colonnes de sa boîte de génération avec deux blocs de marge dans le même intervalle rocheux de la même île. Si le test passe, Minecraft réalise le placement et les fissures habituels. Le contrôle n’agit pas sur les générateurs vanilla.
- Version du moteur volume-r053 ; pas de nouveau bloc ni de changement des dépendances.

# 0.5.2 — Intégration des pseudo-rivières

- Cause en 0.5.1 : IslandWaters fixait le niveau à referenceY moins 1 à 4, indépendamment de la vallée. WetAtlas acceptait des colonnes à ±8 blocs puis interpolait la berge vers max(level, groundY) : même le bord extérieur pouvait rester au-dessus du terrain. Sur les îles de pics, le raster ignorait aussi le décalage d’échantillonnage utilisé par la surface.
- RiverReach échantillonne huit tracés sinueux sur le relief volumétrique de l’île, dans le même référentiel que le terrain. Il compare des tronçons continus de faible dénivelé, privilégie la longueur et les altitudes basses, réduit le lit selon la réserve de roche et garde la plus grande composante connectée. Un tronçon court peut devenir une mare, et une candidature sans bassin viable est abandonnée.
- Le niveau du bassin dépend du point bas du tronçon retenu. Les berges sèches sont seulement écrêtées, de trois blocs maximum, sur deux blocs de largeur. Les quatre côtés de chaque colonne mouillée sont contrôlés, y compris au-delà des limites de chunk.
- Sur certains reliefs descendants, le plan autorise un seul déversoir vers une petite vasque inférieure. Un cas plus rare autorise une sortie de falaise après vérification de la colonne de vide et des îles voisines. Un tick de fluide et le post-traitement du chunk amorcent l’écoulement vanilla ; aucune colonne de sources verticales n’est posée.
- Aucun changement des presets, des graphes de grottes, du placement des îles, des structures ou des règles des océans, lacs indépendants et marais. Les grottes continuent à respecter le toit sous le nouveau lit.

# 0.5.1 — Cave Generation & Balancing

- La 0.5.0 testait un bruit spatial dans chaque cellule assez profonde de chaque grande île. Ce n’était pas un tirage à 10 % par île : une île assez large avait de nombreuses occasions de franchir le seuil Lush. Il n’existait pas de fallback vers Lush. Les satellites bas possèdent séparément un biome principal historique ; la mise à jour conserve ce choix de surface.
- CaveRegions : un tirage immuable par région (moyenne/grande : 1 ; immense : 2 ; gigantesque : 4). Poids centralisés 80/10/8/2. Les régions sont séparées par des frontières continues déformées ; le Deep Dark non admissible reste ordinaire. Les petites catégories héritent du biome principal. Enregistrements dans les palettes via la source de biomes existante. Les features vanilla Lush, comme lush_caves_vegetation, conservent leur filtre de biome : tentative dans un chunk mixte et placement effectif à la position sont distincts.
- CaveNetwork : couloirs courbes à pente modérée et largeur variable, chambre principale avec pilier, embranchement vers une seconde chambre, rampe vers un étage inférieur si la masse le permet. Ce champ est combiné avec les bruits 3D de Minecraft et borné par les vrais intervalles rocheux. Il ne consulte pas le type de région souterraine.
- La 0.5.0 utilisait les bruits vanilla, mais aucun graphe vanilla de grotte complet. Les nouveaux presets volumétriques référencent directement minecraft:overworld/caves/noodle via le codec. Le graphe du registre est compilé avec RandomState et échantillonné dans le cache de densité. Le masque des Cheese et Spaghetti est adapté aux îles et complète leurs bruits vanilla ; ce n’est pas le NoiseRouter continental entier. Les anciens mondes au codec sans ce champ conservent un calcul de secours pour les Noodle.
- Aucun changement des candidats d’îles, de l’hydrologie de surface, de la distribution des structures, des tables de minerais ou de spawn. Aucun nouveau contenu enregistré.

# 0.5.0 — Underground Update

- Nouveau module IslandUnderground, limité au moteur volumétrique : soustraction dans les intervalles rocheux validés, avant minerais, structures et décorations. Les requêtes de colonnes utilisent les mêmes matériaux que le terrain généré.
- Champs 3D de Minecraft 26.3 (cave_cheese, spaghetti_3d_1/2, noodle_ridge_a/b) initialisés par RandomState, échantillonnés sur une grille de quatre blocs et interpolés. Les seuils de creusement sont locaux : épaisseur, catégorie, proximité du toit et du plancher. Les bruits et leurs paramètres proviennent du registre vanilla ; le masque, les seuils et les failles sont propres aux îles. Aucun carver continental ni aquifère mondial activé.
- Pas de soustraction dans les deux plus petites catégories. Dans les masses épaisses : grandes cavités, passages et débouchés occasionnels. Les fractures sinueuses peuvent ouvrir la surface sur les flancs secs. Les bassins de surface conservent au moins dix blocs non creusés par le module lorsque la masse atteint cette épaisseur.
- Lush Caves, Dripstone Caves et, plus rarement, Deep Dark en profondeur : résolution par quart dans le BiomeSource existant. Les décorations et les règles de spawn sont celles des biomes vanilla.
- Bassins souterrains locaux : une cavité partiellement remplie n’est autorisée qu’après validation de la roche autour de toute son empreinte. Eau horizontale ou lave rare sous Y=0, plancher et rebord conservés.
- Caches bornés par monde. Le preset, les dépendances, les structures, les tables de minerais et la distribution des îles de la 0.4.8 sont conservés.

# 0.4.8 — Hydrologie, implantation des villages et accès aux forteresses

- Le relief issu de la densité vanilla conserve son échelle terrestre. Seuls les océans compriment la variation verticale autour de leur propre altitude. La base du cône conserve son enveloppe rocheuse.
- La profondeur marine dépend maintenant aussi de la distance réelle au rivage et aux îlots. Un parcours en largeur raccorde la rive sèche au terrain et borne les pentes sous-marines. Les cours d’eau gardent une altitude unique par bassin ; leur corridor de transition est élargi.
- Les lacs peuvent présenter une baie latérale ou une péninsule en croissant ; le raccord au terrain s’étend au-delà du bord de l’eau.
- Les petites îles sont éligibles aux villages. Jusqu’à huit plans jigsaw vanilla déterministes sont évalués au même emplacement ; le générateur conserve un plan viable en privilégiant davantage de maisons lorsque la place le permet. Deux habitations au moins sont exigées. Aucun village n’est obligatoire.
- Pour les pièces rigides en bord de falaise, validation et construction partagent le même calcul de plateforme en chêne : connexion au terrain, cinq blocs d’extension maximum, 35 % au plus de la pièce. Pas de piliers jusqu’au vide. Les rues projetées sur le terrain restent soumises à un contrôle du sol.
- Les forteresses utilisent des cellules de 48 chunks dans le preset Radiant Isles. Le biome est contrôlé sur l’île hôte. Les salles et couloirs vanilla sont translatés ensemble dans un intervalle vertical commun validé sur toutes leurs empreintes, avant enregistrement du départ. Le tag de l’œil de l’Ender et les références vanilla restent utilisés.
- Les chambres des épreuves et les mines peuvent également être ajustées verticalement à une masse continue. Les ruines océaniques, épaves et monuments recherchent une profondeur utile. La politique de placement des portails en ruine est inchangée.
- Minecraft 26.3, Java 25 et les dépendances Fabric restent identiques. Identifiant du moteur : volume-r048.

# Changelog

## 0.4.7 — Hydrologie et structures

WetAtlas mesure le dernier intervalle rocheux de chaque colonne du volume existant, réserve une rive intérieure, classe les colonnes utilisables selon relief et bruit continu, puis dimensionne le bassin sur la superficie totale. Minimum de quatre blocs de roche conservés sous le fond. Atlas par île limités à 16 Mio de données de profondeur. Les pseudo-rivières sélectionnent une composante connexe du méandre, avec largeur variable, bras optionnel et profondeur de 1 à 4 blocs. Les lacs ordinaires gardent le modèle 0.4.6.

Les villages cherchent un plateau plus loin du centre selon la taille de l’île ; pièces et profondeur jigsaw vanilla conservées. Les temples de jungle, igloos et Trail Ruins essaient davantage de positions. Centres de repli décalables à l’intérieur de la cellule propriétaire. Les chambres des épreuves sondent des îles profondes. Trail Ruins : contrôle de la base des pièces et du recouvrement sur leur empreinte échantillonnée. Politique des portails inchangée. Ajout du diagnostic de sources de lave vanilla et des sondages de structures sur serveur.

## 0.4.6

Le preset principal demande le codec volumétrique. Surfaces ordinaires, satellites et océans utilisent le champ Overworld 26.3 ; les pics sélectionnent le flanc d’un terrain échantillonné dans la même seed. Les corps rocheux peuvent se prolonger jusqu’à leur plancher lorsque la densité reste positive en profondeur. Les nouvelles côtes peuvent comporter des rentrants.

IslandWaters adapte le lit supérieur et ses berges à un niveau d’eau local constant. Les eaux douces étendues reçoivent des habitats river ou swamp à la résolution de biome vanilla. Le test vanilla des animaux aquatiques de surface consulte le niveau local à l’intérieur de l’eau générée.

Villages : profondeur de jigsaw vanilla, rayon plus grand selon le terrain, une cellule propriétaire par île, au moins trois pièces résidentielles reconnues. Les autres structures de surface prises en charge essaient aussi les centres d’îles compatibles lorsque leurs sondes échouent ; placement des portails inchangé.

## 0.4.5 — Audit et prototype volumétrique

- Enregistre `radiant_isles:volume_islands` avec un codec qui exige la densité. Ajoute le preset **Radiant Isles — Terrain volumétrique (0.4.5)**. Conserve les presets classique et hauteur de la 0.4.4 ainsi que leurs données enregistrées.
- Échantillonne le champ vanilla avant grottes sur une grille 4×8×4. Recentre sa coordonnée verticale pour chaque île et l’intersecte avec un corps de lobes irréguliers et d’épaisseur variable. Les vides entre intervalles solides restent vides.
- Garde le placement historique. La séparation entre couches, la lecture des biomes, les heightmaps et les requêtes de structure utilisent les intervalles réels. Les surfaces humides spécialisées et les petites îles gardent leur chemin classique ; les rivières et lacs classiques ne sont pas appliqués aux surfaces reconstruites.
- Journalise l’identifiant du moteur et de la densité choisis au lancement de chaque monde Radiant Isles ; F3 reprend le moteur.
- Fournit le diff source de la 0.4.3 à la 0.4.4 et un relevé comparatif de six sites sur trois seeds, avec données brutes, cartes de hauteur, contours, pentes et deux coupes par site.

## 0.4.4 — Prototype de topographie vanilla

- Ajoute un second preset. Le preset classique et les sauvegardes qui l’utilisent restent en relief classique.
- Remplace le modelage du haut des îles terrestres moyennes à gigantesques par un échantillonnage de la vraie densité Overworld 26.3 avant grottes. Recentre localement ce relief sur l’altitude de chaque île et conserve la marge entre les couches superposées.
- Protège les bords des plans d’eau existants ; les anciennes rivières en pente sont retirées dans la zone du prototype. Le réseau fluvial de remplacement est reporté.
- Partage les nouvelles colonnes entre géométrie, biomes, heightmaps, aperçus et structures. Ajoute un cache borné de hauteurs et un relevé comparatif de terrain sur plusieurs seeds.

## 0.4.3 — Correctif coffres et cartes (étape P0)

- Déplace le contexte d’aperçu cartographique dans un paquet Java ordinaire. Le paquet réservé aux mixins provoquait une exception au premier vrai rendu de l’aperçu d’une carte d’exploration.
- Instrumente le remplissage différé à son point d’entrée commun, y compris via un double coffre ou un accès automatique. Les tables présentes conservent le chemin de butin vanilla ; si la table est absente, le mod journalise sa clé et conserve l’association et sa seed en attendant une correction du datapack.
- Découpe les mesures de recherche en lecture du stockage, prédiction du départ et chargement de chunk. Une opération toujours active peut écrire la pile du thread serveur. Le nombre de prédictions en cache est borné par type sans effacer les départs enregistrés.
- Les checks de chunks n’attendent que les calculs vanilla d’anneau susceptibles de les concerner. Les recherches normales continuent à utiliser les positions, distances et références vanilla. Les sites sans aucune proposition de biome compatible sont écartés plus tôt.
- Ajoute des statistiques de génération par type avec `/radiantisles debug structure_types`. La géographie et les réglages de placement de la 0.4.2 sont conservés.
- Indexe les lits, cloches et postes de travail à la finalisation des nouveaux chunks Radiant Isles, via le mécanisme de vérification des POI vanilla. Les villages ne sont pas reconstruits.

## 0.4.2 — Ciel ouvert, relief et villages

- Des trouées ouvertes sur toute la hauteur du monde alternent avec les archipels. Le budget des îles est réparti dans les zones habitées et contrôlé sur les mêmes seeds que la 0.4.1.
- Les îles moyennes et grandes combinent contours plus variés, crêtes, plateaux, vallées, sommets excentrés ou collines. Plusieurs profils de dessous donnent des falaises, des socles plus pleins et des pointes décalées.
- Les lacs et océans utilisent plusieurs familles de contours orientés : allongés, courbes, à lobes ou échancrés. Les océans ont des fonds irréguliers et des berges basses. Le niveau d’eau reste horizontal et les bords sont retenus par le terrain.
- Les villages privilégient des zones sèches peu pentues. Le moteur vanilla assemble leurs pièces dans un rayon adapté à l’île, y compris sur certaines îles moyennes. Quelques autres ensembles de structures ont un espacement réduit. Le réglage des portails en ruine est inchangé.
- Avec l’option Coffre bonus, le coffre et le butin vanilla sont placés près du point de départ sur l’île de départ, à son altitude même si une autre île la surplombe.

## 0.4.1 — Structures et stabilité

- Espacement réduit pour les ensembles vanilla ciblés, uniquement dans le générateur Radiant Isles. Les candidats de surface recherchent des îles de biome adapté et disposant d’un recul suffisant. Les poids des variantes, la sélection des pièces et les tables de butin restent ceux de Minecraft. Les placements des cités anciennes et des strongholds conservent leurs paramètres.
- Vérification des pièces avant l’enregistrement d’un départ, avec vérification du volume sous terrain sur toute l’emprise des pièces souterraines. Les pièces de deux structures ne peuvent pas se chevaucher si elles démarrent dans le même chunk.
- Les recherches de structures écartent plus tôt les chunks sans terrain et les départs incompatibles avec la géométrie. Elles passent toujours par le système vanilla, y compris pour les structures sauvegardées.
- La prévisualisation des cartes d’exploration réutilise les biomes des chunks chargés et interroge la géographie directement pour les autres. Le rendu de la carte et les règles de butin ne sont pas remplacés.
- Index d’emprise des îles par région et caches bornés pour les sites de structure et les relevés de biome. Diagnostic agrégé des départs de structure, journal des recherches lentes, des cartes et du remplissage des coffres.
- Terrain, distribution des îles, biomes, spawn et hydrologie de la 0.4.0 conservés. Version minimale de Fabric API portée à 0.168.0.

## 0.4.0 — migration 26.3

- Adaptation à la phase terrain, aux résolveurs de biome et aux règles vanilla de peuplement de Minecraft 26.3. Le preset est déclaré dans le tag `minecraft:normal`. Fabric API est obligatoire.
- Séparation du champ des îles, de leur géométrie et du support des structures. Le cache partage les colonnes d’un chunk entre les requêtes de terrain, de hauteur et de biome.
- Placement déterministe en deux passes pour les îles principales : une proposition écartée ne réserve plus systématiquement une zone autour d’elle. Collision contrôlée sur les volumes, avec une présélection peu coûteuse. Densification par la répartition des petites îles sur davantage d’altitudes et par quatre budgets d’archipel.
- Biome attribué au volume et à l’air habitable. Dappled Forest rejoint les biomes disponibles ; les biomes de montagne et océaniques sont conservés.
- Berges des lacs vérifiées bloc par bloc sur le contour. Les rivières conservent une pente et ne déclenchent plus de post-traitement sur toute la masse d’eau d’un lac.
- Les structures conservent le pipeline vanilla. Le filtre examine les pièces après leur génération, à leurs altitudes respectives, avant que les références soient écrites.
- Diagnostics opérateur et tests de géographie.

## 0.5.4 — Generation
Les fondations suivent les cellules basses et les portes de 357 modèles vanilla orientés, plutôt que leur rectangle de toit. Les écarts sous les maisons déclenchent des planches et des supports courts. Sur les rues, une traversée exige deux appuis sur le même tracé et la même île. Bois de jungle pour le désert, acacia pour la savane, épicéa pour les villages froids, chêne pour les plaines. Le percement des trois blocs du dessous par les petites galeries aléatoires est remplacé par une ouverture réservée aux galeries principales. Aucun contenu original dans cette édition.

## radiant-isles-generation-0.5.5
Les sets random_spread supplémentaires homogènes de villages ou temples sont adaptés dans le preset. Les exclusions externes et les familles inconnues gardent le placement fourni.

## 0.5.5+compat.2
- Fondations à partir des modèles chargés et mis en cache, dont les remplacements de Lios.
- Présélection des îles de la cellule village et filtre du biome des variantes avant la prédiction de nouveaux starts.
- Manoirs : recherche sur les îles au moins immenses et exclusion en dessous de la hauteur exigée par le test vanilla.


## 0.5.6 — Vanilla release candidate

- Default Balanced mode limits natural hostile concentrations in the local three-dimensional habitat; Vanilla mode restores the original spawning rules.
- Natural openings that follow seeded connected cave galleries; a rock skin reduces isolated rim pinholes while wet terrain retains protection.
- Lower vegetation placement for selected vanilla features where overlapping islands leave room and the local biome allows the feature.
- Mansion checks use the ground floor instead of requiring an independent support surface for every upper floor.
- A bounded, per-world cache reuses the candidate biome set among the many village variants considered by locate.
- River banks next to unusually high walls are screened during waterway planning.
