# Recettes de modification

[Espace développeurs](README.md) · [Structure du dépôt](structure.md) · [Moteur de narration](moteur-narration.md) · [Tests et CI](tests-et-ci.md)

Chaque recette liste les fichiers à toucher, dans l’ordre, et les tests attendus. Dans tous les cas : branche depuis `main`, contrôles locaux, PR, campagne verte, fusion par commit de merge ([Publier une version](publication.md)).

## Corriger un comportement de narration

1. Reproduisez d’abord le défaut par un test qui échoue :
   - décision pure de la machine → `core/src/test/kotlin/…` ;
   - interaction lecteur, horloge, voix → banc `Fixture` de `TimelineEndOfVideoRobolectricTest` ou banc équivalent.
2. Corrigez au bon niveau : la machine (`NarrationMachine.kt`) pour une règle de file ou d’attente ; la session (`PlaybackSession.kt`) pour la façon dont les événements Android l’alimentent.
3. Si vous ajoutez une méthode publique à la machine, ajoutez-la à `NarrationController` (avec une implémentation par défaut) et à `ExistingNarrationController`.
4. Vérifiez les gardes de rappels périmés ([moteur de narration, §6](moteur-narration.md#6-gardes-contre-les-rappels-périmés)) et que Pause reste prioritaire.
5. Mettez à jour l’inventaire des tests.

## Ajouter ou corriger le traitement d’un format de sous-titres

1. Réparation sans perte : `SubripRepair.kt` ou `WebvttRepair` dans `SubtitleSourceIntegrity.kt` (noyau, testable directement).
2. Compte indépendant des occurrences attendues : `SubtitleSourceIntegrity.expectedOccurrences`.
3. Branchement de l’analyseur : `CueAheadFactory.parsers()` et, pour l’identité, `TextOccurrenceParser` ou `SsaOccurrenceParser`. Calculez l’empreinte d’identité sur les octets d’origine.
4. Contrôle d’un fichier ajouté : `SrtSourceIntegrity.checkSidecar` (appelé par `FullSubtitleIndexer`).
5. **Incrémentez `LocalSubtitleIndexCache.EXTRACTION_REVISION`** pour invalider les index en cache.
6. Tests : réparation (noyau), vrais analyseurs (`SubtitleRepairRobolectricTest`), fichier MKV si le format est intégré.

## Ajouter un réglage

1. Préférence : propriété dans `PlayerPreferences.kt` avec une valeur par défaut qui conserve le comportement existant. Si la séance doit la mémoriser, ajoutez la clé à `SETTINGS_KEYS`.
2. Interface : `MainActivity.kt` (méthodes `check`, `numeric`, `action` du panneau) dans la rubrique adaptée (`SettingsSection`), avec des mots-clés de recherche. Pour une valeur numérique, utilisez `SettingsNumberControl` : bornes, pas, Minimum et Maximum, saisie clavier.
3. Application : `PlaybackSession.refreshSettings()` ou le composant concerné. Si le réglage change ce qui est dit, passez par `resetKeepingUnfinished()` pour ne perdre aucune réplique due.
4. Accessibilité : libellé explicite, description courte, annonce des changements significatifs.
5. Tests : Robolectric du panneau (`SettingsPanelRobolectricTest`) et du comportement.
6. Documentation : [guide d’utilisation](../guide-utilisateur.md), en reprenant le libellé exact.

## Ajouter un fournisseur de traduction

1. `TranslationProviders.kt` : valeur de `TranslationProvider`, configuration, implémentation de `TranslationEngine` (un résultat validé par occurrence, jamais de fusion de répliques).
2. Clés : `TranslationCredentials` (Keystore, jamais en clair).
3. Rythme et reprises : `TranslationRequestPacing` (respect de `Retry-After`, reprises bornées, aucune rotation pour contourner un refus).
4. Interface et consentement : `SubtitleTranslationControls.kt`. Rien n’est envoyé avant confirmation.
5. HTTPS obligatoire pour les fournisseurs distants.
6. Documentation : [moteurs de traduction](../GUIDE_MOTEURS_TRADUCTION.md), [attributions](../../ATTRIBUTIONS.md).
7. Ne pas ajouter de service payant, de collecte ni de clé d’API sans décision explicite du propriétaire du projet ([consigne 6](../../AGENTS.md)).

## Modifier un texte de l’interface

Les textes sont pour la plupart dans le code Kotlin (`MainActivity.kt`, `*Descriptions.kt`, contrôles). Cherchez la chaîne exacte avec `grep -rn` dans `app/src/main` et dans les tests, car certains tests vérifient des messages mot pour mot (par exemple `FullSubtitleIndexerFailureMessageTest`). Mettez à jour la documentation qui cite le libellé.

## Modifier une page de documentation

- Pages pour le public : phrases courtes, vouvoiement, libellés exacts de l’application en gras, titres hiérarchisés, liens explicites, aucune affirmation d’accessibilité non vérifiée sur un vrai téléphone.
- Notes de version (`docs/releases/`) : liens **complets** (`https://github.com/…/blob/main/…`), car leur contenu devient le texte des releases GitHub.
- Ne renommez pas `docs/modeles-traduction.md` ni `docs/GUIDE_MOTEURS_TRADUCTION.md` : l’application installée ouvre leur adresse (`DocumentationLinks.kt`).
- Vérifiez les liens relatifs :

```sh
python3 - <<'EOF'
import re, subprocess
from pathlib import Path
link = re.compile(r'\]\(([^)\s#]+)(#[^)\s]*)?\)')
for f in subprocess.run(['git', 'ls-files', '*.md'], capture_output=True, text=True).stdout.split():
    for m in link.finditer(Path(f).read_text(encoding='utf-8')):
        if not re.match(r'[a-z]+:', m.group(1)) and not (Path(f).parent / m.group(1)).exists():
            print(f, m.group(1))
EOF
```

## Changer de version

Pour préparer la version `X.Y.Z` :

| Fichier | Modification |
| --- | --- |
| `app/build.gradle.kts` | `versionCode` + 1, `versionName` |
| `tools/check-apk-manifest.py` | `EXPECTED_VERSION_CODE`, `EXPECTED_VERSION_NAME` |
| `tools/publish-verified-release.py` | `BRANCH`, `TAG`, `TITLE`, `VERSION_NAME`, `VERSION_CODE`, `APK_PATH` |
| `.github/workflows/publish-apk.yml` | nom, branche `release-upload/vX.Y.Z`, groupe de concurrence, condition `github.ref` |
| `.github/release-history.json` | `next_release` : tag, titre, notes, APK (nom, version, code, identifiant) |
| `docs/releases/X.Y.Z.md` | nouvelles notes (liens complets) |
| `CHANGELOG.md`, `README.md`, `docs/README.md`, `docs/guide-utilisateur.md`, `TESTING.md`, `CONTRIBUTING.md` | numéros de version et liens |

`tools/check-project.py` vérifie la cohérence de la version déclarée.

## Mettre à jour une dépendance

1. Version dans `app/build.gradle.kts` ou `build.gradle.kts`.
2. [ATTRIBUTIONS.md](../../ATTRIBUTIONS.md) et licences embarquées (`app/src/main/assets/licenses`).
3. Pour Media3 : relisez les classes remplacées ou enveloppées (`PgsParser` → `MultiObjectPgsParser`, analyseurs SubRip, WebVTT et SSA, `MatroskaExtractor`) et incrémentez `EXTRACTION_REVISION`.
4. Pour le natif : révisions et SHA-256 dans `app/src/main/cpp/CMakeLists.txt` et le [README natif](../../app/src/main/cpp/README.md).
5. Campagne complète.
