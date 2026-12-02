# Publier une version

[Espace développeurs](README.md) · [Recettes : changer de version](recettes.md#changer-de-version) · [Contribuer](../../CONTRIBUTING.md) · [Validation](../../TESTING.md)

La publication est volontairement découpée pour que l’APK distribué soit **exactement** celui qui a été testé, signé avec le **certificat durable** sans que la clé n’entre jamais dans le dépôt ni dans la CI. Ce document décrit le déroulé réel de la version 1.1.2 ; les règles complètes sont dans [CONTRIBUTING.md](../../CONTRIBUTING.md#publier-un-apk-vérifié).

## Vue d’ensemble

```text
PR vers main ──► android.yml vert sur la tête de la PR
      │
      ▼ fusion par commit de merge (2 parents)
main ──► release-build.yml : reconstruction sans tests + comparaison avec l’APK testé
      │                       → artefact « SousTitresVoix-release-main » (non signé)
      ▼
Signature durable hors CI (apksigner, clé PKCS12 du propriétaire)
      │
      ▼ branche release-upload/vX.Y.Z (un seul parent : le commit de main)
publish-apk.yml ──► vérifications ──► release GitHub (APK + SHA256SUMS)
      │
      ▼
releases.yml : synchronisation des titres, notes et drapeaux depuis release-history.json
```

## 1. Fusion

- La campagne `android.yml` doit être verte sur la **tête actuelle** de la PR.
- Fusion par **commit de merge** (pas de squash ni de rebase) : `tools/verify-pr-validation.py` exige deux parents, une PR fusionnée unique et un run réussi pour la tête.
- `main` ne doit pas avancer entre la validation et la fusion, sinon l’arbre diffère de celui testé.

## 2. Reconstruction après fusion

`release-build.yml` démarre au push sur `main`. Il retrouve la PR et son run de validation, télécharge l’APK testé (signé par une clé éphémère), reconstruit `:app:assembleRelease` sans tests, puis compare le contenu applicatif des deux APK hors métadonnées de signature. Résultat : `build/verification/pr-validation/proof.json` (`payload_identical: true`) et l’artefact **SousTitresVoix-release-main** contenant `app-release.apk` non signé, son SHA-256 et le commit source.

## 3. Signature durable

La clé (fichier PKCS12 et ses mots de passe) est conservée par le propriétaire, **hors du dépôt**. Sur une machine de confiance :

```sh
apksigner sign --ks translation-release.p12 --ks-key-alias <alias> \
  --out SousTitresVoix-X.Y.Z.apk app-release.apk
apksigner verify --print-certs SousTitresVoix-X.Y.Z.apk   # SHA-256 du certificat attendu ci-dessous
zipalign -c -P 16 4 SousTitresVoix-X.Y.Z.apk
```

Empreinte SHA-256 du certificat durable de l’édition Traduction : `304a8f1ffe07b3e51ea6fecd5d507e33ed4785619503f03fdb7d1c7f81caad2d` (`EXPECTED_SIGNER_SHA256` dans `tools/publish-verified-release.py`). **Ne générez jamais une nouvelle clé** : les utilisateurs ne pourraient plus mettre à jour sans désinstaller.

Variante : définir `SUBTITRES_SIGNING_PROPERTIES` vers un fichier de propriétés hors du dépôt permet à Gradle de signer directement ; la comparaison avec l’APK testé reste obligatoire.

## 4. Branche de transport

Créez `release-upload/vX.Y.Z` à partir du commit de `main` validé, avec **un seul commit** qui n’ajoute que :

| Chemin | Contenu |
| --- | --- |
| `release-upload/release.json` | Champs exacts : `tag`, `source_sha`, `apk_sha256`, `signer_sha256`, `apk_file`, `notes_file`, `title`, et `apk_chunks` en mode fragmenté |
| `release-upload/notes.md` | Texte de la release (notes de version et tableau des preuves) |
| `release-upload/SousTitresVoix-X.Y.Z.apk` | APK signé, **ou** en mode fragmenté : |
| `release-upload/apk-parts/0000.part`, `0001.part`… | Fragments de 1 048 576 octets (le dernier plus petit), 1 à 512 parties |

GitHub refuse les fichiers de plus de 100 Mo : l’APK de 102 Mo de la 1.1.2 a été transporté en 98 fragments.

```sh
git switch -c release-upload/vX.Y.Z <sha-de-main>
mkdir -p release-upload/apk-parts
split -b 1048576 -d -a 4 --additional-suffix=.part SousTitresVoix-X.Y.Z.apk release-upload/apk-parts/
# release.json : apk_sha256 de l’APK entier, apk_chunks = SHA-256 de chaque fragment, dans l’ordre
git add release-upload && git commit -m "Préparer APK X.Y.Z signé et vérifié avec parent source unique"
git push -u origin release-upload/vX.Y.Z
```

## 5. Publication automatique

`publish-apk.yml` exécute `tools/publish-verified-release.py` : parent unique égal à la source validée, fichiers autorisés seulement, réassemblage hors du dépôt, empreintes, manifeste (identité, version, code), certificat durable, alignement, comparaison avec l’APK validé. Puis il crée la release, téléverse l’APK et `SHA256SUMS`, et la marque comme dernière version.

## 6. Contrôle indépendant

Téléchargez les fichiers publics et revérifiez :

```sh
curl -LO https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/download/vX.Y.Z/SousTitresVoix-X.Y.Z.apk
curl -LO https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/download/vX.Y.Z/SHA256SUMS
sha256sum -c SHA256SUMS
apksigner verify --print-certs SousTitresVoix-X.Y.Z.apk
aapt2 dump badging SousTitresVoix-X.Y.Z.apk | head -1
```

Supprimez ensuite la branche de transport si le workflow ne l’a pas déjà fait.

## 7. Historique des releases

`.github/release-history.json` décrit chaque release (identifiants GitHub, APK, commit source, notes) et `next_release` pour la version en préparation. `releases.yml` synchronise les releases GitHub à chaque modification sur `main` : **le texte d’une release devient le contenu de son fichier `docs/releases/X.Y.Z.md`**. Ajoutez donc le tableau des preuves dans ce fichier après la publication, avec des liens complets. Une fois la version publiée, inscrivez-la dans `releases` avec ses identifiants réels (`gh api repos/<dépôt>/releases/tags/vX.Y.Z`) et remettez `next_release` à `null`. N’inventez jamais un identifiant ou une empreinte.

Simulation locale : `python3 tools/sync-releases.py` (lecture seule ; `--apply` n’est permis que dans la CI sur `main`).
