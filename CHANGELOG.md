# Journal des changements

[Accueil](README.md) · [Documentation](docs/README.md) · [Versions et branches](docs/historique/HISTORIQUE_BRANCHES.md) · [Validation](TESTING.md)

Ce journal résume les changements de chaque version, de la plus récente à la plus ancienne. Pour utiliser l’application, commencez par le [guide d’utilisation](docs/guide-utilisateur.md) ; chaque version renvoie à ses notes détaillées.

## 1.2.0 — lecture des vidéos 10 bits et des codecs absents du téléphone

- Décodeurs logiciels FFmpeg 6.1.2 (parties LGPL seulement) intégrés à l’application. Un format que le téléphone ne sait pas décoder, comme le H.264 10 bits « Hi10P », est lu directement par FFmpeg.
- Si le décodeur du téléphone échoue pendant la lecture, la vidéo est rouverte au même endroit avec FFmpeg, une seule fois par type de piste, et la lecture reprend ; un message l’annonce.
- Vidéo : H.264, HEVC, MPEG-1, MPEG-2, MPEG-4 Part 2 (DivX, Xvid), H.263, VC-1, VP8, VP9, Motion JPEG. Son : AAC, MP3, AC-3, E-AC-3, TrueHD, DTS, Vorbis, Opus, FLAC, ALAC, AMR et PCM µ-law/A-law.
- Nouveaux tests : vidéo synthétique H.264 High 10 avec son AC-3 lue sur l’émulateur, bascule simulée d’un décodeur du téléphone vers FFmpeg, règles de bascule sur la JVM.

[Notes 1.2.0, fonctionnement et limites](docs/releases/1.2.0.md)

## 1.1.2 — aucune réplique perdue en silence

- Réparation sans perte des SRT et WebVTT avant Media3 : lignes vides dans une réplique (MKV convertis depuis l’ASS), séparateur oublié, mots entre chevrons, minutages avec point ou sans espaces, blocs vides.
- Contrôle du nombre d’occurrences étendu aux fichiers VTT et ASS/SSA ; répliques identiques simultanées d’un MKV distinctes ; index en cache versionné ; limites de l’index limitées aux pistes demandées.
- File vocale conservée après Synchronisation, changement d’exclusion ou de décodeur ; fin de vidéo complète avec pause de compréhension ; position enregistrée sans dépasser une réplique non mise en file ; ponctuation seule refusée par la voix sans blocage.
- Bilan distinguant les exclusions volontaires, avertissements sur les réglages restaurés, la langue de la voix et la relecture OCR ; OCR PGS de chaque objet d’un écran.

[Notes 1.1.2, corrections et limites](docs/releases/1.1.2.md)

## 1.1.1 — lecture réseau corrigée

- Démarrage des pistes WebVTT HLS/DASH finies prises en charge dès le premier segment validé, préparation des segments suivants en arrière-plan et attente de l’image à la limite vérifiée ou pendant la voix. Toutes les occurrences source sont conservées et le dernier segment valide l’inventaire complet.
- Erreur et pause explicites pour une configuration HLS/DASH hors périmètre. RTSP et les directs gardent leur couverture des événements reçus.
- Conservation des répliques brèves, répétées et tardives reçues des conteneurs progressifs, y compris après la fin de l’image, avec Pause utilisateur prioritaire.
- Indexation complète préalable conservée pour les fichiers locaux, la traduction, la synchronisation corrigée, l’association de deux pistes et la reprise exacte d’une réplique interrompue.

[Notes 1.1.1 et critères de validation](docs/releases/1.1.1.md)

## 1.1.0 — lecture intégrale vérifiée

- Inventaire de la piste, contrôle des occurrences, rattrapage horodaté et reprise par fragments.
- Corrections des sous-titres brefs, des pauses, des changements audio, des répétitions, de la diction et du mixage.
- Cache vocal prioritaire et profil Cache ample. Réutilisation des index textuels locaux vérifiés.
- Explorateur local et serveur enrichi, historique réseau rouvrable et titres lisibles.
- Pistes textuelles complémentaires, index WebVTT de sources réseau finies compatibles et reconnaissance locale avec validation.

[Notes 1.1.0 et limites](docs/releases/1.1.0.md)

## 1.0.0 — bibliothèque, réseau et traduction contextuelle

Version **1.0.0**, code **23**, identité `fr.soustitresvoix.player.translation` et certificat durable conservés. [Notes et critères de validation](docs/releases/1.0.0.md) ; [preuves propres à la distribution](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/tag/v1.0.0). Aucun résultat antérieur n’est présenté comme preuve de la 1.0.0.

- Navigation Material 3 sombre en quatre onglets, avec session et tâches conservées ; réglages à pas complétés par Minimum/Maximum dans leurs bornes.
- Explorer : stockage partagé et SD accessibles, SAF conservé sans autorisation générale, accès spécial facultatif sous Android 11+, dossiers privés exclus et listes bornées.
- Liens HTTP/HTTPS, modules HLS/DASH/RTSP et serveurs FTP/FTPS explicite, SFTP, WebDAV, SMB2/3 ; Keystore, références opaques et transport commun pour lecture/indexation progressive. Index complet des manifestes/directs non garanti et limite explicite.
- Contexte Index `SOURCE_WINDOW_TWO` : deux sources avant/deux après au plus, sans traductions voisines ; voisins entiers et source courante complète. Trois stratégies historiques, contexte 2 048, sortie 512 et greedy conservés.
- Identité du cache exact incluant le contexte futur ; diagnostics du préfixe natif et garde `WINDOW_EXPIRED` conservée pour l’exactitude.
- Cumuls d’une séance du moteur distinguant chargements, occurrences, appels tentés/réponses mesurées, tokens, caches, observations GPU/NPU et mémoires.
- Guide utilisateur, sources médias, modèles et carte du code réorganisés ; anciennes vues et preuves conservées. Aucun nouveau modèle recommandé, gain NPU ou stabilisation Vulkan physique revendiqué.

Les entrées suivantes sont historiques : leur état de candidate ou de recommandation reste celui de leur rédaction.

## 0.5.15-loading — candidate de correction du chargement et des diagnostics mémoire

VersionCode **22**, identité Traduction et certificat durable conservés. [Notes et limites](docs/releases/0.5.15-loading.md). Validation et publication propres à cette candidate à établir.

- Retrait du seuil « taille du GGUF + 1 Gio » qui refusait des modèles avant l’initialisation du backend ; réserve indicative et surveillance des conditions réelles conservées.
- Retrait du second modèle/contexte de planification `no_alloc` du chargement normal : une seule préparation native par tentative réelle.
- Réserve minimale de 128 Mio aux frontières sûres ; le delta RSS du préfill, qui peut inclure des pages des poids MMAP, ne gonfle plus la réserve des requêtes suivantes.
- Diagnostics de la première tentative automatique et du repli CPU conservés, avec les données mémoire disponibles.
- Même modèle, précision, contexte, occurrences et minutages ; CPU, OpenCL, Vulkan et Hexagon/HTP restent disponibles. Aucun gain matériel ni disparition du crash physique n’est annoncé avant mesure correspondante.

## 0.5.14-hexagon — stabilité, mémoire et NPU Qualcomm Hexagon/HTP publiés

VersionCode **21**, identité Traduction et certificat durable conservés. [Guide](docs/historique/NPU_HEXAGON_0514.md) · [Notes, preuves et limites observées](docs/releases/0.5.14-hexagon.md). La PR #30 a été fusionnée après 938 tests réussis ; reconstruction, signature et téléchargement public ont ensuite été vérifiés. Les refus de chargement observés sur le téléphone motivent les corrections de la 0.5.15.

- Garde mémoire commune, estimation et ventilation natives, mesures bornées et diagnostic distinguant un refus préventif d’une allocation réellement échouée.
- Causes d’interruption et sorties des deux processus conservées ; tâche SRT retenue, attente thermique/mémoire annulable et récupération bornée après acquittement de libération.
- Optimisations de réserves, transferts Q6_K et durées de vie OpenCL ; profil Vulkan Qualcomm expérimental, contrôles de bornes et nettoyage des allocations partielles.
- Politiques explicites Flash Attention et poids CPU natifs, préréglages mémoire et comparatif séquentiel de profils.
- Mode Hexagon strict sur demande explicite ; aucun repli CPU présenté comme une réussite NPU.
- Programmes HTP construits avec le SDK de compilation épinglé, embarqués et préparés dans un répertoire privé avec contrôles d’intégrité ; aucun téléchargement de code ou modèle par l’application.
- Mesures NPU distinctes des mesures GPU ; compatibilité et calcul effectif à confirmer sur le téléphone.
- Modèle choisi, précision K/V, contexte et chaque occurrence conservés. Aucune promesse de stabilisation du 12B, de débit ou d’autonomie n’est déduite de l’intégration.

## 0.5.13-memory — candidate de mémoire et de reprise du calcul local

VersionCode **20**, identité Traduction et certificat durable conservés. [Guide](docs/historique/TRADUCTION_RUNTIME_0513.md) · [Notes et limites](docs/releases/0.5.13-memory.md). La 0.5.2 reste la dernière stable recommandée. La validation complète et la publication de cette candidate doivent encore être établies.

- Réutilisation par session des buffers de tokens/caractères et du sélecteur greedy ; remise à zéro du sélecteur avant chaque génération, sans remplacement des poids ni modification volontaire du choix des tokens.
- Invalidation du cache natif par remise à zéro de ses positions logiques, sans effacement physique systématique des données ; libération du contexte sans remise à zéro juste avant destruction. La réévaluation exacte reste requise quand le préfixe ne peut pas être réutilisé.
- Suivi des étapes fixes de tokenisation, cache, calcul de l’entrée et génération ; PID, RSS ponctuels, raisons de recalcul et compteurs des petits buffers réutilisables. Une étape ou une politique Flash Attention ne prouve pas une occurrence validée ni un calcul GPU effectif.
- Cache K/V **F16 conservé par défaut** ; option **Q8_0 expérimentale explicite**, avec identité distincte, compatibilité stricte et politique Flash Attention activée exigée pour le cache V quantifié. Les poids et leur quantification ne changent pas ; la précision des états d’attention change et demande une relecture de fidélité.
- Journal de diagnostic SRT privé, borné et atomique, séparé des traductions durables ; conservation des compteurs et dernières étapes avant interruption, puis consultation après réouverture sans relance automatique. Marqueur Android `MemoryLimiter:AnonSwap` reconnu sans conservation de description libre.
- Cache exact de requêtes : format historique conservé, lecture bornée sans copie intégrale du corps, empreinte calculée en flux à l’écriture et chemin sous quota sans tri ni lecture des dates de tous les fichiers ; inventaire réel et contrôles d’intégrité conservés.
- Contexte natif de 2 048 tokens, borne de génération de 512 tokens, textes complets, minutages, répétitions et protections de Pause conservés. Aucun gain universel, stabilisation du 12B ou classement de modèles n’est déduit de ces changements.

## 0.5.12-runtime — calcul local publié ; historique de préparation

La [préversion 0.5.12-runtime](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/tag/v0.5.12-runtime) est publiée au commit `9f19792656b6a274297a3e23c2d142ddfdb33acc`. Les paragraphes suivants conservent la description de sa préparation ; leurs attentes historiques ne constituent pas les résultats de la 0.5.13.

VersionCode **19**, identité Traduction et certificat durable conservés. [Guide](docs/historique/TRADUCTION_RUNTIME_0512.md) · [Notes et limites](docs/releases/0.5.12-runtime.md). La 0.5.2 reste la dernière stable. Les preuves de cette candidate doivent être établies avant distribution.

- Profil Qwen3.5 instruct avec encadrement explicite de réponse sans raisonnement ; priorité des familles spécialisées et refus des marqueurs réservés conservés.
- Moteur Vulkan facultatif sur ARM64 et choix explicite du GPU dans le comparatif ; OpenCL reste disponible et le CPU doit rester indépendant de l’initialisation des pilotes GPU.
- Réglages de lots, micro-lots, couches GPU et cache compact d’attention locale pour étudier les allocations sans remplacer les poids ni raccourcir le texte source.
- Rapport disponible dès le début du chargement ; dernières étapes et diagnostic conservés lors d’un échec avant la première occurrence ; distinction entre délai dépassé et disparition du processus.
- Motif Android rapproché du processus de calcul lorsque disponible ; cause indéterminée conservée si le système ne permet pas de conclure.
- Poids, quantification, précision F16 du cache, contexte natif de 2 048 tokens, borne d’une génération de 512 tokens, reprise, occurrences et minutages conservés. Aucun classement de qualité ni chargement de TranslateGemma 12B sur le téléphone n’est déduit de ces changements.
- Aucun poids téléchargé automatiquement, nouveau service réseau, OCR de film ou calcul NPU ajouté.

## 0.5.11-models — compatibilité des modèles GGUF publiée

VersionCode **18**, identité Traduction et certificat durable conservés. [Guide](docs/historique/COMPATIBILITE_GGUF_0511.md) · [Notes et limites](docs/releases/0.5.11-models.md). La 0.5.2 reste la dernière stable. La [PR #27](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/27) a réussi **823 tests avant fusion**, dont 112 sur l’APK release sous Android 17. Reconstruction, signature et téléchargement public ont ensuite été vérifiés.

- Ajout du profil **Index-Translate**, distinct de TranslateGemma et Hy-MT ; l’architecture native seule ne détermine pas les consignes de traduction.
- En mode automatique, conservation des familles spécialisées reconnues puis prise en charge du gabarit de conversation intégré des autres GGUF instruct nativement compatibles.
- Profil explicite **Gabarit intégré au GGUF — formats reconnus**, avec reconnaissance d’un format de conversation pris en charge par le moteur natif et rendu d’un message utilisateur ; aucune exécution arbitraire de la logique Jinja.
- Absence, format inconnu ou erreur de gabarit rendus perceptibles ; aucun envoi de texte brut présenté comme un format de conversation équivalent.
- Parcours locaux, stratégies de contexte, reprise, caches, minutages et vocalisation intégrale conservés ; aucun poids téléchargé automatiquement ni calcul NPU ou OCR ajouté.
- La reconnaissance d’un profil ne garantit ni chargement d’un modèle 9B Q6, mémoire disponible, exécution GPU ou qualité de traduction supérieure.

## 0.5.10-quality — qualité et fiabilité de la traduction locale publiées

VersionCode **17**, identité Traduction et certificat durable conservés. [Guide](docs/historique/TRADUCTION_QUALITE_0510.md) · [Notes et limites](docs/releases/0.5.10-quality.md). La 0.5.2 reste la dernière stable. La [PR #26](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/26) a réussi **800 tests avant fusion**, dont 111 sur l’APK release sous Android 17. Reconstruction, signature et téléchargement public ont ensuite été vérifiés.

- Stratégies de contexte explicites : deux échanges récents par défaut, occurrence isolée ou blocs de six occurrences ; comparaison sur GPU des 32 occurrences de référence ou de 18 phrases inédites, avec critères de relecture séparés et sans classement automatique de fidélité.
- Export TXT intégral des rapports du comparatif après fin ou arrêt, utile lorsque la copie dépasse la capacité protégée du presse-papiers ; aucun texte de traduction n’est tronqué.
- Identité de configuration v4 incluant la stratégie et l’exécution demandée ; conservation des anciens résultats sous leur identité d’origine.
- Journal de progression incrémental durable et reprise vérifiée ; préservation des occurrences, minutages et états validés.
- Cache de requêtes locales exactes de 8 Mio par parcours, incluant configuration et historique complet ; réponse revalidée et occurrence conservée, sans mesure GPU fictive.
- Contrôles numériques améliorés pour les formats anglais et français, sans réécriture automatique des traductions ni certification sémantique.
- Réutilisation du buffer de sélection native avec le même greedy ; poids, précision, noyaux et limites du contexte et de génération conservés.
- Suivi accessible plus court, détails techniques consultables et réduction des travaux d’interface évitables.
- Aucun NPU, OCR de film, téléchargement de modèle ni nouveau service réseau ajouté. La fidélité et les performances de production restent à mesurer.

## 0.5.9-local — traduction locale et cache publiés

VersionCode **16**, identité Traduction et certificat durable conservés. [Guide](docs/historique/TRADUCTION_LOCALE_059.md) · [Notes et limites](docs/releases/0.5.9-local.md). La 0.5.2 reste la dernière stable. La [PR #25](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/25) a réussi **741 tests avant fusion**, dont 110 sur l’APK release sous Android 17. Reconstruction, signature et téléchargement public ont ensuite été vérifiés.

- Alignement de la séparation instruction/source TranslateGemma sur le template épinglé ; rendu cohérent du contexte personnel dans les tours historiques.
- Conservation entière des paires source/traduction du contexte récent, sans coupe indépendante à 300 points de code. En cas de manque de place, retrait de paires historiques entières avant subdivision éventuelle de la source courante conservée intégralement.
- Cache natif limité au préfixe strictement identique encore disponible, étendu aux tokens de sortie réellement décodés. Aucun déplacement arbitraire des états du modèle ni reconstruction approximative de sa mémoire.
- Identité de configuration v3 pour les nouvelles tâches ; anciens résultats conservés sous leur identité d’origine.
- Garde renforcée des marqueurs réservés et attente bornée de la libération native sur les workers des tâches locales, sans bloquer l’interface.
- Corpus de référence, occurrences, minutages, poids, quantification, taille du contexte natif et noyaux conservés. La fidélité et les gains de vitesse demandent des mesures réelles avec cette version ; aucun NPU ni OCR de film ajouté.

## 0.5.8-benchmark — comparatif GGUF étendu publié

VersionCode **15**, identité Traduction et certificat durable conservés. [Guide](docs/historique/COMPARATIF_LOCAL_058.md) · [Notes et limites](docs/releases/0.5.8-benchmark.md). La 0.5.2 reste la dernière stable. La [PR #24](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/24) a réussi **724 tests avant fusion**, dont 110 sur l’APK release sous Android 17. Reconstruction, signature et téléchargement public ont ensuite été vérifiés.

- Série intégrée de 32 occurrences synthétiques, 29 textes distincts : dialogues, panneaux, nombres, noms propres, phrases longues et répétitions légitimes avec identifiants et minutages conservés.
- Ordre CPU/GPU sélectionnable ; modèle conservé pendant chaque série, libération confirmée avant le mode suivant et réouverture facultative mesurée sur une occurrence.
- Profilage natif de l’initialisation, de la préparation OpenCL, du chargement du modèle et du contexte. Les opérations internes de lecture, allocation, transfert ou compilation ne sont pas isolées par ces durées globales.
- Statistiques distinguant temps complet, calcul de l’entrée, génération, premier chargement et latences de session ; agrégation des appels réellement observés pour une occurrence.
- Observations du lecteur en lecture seule et rapport copiable, sans texte personnel ni commande automatique de lecture, de pause ou de vocalisation. Les observations ponctuelles ne démontrent pas une fluidité continue ou une narration complète.
- Aucun changement des poids, de la quantification, du contexte de production ou des noyaux de calcul ; aucun NPU ni OCR de film intégré.

## 0.5.7-directcl — accès OpenCL direct publié

VersionCode **14**, identité Traduction et certificat durable conservés. [Guide](docs/historique/OPENCL_DIRECT_057.md) · [Notes et limites](docs/releases/0.5.7-directcl.md). La 0.5.2 reste la dernière stable. La [PR #23](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/23) a réussi **708 tests avant fusion**, dont 110 sur l’APK release sous Android 17. Reconstruction, signature et téléchargement public ont ensuite été vérifiés. Le rapport reçu du téléphone sous Android 17 a confirmé du calcul sur Adreno 840 ; il ne valide pas un film entier.

- Remplacement du chargeur ICD par une liaison directe facultative aux fonctions OpenCL du pilote fourni par le téléphone. L’extension ICD manquante n’est plus exigée pour ce parcours.
- Conservation du CPU indépendant, des replis explicites, des contrôles de libération, des noyaux de calcul épinglés et des preuves d’exécution GPU réellement observées.
- Rapport séparant accès direct au pilote et calcul GPU ; raisons bornées pour les fonctions requises absentes.
- Aucun changement des poids, de la quantification, du contexte ou des minutages. Un accès direct réussi ne garantit ni compatibilité du modèle ni gain de vitesse.

## 0.5.6-opencl — diagnostic GPU précis publié

VersionCode **13**, identité Traduction et certificat durable conservés. [Guide du diagnostic](docs/historique/DIAGNOSTIC_OPENCL_056.md) · [Notes et limites](docs/releases/0.5.6-opencl.md). La 0.5.2 reste la dernière stable. La [PR #22](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/22) a réussi **706 tests avant fusion**, dont 110 sur l’APK release sous Android 17. Reconstruction, signature et téléchargement public ont ensuite été vérifiés ; [preuves](docs/releases/0.5.6-opencl.md).

- Transmission d’une cause technique bornée entre le calcul natif, le service Android et le rapport : étape, raison, statut OpenCL disponible, inventaire mesuré et durée, sans journal brut ni contenu personnel.
- Distinction du pilote directement visible, de l’enregistrement ICD et du backend GPU reconnu. Une réponse d’échec réutilisée est signalée ; un échec rapide ne devient pas une mesure de performance GPU.
- Premier appel explicitement présenté avec son chargement éventuel ; absence de mesure de chargement réussie distinguée d’une absence de tentative.
- Calcul, modèle, quantification, contexte et règles de lecture conservés. Aucun GPU fonctionnel ni gain supplémentaire n’est annoncé avant essai réel.

## 0.5.5-perf — performances GGUF locales publiées

VersionCode **12**, identité Traduction et certificat durable conservés. [Guide des performances](docs/historique/TRADUCTION_GGUF_055.md) · [Notes et limites](docs/releases/0.5.5-perf.md). La 0.5.2 reste la dernière stable. La [PR #21](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/21) a réussi **698 tests avant fusion**. Reconstruction, signature et téléchargement public ont ensuite été vérifiés ; [preuves](docs/releases/0.5.5-perf.md).

- Optimisations CPU ARM64 et réutilisation exacte du préfixe de tokens pour réduire les recalculs, sans supprimer une occurrence de sous-titre ni affaiblir les contrôles de fin et d’annulation.
- Backend GPU facultatif, avec distinction entre choix demandé, backend chargé et travail réellement déporté ; le CPU reste disponible.
- Correctif de reconnaissance du profil du GGUF officiel Hy-MT2-7B et distinction des erreurs de fichier, de profil, de chargement et de calcul.
- Mesures locales comparables du chargement, du traitement de la consigne et de la génération ; les gains, la stabilité et la qualité restent à vérifier sur le téléphone avec le même modèle et le même SRT.
- Aucun nouveau téléchargement de poids, service distant, OCR ou NPU. Reprise, export complet et protections de lecture conservés.

## 0.5.4-local — traduction GGUF locale publiée

VersionCode **11**, identité Traduction conservée, publiée le **28 octobre 2026**. [Guide GGUF](docs/historique/TRADUCTION_GGUF_054.md) · [Notes et preuves](docs/releases/0.5.4-local.md). La [PR #20](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/20) a réussi **662 tests avant fusion** ; reconstruction et publication ont ensuite été vérifiées sans répéter les suites. Le CPU est le seul backend de cette version ; le refus des métadonnées du GGUF officiel Hy-MT2 est une limite identifiée après publication.

- Moteur GGUF local dans le parcours de traduction, sans serveur, compte, clé API, poids inclus ou téléchargement automatique. Import privé explicite, empreinte du contenu et paramètres liés aux résultats conservés.
- Runtime CPU persistant pour la tâche, consignes adaptées à TranslateGemma et Hunyuan dense, contexte récent borné et refus d’une sortie tronquée. Les numéros et minutages des sous-titres restent gérés par le code.
- Préparation d’un fichier SRT sans vidéo, progression et reprise des occurrences validées, conservation de l’original et export d’un nouveau SRT/VTT complet.
- Réutilisation des protections de lecture progressive, de pause, de déplacement et de réponse tardive. Chaque occurrence, répétition réelle, panneau et chevauchement reste conservé.
- Résultat de diagnostic invalidé lorsqu’un nouveau modèle est importé, pour ne pas attribuer un ancien essai au nouveau fichier.
- Modèle miniature terminant généré pour l’APK d’instrumentation seulement ; exécution JNI testée séparément de la qualité linguistique. GPU, NPU, OCR et choix définitif du modèle restent hors de cette étape.
- Publication préparée comme préversion, sans remplacer la stable 0.5.2 et avec le certificat durable existant.

## 0.5.3-diagnostic — préversion publiée

Première étape de préparation des moteurs locaux, versionCode **10**, publiée le **28 octobre 2026**. [Notes et preuves](docs/releases/0.5.3-diagnostic.md) · [Guide du diagnostic](docs/historique/DIAGNOSTIC_LOCAL_053.md). La [PR #19](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/19) a réussi **600 tests avant fusion** ; reconstruction et publication ont ensuite été vérifiées sans répéter les suites.

- Nouveau panneau **Diagnostic local : appareil, vidéo et modèle** : mesures RAM, mémoire du processus, stockage, thermique et codecs déclarés.
- Essai vidéo synthétique ou locale choisie, au plus 8 images sur 10 secondes, sans OCR et sans promesse de compatibilité complète des anciens conteneurs.
- Import privé d’un GGUF après consentement explicite, puis véritable essai CPU de chargement et génération synthétique avec llama.cpp via JNI dans un processus de service distinct. Aucun téléchargement automatique de poids.
- Mesures et essais indépendants, annulation et fermeture dédiées, rapport copiable dans le presse-papiers. Aucune modification de la vocalisation ni nouveau service Internet.
- GPU/NPU non exécutés ; OCR et traduction des sous-titres par TranslateGemma non intégrés à cette étape. Les essais ne remplacent pas une évaluation linguistique ni des mesures sur téléphone.
- Publication comme préversion sans remplacer la stable 0.5.2, avec le certificat durable conservé et le téléchargement de l’APK vérifié. Aucune clé privée n’est distribuée.

## 0.5.2 — Google et traduction pendant la lecture

Cette version ajoute les moteurs Google, le réglage du tampon progressif et la correction du panneau audio. Les preuves de validation sont rattachées aux sources exactes dans [GitHub Actions](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/actions/workflows/android.yml). [Notes de version](docs/releases/0.5.2.md) · [Guide Google](docs/historique/TRADUCTION_GOOGLE_052.md).

- Google en ligne sans clé : adaptateur Kotlin natif d’un accès web non officiel ; délai minimal configurable de 500 à 10 000 ms, défaut 1 000 ms ; trois nouvelles tentatives temporaires au maximum, attente cumulée de 120 s par requête, hors réseau, et respect de `Retry-After`, sans rotation d’IP ni point d’accès de contournement.
- Économie d’appels par cache, reprise et réutilisation en mémoire de textes strictement identiques ; chaque occurrence conserve cependant son identité, son minutage et sa vocalisation. Progression Google conservée par occurrence validée.
- Google local ML Kit 17.0.3 : langues contrôlées, modèles téléchargés sur demande avec Wi-Fi par défaut et option réseau mobile, traitement local des textes et attribution Google. Aucun basculement automatique de fournisseur.
- Traduction progressive : avance de 30 s par défaut, réglable de 10 à 120 s ; pause à la frontière d’une occurrence manquante, reprise uniquement pour une attente causée par la traduction et une intention Lire encore valide. Pause volontaire, déplacement, erreur ou changement de contexte restent prioritaires.
- Audio avancé : correction du propriétaire détaché du bouton DSP dans la rubrique Son ; ouverture depuis le vrai panneau, fermeture en cascade et maintien des règles de narration et de transport.
- Consignes durables : préserver toutes les occurrences textuelles ; regrouper code, tests et documentation ; valider l’APK dans GitHub Actions avant chaque fusion ; reconstruire et publier après fusion sans refaire les suites, avec vérification de provenance et du contenu.
- Documentation courante actualisée, avec limites de Google web/ML Kit et distinction des projets étudiés. Azure, DeepL et LibreTranslate conservés ; Google Cloud, Apps Script et OCR non intégrés.

Les tests précédents restent historiques ; aucun effectif, benchmark, empreinte ou succès d’une version antérieure n’est attribué à cette nouvelle version.

## 0.5.1 — Réglages stables et traduction résiliente

- Réglages : neutralisation du focus de saisie resté sur un champ éloigné lorsque l’utilisateur touche un curseur, une case ou un bouton. Les widgets sont conservés et la saisie explicite reste possible.
- DeepL : HTTP 429/529 distinct de HTTP 456 ; appels espacés d’au moins 500 ms, au plus cinq reprises de refus de débit avec attente croissante, aléa et respect de Retry-After dans une limite de deux minutes d’attente cumulée par lot. Annulation prise en compte pendant l’attente.
- Le quota du compte ou le plafond propre à une clé reste un motif d’arrêt explicite. Aucun renvoi automatique après réponse réseau perdue ou erreur serveur ambiguë. Les lots validés et la reprise demeurent conservés ; un refus explicite ne marque plus à tort le dernier lot comme une réponse perdue.
- Guide des services gratuits : parcours Azure F0 déjà intégré, Google Cloud et ML Kit non intégrés, limites des accès non officiels et des quotas.
- GitHub Actions : un passage de chaque suite avant fusion, véritable instrumentation de l’APK release de test ; construction après fusion sans répétition des tests, avec preuve de sources identiques et comparaison du contenu de l’APK. Signature durable requise avant publication.

**Publiée le 27 octobre 2026.** La [PR #16](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/pull/16) a réussi **524 tests avant fusion**. Le [build après fusion](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/actions/runs/40560530124) a confirmé le même contenu applicatif, sans rejouer les suites. [Télécharger l’APK](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/download/v0.5.1/SousTitresVoix-0.5.1-correctifs.apk) · [Notes 0.5.1](docs/releases/0.5.1.md) · [Résultats et empreintes](TESTING.md).

Ce journal présente les étapes principales vérifiables dans l’historique du dépôt. Les rapports détaillés restent accessibles dans l’[index documentaire](docs/README.md). Les numéros ci-dessous désignent les versions de l’application ; les correspondances avec les publications GitHub figurent dans l’[historique](docs/historique/HISTORIQUE_BRANCHES.md).

## 0.5.0 — Confort intégral, séances et traduction progressive

**Publiée le 26 octobre 2026.** [Télécharger la version](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/tag/v0.5.0) · [Guide complet](docs/historique/CONFORT_INTEGRAL_050.md) · [Notes de version](docs/releases/0.5.0.md) · [Résultats exécutés](TESTING.md). Le commit [`3740356`](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/commit/3740356420fb09eadabe23da207fa554515da101) a réussi le [run Android 40402709269](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/actions/runs/40402709269) : **1 016 exécutions de 508 méthodes distinctes** et lint sans erreur. L’outillage totalise **62 tests Python réussis**, dont 39 dans ce run et 23 autres vérifiés localement.

- Réglages répartis entre huit rubriques et recherche sans accents vers les commandes réelles ; champs numériques précis, pas et présélections partagent la validation.
- Effet immédiat explicite : Fermer conserve les réglages ; Annuler modifications restaure ceux de l’ouverture sans prétendre annuler suppressions, exports ou appels déjà confirmés.
- Profils de préparation avec actualisation immédiate ; valeurs de départ 512 Mio, 256 segments et 120 secondes, bornes relevées à 8 192 Mio, 4 096 segments et 7 200 secondes.
- Profil Lecture intégrale, Confort/Adaptatif et compréhension confortable préservent les phrases ; le mode Continu demande une confirmation distincte permettant les coupures.
- Journal par occurrence avec identifiants hachés, temps, états et compteurs ; aucune phrase dans le journal ordinaire, bilan distinct des répétitions manuelles et relecture d’une interruption en pause.
- Séances par vidéo conservant position, pistes, fichier externe, moteur/voix/mode, paramètres, image, synchronisation et métadonnées de traduction ; réouverture en pause et réparation guidée des accès.
- Repère distinct pour la file vocale réellement inachevée : une reprise après fermeture du processus récupère les répliques expirées à l’écran, sans restaurer les files volontairement abandonnées par déplacement.
- Décalages séparés des sous-titres et de la narration, correction à deux points et interpolation continue ; portions explicites avec début/fin source et décalage signé pour les scènes ajoutées/supprimées, aperçu transactionnel et conservation des identités et des répliques traversant une limite.
- Conservation vocale durable par œuvre, estimation d’espace, fichiers validés, préparation reprenable et suppression séparée des voix/textes/index ; disponibilité hors ligne conditionnée à une source complète.
- Segmentation tenant compte de la langue et réutilisation des durées audio déjà mesurées pour améliorer l’anticipation.
- Reprise durable des lots de traduction validés, marqueur d’appel au résultat incertain et plafond local de nouveaux caractères.
- Traduction progressive facultative avec tampon initial d’une minute et arrêt avant une occurrence indisponible ; aucune reprise automatique et aucune substitution par l’original.
- Options DeepL pour contexte, glossaire distant/révision, modèle et registre ; interrogation réelle du quota et comparaison d’échantillon explicitement confirmée.
- Proposition locale de langue à confirmer, alertes linguistiques heuristiques, correction d’une occurrence, affichage original/français/bilingue/masqué et exports SRT/VTT réimportables.
- Reconstruction du plein écran sérialisée lors de changements de configuration imbriqués, avec conservation du lecteur, de sa surface et de la pause ; dialogue de reprise fermé avec son activité.
- Identité Android conservée depuis la 0.4.0 ; même certificat durable vérifié pour la mise à jour. Aucun OCR, runtime local de traduction, nouveau moteur vocal intégré ou service de lecture durable en arrière-plan n’est annoncé.

Le [run de publication 40407440389](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/actions/runs/40407440389) a réussi. L’APK public a été téléchargé à nouveau : **5 242 608 octets**, SHA-256 `dcaf9f07cdc85f5dfa007ceeef40a3e71cdba25b40c66381a3cf39998207ed7c`, avec le certificat durable de la 0.4.0 et le contenu de l’artefact CI vérifié hors signature.

La 0.5.0 conserve les fonctions des étapes précédentes. Les preuves de la 0.4.0 ci-dessous restent historiques et ne valident pas ces nouvelles sources. Le détail des limites figure dans le guide et les résultats réellement exécutés dans TESTING.md.

## 0.4.0 — Traduction avant lecture et consolidation des étapes 1 à 6

**Publiée le 24 octobre 2026.** [Télécharger la version](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/tag/v0.4.0) · [Sources exactes `32864ba`](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/tree/32864ba732d834e71d87b887ae63f0d7bc09eb8c) · [Notes de version](docs/releases/0.4.0.md).

- Nouvelle édition `fr.soustitresvoix.player.translation`, installable à côté de la stable 0.3.2. La clé de signature de cette dernière n’étant plus accessible, la 0.4.0 utilise une signature distincte sauvegardée hors du dépôt. Les réglages et fichiers importés privés sont propres à chaque édition ; aucune désinstallation de la 0.3.2 n’est nécessaire.
- Traduction complète de la piste textuelle choisie vers le français avant lecture : Azure Translator, DeepL avec choix explicite du point d’accès, et serveur LibreTranslate HTTPS. La narration reçoit uniquement la traduction validée ; l’affichage vidéo conserve la piste originale.
- Indexation sans réseau, langue source explicite, descriptions et liens propres à chaque moteur, estimation du volume puis confirmation avant tout envoi. Aucun compte ou abonnement créé automatiquement.
- Identités, minutages, panneaux, occurrences simultanées et répétitions légitimes conservés. Lots bornés, réponses contrôlées et activation atomique ; une occurrence absente ou divergente provoque un refus perceptible sans substitution par le texte original.
- Cache privé atomique de 32 Mio, lié au contenu, aux langues et au moteur/serveur. Réutilisation sans API, sans clé et hors ligne lorsqu’une piste complète correspondant aux paramètres est encore disponible.
- Mémorisation facultative des clés par Android Keystore/AES-GCM ; séparation des clés et caches LibreTranslate selon le serveur, absence de relance automatique, HTTPS sans redirection et erreurs expurgées.
- Annulations et changements de vidéo/piste protégés par génération et tâche. Correction de la réplique déjà visible lors de l’activation : remise en file explicite pendant la pause, sans reprise automatique.
- Correction de la perte de la réplique courante après le seul changement de piste audio ; une ancienne réplique n’est pas réutilisée après un changement de piste textuelle. Les callbacks normaux pendant l’attente d’une traduction ne produisent plus une fausse erreur de correspondance.
- Guide détaillé des comptes, moteurs et candidats locaux, installation et limites depuis Android. Aucun runtime de traduction local ni OCR intégré dans cette version.
- Consolidation de la modularisation, des diagnostics, des commandes et interfaces image/audio des étapes 1 à 6 ; le DSP du film conserve son activation facultative et ses limites PCM16 mono/stéréo.
- Correction du mécanisme de publication GitHub : négociation JSON pour le téléchargement d’un artefact Actions, téléchargement binaire pour les assets et CDN, et jeton limité à l’API GitHub. Vérification du commit source, de la paire d’APK testée, du contenu hors signatures, de l’identité, du certificat et des fichiers téléchargés avant publication.
- Fusion des travaux précédents en conservant leur historique, archivage par tags des 14 branches de travail intégrées puis retrait de ces branches. Les six branches de sauvegarde restent disponibles ; les repères figurent dans l’[historique des branches](docs/historique/HISTORIQUE_BRANCHES.md).

Les sept étapes sont comprises dans le même APK :

| Étape | Fonction consolidée |
| --- | --- |
| 1 — Modularisation | Composition et adaptateurs explicites pour lecture, narration, image, audio et indexation ; maintien des règles de pause, reprise et conservation des occurrences. |
| 2 — Capacités et observations | Diagnostic distinguant demandes, configuration et observations attribuables ; invalidation des faits après changement de média. |
| 3 — Commandes d’image | Validation atomique, protections HDR, tickets de génération, comparaison et soumissions d’effets distinctes des mesures de pixels. |
| 4 — Interface d’image | Pas fins et saisie précise, explications des réglages, cadrage protégé, marges, zoom et luminosité de l’écran. |
| 5 — Son du film | Volumes, fondus, atténuation spectrale facultative et commandes qui conservent le transport et la narration. |
| 6 — Audio expert | Préampli, cinq bandes d’égaliseur fréquence/gain/Q, balance, mono et limiteur de crêtes lié ; traitement désactivé par défaut et limité au PCM16 mono/stéréo reçu. |
| 7 — Traduction | Préparation complète vers le français avant vocalisation, trois fournisseurs et quatre choix de point d’accès, cache privé et clés facultativement chiffrées. |

La validation de `main` a réussi dans le [run 40053284969](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/actions/runs/40053284969) : **612 exécutions JVM/Android de 306 méthodes distinctes**, sans échec, erreur ni méthode ignorée. Les outils totalisent **39 tests Python** réussis ; lint signale **zéro erreur et 51 avertissements dans chaque variante**. Le [run 40054994161](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/actions/runs/40054994161) atteste la publication réussie. L’APK mesure 5 066 480 octets ; son SHA-256 est `30d1126392a9fd995867f599b12436b1e2d9e8e1d41bc60d20dca76c9b88f298`.

Les résultats, les erreurs intermédiaires et leurs corrections figurent dans [TESTING.md](TESTING.md). Les API personnelles ou payantes, les voix commerciales, la fidélité linguistique, TalkBack et les performances sur téléphone restent à essayer séparément. Aucun essai contrôlé n’établit une absence absolue de défauts. [Guide de traduction](docs/GUIDE_MOTEURS_TRADUCTION.md) · [Contrat d’intégration](docs/historique/TRADUCTION_ETAPE_7.md).

### Maintenance du dépôt après publication

- Page d’accueil et index documentaire actualisés pour la 0.4.0 ; instructions sur téléphone, exemple SRT anglais, historique des archives et repères des six étapes précédentes organisés après la publication.
- Correction de la reconnaissance d’une fusion documentaire avec l’API GitHub 2026 : vérification indépendante de la PR fermée et du commit Git à deux parents, en conservant les contrôles de tête, de validation Android et d’archive. Le champ `merge_commit_sha`, retiré par GitHub, n’est plus utilisé par ce rangement.
- Trois régressions ajoutées aux sept tests de rangement existants ; l’outillage courant totalise 42 tests Python. Les résultats de la référence APK restent ceux de ses sources publiées (39 tests d’outils), avec leurs preuves dans [TESTING.md](TESTING.md).

Ces changements de documentation et d’outillage ne remplacent pas l’APK publié et ne déplacent pas son tag. Les contrôles CI de chaque changement restent attachés à son propre commit.

## Historique des étapes 1 à 6 — incluses dans la 0.4.0

Les sections suivantes détaillent leur développement antérieur à la publication. Les noms `work/…` sont des noms historiques de branches désormais archivées ; les sauvegardes `backup/…` restent des points de retour. Les étapes ne nécessitent pas l’installation d’APK séparés.

### Étape 6 — Saisie et traitements audio avancés

- Point de retour de l’étape 5 conservé au commit `647de93e99ef778cfa3199f3c225e1fc0b759baf`, sur `backup/etape-5-validee-20261023-647de93` ; travail séparé sur `work/etape-6-audio-expert-20261023`.
- Saisie des pourcentages décimaux et des millisecondes entières : point ou virgule, validation décimale avant conversion, bornes explicites, annulation sans mutation et conservation du texte refusé. Maintien des pas et des retours aux défauts historiques.
- Nouveau processeur du film après le filtre spectral historique : préampli, cinq bandes paramétriques avec fréquence/gain/Q, balance, mélange mono et limiteur lié entre les canaux. Traitement général désactivé par défaut, paramètres persistants et retours aux défauts ciblés.
- Traitement limité au PCM16 mono/stéréo réellement reçu. Les bandes au-delà du domaine du format sont signalées sans déplacement automatique de leur fréquence ; le multicanal, le flottant, le passthrough et l’offload ne sont pas annoncés comme traités.
- Transitions de chaîne sur 20 ms avec deux jeux de filtres stables ; conservation des états lors d’un changement du seul limiteur ou d’un paramètre latent. Plafond numérique de limiteur effectif dès consommation, relâchement exponentiel et retour progressif au bypass exact.
- Paramètres regroupés dans une configuration immuable et validée. Persistance versionnée indépendante des préférences vocales ; configuration enregistrée invalide ramenée aux défauts avec DSP désactivé.
- Observations séparant soumission, consommation, cible, transition, format du dernier flux, bandes inapplicables, compteurs et crête PCM quantifiée. Ces observations ne sont pas présentées comme attribuées automatiquement à la nouvelle vidéo ni comme une mesure acoustique.
- Propriété explicite des sous-dialogues, ticket d’ouverture conservé, refus visibles et fermeture des enfants avec leur panneau propriétaire. Les réglages compagnons sont relus avant une modification individuelle.
- Inclusion de tous les paramètres DSP canoniques dans l’empreinte des réglages du banc d’essai ; distinction des configurations et restauration de l’identité avec les mêmes préférences.
- Tests de parsing, politique, réponse fréquentielle, canaux, limiteur, transitions, format et intégration, à exécuter avec les régressions de narration existantes. Les résultats et corrections doivent être attachés aux sources réellement testées dans la demande de fusion et `TESTING.md`.

Le guide [Saisie et traitements audio avancés — étape 6](docs/historique/AUDIO_EXPERT_ETAPE_6.md)
décrit tous les paramètres, les règles d’application et les limites. Aucun
algorithme de vocalisation n’est remplacé. Cette étape n’avait pas de publication
APK séparée ; elle est maintenant intégrée à la 0.4.0. La dynamique contrôlée,
les profils/comparaisons et les formats multicanaux restent des propositions à décider et à valider séparément.

### Étape 5 — Commandes du son du film

- Point de retour de l’étape 4 conservé au commit `8feafda50a272cbca9972cf1c948dce5afd269e7`, sur `backup/etape-4-validee-20261023-8feafda` ; travail séparé sur `work/etape-5-commandes-audio-20261023`.
- Contrat audio indépendant d’Android pour les deux niveaux, les trois durées et l’activation du filtre spectral existant ; validation de la durée de vie, des valeurs finies et bornées et de la capacité spectrale.
- Écriture groupée des préférences après acceptation, refus sans effet partiel et retour immédiat pour les demandes identiques. Les niveaux modifiés remplacent le fondu courant ; les durées modifiées concernent les transitions suivantes.
- Raccordement de Volumes rapides, des réglages avancés, des deux curseurs généraux et du geste de volume. Descriptions détaillées, pas existants, remises aux valeurs par défaut par paramètre et état du son en lecture seule.
- Protection des demandes issues d’une ancienne ouverture, y compris à URI identique, et conservation des préférences audio entre les médias. Les volumes enregistrés non finis reviennent à une valeur par défaut finie à la lecture.
- Maintien du processeur PCM, des règles de narration, de synthèse, d’extraction et de rendu ; aucun nouveau moteur, dépendance ou changement de version.
- Contrôles de validation, fondus non nuls, files vocales, répétitions légitimes, interruptions, paramètres et cycle de vie. Les résultats sont attachés aux sources réellement exécutées dans la demande de fusion et dans `TESTING.md`.
- La revue a retiré le nouveau rafraîchissement général du chemin des commandes audio : dans l’activité, il pouvait aussi déclencher une préparation vocale. Les contrôles audio actualisent leur propre présentation. Un refus des curseurs généraux est affiché dans leur dialogue, sans passer par le message global qui pouvait quitter le plein écran.

Le guide [Commandes du son du film — étape 5](docs/historique/COMMANDES_AUDIO_ETAPE_5.md)
décrit chaque paramètre et ses limites. Cette étape est maintenant intégrée à
`main` et à la 0.4.0 ; la saisie audio précise proposée ensuite est apportée par
l’étape 6, avec validation des pourcentages et des millisecondes.

### Étape 4 — Interface d’image

- Point de retour de l’étape 3 conservé au commit `c96b687f91b2c9f7fadfc44383c8d346047cd30e`, sur `backup/etape-3-validee-20261023-c96b687` ; travail séparé sur `work/etape-4-interface-image-20261023`.
- Réglages fins du contraste et de la luminosité de l’image par pas de 0,01, saisie décimale avec point ou virgule, remise à zéro individuelle ou conjointe ; maintien des raccourcis existants.
- Vérification décimale des bornes avant conversion numérique, refus visibles sans écrêtage, conservation de la saisie en cas d’erreur et maintien du ticket d’ouverture dans les sous-dialogues.
- Affichage distinct des valeurs demandées, du dernier plan transmis, de la disponibilité et des protections ; actualisation en lecture seule par le parcours d’interface existant.
- Descriptions détaillées de chaque paramètre d’image, de cadrage, de marges, de redimensionnement, de zoom, de déplacement et de luminosité de l’écran, avec unités, bornes, procédure et limites.
- Conservation des algorithmes de vocalisation, du mixage, du rendu et du regroupement existant des effets ; aucune bibliothèque supplémentaire ni changement de version.
- Sept scénarios JVM et un scénario Android ajoutés aux fichiers de tests d’image existants, avec conservation des tests précédents ; effectifs exigés 44, 53 et 71.
- Premier passage Android documenté avec deux échecs répétés : défilement avant le second clic de comparaison et synchronisation avec le retour à l’état prêt après envoi des effets. Les contrôles de voix, de transport, d’audio et d’état final restent exigés.

Le périmètre, les explications et les contrôles figurent dans
[Interface d’image — étape 4](docs/historique/INTERFACE_IMAGE_ETAPE_4.md). Les résultats
restent rattachés au commit et à l’exécution réellement testés. Cette étape est
maintenant intégrée à `main` et à la 0.4.0. Les commandes audio ont ensuite été
réalisées aux étapes 5 et 6 ; l’évaluation d’autres moteurs de lecture reste distincte.

### Étape 3 — Commandes d’image

- Point de retour de l’étape 2 conservé au commit `0319dcb9b0cfd71be4231849306f0b248e1dbe02`, sur `backup/etape-2-validee-20261022-0319dcb` ; travail sur `work/etape-3-commandes-image-20261023`.
- Contrat indépendant d’Android pour régler atomiquement contraste et luminosité de l’image, puis activer ou désactiver explicitement la comparaison avec l’original.
- Validation des valeurs finies et des bornes existantes, de la génération du média, de la fermeture, de la disponibilité et de la protection HDR ; refus explicites sans modification partielle.
- Idempotence des demandes identiques et distinction entre réglages acceptés, plan effectivement soumis et pixels non mesurés ; invalidation des tickets et des faits de soumission au remplacement du média.
- Raccordement des contrôles d’image existants, avec conservation du regroupement des effets, du bypass, du cadrage `Presentation` et des algorithmes de voix et d’audio.
- Attribution des événements de format au média courant avant de mettre à jour la protection d’image ; maintien du rejet des callbacks anciens ou non attribuables.
- Quatre nouveaux tests du noyau, cinq tests JVM de l’application et un scénario Android à exécuter avec toutes les régressions précédentes : effectifs exigés 44, 46 et 70.

Les critères et limites figurent dans [Commandes d’image — étape 3](docs/historique/COMMANDES_IMAGE_ETAPE_3.md).
Les résultats restent rattachés au commit testé et à sa demande de fusion.
Cette étape n’avait pas de publication APK séparée ; elle est maintenant intégrée
à `main` et à la 0.4.0. L’interface d’image a ensuite été réalisée à l’étape 4.

### Étape 2 — Capacités et observations

- Point de retour de l’étape 1 conservé au commit `a093e791b1413aefef6add027225b88c20657c6c` ; nouvelle branche de travail séparée.
- Modèle de diagnostic sans dépendance Android ou Media3, avec disponibilité, provenance et faits demandés/configurés/observés distincts.
- Raccordement au diagnostic existant et au panneau des codecs, sans commande de lecture, de traitement ou de synthèse déclenchée par la consultation.
- Identité propre à chaque ouverture, même pour une URI identique ; invalidation des observations lors du remplacement et de la fermeture, avec rejet des événements anciens ou non attribuables.
- Déclarations du matériel, métadonnées du média, configuration graphique et compteurs audio explicitement limités à ce qu’ils établissent.
- Quatre nouveaux tests du noyau, trois tests JVM de l’application et un scénario Android de consultation/copie ; maintien des tests antérieurs et des algorithmes de vocalisation.

Cette étape est maintenant intégrée à `main` et à la 0.4.0, sans APK séparé.
Les contrôles et les limites sont décrits dans [Capacités et observations — étape 2](docs/historique/CAPACITES_ETAPE_2.md).

### Étape 1 — Modularisation

- Point de retour conservé au commit `32e988654fc44faa80e1fb69c98cf9ca29e9f5b0`, sur une branche de sauvegarde ; travail séparé avant la livraison demandée ultérieurement.
- Composition explicite des composants de lecture, audio du film, rendu vidéo, extraction/indexation et sortie vocale.
- Assemblage ExoPlayer déplacé dans un adaptateur Media3 ; interface `Player` commune aux vues et accès vidéo spécifiques isolés.
- Adaptateurs autour de `NarrationMachine` et `AndroidSpeech`, sans réécriture de leurs règles, callbacks, cache ou planification.
- Chemins d’extraction en lecture et d’indexation complète reliés au même contrat, en conservant les identités et horaires des occurrences.
- Contrôles de composition et de conservation des transitions, avec maintien des régressions SSA et des tests Android existants.

Cette étape est maintenant intégrée à `main` et à la 0.4.0, sans APK séparé.
Voir le [périmètre et les critères de contrôle](docs/historique/MODULARISATION_ETAPE_1.md).

## Organisation du dépôt — 22 octobre 2026

- Consolidation du travail terminé dans `main`, à partir des sources de la version 0.3.2.
- Conservation de l’historique des branches, avec explication des variantes remplacées et des workflows d’import devenus inutiles.
- Réécriture de la page d’accueil : présentation, mention de réalisation intégrale par IA, téléchargement, démarrage, modes vocaux, cadrage, limites et navigation.
- Index documentaire, règles de contribution, modèles de signalement et consigne durable de fusion du travail terminé dans `main`.
- Regroupement des vérifications dans un workflow Android courant, déclenché sur les demandes de fusion vers `main` et sur `main`.
- Fermeture explicite des dialogues dans le test Android de confidentialité du diagnostic, après une erreur de sélection de fenêtre pendant son nettoyage ; toutes les assertions sont conservées et une erreur de nettoyage ne masque plus l’échec initial.
- Normalisation des titres, tags, descriptions et statuts des quatre publications existantes, avec vérification des APK et des commits sources.

Cette consolidation n’ajoute pas de nouvelle version de l’application : le numéro reste **0.3.2**. Les changements d’organisation ne constituent pas une nouvelle mesure de performance ou de confort sur téléphone.

## 0.3.2 — Correctifs de fiabilité

Sources de référence : [`311d990`](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/commit/311d99052d287bb2227e85255740de201234e770). [Publication 0.3.2](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/tag/v0.3.2).

- Correction des répétitions artificielles de panneaux ASS/SSA, avec conservation des occurrences distinctes et des véritables répétitions.
- Régressions couvrant le moteur vocal choisi devenu indisponible, la remise à zéro des marges, les arrondis des volumes, la validation du cache WAV, la pause et la reprise.
- Renforcement des diagnostics et des scénarios de non-perte des sous-titres.
- Identité d’installation `fr.soustitresvoix.player.stable`, versionCode 5 et signature configurable hors du dépôt.
- Validation de la variante release : tests JVM, lint, manifeste, signatures, alignement et deux passages complets des tests instrumentés.

L’[exécution de référence du commit 311d990](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/actions/runs/39532451903) est conservée dans GitHub Actions. Elle concerne ce commit et cet environnement ; les essais de voix réelles, d’accessibilité complète et de performances sur le téléphone restent distincts.

## 0.3.1 — Cadrage et préparation approfondis

Sources de référence : [`b0f32d3`](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/commit/b0f32d39fd94cbfef1b018322d5132235dfbb590). [Préversion Cinéma 0.3.1](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/tag/v0.3.1-cinema-test).

- Étirement intégral protégé et modes de cadrage explicites.
- Fiabilisation de la préparation, des changements d’effets et de l’anticipation vocale.
- Diagnostic du cadrage, mesures de lecture et scénarios instrumentés supplémentaires.
- Catalogue documentaire des moteurs vocaux et distinction des fonctions disponibles et non intégrées.

Voir le [compte rendu 0.3.1](docs/historique/REVISION_031.md) et la [couverture détaillée des demandes](docs/historique/COUVERTURE_DEMANDES_031.md).

## 0.3 — Adaptation et diagnostics

Sources de référence : [`0f9b275`](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/commit/0f9b2759cff849ffb76c829510788c12965dde32). Voir le [compte rendu 0.3](docs/historique/REVISION_03.md).

- Adaptation de la vitesse même sans cache vocal.
- Indexation explicite et préparation de la vidéo, annulables.
- Analyse prudente des marges encodées avec aperçu et confirmation.
- Diagnostics et vérifications de cycle de vie complémentaires.

Cette étape est conservée dans l’historique des sources ; aucune publication APK distincte 0.3 n’est ajoutée par la réorganisation.

## 0.2 — Édition Cinéma

Sources de référence : [`32ac63d`](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/commit/32ac63d7ac226a29f09bc728ad982721f120b333). [Préversion Cinéma 0.2.0](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/tag/v0.2.0-cinema-test).

- Plein écran immersif et commandes de lecture cinéma.
- Choix explicite du moteur TTS, anticipation vocale et cache.
- Mode Adaptatif, réglages de mixage et tests Android étendus.

## 0.1.0 — Première édition

Sources de référence : [`8028f5d`](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/commit/8028f5dd7619826c41cb3bfb1b1c3e1648eb2761). [Préversion 0.1.0](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/tag/v0.1.0-test).

- Lecture locale et vocalisation de sous-titres textuels avec les modes Confort et Continu.
- Démonstration synthétique, noyau testable et premières régressions Android.
- Première chaîne de compilation et APK de test.
