# Radiant Isles

**Redécouvrez Minecraft dans un monde où les continents ont laissé place à des milliers d'îles flottantes.**

![Minecraft](https://img.shields.io/badge/Minecraft-26.3-62A744)
![Fabric](https://img.shields.io/badge/Mod%20Loader-Fabric-DBD0B4)
![Java](https://img.shields.io/badge/Java-25-E76F00)
![Generation](https://img.shields.io/badge/Generation-0.5.5%2Bcompat.2-3979B8)
![Radiant](https://img.shields.io/badge/Radiant-0.6.1%2Bcompat.2-8957C5)
![Status](https://img.shields.io/badge/Statut-Alpha-E0A52B)

Radiant Isles est un mod de génération de monde pour **Minecraft Java Edition**, développé pour Fabric. Librement inspiré de l'univers du manga *Radiant*, il transforme l'Overworld en un vaste archipel aérien, tout en conservant l'esprit de Minecraft et de son mode Survie.

Des minuscules fragments de roche aux gigantesques îles montagneuses, chaque île possède sa propre identité. Le joueur explore un monde tridimensionnel, où les terres peuvent se trouver aussi bien au-dessus qu'au-dessous de lui, avec des forêts, des océans suspendus, des villages, des grottes et des trésors à découvrir.

Le projet est indépendant et n'est pas un produit officiel de Minecraft ou de Radiant.

<!-- Ajouter ici une capture représentative du monde :
![Panorama de Radiant Isles](docs/images/panorama.png)
-->

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Éditions du mod](#éditions-du-mod)
- [Structures originales](#structures-originales)
- [Installation](#installation)
- [Compatibilité](#compatibilité)
- [Roadmap](#roadmap)
- [Historique du développement](#historique-du-développement)
- [Développement et compilation](#développement-et-compilation)
- [Problèmes connus](#problèmes-connus)
- [Contribuer](#contribuer)
- [Licence](#licence)

## Fonctionnalités

### Un monde entièrement aérien

- Overworld composé d'îles flottantes séparées par le vide.
- Sept catégories de taille : micro, minuscule, petite, moyenne, grande, immense et gigantesque.
- Îles isolées, îles satellites et archipels de densités variables.
- Superpositions verticales permettant d'explorer le monde dans les trois dimensions.
- Reliefs, silhouettes et profondeurs variés : plaines, plateaux, montagnes et falaises.
- Génération procédurale déterministe à partir de la seed du monde.
- Île de départ garantie, conçue pour permettre un début de partie en Survie.

### Des environnements inspirés de Minecraft vanilla

- Biomes terrestres et souterrains de Minecraft.
- Forêts, jungles, déserts, badlands, montagnes et régions enneigées.
- Océans suspendus, plages, marais et mangroves.
- Lacs, pseudo-rivières et cascades adaptés à la géographie des îles.
- Végétation, minerais et créatures vanilla.
- Grottes, tunnels sinueux, grandes chambres, failles et crevasses.

### Une exploration repensée

Les règles de placement des structures sont adaptées à un monde dans lequel une grande partie de l'espace est occupée par le vide. L'objectif est de conserver la progression de Minecraft en Survie tout en rendant les découvertes intéressantes et suffisamment accessibles.

Les villages disposent d'un système de fondations adaptatives qui peut ajouter des planchers, des supports et des pontons aux bâtiments et chemins compatibles. Le moteur tient compte du terrain disponible et de la taille des îles pour limiter les structures mal positionnées.

La fréquence de certaines structures est ajustée dans le preset Radiant Isles. Les structures rares et la compatibilité avec les packs tiers restent des axes de développement.

<!-- Ajouter des captures de villages, de grottes et d'îles océaniques ici. -->

## Éditions du mod

Radiant Isles repose sur un moteur de génération commun. Deux éditions alternatives sont actuellement développées afin de laisser le choix entre une expérience exclusivement vanilla et une expérience enrichie.

| | **Generation** | **Radiant** |
| --- | :---: | :---: |
| Version de développement | `0.5.5+compat.2` | `0.6.1+compat.2` |
| Génération des îles flottantes | Oui | Oui |
| Biomes, minerais et créatures vanilla | Oui | Oui |
| Structures vanilla adaptées | Oui | Oui |
| Fondations adaptatives des villages | Oui | Oui |
| Structures originales et variantes | Non | Oui |
| Tables de loot des structures originales | Non | Oui |
| Nouveaux blocs, minerais et objets exclusifs | Non | Prévu |
| Créatures et mécaniques exclusives | Non | Prévu |

### Radiant Isles — Generation (Vanilla)

L'édition destinée aux joueurs qui souhaitent uniquement transformer la génération de leur monde, sans ajouter de nouveaux blocs, objets, minerais, créatures ou structures propres à Radiant Isles.

Elle constitue également la base technique du projet et peut être utilisée avec une sélection personnelle de mods, sous réserve de compatibilité.

### Radiant Isles — Radiant

L'édition enrichie de Radiant Isles. Elle reprend le même moteur de génération et ajoute progressivement du contenu original, en commençant par des structures d'exploration réalisées avec des éléments vanilla et leurs propres tables de loot.

À terme, cette branche a vocation à accueillir de nouveaux contenus et mécaniques inspirés de l'identité de Radiant Isles.

> [!IMPORTANT]
> Generation et Radiant sont deux éditions alternatives, pas deux mods complémentaires. Elles partagent l'identifiant `radiant_isles`. Installez **un seul des deux JAR** à la fois. Radiant n'a pas besoin de Generation pour fonctionner.

### Évolutions envisagées de la gamme

Les noms et la séparation des futures éditions ne sont pas définitifs.

| Projet / édition envisagée | Concept | Statut |
| --- | --- | --- |
| **Vanilla / Generation** | Génération d'îles flottantes, exclusivement avec du contenu vanilla. | En développement |
| **Structures Radiant** | Datapack autonome proposant des structures et des loots rééquilibrés pour les mondes Minecraft classiques. | Envisagé |
| **Chocolate** | Expérience Vanilla+ : génération enrichie, structures originales et fonctionnalités reposant sur les éléments de Minecraft. | Envisagé ; l'édition Radiant actuelle en constitue une première étape |
| **Cinnamon** | Expérience complète : nouveaux blocs, objets, créatures et mécaniques originales. | Envisagé à plus long terme |

## Structures originales

L'édition Radiant introduit cinq premières familles de structures, construites à la main puis intégrées au système de génération à l'aide de templates NBT.

| Structure | Description |
| --- | --- |
| **Cache** | Petite cache de voyageur contenant du ravitaillement et des ressources utiles à l'exploration. |
| **Drypond** | Mare asséchée partiellement enterrée, avec des découvertes archéologiques. Présente dans des biomes terrestres adaptés, hors biomes humides, froids et océaniques. |
| **Igloopond** | Structure associée aux régions froides et enneigées, avec une partie souterraine à explorer. |
| **Pond** | Mare naturelle abritant un tonneau et des récompenses, dont des objets enchantés. |
| **Secret** | Salle secrète dotée d'un coffre piégé et d'un distributeur de potions. Elle peut apparaître sous terre, semi-enterrée ou en surface. |

Les tables de loot V2 ont été ajustées après des essais en jeu pour mieux récompenser l'exploration. Les structures utilisent des conditions de placement adaptées au biome et au terrain disponible. Les rotations et variantes permettent de diversifier les découvertes.

## Installation

### Prérequis

| Composant | Version de référence |
| --- | --- |
| Minecraft Java Edition | `26.3` |
| Java / JDK | `25` |
| Fabric Loader | `0.20.1` |
| Fabric API | `0.168.0+26.3` |

Ces versions correspondent à l'environnement de développement de la révision `compat.2`. Pour une autre révision, consulter ses notes de publication.

### Installer le mod

1. Installer [Fabric Loader](https://fabricmc.net/use/installer/) pour Minecraft 26.3.
2. Télécharger [Fabric API](https://modrinth.com/mod/fabric-api) dans une version compatible.
3. Récupérer le JAR de l'édition souhaitée dans les fichiers de distribution du projet (onglet **Releases** du dépôt lorsqu'une publication est disponible).
4. Placer Fabric API et le JAR de Radiant Isles dans le dossier `mods` de l'instance Minecraft.
5. Lancer Minecraft avec le profil Fabric.
6. Créer un nouveau monde et sélectionner le type de monde **Radiant Isles / Floating Islands** dans les options de création.

Le preset utilise l'identifiant `radiant_isles:floating_islands`.

> [!WARNING]
> Le mod est encore en développement. Il est recommandé de créer un monde neuf pour chaque mise à jour importante du WorldGen. Sauvegardez vos mondes avant de changer de version ou d'édition. Les chunks déjà générés ne sont pas automatiquement reconstruits et la compatibilité des sauvegardes n'est pas garantie.

## Compatibilité

Radiant Isles cherche à rester compatible avec l'écosystème Fabric, notamment les mods de structures. Il ne nécessite pas CTOV, Lios Overhauled Villages ou Terralith pour fonctionner.

Le moteur adapte les placements de certaines familles de structures enregistrées par Minecraft, les mods et les datapacks. Les règles propres aux fournisseurs sont conservées lorsque leur adaptation ne peut pas être effectuée de manière sûre. Ces ajustements sont limités au générateur Radiant Isles.

### État des essais de compatibilité — `compat.2`

| Mod / pack | État observé |
| --- | --- |
| ChoiceTheorem's Overhauled Villages (CTOV) 4.2.2a | Génération et recherche d'un village externe observées sur serveur dédié. `/locate` reste lent, notamment pour certaines grandes variantes. |
| Lios Overhauled Villages 0.1.2 | Village trouvé avec le preset Radiant ; fondations adaptatives observées sur des modèles remplacés. Validation plus large nécessaire. |
| Terralith 2.6.5 + Lithostitched 2.0.8 | Coexistence observée avec le preset Radiant actif. La topographie et les biomes propres à Terralith ne sont pas intégrés aux îles. |

Les packs ont été essayés séparément. Ces résultats ne garantissent pas une compatibilité complète, ni le bon fonctionnement de toutes les combinaisons de mods.

## Roadmap

La roadmap présente les grandes orientations du projet. Elle peut évoluer en fonction des résultats des tests et des mises à jour de Minecraft. Les numéros futurs et les dates de sortie ne sont pas définitifs.

### Phase 1 — Fondations du WorldGen (0.0.x à 0.4.x)

- [x] Création du preset d'îles flottantes.
- [x] Sept catégories d'îles, formes et reliefs variés.
- [x] Île de départ garantie.
- [x] Archipels, satellites et superpositions verticales.
- [x] Biomes, végétation, minerais et hydrologie vanilla-like.
- [x] Première intégration des structures vanilla.

### Phase 2 — Survie et stabilisation (0.5.x / Generation)

- [x] Réintroduction des grottes et des biomes souterrains.
- [x] Première adaptation des fondations des villages.
- [x] Séparation des éditions Generation et Radiant.
- [x] Première adaptation générique des placements de structures externes.
- [ ] Améliorer la fréquence effective des villages, avec une cible de 400 à 800 blocs en moyenne horizontale.
- [ ] Vérifier la génération des manoirs, monuments océaniques, cités antiques et autres structures rares sur davantage de seeds.
- [ ] Vérifier l'accessibilité de la progression vanilla, notamment les strongholds.
- [ ] Optimiser `/locate`, les performances et la compatibilité avec les mods tiers.
- [ ] Corriger les derniers défauts de terrain et valider une base Generation stable.

### Phase 3 — Exploration Vanilla+ (0.6.x / Radiant)

- [x] Intégration des cinq premières familles de structures originales.
- [x] Tables de loot V2 et premières variantes de structures.
- [x] Mécanismes de Secret et plusieurs modes de placement.
- [ ] Ajouter de nouvelles structures, ruines et lieux d'exploration.
- [ ] Enrichir les variantes, les conditions de placement et les récompenses.
- [ ] Développer des fonctionnalités adaptées à la Survie dans les îles flottantes.
- [ ] Étudier une distribution autonome des structures sous forme de datapack pour les mondes classiques.

### Phase 4 — Contenu original (0.7.x et au-delà, indicatif)

- [ ] Nouveaux blocs, minerais et ressources.
- [ ] Nouveaux objets et équipements.
- [ ] Créatures originales et interactions inédites.
- [ ] Mécaniques de jeu et progression propres à Radiant Isles.
- [ ] Développement de l'identité visuelle et de l'univers du mod.

### Phase 5 — Version 1.0

- [ ] Stabilisation des éditions retenues.
- [ ] Validation de la progression en Survie et de l'équilibrage.
- [ ] Optimisation du WorldGen et tests de compatibilité élargis.
- [ ] Documentation complète et préparation de la distribution publique stable.

## Historique du développement

| Version | Étape principale |
| --- | --- |
| `0.0.x` | Prototypes du générateur, preset et catégories d'îles. |
| `0.1.x` | Biomes et premiers éléments de génération vanilla. |
| `0.2.x` | Île de départ, densité, reliefs et superpositions verticales. |
| `0.3.x` | Archipels, hydrologie, structures et premières corrections de performances. |
| `0.4.x` | Migration vers Minecraft 26.3 et amélioration du terrain, des océans et des structures. |
| `0.4.8` | Jalon de génération jugé concluant lors des essais en jeu. |
| `0.5.0–0.5.3` | Retour du sous-sol, amélioration des grottes et nettoyage du terrain. |
| `0.5.4` | Base Generation et fondations des villages. |
| `0.6.0` | Première édition Radiant avec les structures originales. |
| `0.5.5+compat.2` / `0.6.1+compat.2` | Adaptation des structures externes, améliorations de placement, Cache et Secret, essais de compatibilité. |

Chaque révision testable reçoit un identifiant de version distinct. Les versions `0.x` sont des versions de développement ; la `1.0` correspondra au premier jalon considéré comme abouti.

## Développement et compilation

### Architecture

- **Mod ID :** `radiant_isles`
- **Langage :** Java
- **Plateforme :** Fabric
- **Build :** Gradle et Fabric Loom
- **Moteur de génération :** commun aux éditions Generation et Radiant
- **Ressources de structures :** templates NBT, règles de placement et tables de loot JSON

Le moteur commun permet de faire bénéficier les deux éditions des améliorations du WorldGen sans maintenir deux générateurs indépendants. Les fonctionnalités et ressources propres à Radiant sont séparées de la base Generation.

### Compiler depuis les sources

Installer le JDK 25 et ouvrir le dossier source de l'édition souhaitée contenant le Gradle Wrapper.

Sous Windows (PowerShell) :

```powershell
.\gradlew.bat build
```

Sous Linux ou macOS :

```bash
chmod +x gradlew
./gradlew build
```

Les JAR produits par un build réussi se trouvent normalement dans `build/libs/`.

La configuration exacte des dépendances est définie par les fichiers Gradle de la révision utilisée. Les JAR de test de `compat.2` ont été assemblés avec le JDK 25 et chargés par Fabric ; le rapport de cette révision n'atteste pas l'exécution d'un build Loom complet.

### Tester la génération

Créer un monde neuf avec le preset Radiant Isles et noter sa seed. Activer les commandes si nécessaire, puis utiliser le mode Spectateur pour explorer les îles à différentes altitudes.

```mcfunction
/locate structure #minecraft:village
/locate structure minecraft:stronghold
/locate structure minecraft:mansion
```

Le déterminisme des îles a été contrôlé sur cinq seeds et 45 régions, avec différents ordres de traitement des régions. Ce contrôle ne couvre pas tous les ordres possibles de génération des structures.

## Problèmes connus

- Certaines structures rares, notamment les manoirs, restent difficiles à trouver ; leur fréquence effective n'est pas encore validée.
- La cible de fréquence des villages n'est pas encore démontrée pour l'ensemble des mods de structures.
- La commande `/locate` peut être lente avec certains packs externes, notamment CTOV.
- Des anomalies mineures de terrain ont été signalées : plaques rectangulaires de matériaux, végétation clairsemée sous les îles superposées et petits trous dans certaines parois de grottes. Leur état reste à vérifier sur les dernières révisions.
- Les mods qui remplacent la génération de l'Overworld peuvent entrer en conflit avec le preset Radiant Isles.
- Les mises à jour du générateur peuvent créer des transitions visibles entre anciens et nouveaux chunks.

## Contribuer

Les retours de test, suggestions et rapports de bugs sont les bienvenus dans l'onglet **Issues** du dépôt.

Pour faciliter la reproduction d'un problème, indiquer si possible :

- L'édition et la version exacte de Radiant Isles.
- La version de Minecraft, Java, Fabric Loader et Fabric API.
- La liste des autres mods et datapacks installés.
- La seed du monde et les coordonnées du problème (X, Y, Z).
- Les étapes permettant de reproduire le problème.
- Une capture d'écran, le fichier `latest.log` ou un rapport de crash, après retrait des éventuelles informations personnelles.

Les propositions de contribution au code et de nouvelles structures peuvent également être discutées via les Issues, dans le respect des conditions de licence du projet.

## Licence

Les conditions de licence et de redistribution restent à préciser par l'auteur du projet. La publication du code sur GitHub ne constitue pas, à elle seule, une autorisation de réutilisation ou de redistribution.

Minecraft appartient à ses ayants droit. *Radiant* est une œuvre de Tony Valente. Radiant Isles est un projet indépendant et non affilié.

---

**Radiant Isles — Un nouveau monde, au-delà de l'horizon.**
