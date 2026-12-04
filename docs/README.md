# Documentation de Sous-titres en voix

[Accueil du projet](../README.md) · [Journal des changements](../CHANGELOG.md) · [Notes de la version 1.2.0](releases/1.2.0.md) · [Signaler un problème](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/issues/new/choose)

Cette page rassemble toute la documentation, classée selon ce que vous cherchez. Elle décrit la **version 1.2.0**.

## Utiliser l’application

- [Guide d’utilisation](guide-utilisateur.md) : installer, choisir la voix, regarder une vidéo, traduire, vérifier que tout a été lu, régler, dépanner.
- [Questions fréquentes](faq.md) : réponses courtes aux questions les plus courantes.
- [Sources locales et réseau](sources-medias.md) : carte SD, autorisations de stockage, liens internet, serveurs FTP, SFTP, WebDAV et partages Windows (SMB).
- [Catalogue des moteurs vocaux](VOIX_CATALOGUE_2026.md) : installer d’autres voix Android. Document daté ; vérifier les offres auprès des éditeurs.

## Traduire

- [Moteurs de traduction](GUIDE_MOTEURS_TRADUCTION.md) : configurer Google, Azure, DeepL ou LibreTranslate.
- [Services gratuits et leurs limites](TRADUCTION_GRATUITE_ET_LIMITES.md) : quotas, refus temporaires et facturation. Enquête datée, pas une garantie d’offre.
- [Modèles de traduction sur le téléphone](modeles-traduction.md) : importer un modèle GGUF, choisir un profil, comprendre les mesures. Également accessible depuis l’application.

## Présenter le projet

- [Présentation pour les associations](presentation.md) : une page à transmettre telle quelle.
- [Accueil du projet](../README.md) : description, installation, accessibilité, confidentialité et limites.

## Développer et vérifier

**Commencez par l’[espace développeurs](developpeurs/README.md)** : prise en main et construction, carte complète du code, moteur de narration en détail, tests et intégration continue, recettes de modification, publication et dépannage.

- [Architecture et carte du code](ARCHITECTURE.md) : trajet d’une réplique, identités, annulation et reprise.
- [Contribuer](../CONTRIBUTING.md) et [consignes de développement](../AGENTS.md) : préparer une modification, fusionner, publier une version signée.
- [Validation](../TESTING.md) : compiler, tester, signer et prouver chaque version.
- [Attributions et licences tierces](../ATTRIBUTIONS.md) et [chaîne native](../app/src/main/cpp/README.md).
- Exemples synthétiques : [démonstration](../examples/demonstration.srt), [essai de traduction anglais](../examples/essai-traduction-en.srt), [corpus de qualité](../examples/qualite-traduction-en.srt).
- Preuves enregistrées : [1.0.0 natif](verification/1.0.0-native-local.json), [0.5.15 natif](verification/0.5.15-native-local.json), [0.5.1](verification/0.5.1.json), [0.5.0](verification/0.5.0.json), [charge du noyau 0.5.0](verification/0.5.0-additional-stress.json), [relevés Android 0.5.0](verification/0.5.0-device-metrics.json). Les exécutions récentes figurent dans le [workflow Android](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/actions/workflows/android.yml).

Une compilation, un test sur ordinateur, un test sur émulateur et un essai sur un vrai téléphone sont des preuves différentes. Une ancienne réussite ne garantit ni la qualité d’un modèle de traduction ni les performances d’un téléphone.

## Versions et archives

Chaque note de version décrit les changements et les vérifications propres à sa version. Les formulations « candidate » ou « prochaine étape » des anciennes notes décrivent leur époque.

| Version | Périmètre des notes |
| --- | --- |
| [1.2.0](releases/1.2.0.md) | Décodage logiciel FFmpeg : vidéos H.264 10 bits, MPEG-2, VC-1, sons AC-3, DTS et TrueHD, avec bascule automatique |
| [1.1.2](releases/1.1.2.md) | Réparation sans perte des SRT/WebVTT, contrôle VTT/ASS, file vocale conservée, bilan des exclusions et OCR PGS de chaque objet |
| [1.1.1](releases/1.1.1.md) | Démarrage dès le premier segment WebVTT fini validé, contrôle de la plage vérifiée et conservation des occurrences réseau |
| [1.1.0](releases/1.1.0.md) | Lecture intégrale vérifiée, bilan et rattrapage, explorateur et historique réseau ; preuves de la distribution conservées |
| [1.0.0](releases/1.0.0.md) | Version 1.0 ; navigation, Explorer/réseau, contexte Index, diagnostics et documentation ; preuves propres à la distribution dans le corps de la release GitHub |
| [0.5.15-loading](releases/0.5.15-loading.md) | Chargement sans seuil sur le poids du GGUF et diagnostics mémoire ; publication historique issue de la PR #31 |
| [0.5.14-hexagon](releases/0.5.14-hexagon.md) | NPU Hexagon/HTP expérimental, mémoire et causes d’interruption |
| [0.5.13-memory](releases/0.5.13-memory.md) | Buffers réutilisables, K/V optionnel et journal de tentative SRT |
| [0.5.12-runtime](releases/0.5.12-runtime.md) | Qwen3.5, Vulkan et diagnostic du chargement |
| [0.5.11-models](releases/0.5.11-models.md) | Index-Translate et gabarits intégrés reconnus |
| [0.5.10-quality](releases/0.5.10-quality.md) | Stratégies de contexte, contrôles et fidélité |
| [0.5.9-local](releases/0.5.9-local.md) | Format, contexte et cache exact |
| [0.5.8-benchmark](releases/0.5.8-benchmark.md) | Comparatif étendu et profilage du chargement |
| [0.5.7-directcl](releases/0.5.7-directcl.md) | Accès direct au pilote OpenCL facultatif |
| [0.5.6-opencl](releases/0.5.6-opencl.md) | Causes d’échec GPU |
| [0.5.5-perf](releases/0.5.5-perf.md) | Premières optimisations GGUF et GPU |
| [0.5.4-local](releases/0.5.4-local.md) | Traduction GGUF locale |
| [0.5.3-diagnostic](releases/0.5.3-diagnostic.md) | Diagnostic local, appareil/vidéo/modèle |
| [0.5.2](releases/0.5.2.md) | Google et lecture pendant la traduction |
| [0.5.1](releases/0.5.1.md), [0.5.0](releases/0.5.0.md) | Réglages, résilience, Confort intégral |
| [0.4.0](releases/0.4.0.md) | Série Traduction ; identité conservée depuis cette édition |
| [0.3.2](releases/0.3.2.md) | Ancienne application à identité distincte |
| [0.3.1 Cinéma](releases/0.3.1-cinema-test.md), [0.2.0 Cinéma](releases/0.2.0-cinema-test.md), [0.1.0](releases/0.1.0-test.md) | Premières séries |

La conception détaillée de chaque étape est conservée dans les [documents historiques](historique/README.md).
