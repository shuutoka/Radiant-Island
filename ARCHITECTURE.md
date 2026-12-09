# Deux éditions, un moteur
Vanilla 0.5.6 est un instantané autonome : le générateur et les adaptations vanilla résident dans src/main. Dans le projet Chocolate 0.6.2, src/main/java est identique octet pour octet ; seule la construction Chocolate ajoute src/radiant. Modifier le code commun une seule fois dans ce projet, tester les deux configurations, puis exporter une nouvelle archive Vanilla lors de sa publication. Ne pas installer les deux JAR simultanément.

VillageDeck emploie les cellules de base du modèle chargé, orientées selon la pièce, et les colonnes du même hôte local. L’index vanilla livré peut être reconstruit avec Python 3 : python tools/village_footprints.py chemin/vers/server-26.3.jar (JAR interne du jeu avec data/minecraft, pas le lanceur bundler). La validation et le placement emploient le même plan. Le mixin écrit après la pièce, dans le chunk courant, sans tick de maintenance. Les villages déjà construits restent inchangés.

Le preset, ses codecs et le Mod ID restent stables. Utiliser une sauvegarde séparée pour chaque édition ; les références aux structures et au loot de Chocolate ne sont pas garanties si on revient vers Vanilla.

Compile with the included Gradle Wrapper: `./gradlew build` or `.\gradlew.bat build`. Chocolate sources can also build the Vanilla distribution using a clean build with `-Pedition=vanilla`.
