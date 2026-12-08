# Vérification 0.5.3
JAR compilé avec le JDK 25 contre le serveur officiel Minecraft 26.3, puis chargé sous Fabric Loader 0.20.1 avec Fabric API 0.168.0+26.3. Le Wrapper n’a pas pu télécharger Gradle dans cet environnement ; le build Gradle reste à exécuter localement.

Comparaison du preset actif avec la 0.5.2, seeds 0, -583 et 123456789 :

- Aux mêmes positions, les empreintes des 596, 543 et 548 îles acceptées sont identiques. Les 360 comparaisons de colonnes en bord de chunk par seed concordent avec les requêtes indépendantes.
- Sur 66 îles moyennes ou plus grandes, comptage des colonnes rocheuses d’au moins 16 blocs dans l’anneau externe normalisé 1,135–1,18 : 3 637 → 6, 3 196 → 2 et 4 431 → 0. Cela mesure la disparition des colonnes épaisses proches de la coupure de réservation ; ce n’est pas une preuve d’absence de toute falaise.
- Seed 0, grilles de terrain échantillonnées tous les deux blocs : écarts de hauteur ≥4 entre sols secs voisins : 151/4 797 → 16/4 684 pour l’océan froid profond ; 61/2 522 → 7/2 504 pour le marais. Il reste des pentes abruptes naturelles. Sur les trois seeds, les trois îles océaniques mesurées présentent 79,56 à 86,65 % d’eau ; marais 49,40 %, mangrove 45,05 %. Aucun bord ouvert imprévu dans les onze plans d’eau examinés.
- Six chunks froids décorés sur serveur, seeds 0 et -583 : 709 et 587 couches de neige relevées directement au-dessus des sols d’île. Aucun emplacement d’air à ciel ouvert restant nu et admissible selon shouldSnow dans cet échantillon.
- Essais de la feature de géode vanilla en monde jetable avec origine imposée : refus à la surface ; placement enfoui réussi aux positions (113,61,522), seed 0, et (-163,118,-275), seed -583, avec 665 et 404 blocs d’améthyste comptés dans les boîtes. Ce test contrôle l’admissibilité et la construction, pas le taux de découverte par kilomètre.
- Sous-sol : les tranches de grottes obtenues en ordre inverse sont identiques aux tranches directes (388, 398 et 455 colonnes respectivement). La forme des cavités peut localement changer là où le volume rocheux ou la berge change.

Pour une comparaison visuelle : créer deux mondes neufs de même seed et même preset, un par version. Seed 0 : océan profond près de X=-407 Z=7 et marais près de X=151 Z=-105. Seed -583 : mangrove près de X=-284 Z=503. Comparer les berges en vue rasante ; inspecter également le dessous de l’île en spectateur.

Contrôles supplémentaires : la cascade témoin de la seed 0 à (844,84,324) coule toujours après 100 ticks, sans mouiller les 1 309 blocs secs surveillés. Le contrôle de distribution du projet passe sur 5 seeds et 45 régions (3 029 îles).

## 0.5.4
Serveur Fabric 26.3 en mode automatisé, seed 0 : création du preset, coffre bonus, recherche du village, génération des chunks, POI et carte d'exploration testés. Compilation javac 25 avec les dépendances du jeu. Pas de test client, de parcours de chaque porte, ni de campagne multi-seed de progression Survival.
Village seed 0, X=192 Z=352 : 57 pièces dont 3 maisons, 3 lits, 6 villageois, 4 POI enregistrés ; 55/55 blocs du plan retrouvés avec le bon matériau, dont 6 blocs de barrière. WorldgenChecks : 45 régions sur 5 seeds, 3 029 îles acceptées. Gradle n’a pas pu télécharger sa distribution dans cet environnement ; le JAR installé dans le test a été compilé et assemblé avec le JDK 25.

## 0.6.0 : sites naturels, serveur Fabric 26.3, seed 0
Recherche vanilla des starts, génération des chunks jusqu'au statut complet et lecture des blocs réels. Résultats /locate en X/Z :
- Cache −560/−224 : coffre avec sa clé de loot.
- Drypond −320/368 : 14 graviers suspects avec la table archéologique ; un brossage complet transforme le bloc en gravier.
- Igloopond −208/1504 : coffre trouvé dans l’emprise du template enterré.
- Pond −16/544 : tonneau V2 et 38 positions contenant du fluide, blocs waterlogged compris.
- Secret −1104/−16 : coffre piégé et distributeur présents, une potion tirée ; l’ouverture du coffre active le signal adjacent, puis un tick programmé consomme la potion.

Les cinq fichiers NBT de base, les six tables et le tag d’enchantements du JAR ont été comparés octet pour octet aux deux distributions V2. Les cinq emplacements ont été retrouvés dans des mondes neufs de même seed. Les tests ne certifient pas toutes les rotations, la survie à long terme des trois poissons, la circulation de chaque villageois ni les temps de génération sur machines clientes.
