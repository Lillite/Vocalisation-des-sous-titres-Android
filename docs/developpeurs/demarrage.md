# Prise en main et construction

[Espace développeurs](README.md) · [Structure du dépôt](structure.md) · [Tests et CI](tests-et-ci.md) · [Dépannage](depannage.md)

## Prérequis

Les versions effectives sont toujours celles des fichiers Gradle et des workflows du commit ; ce tableau décrit la version 1.1.2.

| Outil | Version | Où elle est fixée |
| --- | --- | --- |
| Gradle | 8.13 en CI (8.14 fonctionne en local) ; pas de wrapper dans le dépôt | `.github/workflows/android.yml` |
| Plugin Android (AGP) | 8.11.1 | `build.gradle.kts` |
| Kotlin | 2.2.21 | `build.gradle.kts` |
| JDK de compilation | 17 (toolchain) | `app/build.gradle.kts`, `core/build.gradle.kts` |
| JDK des tests JVM | 21 (Robolectric pour l’API 36) | `app/build.gradle.kts`, bloc `tasks.withType<Test>` |
| SDK Android | compileSdk et targetSdk 36, minSdk 26, Build Tools 36.0.0 | `app/build.gradle.kts` |
| NDK et CMake | NDK 27.2.12479018, CMake 3.22.1 | `app/build.gradle.kts` |
| ABI produites | `arm64-v8a`, `x86_64` | `app/build.gradle.kts` |
| Python | 3.10 ou plus récent | outils de `tools/` et générateurs |
| FFmpeg | toute version récente avec libx264 et AAC | tâche `generateDemo` |

Gradle trouve les deux JDK par les variables `JAVA_HOME_17_X64` et `JAVA_HOME_21_X64` (`gradle.properties`, `org.gradle.java.installations.fromEnv`). Définissez-les vers vos installations de Java 17 et 21.

Le SDK Android doit contenir `platforms;android-36`, `build-tools;36.0.0`, `ndk;27.2.12479018` et `cmake;3.22.1`. Définissez `ANDROID_HOME` ou créez `local.properties` avec `sdk.dir=…` (ce fichier est ignoré par Git).

## Cloner

```sh
git clone https://github.com/Lillite/Vocalisation-des-sous-titres-Android.git
cd Vocalisation-des-sous-titres-Android
```

## Tâches générées avant chaque build

`preBuild` dépend de quatre tâches (`app/build.gradle.kts`) :

| Tâche | Rôle | Dépendance externe |
| --- | --- | --- |
| `generateDemo` | Produit la vidéo de démonstration `raw/demonstration.mkv` depuis `examples/demonstration.srt`, de façon déterministe | FFmpeg sur l’ordinateur |
| `generateDiagnosticModel` | Produit un GGUF miniature de diagnostic (`src/main/cpp/tests/make_tiny_gguf.py`) | Python |
| `verifyHexagonAssets` | Vérifie les bibliothèques DSP Hexagon empaquetées comme assets | Assets préparés par `tools/prepare-hexagon.py` |
| `verifyLocalOcr` | Vérifie le SHA-256 de l’archive Tesseract4Android 4.9.0 | Téléchargement Gradle (JitPack) |

Les tâches dont le nom contient `AndroidTest` dépendent en plus des modèles GGUF et OCR de test (`generateTranslation*TestModel`, `generateOcrTestModel`), réservés à l’APK de test.

### Assets Hexagon

Le mode NPU Hexagon expérimental embarque des bibliothèques DSP compilées avec le SDK Hexagon. Pour une construction complète, comme en CI :

```sh
python3 tools/prepare-hexagon.py \
  --work "$HOME/.cache/soustitresvoix/hexagon-v1" \
  --assets "$HOME/.cache/soustitresvoix/hexagon-v1/assets" \
  --ninja "$ANDROID_HOME/cmake/3.22.1/bin/ninja"
export SUBTITLE_HEXAGON_ASSETS_ROOT="$HOME/.cache/soustitresvoix/hexagon-v1/assets"
```

Le script télécharge et vérifie le SDK et la révision épinglée de llama.cpp (plusieurs gigaoctets, compilation longue). Sans `SUBTITLE_HEXAGON_ASSETS_ROOT`, Gradle cherche les assets dans `app/build/generated/hexagon-assets`.

**Développement sans Hexagon.** Pour compiler et lancer les tests JVM sans préparer ces assets, excluez les deux vérifications :

```sh
gradle :core:test :app:testDebugUnitTest -x verifyHexagonAssets -x verifyLocalOcr
```

Cette exclusion est réservée au développement local : un APK construit ainsi n’embarque pas le mode Hexagon et ne doit jamais être distribué. La CI construit toujours avec les assets vérifiés.

## Compiler et tester

Depuis la racine du dépôt :

```sh
# Noyau Kotlin pur : rapide, sans Android
gradle :core:test

# Application : tests JVM et Robolectric
gradle :app:testDebugUnitTest

# Contrôles exigés avant une PR (voir AGENTS.md)
gradle :core:test :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest

# Variante release de test, comme la CI
gradle -PverifyRelease=true :app:testReleaseUnitTest :app:lintRelease :app:assembleRelease :app:assembleReleaseAndroidTest

# Une seule classe ou méthode
gradle :app:testDebugUnitTest --tests '*TimelineEndOfVideoRobolectricTest'
gradle :core:test --tests 'fr.soustitresvoix.core.SubtitleRepairTest.identicalRepeatedBlocksStayDistinct'
```

`-PverifyRelease=true` fait de `release` le type testé (`testBuildType`). Les tests instrumentés s’exécutent sur un appareil ou un émulateur connecté : `gradle :app:connectedDebugAndroidTest`. La CI utilise un émulateur Android 17 (API 37) jetable piloté par `tools/run-ci-emulator.sh`.

Les tests de l’application fixent la locale de certains noms de fichiers : lancez-les dans un environnement UTF-8 (`LC_ALL=C.UTF-8` sous Linux), sinon `LocalFileBrowserTest` échoue sur les noms accentués.

Les outils Python ont leurs propres tests, depuis la racine :

```sh
python3 tools/check-project.py
python3 tools/test-pr-validation.py
python3 tools/test-publish-verified-release.py
python3 -m unittest tools/test_sync_releases.py
python3 tools/test-documentation-cleanup.py
python3 tools/test-native-translation-results.py
python3 tools/test-hexagon-build.py
```

## Variables d’environnement et propriétés

| Nom | Effet |
| --- | --- |
| `JAVA_HOME_17_X64`, `JAVA_HOME_21_X64` | JDK utilisés par les toolchains Gradle |
| `ANDROID_HOME` | SDK Android |
| `SUBTITLE_HEXAGON_ASSETS_ROOT` | Dossier des assets Hexagon vérifiés |
| `SUBTITRES_SIGNING_PROPERTIES` | Chemin, **hors du dépôt**, d’un fichier `storeFile`, `storePassword`, `keyAlias`, `keyPassword` ; active la signature release (`PKCS12`). Gradle refuse un fichier ou une clé situés dans le dépôt |
| `-PverifyRelease=true` | Teste la variante release au lieu de debug |

## Dépendances et dépôts Maven

Les dépôts sont déclarés dans `settings.gradle.kts` : Google, puis le miroir officiel de Maven Central hébergé par Google, puis Maven Central en secours, et JitPack limité au groupe `cz.adaptech.tesseract4android`. Robolectric télécharge ses bibliothèques Android par le même miroir (`robolectric.dependency.repo.url`). Ce choix évite les refus `429 Too Many Requests` de Maven Central aux serveurs d’intégration.

Toutes les versions sont épinglées. Un changement de dépendance doit mettre à jour [ATTRIBUTIONS.md](../../ATTRIBUTIONS.md) et, pour les dépendances natives, les révisions et SHA-256 du [moteur natif](../../app/src/main/cpp/README.md).

## Installer l’APK de développement

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

L’identifiant `fr.soustitresvoix.player.translation` est le même en debug et en release, mais les signatures diffèrent : désinstallez la version publiée (et perdez ses données) ou utilisez un appareil de test. Ne remplacez jamais la clé durable de la version publiée.

## Données de test

N’utilisez jamais de vidéo ou de sous-titres personnels pour déboguer. Utilisez la démonstration intégrée, `examples/*.srt`, les fixtures de `app/src/test/resources/` et des fichiers synthétiques générés par le test lui-même (voir [Tests et CI](tests-et-ci.md#fixtures-synthétiques)).
