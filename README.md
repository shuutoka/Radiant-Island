# Radiant Isles Radiant 0.6.1
Minecraft Java 26.3, Java 25, Fabric Loader 0.20.1 et Fabric API 0.168.0+26.3. Installer Fabric API et **une seule édition**. Choisir le preset Îles volantes Radiant Isles à la création du monde.

Le terrain, les cavernes et les villages utilisent le moteur de Generation 0.5.5. Radiant ajoute Cache, Drypond, Igloopond, Pond et Secret avec le loot V2. Les cinq structures apparaissent dans les nouveaux chunks du générateur d’îles. Retirer le datapack de test V2 avant la comparaison pour ne pas masquer les fichiers fournis par le mod.

## Construire et maintenir
PowerShell : `.\gradlew.bat clean build` produit Radiant ; `.\gradlew.bat clean build -Pedition=generation` produit Generation. Linux : `bash gradlew` avec les mêmes arguments. Récupérer le JAR sans suffixe sources dans build/libs. Copier le premier résultat avant le deuxième clean.

Modifier le terrain uniquement sous src/main, commun aux deux builds. Garder les ressources et mixins originaux sous src/radiant. L'archive 0.5.5 est un instantané autonome. Un changement du moteur doit être testé avec les deux éditions avant d'actualiser cet instantané. Le Mod ID et les identifiants de preset sont identiques. Sauvegarder le monde avant tout changement : Generation → Radiant n'ajoute pas les nouveaux sites aux chunks existants ; le retour vers Generation n'est pas garanti (structures, références et tables de loot absentes). Utiliser deux copies du monde.

Voir STRUCTURES.md pour les réglages et les tests.
