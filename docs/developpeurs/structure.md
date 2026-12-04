# Structure du dépôt et carte du code

[Espace développeurs](README.md) · [Prise en main](demarrage.md) · [Moteur de narration](moteur-narration.md) · [Architecture](../ARCHITECTURE.md)

Cette carte décrit la version 1.1.2. Le nombre de lignes de chaque fichier est indicatif ; la vérité reste le code. Chaque fichier source commence généralement par un commentaire qui énonce sa responsabilité et ses interdits : lisez-le avant de le modifier.

## Arborescence

```text
.
├── app/                         Application Android (module :app, paquet fr.soustitresvoix.player)
│   ├── build.gradle.kts         Versions, signature, tâches générées, dépendances, options de test
│   └── src/
│       ├── main/java/…/player/  Code Kotlin Android (≈ 105 fichiers)
│       ├── main/cpp/            Moteur natif : llama.cpp, JNI, OpenCL, Vulkan, Hexagon
│       ├── main/res/            Ressources Android (chaînes, styles, icônes, catalogue vocal)
│       ├── main/assets/         Licences tierces embarquées
│       ├── test/                Tests JVM et Robolectric (720 méthodes) et leurs fixtures
│       └── androidTest/         Tests instrumentés (125 méthodes) et service vocal de test
├── core/                        Noyau Kotlin pur, sans Android (module :core, paquet fr.soustitresvoix.core)
│   └── src/{main,test}/kotlin/  Logique déterministe testable sur JVM (221 méthodes de test)
├── docs/                        Documentation (utilisateurs, développeurs, versions, historique)
├── examples/                    Sous-titres synthétiques (démonstration, essais de traduction)
├── tools/                       Scripts Python et shell : contrôles, CI, émulateur, publication
├── .github/                     Workflows, modèles de signalement et de PR, historique des releases
├── AGENTS.md                    Consignes de développement (à lire en premier)
├── CONTRIBUTING.md, TESTING.md  Règles de contribution, de validation et de publication
├── ATTRIBUTIONS.md              Composants tiers, versions et licences
├── build.gradle.kts, settings.gradle.kts, gradle.properties
└── CHANGELOG.md, README.md
```

## Principe de séparation

- **`core`** contient toute la logique qui doit être déterministe et testable sans Android : machine de narration, journal des occurrences, chronologie et horloge des frontières, réparation des sous-titres, traduction (plans, validation, revue), commandes image et audio, DSP. Il ne dépend que de la bibliothèque standard Kotlin et de JUnit pour ses tests.
- **`app`** adapte ce noyau à Android : Media3, synthèse vocale Android, stockage, réseau, interface, calcul natif. La règle : si une décision peut être prise sans Android, elle appartient à `core` et y est testée.
- La **composition** passe par `PlaybackComponents`, qui crée pour chaque session son lecteur, sa narration et sa voix. Les tests substituent ces fabriques (voir [Tests et CI](tests-et-ci.md#bancs-de-test-réutilisables)).

## Module `core` (`core/src/main/kotlin/fr/soustitresvoix/core`)

### Narration

| Fichier | Rôle |
| --- | --- |
| `NarrationMachine.kt` | Contrôleur déterministe mono-thread de la narration : files d’occurrences, attentes, reprise, rattrapage, effets à appliquer dans l’ordre. Cœur du projet ; voir [Moteur de narration](moteur-narration.md). |
| `NarrationController.kt` | Interface de session `NarrationController` et `ExistingNarrationController`, délégation pure vers la machine. Toute nouvelle opération de la machine doit y être ajoutée. |
| `NarrationLedger.kt` | Journal borné, sans texte, de chaque occurrence (détectée, préparée, en file, commencée, terminée, interrompue, en erreur, exclue) par génération. Alimente le bilan et la reprise. |
| `SpeechTools.kt` | Filtres d’exclusion facultatifs, découpage en segments vocaux, clés de cache, validation WAV et cache disque vocal. |
| `AdaptiveTools.kt` | Segmentation linguistique, modèle de durée de la voix, calcul du débit adaptatif, fenêtres de latence. |
| `OfflineSpeechLibrary.kt` | Description et état d’une préparation vocale conservée hors ligne. |

### Sous-titres et temps

| Fichier | Rôle |
| --- | --- |
| `SubripRepair.kt` | Réparation sans perte des SRT avant Media3 : blocs, minutages, lignes vides, chevrons littéraux, blocs illisibles comptés. |
| `SubtitleSourceIntegrity.kt` | `WebvttRepair` (minutages et paragraphes orphelins WebVTT) et `SubtitleSourceIntegrity` (compte indépendant des occurrences attendues SRT, VTT, ASS). |
| `SubtitleImport.kt` | Décodage d’un fichier importé : encodage, BOM, détection du format, taille maximale. |
| `SubtitleText.kt` | Nettoyage du texte avant la voix : balises de style connues, échappements ASS, entités, espaces ; découpage sûr pour la synthèse. |
| `SubtitleTimeline.kt` | Correspondance temps des sous-titres ↔ temps vidéo : décalages, dérive par repères, portions ; inverse prudent. |
| `SubtitleBoundarySchedule.kt` | Horloge immuable des débuts et fins ; garantit qu’une réplique plus courte qu’un tick est quand même visitée. |

### Traduction

| Fichier | Rôle |
| --- | --- |
| `SubtitleTranslation.kt` | `TranslationCue`, lots, `TranslationPlan` (validation stricte : un résultat par occurrence), `TranslatedTrack`. |
| `TranslationFeatures.kt` | Export SRT/VTT, revue des traductions (`TranslationReview`), propositions de langue. |
| `TranslationNumbers.kt` | Comparaison prudente des nombres, dates et unités entre source et traduction. |

### Image, son et diagnostics

| Fichier | Rôle |
| --- | --- |
| `ImageCommands.kt`, `BlackBars.kt` | Commandes et réglages d’image validés ; détection des bandes noires (preuve seulement, jamais de recadrage automatique). |
| `AudioCommands.kt`, `AudioNumericInput.kt` | Commandes audio du film et saisie numérique bornée dans l’unité affichée. |
| `AudioDsp.kt`, `AudioDspSnapshot.kt` | Égaliseur, balance, mono, limiteur ; observations publiées par le fil audio. |
| `PlaybackBenchmark.kt`, `PlaybackDiagnostics.kt` | Banc d’essai de lecture et faits de diagnostic (capacités, sources). |

## Module `app` (`app/src/main/java/fr/soustitresvoix/player`)

### Session de lecture et composition

| Fichier | Rôle |
| --- | --- |
| `PlaybackSession.kt` | Propriétaire de la lecture d’un média : Media3, narration, voix, horloge indexée (`driveIndexedCues`, `dispatchTimedAt`), fin de vidéo, déplacements, pistes, focus audio. Point d’entrée de la plupart des corrections de comportement. |
| `PlaybackFeatures.kt` | Choix durables : séances, restauration, inventaire et bilan de vocalisation, rattrapage, synchronisation, préparation hors ligne. |
| `PlaybackComponents.kt` | Racine de composition : fabriques du lecteur, de la narration et de la voix par session. |
| `PlaybackBackend.kt`, `Media3PlaybackBackend.kt` | Abstraction du lecteur et implémentation Media3 (traitement audio du film, rendu vidéo). Les moteurs de rendu FFmpeg sont placés après ceux du téléphone ; `setPlatformDecodersAvoided` écarte les décodeurs du téléphone après un échec. |
| `FfmpegVideoRenderer.kt` | Décodeur vidéo FFmpeg (`SimpleDecoder`) et moteur de rendu Media3 (`DecoderVideoRenderer`) : conversion en YUV 4:2:0 8 bits et affichage YV12 sur la `Surface`. La bascule automatique est dans `PlaybackSession.retryWithSoftwareDecoder`. |
| `PlayerPreferences.kt` | Préférences et `SavedMedia` ; clés et valeurs par défaut stables d’une version à l’autre ; `SETTINGS_KEYS` définit ce qu’une séance mémorise. |
| `MediaSessionStore.kt`, `SessionRepairControls.kt` | Séances enregistrées (sans texte de sous-titres) et réparation d’un accès perdu. |
| `NarrationJournalStore.kt` | Stockage durable du journal de narration. |

### Sous-titres : extraction, index, OCR

| Fichier | Rôle |
| --- | --- |
| `SubtitleSource.kt` | Source de média et indexeur : branche Media3 et la capture des sous-titres. |
| `CueAhead.kt` | `CueAheadFactory` (capture des échantillons de sous-titres pendant le démultiplexage, analyseurs à identité, numérotation des échantillons identiques) et `CueAheadIndex` (index borné des occurrences, requêtes temporelles). |
| `TextOccurrenceParser.kt` | Enveloppe des analyseurs SubRip et WebVTT de Media3 : applique les réparations, attribue l’identité source de chaque événement. |
| `SsaOccurrenceParser.kt` | Même rôle pour ASS/SSA. |
| `SrtSourceIntegrity.kt` | Compare l’index d’un fichier ajouté au compte indépendant ; message d’erreur commun. |
| `FullSubtitleIndexer.kt` | Index complet d’une piste par démultiplexage séquentiel, sans décoder l’image ni le son. |
| `FiniteWebSubtitleIndex.kt` | Index des pistes WebVTT de flux HLS/DASH finis, segment par segment. |
| `LocalSubtitleIndexCache.kt` | Cache des index de fichiers locaux, versionné par `EXTRACTION_REVISION`. |
| `MultiObjectPgsParser.kt` | Décodeur PGS (Blu-ray) qui conserve chaque objet d’un écran. |
| `LocalSubtitleOcr.kt`, `SubtitleCoverageControls.kt` | Reconnaissance locale (Tesseract), brouillons à relire, interface des panneaux et de l’OCR. |
| `SyncControls.kt` | Éditeur transactionnel de la synchronisation (aperçu, conserver, annuler). |

### Voix

| Fichier | Rôle |
| --- | --- |
| `SpeechService.kt` | Interface de la voix utilisée par la session ; rappels sur le fil principal. |
| `AndroidSpeech.kt` | Client TextToSpeech : synthèse directe ou depuis le cache, délai de sécurité, débit adaptatif, préparation. |
| `VoiceCatalogue.kt` | Catalogue hors ligne des moteurs vocaux (`res/xml/voice-catalogue.json`). |
| `SpeechBandProcessor.kt` | Atténuation de la bande vocale du film pendant la narration. |

### Traduction

| Fichier | Rôle |
| --- | --- |
| `SubtitleTranslationSession.kt` | Traduction de la piste lue : complète ou progressive, préfixes validés, attente explicite. |
| `TranslationRunner.kt`, `TranslationCheckpointStore.kt` | Exécution par lots, journal durable chaîné, reprise. |
| `TranslationProviders.kt`, `TranslationProviderOptions.kt`, `TranslationCredentials.kt`, `TranslationRequestPacing.kt`, `TranslationExecutionOptions.kt`, `TranslationWorkerCleanup.kt` | Fournisseurs (Google, Azure, DeepL, LibreTranslate), options, clés chiffrées par Keystore, rythme et reprises bornées. |
| `GoogleWebTranslationEngine.kt`, `GoogleTranslationAttribution.kt` | Client Google web et son attribution. |
| `MlKitTranslationEngine.kt` | Traduction Google ML Kit sur le téléphone. |
| `SubtitleTranslationControls.kt` | Interface de traduction de la piste. |
| `LocalSrtTranslationJob.kt`, `LocalSrtTranslationOwner.kt`, `LocalSrtTranslationControls.kt`, `LocalSrtAttemptJournal.kt` | Traduction d’un SRT seul, sans vidéo, survivant à la recréation de l’interface. |
| `ExactTranslationRequestCache.kt`, `LocalTranslationContextEngine.kt`, `LocalTranslationReviewReport.kt`, `LocalTranslationSessionMetrics.kt`, `LocalTranslationPerformance.kt` | Cache de requêtes exactes, contexte, revue, mesures. |

### Traduction locale GGUF et natif

| Fichier | Rôle |
| --- | --- |
| `LocalGgufTranslationEngine.kt`, `LocalGgufTranslationService.kt`, `LocalGgufRuntime.kt` | Moteur GGUF dans un processus privé, IPC, choix CPU/GPU/Hexagon, libération acquittée. |
| `LocalGgufProfile.kt`, `LocalGgufContextPolicy.kt`, `LocalGgufSourceWindow.kt`, `LocalGgufExtendedPrompts.kt` | Profils de modèles, politique de contexte, gabarits de requête. |
| `LocalGgufModelStore.kt`, `LocalGgufModelControls.kt`, `LocalGgufMetadataReader.kt`, `DiagnosticModelImport.kt` | Import et identification (SHA-256) des modèles. |
| `LocalGgufLoad*.kt`, `LocalGgufMemoryTelemetry.kt`, `LocalGgufProgressMemory.kt`, `LocalGgufDiagnostic.kt`, `LocalGgufAttemptReport.kt`, `LocalPreparationGovernor.kt` | Chargement, mémoire, diagnostics bornés, garde thermique. |
| `LocalGgufBenchmark*.kt`, `LocalGgufQualityCorpus.kt`, `LocalModelProbe.kt` | Bancs d’essai synthétiques et sondes. |
| `HexagonRuntimeAssets.kt` | Installation des bibliothèques DSP Hexagon embarquées. |
| `app/src/main/cpp/` | llama.cpp épinglé, JNI, chargeurs OpenCL/Vulkan/Hexagon facultatifs ; voir son [README](../../app/src/main/cpp/README.md). Le sous-dossier `ffmpeg/` produit `libffmpegJNI.so` : JNI audio de Media3 (`ffmpeg_jni.cc`) et décodeur vidéo du projet (`ffmpeg_video_jni.cc`). |
| `app/src/main/java/androidx/media3/decoder/ffmpeg/` | Extension FFmpeg audio de Media3 1.11.1 copiée telle quelle (Apache 2.0) : `FfmpegAudioRenderer`, `FfmpegAudioDecoder`, `FfmpegLibrary`. |

### Sources de médias

| Fichier | Rôle |
| --- | --- |
| `FileExplorerControls.kt`, `LocalFileBrowser.kt`, `DocumentTreeBrowser.kt` | Explorateur : stockage partagé, SD, arborescences accordées par le sélecteur Android. |
| `RemoteConnection.kt`, `RemoteBrowser.kt`, `RemoteProtocolClients.kt` | Connexions FTP, FTPS, SFTP, WebDAV, SMB ; listes bornées ; secrets hors des URI. |
| `NetworkDataSourceFactory.kt`, `NetworkMediaTitles.kt` | Transport réseau commun à la lecture et à l’indexation ; titres lisibles. |

### Interface

| Fichier | Rôle |
| --- | --- |
| `MainActivity.kt` | Activité unique : quatre onglets, commandes, dialogues, aide intégrée. |
| `CinemaView.kt`, `CinemaVideoRenderer.kt`, `VisualTools.kt`, `ExpertImageControls.kt`, `ImageSettingsDescriptions.kt` | Présentation vidéo, effets d’image, contrôles experts. |
| `SettingsPanel.kt`, `SettingsNumberControl.kt`, `AdvancedSettings.kt` | Panneau de réglages en huit rubriques, recherche, contrôle numérique commun (curseur, clavier, bornes, préréglages). |
| `AudioSettingsControls.kt`, `AudioSettingsDescriptions.kt`, `AudioDspControls.kt`, `AudioDspDescriptions.kt`, `AudioDspPreferences.kt`, `AudioNumberDialog.kt`, `AudioDialogOwner.kt`, `QuickMixDialog.kt`, `ExpertAudioProcessor.kt` | Réglages et traitements audio du film. |
| `DocumentationLinks.kt` | Liens vers la documentation en ligne. **Ces adresses sont ouvertes par les versions installées : ne renommez pas les fichiers ciblés** (`docs/modeles-traduction.md`, `docs/GUIDE_MOTEURS_TRADUCTION.md`). |
| `PlaybackDiagnosticsObserver.kt`, `PlaybackDiagnosticText.kt`, `Preparation*.kt`, `CodecTools.kt` | Diagnostics de lecture, de préparation et de codecs. |

## Tests

| Emplacement | Contenu |
| --- | --- |
| `core/src/test/kotlin/…` | 221 méthodes JUnit 4 ; noyau seul, rapides. |
| `app/src/test/java/…` | 720 méthodes JUnit 4 et Robolectric (SDK 36) ; vrais analyseurs Media3, session complète avec voix contrôlée. |
| `app/src/test/resources/ssa`, `…/subrip` | Fixtures synthétiques ASS et MKV. |
| `app/src/androidTest/java/…` | 125 méthodes instrumentées ; `FixtureSpeechService.java` fournit une voix de test déterministe. |

Voir [Tests, intégration continue et preuves](tests-et-ci.md).

## Outils (`tools/`)

| Fichier | Rôle |
| --- | --- |
| `check-project.py` | Contrôles structurels : XML, version déclarée, absence de clé ou de TODO dans le code. |
| `verify-test-results.py` | Vérifie les rapports JUnit XML frais contre l’inventaire des sources (`--expected-count`). |
| `prepare-ffmpeg.py` | Téléchargement vérifié et compilation reproductible des décodeurs FFmpeg LGPL. |
| `prepare-hexagon.py`, `test-hexagon-build.py` | Construction et vérification des assets DSP Hexagon. |
| `prepare-ocr-test-model.py` | Modèle Tesseract de test. |
| `run-native-translation-tests.py`, `test-native-translation-results.py` | Inférences natives réelles sur l’ordinateur avec modèles miniatures. |
| `probe-google.py` | Requête Google synthétique unique, sans reprise. |
| `run-ci-emulator.sh`, `run-device-tests.sh`, `run-release-device-tests.sh`, `wait-emulator-ready.py`, `test-emulator-readiness.py`, `sample-device-metrics.sh` | Émulateur jetable de la CI et exécution de l’instrumentation. |
| `check-apk-manifest.py`, `check-native-apk.py` | Contrôle du manifeste compilé (version, identité) et des bibliothèques natives (ABI, alignement ELF). |
| `verify-pr-validation.py`, `test-pr-validation.py` | Preuve qu’une fusion sur `main` a été testée ; comparaison de l’APK reconstruit avec l’APK testé. |
| `publish-verified-release.py`, `test-publish-verified-release.py` | Publication d’une release depuis la branche de transport signée. |
| `sync-releases.py`, `test_sync_releases.py`, `test-documentation-cleanup.py` | Synchronisation des releases GitHub avec `.github/release-history.json` et `docs/releases/`. |

## Workflows (`.github/workflows/`)

| Workflow | Déclencheur | Rôle |
| --- | --- | --- |
| `android.yml` | PR vers `main`, manuel | Campagne complète avant fusion : SDK, assets Hexagon, contrôles, tests noyau, lint, APK debug, natif, tests JVM release, APK release de test signé par une clé éphémère, instrumentation sur émulateur Android 17. |
| `release-build.yml` | Push sur `main` | Reconstruction après fusion sans tests ; vérification que l’APK a le même contenu applicatif que l’APK testé dans la PR ; artefact non signé. |
| `publish-apk.yml` | Push sur `release-upload/vX.Y.Z` | Vérifie l’APK signé durablement et publie la release. |
| `releases.yml` | Changements de l’historique ou des notes | Simulation en PR, synchronisation des titres, notes et drapeaux des releases sur `main`. |

## Autres fichiers de `.github`

- `release-history.json` : historique de chaque release (tag, titre, notes, APK, identifiants, commit source) et `next_release` pour la version en préparation.
- `pull_request_template.md`, `ISSUE_TEMPLATE/` : modèles de PR et de signalement.
