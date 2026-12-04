# Tests, intégration continue et preuves

[Espace développeurs](README.md) · [Prise en main](demarrage.md) · [Recettes](recettes.md) · [Validation et preuves](../../TESTING.md)

## Les trois suites

| Suite | Commande | Effectif 1.1.2 | Ce qu’elle prouve |
| --- | --- | --- | --- |
| Noyau | `gradle :core:test` | 221 méthodes | Logique pure : machine, journal, chronologie, réparation, traduction, DSP |
| Application JVM | `gradle :app:testDebugUnitTest` (CI : `-PverifyRelease=true :app:testReleaseUnitTest`) | 720 méthodes | Vrais analyseurs Media3, session complète avec lecteur Media3 réel et voix contrôlée, interface Robolectric |
| Instrumentation | `gradle :app:connectedDebugAndroidTest` (CI : APK release de test sur émulateur Android 17) | 125 méthodes | Vrai Android, vrai moteur vocal de test, JNI, Keystore, interface réelle |

Un test réussi en JVM n’est pas une preuve sur appareil ; un émulateur n’est pas un téléphone réel avec TalkBack. Voir les niveaux de preuve dans [TESTING.md](../../TESTING.md).

## Inventaire attendu : à mettre à jour à chaque test ajouté

La CI refuse un nombre de tests exécutés différent de l’inventaire des sources. Quand vous ajoutez ou supprimez une méthode `@Test`, mettez à jour :

1. `.github/workflows/android.yml` : `--expected-count` de `verify-test-results.py` pour le noyau (étape « Tests du noyau ») et pour l’application (étape « Tests JVM application »).
   Pour les tests instrumentés, l’effectif attendu est dans `tools/run-device-tests.sh` (`--expected-count 125`).
2. `TESTING.md`, section « Tests Android avant chaque fusion » : effectifs et total.
3. Les notes de la version en préparation (`docs/releases/X.Y.Z.md`, section « Validation et publication »).

Pour compter :

```sh
grep -c "@Test" -r core/src/test/kotlin | awk -F: '{s+=$2} END {print s}'
grep -c "@Test" -r app/src/test/java    | awk -F: '{s+=$2} END {print s}'
grep -c "@Test" -r app/src/androidTest  | awk -F: '{s+=$2} END {print s}'
```

## Bancs de test réutilisables

### Machine de narration seule (`core`)

La machine est déterministe : enchaînez les événements et vérifiez les effets.

```kotlin
val machine = NarrationMachine()
machine.setSpeechReady(true); machine.setMediaReady(true); machine.play()
val speak = machine.cues(0, listOf("Bonjour."), identities = listOf("piste:0:1000:a"))
    .filterIsInstance<NarrationMachine.Effect.Speak>().single()
machine.speechFinished(speak.id)
assertEquals(NarrationLedger.State.COMPLETED, machine.narrationEntry("piste:0:1000:a")?.state)
```

Exemples : `NarrationControllerTest`, `NarrationCoveragePlaybackTest`, `NarrationPauseBufferingTest`, `SubtitleRepairTest`.

### Session complète avec horloge et voix contrôlées (`app`, Robolectric)

`TimelineEndOfVideoRobolectricTest` contient un banc `Fixture` à réutiliser : il ouvre la démonstration intégrée avec un fichier SRT synthétique, construit l’index complet, et remplace par `PlaybackComponents` :

- le lecteur par un `Backend` dont la position est imposée (`fixture.at(ms)` appelle `driveIndexedCues`) et qui peut simuler la fin (`components.backend.endAt(ms)`) ou livrer un `CueGroup` (`deliver`) ;
- la voix par `Voice`, qui enregistre les demandes (`components.voice.requests`) et termine un segment sur commande (`components.voice.complete(id)`, ou `fixture.drain()` pour tout terminer).

```kotlin
Fixture("1\n00:00:02,000 --> 00:00:03,000\nBonjour.\n").use { fixture ->
    fixture.session.play(); fixture.at(0); fixture.at(2_500)
    fixture.drain()
    assertEquals(listOf("Bonjour."), fixture.components.voice.requests.map { it.second })
}
```

Le Looper est en mode `PAUSED` : avancez le temps avec `shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(…))` pour déclencher les rappels différés (pause de compréhension, lots de fin de vidéo).

`TimelinePlaybackRobolectricTest` et `TranslationSessionRobolectricTest` offrent des bancs équivalents pour la synchronisation, le réseau et la traduction.

### Vrais analyseurs Media3

`TextOccurrenceRegressionRobolectricTest`, `SsaOccurrenceRegressionTest` et `SubtitleRepairRobolectricTest` passent des octets aux analyseurs de l’application (`CueAheadFactory.sidecarParsers()`), comparent avec Media3 seul et rejouent la narration. `SubtitleRepairRobolectricTest.extract` démultiplexe un MKV de `app/src/test/resources` avec le vrai `MatroskaExtractor` et les captures de l’application.

## Fixtures synthétiques

Aucun fichier personnel. Les MKV de test se fabriquent avec FFmpeg à partir de sous-titres synthétiques, de façon reproductible :

```sh
ffmpeg -i entree.ass -c:s srt -fflags +bitexact -flags:s +bitexact -map_metadata -1 sortie.mkv
```

Attention : le démultiplexeur SRT de FFmpeg fusionne deux événements identiques au même instant ; pour produire de vrais doublons, partez d’un fichier ASS. Les fixtures existantes sont dans `app/src/test/resources/ssa` et `app/src/test/resources/subrip`.

## Déroulé de la campagne `android.yml`

1. Préparation du SDK (outils en ligne de commande 22.0, plateforme 36, NDK, CMake), vérification qu’une image Android 17 stable existe, archive des sources vérifiées.
2. Assets Hexagon (cache `actions/cache`, sinon compilation avec le SDK épinglé), décodeurs FFmpeg LGPL (cache dont la clé inclut l’empreinte de `tools/prepare-ffmpeg.py`, sinon compilation depuis l’archive vérifiée), compatibilité Vulkan.
3. Contrôles structurels et tests des outils Python ; sonde Google synthétique unique.
4. `:core:test :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest`, puis vérification des XML JUnit frais contre l’inventaire.
5. Essais natifs : appels OpenCL/Vulkan/Hexagon simulés, vraies inférences sur modèles miniatures.
6. Manifeste et signature debug.
7. Clé de signature éphémère, puis `-PverifyRelease=true :app:testReleaseUnitTest :app:lintRelease :app:assembleRelease :app:assembleReleaseAndroidTest`.
8. Paire release : signatures identiques, application non débogable, cible d’instrumentation exacte, alignement, ELF.
9. Émulateur jetable avec KVM, suite instrumentée complète (`tools/run-ci-emulator.sh`), une seule passe, sans reprise interne.
10. Vérification que les APK n’ont pas changé pendant les tests ; artefacts « Android-rapports-validation » et « SousTitresVoix-release-validation ».

Durée typique : 35 à 90 minutes. Une nouvelle poussée sur la branche annule la campagne en cours (`concurrency`).

## Lire un échec

- Rapports : artefact **Android-rapports-validation** du run (rapports HTML et XML JUnit, captures, console de construction).
- Journal du job : `gh api repos/<propriétaire>/<dépôt>/actions/jobs/<id>/logs`.
- Un échec avant la ligne « BUILD » des tests indique souvent un problème de téléchargement (voir [Dépannage](depannage.md)).
- Un test instrumenté qui échoue une fois sans lien avec la modification (rotation de l’émulateur, minutage) peut être relancé **une seule fois**. S’il échoue de nouveau, cherchez la cause. Ne désactivez et n’affaiblissez jamais un test.
