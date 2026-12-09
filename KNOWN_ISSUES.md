# Foundations — known limitations

Lower surfaces can legitimately stay sparse. Third-party features requiring custom material rules, climate sampling or uppermost heightmaps may differ. No client or multiplayer soak test. Existing 384-block worlds keep their height. Cold CTOV locate remains slow. See FOUNDATIONS-VALIDATION.md.

# Limites 0.5.3
Les essais sont réalisés sur serveur, sans rendu client. Les anciennes zones déjà sauvegardées ne sont pas régénérées ; des raccords sont possibles à la frontière des versions. Les falaises naturelles, faces de roche et la limite verticale du monde existent toujours. Les règles vanilla peuvent laisser sans neige les supports inadaptés ou chauds. Le contrôle volontairement conservateur des géodes peut refuser une petite géode qui aurait tenu dans une île mince. Pas de mesure de la fréquence naturelle des géodes sur une grande carte, ni de benchmark client.

### 0.5.4
Les features de végétation vanilla qui utilisent la heightmap supérieure peuvent manquer une terrasse inférieure. Aucune seconde passe globale : elle doublerait certaines décorations et ignorerait l’ombre naturelle. Les plaques rectangulaires ne sont pas attribuées à une cause vérifiée ; une seed, des coordonnées et le matériau concerné permettront de distinguer template et terrain. Les modèles de village remplacés par un datapack peuvent différer des empreintes vanilla indexées. Les déplacements de villageois ne sont pas certifiés sur toutes les pentes.

## Release candidates 0.5.6 / 0.6.2
Natural spawn farms can produce fewer mobs in Balanced mode. Automated checks do not replace first-night Survival or multiplayer testing. Unusual third-party jigsaw packs and long searches may still stall the server. The game client, Sodium, Iris, and Distant Horizons are outside the headless test. The status of rectangular terrain patches has not been independently confirmed visually. No global material rewrite was made.
