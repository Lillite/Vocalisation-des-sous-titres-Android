# Moteur de narration en détail

[Espace développeurs](README.md) · [Structure du dépôt](structure.md) · [Architecture et invariants](../ARCHITECTURE.md) · [Recettes](recettes.md)

Ce document suit un sous-titre depuis le fichier jusqu’à la voix, puis jusqu’au bilan. Il nomme les fonctions réelles : gardez-le ouvert à côté de `PlaybackSession.kt` et `NarrationMachine.kt`.

## Vue d’ensemble

```text
Fichier ou flux
  → analyseur à identité (TextOccurrenceParser, SsaOccurrenceParser, MultiObjectPgsParser)
  → index d’occurrences (CueAheadIndex)                       [une identité par événement source]
  → chronologie corrigée (SubtitleTimeline, SubtitleBoundarySchedule)
  → horloge indexée (PlaybackSession.driveIndexedCues / dispatchTimedAt)
  → traduction validée facultative (SubtitleTranslationSession.textFor)
  → filtres facultatifs (SpeechTools.filter)
  → machine de narration (NarrationMachine.cues)                [files, attentes, effets]
  → effets appliqués par la session (PlaybackSession.apply)     [voix, image, atténuation, messages]
  → voix (SpeechService / AndroidSpeech) → rappels onDone / onFailure
  → journal (NarrationLedger) → bilan (PlaybackFeatures.report, verifyNarrationEnd)
```

Tout s’exécute sur le fil principal de la session, sauf l’indexation (fil `indexingWorker`), la synthèse (moteur Android) et la traduction (fils de travail). Les retours de ces fils repassent par `handler.post` et vérifient leur génération avant d’agir.

## 1. Extraction et identité des occurrences

### Analyseurs

`CueAheadFactory.parsers()` remplace les analyseurs de texte de Media3 par des enveloppes :

- **SubRip et WebVTT** : `TextOccurrenceParser`. Il convertit d’abord les octets avec `SubripRepair.document` ou `WebvttRepair.document` (réparation sans perte), laisse Media3 analyser le texte réparé, puis attribue à chaque événement un jeton d’identité.
- **ASS/SSA** : `SsaOccurrenceParser`, qui reconstitue chaque événement source à partir des intervalles d’affichage de Media3.
- **PGS** : `MultiObjectPgsParser`, qui produit une image par objet d’un écran (pour l’OCR et l’affichage).

Le même jeu d’analyseurs sert aux fichiers ajoutés (`sidecarParsers()`), aux pistes intégrées (via `DefaultExtractorsFactory`), à l’index complet et à la lecture : une occurrence a donc la même identité partout.

### Format des identités

| Origine | Jeton (`sourceToken`) |
| --- | --- |
| SubRip | `subrip-event-v1:<SHA-256 des octets d’origine>:<rang de l’événement>` |
| WebVTT | `webvtt-event-v1:<SHA-256>:<rang>` |
| ASS/SSA | `ssa-event-v1:<paquet>:<rang>` |
| Échantillons intégrés identiques au même instant | jeton du premier, puis `#1`, `#2`… (`CueAheadFactory.Tap.distinct`) |

L’identité complète d’un élément d’index est `"<piste>:<début µs>:<fin µs>:<jeton>"`, ou `"<piste>:<début>:<fin>:<rang>:<texte>"` sans jeton (`CueAheadIndex.Item.identity`). Les occurrences reçues sans index par le chemin direct reçoivent une identité locale de session `session:<génération>:local:<groupe>`.

L’empreinte SHA-256 porte sur les **octets d’origine**, pas sur le texte réparé : un fichier correct garde les mêmes identités d’une version à l’autre. Toute modification des règles d’extraction ou d’identité doit incrémenter `LocalSubtitleIndexCache.EXTRACTION_REVISION`, sinon d’anciens index en cache seraient réutilisés.

### Index

`CueAheadIndex` conserve les éléments par instant de début (`TreeMap`), dédoublonne **uniquement** les éléments strictement égaux (même piste, temps, texte, rang et jeton : c’est la répétition artificielle d’un même échantillon relu après un déplacement) et applique deux limites : 100 000 occurrences et 12 millions de caractères. Au-delà, `truncated` passe à vrai et la couverture ne peut plus être certifiée.

`FullSubtitleIndexer` construit l’index complet par démultiplexage séquentiel (sans décoder l’image ni le son), en ne retenant que les pistes demandées. Pour un fichier ajouté, il compare le nombre d’occurrences au compte indépendant de `SubtitleSourceIntegrity` (`SrtSourceIntegrity.checkSidecar`) : un écart lève `InvalidSource`, perceptible par l’utilisateur.

## 2. Deux chemins de lecture

`PlaybackSession.usesIndexedNarration()` choisit le chemin.

- **Chemin indexé** (normal) : `hasCompleteSubtitleIndex` (index complet de la piste choisie) ou `usesProgressiveSubtitleIndex()` (source réseau dont les occurrences arrivent au fil du démultiplexage ou des segments WebVTT). Les occurrences sont dispatchées par l’horloge, à partir de l’index.
- **Chemin direct** (`forwardCues`) : sans index, à partir des `CueGroup` du rendu Media3 ; utilisé quand Lecture intégrale est décochée, pour les directs, ou en attendant l’index. Les identités sont retrouvées dans l’index partiel si possible ; sinon, la machine compare les textes des images successives, ce qui ne peut pas distinguer une répétition identique immédiate.

`requiresVerifiedInventory()` impose l’index complet avant Lire quand : la narration est active, Lecture intégrale est cochée, une piste texte est choisie, la durée est connue, le média n’est ni direct ni dynamique et la piste n’est pas en images. `playPreparedMedia` lance alors `ensureCompleteIndex(forPlayback = true)` et ne démarre qu’ensuite.

## 3. Horloge indexée

`playbackTick` s’exécute toutes les 100 ms. Sur le chemin indexé, il appelle `driveIndexedCues()` :

1. `ensureTimedSchedule` construit (et met en cache) les intervalles corrigés de chaque élément (`SubtitleTimeline.mapInterval`, durée minimale 1 ms) et deux `SubtitleBoundarySchedule` : narration et affichage.
2. Les frontières franchies depuis `timedCursorMs` jusqu’à la position courante sont parcourues **toutes**, par lots de `INDEX_BATCH` (128), même si une réplique entière tient entre deux ticks.
3. Pour chaque frontière, `dispatchTimedAt` récupère les éléments actifs, obtient leur texte (`translation.textFor`, qui renvoie `null` si la traduction n’est pas encore validée), applique les filtres, marque les exclusions (`markFiltered`) et appelle `machine.cues(...)` avec les identités et une échéance (`fin + allowedLagMs`) pour le mode Adaptatif.
4. Si une traduction manque, `dispatchTimedAt` renvoie `false` : le curseur reste sur la dernière frontière acceptée et la vidéo attend la traduction ; aucune occurrence n’est sautée.

`pauseForIndexing` exécute un dernier passage de l’horloge avant d’enregistrer la position, pour qu’aucune frontière franchie entre deux ticks ne manque dans la file mémorisée (garde `flushingBeforeSave` contre la réentrance ; non appliqué au parcours de traduction, qui gère ses propres attentes).

## 4. Machine de narration

`NarrationMachine` est un automate **déterministe et mono-thread**. Chaque méthode publique est un événement ; elle modifie l’état, appelle `settle()` et renvoie la liste ordonnée des effets. Elle refuse la réentrance (`check(effects.isEmpty())`).

### Files

| Structure | Contenu |
| --- | --- |
| `current` | Segment en cours de synthèse (`Running` : identifiant, job, aperçu ou non). |
| `queue` | File chaude des segments à dire, bornée à `maxPendingChars` (24 000 caractères). |
| `replayQueue` | Relectures demandées explicitement (bilan, Répéter). |
| `recoverable` | Segments mis de côté : débordement de la file chaude, erreur du lecteur, réadmission après une réinitialisation, file restaurée d’une séance. Bornée à 12 millions de caractères ; tant qu’elle n’est pas vide, `recoveryHold` retient l’image. |

Un texte est découpé en segments par `SpeechTools.segments` ; tous les segments d’une occurrence partagent un `group`.

### Attentes de l’image

La vidéo joue seulement si `wantsPlayback` est vrai et qu’aucune attente n’est active (`settle()`, calcul de `video`) :

- `comprehensionHold` : courte pause après une phrase (préréglage « compréhension confortable ») ;
- `translationHold` : traduction progressive en attente ;
- `scheduleHold` : l’horloge doit d’abord rattraper les frontières, ou attend la limite d’un préfixe réseau vérifié ;
- `recoveryHold` : des segments récupérables restent à dire ;
- en modes Confort et Adaptatif, un segment dont l’échéance est dépassée (`expired`).

### Événements principaux

| Méthode | Effet |
| --- | --- |
| `play()` / `pause()` | Intention de lecture. La pause remet la réplique interrompue en tête selon `ResumePolicy` (`REPLICA` : toute la réplique ; `SEGMENT` ; `EXPLICIT` : attendre Reprendre la voix). |
| `cues(time, texts, identities, deadlines)` | Admet les occurrences nouvelles (identité absente de `seenOccurrenceIds`). Sans identités : différence de textes avec l’image précédente. |
| `speechFinished(id)` | Segment terminé ; le journal enregistre la fin de l’occurrence au dernier segment. |
| `speechFailed(id, détail)` | Erreur de voix : pause explicite et message. Exception : un segment sans lettre ni chiffre (« ... », « ♪ ») est considéré terminé (`failureIsUnspeakable`). |
| `reset(keepPlaybackIntent)` | Nouveau passage : vide les files, nouvelle génération du journal. Utilisé au déplacement, au changement de média ou de piste. |
| `unfinishedIdentities()` / `readmitUnfinished(items)` | Pour une réinitialisation qui ne doit rien perdre (synchronisation, exclusions) : la session capture les identités dues, réinitialise, retrouve leurs textes dans l’index et les réadmet en tête. |
| `recoverMissedOccurrences(items)` | Rattrapage d’occurrences de l’inventaire qui n’ont pas été vues (frontière manquée, échantillon réseau tardif). |
| `restorePendingSegments(items)` | Restauration exacte d’une file mémorisée dans une séance. |
| `replayOccurrences(items)` | Relecture explicite depuis le bilan. |
| `fail(détail)` | Erreur du lecteur : tout ce qui n’est pas fini passe en `recoverable`, l’intention de lecture est annulée. |
| `setMode`, `setEnabled`, `setResumePolicy`, `setSpeechReady`, `setMediaReady` | Configuration et disponibilité. |

### Effets

`Speak` (identifiant, texte, reste de la phrase, échéance, identité, rang du segment), `StopSpeech`, `Video(playing)`, `Duck(enabled)` (atténuation du film), `Message(texte, erreur)`. `PlaybackSession.apply` les exécute **dans l’ordre** ; c’est aussi là que `phraseEndUtterance` repère la fin d’une phrase pour la pause de compréhension.

### Modes

- **Confort** : jamais de coupure, l’image attend.
- **Adaptatif** : échéances transmises ; la voix accélère jusqu’au plafond (`AdaptiveTiming`), puis l’image attend.
- **Continu** : chaque nouvelle image interrompt et abandonne la file ; Lecture intégrale désactivée. Seul mode qui peut couper.

## 5. Voix et rappels

`AndroidSpeech` reçoit `Speak` : lecture d’un fichier préparé du cache vocal si disponible, sinon synthèse directe (`QUEUE_FLUSH`, un segment à la fois). Un délai de sécurité (`arm`) borne chaque segment : 15 s minimum, 300 s maximum, pondéré par le contenu (`spokenWeightMs`). Les rappels `onDone` et `onFailure` arrivent sur le fil principal et ne sont acceptés que si l’identifiant est toujours `speakingId`.

Après `onDone`, si une pause de compréhension est configurée, un rappel différé la lève ; il porte un ticket `completionSequence` et l’époque du média, et ne fait rien s’ils ont changé.

## 6. Gardes contre les rappels périmés

Un rappel tardif ne doit jamais reprendre une lecture que l’utilisateur a interrompue. Les compteurs suivants sont incrémentés aux événements correspondants et comparés dans chaque rappel différé :

| Compteur | Incrémenté par |
| --- | --- |
| `mediaEpoch` | ouverture d’un média |
| `completionSequence` | pause, déplacement, erreur, réinitialisation, fin de phrase avec pause de compréhension |
| `seekSequence` | déplacement |
| `trackSelectionSequence` | changement de piste |
| `endDrainCallbackToken` | chaque passe de fin de vidéo |
| génération du journal | `reset` |

La continuation de fin de vidéo ne compare **pas** `completionSequence`, qui avance aussi à chaque pause de compréhension : elle s’appuie sur l’intention de lecture, l’époque, `seekSequence`, la piste et la chronologie.

## 7. Fin de vidéo

Quand Media3 passe à `STATE_ENDED`, des répliques peuvent rester après la dernière image (correction positive, fichier plus long que la vidéo). `drainNarrationAfterVideoEnd` dispatche les frontières restantes à partir de `endDrainCursorMs`, par lots de 128 avec un `handler.post` entre deux lots, l’image restant figée. Quand tout est dit, `finishEndNarrationIfReady` met en pause et appelle `PlaybackFeatures.verifyNarrationEnd`, qui annonce la couverture.

## 8. Journal et bilan

`NarrationLedger` garde, par identité hachée, l’état et les compteurs de chaque occurrence et de chaque génération, sans aucun texte. `PlaybackFeatures.inventory()` construit l’inventaire attendu depuis l’index (complet ou reçu) ; `Coverage` en déduit :

- `remaining` : occurrences jamais terminées, hors exclusions ;
- `excluded` : occurrences exclues volontairement par les filtres (état `FILTERED`, jamais terminées) ;
- `passCompleted` : terminées dans le passage courant.

`report()` produit le texte du bilan, `showMissingPage` la liste paginée des répliques restantes, `replayRemaining` leur relecture (les exclusions y sont ignorées, pas bloquantes).

## 9. Séances

`PlaybackFeatures.save` enregistre, sans texte, la position, les pistes, les réglages (`SETTINGS_KEYS`), la chronologie, la dernière occurrence terminée ou interrompue, un repère de la file (`narrationCheckpoint`) et ses segments (`pendingSegments`). À la réouverture (`opening`), les réglages sont restaurés (avec un message si la couverture change), puis `recoverCheckpointBeforePlay` retrouve l’occurrence dans l’index exact et restaure la file avant toute lecture. La séance commence en pause.

## 10. Traduction pendant la lecture

`SubtitleTranslationSession` publie uniquement des **préfixes contigus validés**. `textFor(item)` renvoie la traduction validée ou `null`. `onPlaybackPosition` indique si la position est couverte ; sinon la session met l’image en attente (`pauseForTranslationBuffer`) et reprend seulement si l’attente a été créée par la traduction **et** que l’intention Lire est toujours valide (`resumeAfterTranslationBuffer`). Pause, déplacement, changement de média ou de piste, fermeture ou erreur annulent cette autorisation.

## Invariants à préserver

1. Une occurrence distincte de la piste choisie est soit dite, soit visible dans le bilan comme restante, exclue, interrompue ou en erreur. Jamais ignorée en silence.
2. Deux occurrences à texte identique (instants différents, ou même instant sur deux événements) gardent deux identités.
3. Un même événement relu après un déplacement ou une nouvelle analyse garde la même identité.
4. Aucun effet `Video(true)` ne résulte d’un rappel tardif après pause, déplacement, changement de média ou de piste, fermeture ou erreur.
5. Un retour de fil de travail vérifie son époque ou son ticket avant de modifier l’état.
6. La machine ne voit jamais le texte d’un fichier personnel dans un diagnostic ; le journal n’en contient pas.

Chaque correction de comportement s’accompagne d’un test qui reproduit le défaut ; les tests de pause, déplacement, rappel périmé, fin de vidéo et reprise doivent rester verts. Voir [Tests et CI](tests-et-ci.md).
