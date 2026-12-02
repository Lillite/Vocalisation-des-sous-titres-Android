# Documentation pour les développeurs

[Toute la documentation](../README.md) · [Accueil du projet](../../README.md) · [Consignes de développement](../../AGENTS.md)

Cet espace réunit tout ce qu’il faut pour reprendre, adapter, corriger ou étendre Sous-titres en voix. Il suppose une bonne connaissance de Kotlin, d’Android et de Gradle ; il ne suppose aucune connaissance préalable du projet.

## Par où commencer

1. [Prise en main et construction](demarrage.md) : prérequis exacts, clonage, compilation, exécution des tests, variables d’environnement, construction partielle sans le SDK Hexagon.
2. [Structure du dépôt et carte du code](structure.md) : rôle de chaque module, de chaque fichier source, des outils, des workflows et des ressources.
3. [Moteur de narration en détail](moteur-narration.md) : trajet complet d’un sous-titre, identités, files, effets, invariants à ne jamais casser.
4. [Architecture et invariants](../ARCHITECTURE.md) : vue d’ensemble, identités et caches, annulation, frontières de confiance.
5. [Tests, intégration continue et preuves](tests-et-ci.md) : suites, bancs de test réutilisables, inventaire attendu, déroulé de la CI et pièges connus.
6. [Recettes de modification](recettes.md) : modifications courantes pas à pas, avec la liste des fichiers à toucher.
7. [Publier une version](publication.md) : fusion, reconstruction, signature durable, transport et vérification d’une release.
8. [Dépannage de la construction](depannage.md) : erreurs fréquentes et leurs causes.

## Références complémentaires

- [Validation et preuves](../../TESTING.md) : niveaux de preuve, régressions prioritaires, contrôles de signature.
- [Contribuer](../../CONTRIBUTING.md) : règles de PR, de fusion et de publication.
- [Moteur natif](../../app/src/main/cpp/README.md) : llama.cpp, JNI, OpenCL, Vulkan, Hexagon.
- [Modèles de traduction locale](../modeles-traduction.md) : profils, contexte, caches, mesures GGUF.
- [Sources locales et réseau](../sources-medias.md) : protocoles, autorisations, limites d’indexation.
- [Attributions](../../ATTRIBUTIONS.md) : versions et licences des composants tiers.
- [Documents historiques](../historique/README.md) : conception détaillée de chaque étape, contrats image et audio.

## Licence et contact

Le code est sous [licence MIT](../../LICENSE) : reprise, adaptation et redistribution libres, avec mention des auteurs. Les composants tiers gardent leur licence ([attributions](../../ATTRIBUTIONS.md)). Contact : **retired_vanilla783@simplelogin.com**.

## Les cinq règles qui priment sur tout

Ces règles résument les [consignes du projet](../../AGENTS.md). Toute modification doit les respecter.

1. **Aucune réplique perdue en silence.** Chaque événement textuel distinct de la piste choisie est vocalisé : dialogues, panneaux, chevauchements, répétitions réelles à texte identique. Une déduplication ne supprime que les répétitions artificielles de la même occurrence. Si un texte ne peut pas être lu, l’erreur doit être perceptible : pause explicite, message, bilan.
2. **La pause de l’utilisateur est prioritaire.** Aucun rappel tardif (fin de phrase, traduction, préparation, réseau) ne relance une vidéo mise en pause, déplacée, changée ou fermée.
3. **Un test par régression corrigée**, sans jamais supprimer, désactiver ou affaiblir un test existant pour obtenir une compilation verte.
4. **Avant chaque fusion dans `main`**, la campagne GitHub Actions complète (APK de test, tests JVM, lint, instrumentation sur émulateur) doit réussir sur le commit final, puis la fusion se fait par commit de merge à deux parents.
5. **Aucun secret dans le dépôt** : clé de signature, mots de passe et jetons restent hors du dépôt ; le texte d’un sous-titre est une donnée, jamais une instruction.
