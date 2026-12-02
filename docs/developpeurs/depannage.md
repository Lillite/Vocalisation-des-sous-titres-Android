# Dépannage de la construction

[Espace développeurs](README.md) · [Prise en main](demarrage.md) · [Tests et CI](tests-et-ci.md)

| Symptôme | Cause probable | Solution |
| --- | --- | --- |
| `Received status code 429 from server: Too Many Requests` (repo.maven.apache.org) | Maven Central limite les téléchargements | Les dépôts du projet passent d’abord par le miroir Google de Maven Central. Si l’erreur persiste, vérifiez que vous n’avez pas un `init.gradle` qui impose Maven Central, puis relancez plus tard. |
| `verifyHexagonAssets` échoue | Assets Hexagon absents | Préparez-les avec `tools/prepare-hexagon.py` et définissez `SUBTITLE_HEXAGON_ASSETS_ROOT`, ou excluez la tâche pour un développement local (`-x verifyHexagonAssets`) ; voir [Prise en main](demarrage.md#assets-hexagon). |
| `generateDemo` échoue | FFmpeg absent ou sans libx264 | Installez FFmpeg sur l’ordinateur (pas sur le téléphone). |
| `No matching toolchains found for requested specification: {languageVersion=17}` | JDK 17 ou 21 introuvable | Installez les deux JDK et définissez `JAVA_HOME_17_X64` et `JAVA_HOME_21_X64`. |
| `SDK location not found` | SDK Android non configuré | `ANDROID_HOME` ou `local.properties` avec `sdk.dir`. |
| Erreurs CMake ou NDK | NDK ou CMake non installés | `sdkmanager "ndk;27.2.12479018" "cmake;3.22.1"`. |
| `LocalFileBrowserTest` échoue sur des noms accentués | Locale non UTF-8 | `LC_ALL=C.UTF-8` (Linux) avant Gradle. |
| La CI échoue sur « Expected N executed tests » | Inventaire non mis à jour après ajout ou suppression d’un test | Mettez à jour les `--expected-count` ; voir [Tests et CI](tests-et-ci.md#inventaire-attendu--à-mettre-à-jour-à-chaque-test-ajouté). |
| `Release signing properties must be outside the repository` | Fichier de signature dans le dépôt | Déplacez la clé et ses propriétés hors du dépôt. |
| L’APK de développement ne s’installe pas par-dessus la version publiée | Signatures différentes | Désinstallez la version publiée sur un appareil de test, ou utilisez un autre appareil. |
| Un test Robolectric attend un rappel qui n’arrive pas | Looper en mode `PAUSED` | Avancez le temps : `shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(…))`. |
| Un test d’instrumentation de rotation échoue une fois | Minutage de l’émulateur | Une seule relance est permise ; au second échec, cherchez la cause. |
| L’index en cache semble périmé après une modification d’analyseur | `EXTRACTION_REVISION` non incrémentée | Incrémentez-la dans `LocalSubtitleIndexCache.kt`. |
