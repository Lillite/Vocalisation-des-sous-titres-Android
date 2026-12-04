# Guide d’utilisation — version 1.2.0

[Accueil du projet](../README.md) · [Questions fréquentes](faq.md) · [Présentation](presentation.md) · [Toute la documentation](README.md)

Ce guide explique comment utiliser Sous-titres en voix, étape par étape. Chaque partie peut se lire seule. Les noms des boutons et des réglages sont écrits en **gras**, tels qu’ils apparaissent dans l’application.

## Sommaire

1. [Installer ou mettre à jour](#installer-ou-mettre-à-jour)
2. [Se repérer dans l’application](#se-repérer-dans-lapplication)
3. [Choisir la voix](#choisir-la-voix)
4. [Regarder une vidéo](#regarder-une-vidéo)
5. [Choisir comment la voix suit la vidéo](#choisir-comment-la-voix-suit-la-vidéo)
6. [Vérifier que tout a été lu : le bilan](#vérifier-que-tout-a-été-lu--le-bilan)
7. [Traduire les sous-titres](#traduire-les-sous-titres)
8. [Sous-titres en images et panneaux](#sous-titres-en-images-et-panneaux)
9. [Décaler les sous-titres](#décaler-les-sous-titres)
10. [Reprendre plus tard](#reprendre-plus-tard)
11. [Préparer à l’avance et écouter hors ligne](#préparer-à-lavance-et-écouter-hors-ligne)
12. [Trouver et modifier un réglage](#trouver-et-modifier-un-réglage)
13. [Image et son](#image-et-son)
14. [En cas de problème](#en-cas-de-problème)

## Installer ou mettre à jour

L’application fonctionne sur Android 8 ou plus récent. Elle est publiée sur la [page des versions](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/latest).

1. Sur le téléphone, ouvrez la page des versions et téléchargez le fichier **SousTitresVoix-1.2.0.apk**, dans la liste « Assets ».
2. Ouvrez le fichier. Si Android affiche « Pour votre sécurité, votre téléphone n’est pas autorisé à installer des applications inconnues », touchez **Paramètres**, activez l’autorisation pour l’application qui ouvre le fichier, puis revenez en arrière.
3. Touchez **Installer**, puis **Ouvrir**.

**Pour mettre à jour**, installez la nouvelle version par-dessus l’ancienne. Ne désinstallez pas l’application : vous perdriez vos réglages, vos séances et vos préparations. Toutes les versions publiées depuis la 0.4.0 portent la même signature et se mettent à jour entre elles. L’ancienne version 0.3.2 est une application distincte, avec ses propres données.

**Vérifier le fichier (facultatif).** Le fichier **SHA256SUMS**, publié à côté de l’APK, contient son empreinte. Une personne qui maîtrise ces outils peut comparer cette empreinte avec celle du fichier téléchargé et contrôler sa signature avec `apksigner`. Le texte de chaque version sur GitHub indique l’empreinte du certificat attendu.

## Se repérer dans l’application

L’écran principal comporte quatre onglets, en bas :

- **Accueil** : la vidéo, les boutons **Lire** et **Pause**, l’avance et le retour, le plein écran, l’ouverture d’une vidéo, la démonstration intégrée, le choix des pistes audio et de sous-titres, l’ajout d’un fichier de sous-titres, la répétition de la dernière phrase et la reprise de la voix.
- **Explorer** : vos fichiers sur le téléphone et la carte SD, le sélecteur de fichiers Android, les serveurs et les liens internet.
- **Traduction** : traduire la piste de sous-titres en français, ou traduire un fichier SRT sans vidéo.
- **Paramètres** : tous les réglages, rangés en huit rubriques, avec une recherche.

Changer d’onglet ne met pas la vidéo en pause et ne la relance pas. En grande police ou sur un petit écran, faites défiler le contenu de chaque page.

## Choisir la voix

1. Ouvrez **Paramètres**, puis **Voix**.
2. Choisissez le moteur vocal, puis une voix française installée sur le téléphone.
3. Touchez l’essai vocal pour l’écouter. Réglez la vitesse si besoin.

Cette voix est celle qui lit les sous-titres. Elle ne change pas la voix de TalkBack. Pour installer d’autres voix, consultez le [catalogue des moteurs vocaux](VOIX_CATALOGUE_2026.md) ; les offres et les voix disponibles évoluent, vérifiez-les auprès de chaque éditeur.

## Regarder une vidéo

1. Pour une première écoute, dans **Accueil**, lancez **Essai intégré : sous-titres et mire de cadrage**. Cette démonstration permet de tout vérifier sans vos propres vidéos.
2. Ouvrez une vidéo avec le sélecteur Android ou depuis **Explorer**.
3. Choisissez la piste de sous-titres et vérifiez sa langue. Si la vidéo n’en a pas, ajoutez un fichier **SRT**, **VTT** ou **ASS/SSA**.
4. Touchez **Lire**.

Avant de commencer, l’application lit tous les sous-titres de la piste pour savoir combien de répliques elle doit prononcer. Sur un long film, cette préparation peut prendre quelques instants.

Les fichiers de sous-titres mal formés sont réparés sans perdre de texte : ligne vide au milieu d’une réplique, séparation oubliée entre deux répliques, mot entre chevrons comme « <Jean> », minutage écrit avec un point. Si un passage reste vraiment illisible, l’application l’annonce par un message au lieu de l’ignorer.

**Pause est toujours prioritaire.** Après une pause, la vidéo ne repart que si vous touchez **Lire**. Avancer ou reculer dans la vidéo, changer de piste ou de vidéo arrête la phrase en cours.

Pour réentendre la dernière phrase, utilisez **Répéter** dans l’onglet Accueil.

## Choisir comment la voix suit la vidéo

Ces choix se trouvent dans **Paramètres**, rubrique **Synchronisation**.

**Lecture intégrale** est activée par défaut. Elle garantit que chaque sous-titre est lu : dialogues, panneaux, chansons, indications entre crochets, répliques simultanées et répétitions. Les exclusions décrites plus bas sont alors désactivées.

Les modes de lecture :

- **Confort** : la vidéo attend que la voix ait fini sa phrase. C’est le mode le plus simple.
- **Adaptatif** : la voix accélère jusqu’à une limite que vous choisissez, puis la vidéo attend si c’est encore nécessaire.
- **Continu** : la vidéo ne s’arrête jamais, quitte à couper une phrase. Ce mode désactive la lecture intégrale et demande une confirmation.

Des préréglages prêts à l’emploi, tous en mode Adaptatif avec Lecture intégrale :

- **Préréglage : compréhension confortable** : vitesse normale, accélération jusqu’à 140 %, courte pause de 350 millisecondes après chaque phrase.
- **Préréglage : compréhension équilibrée** : accélération jusqu’à 180 %, sans pause ajoutée.
- **Préréglage : pauses rares** : accélération jusqu’à 220 %, sans pause ajoutée ; la vidéo peut encore attendre.

**Exclure certains textes.** Si vous ne voulez pas entendre les indications entre crochets, comme « [musique] », les noms de personnages, les chansons ou les notes, décochez d’abord **Lecture intégrale**, puis cochez les exclusions dans **Sous-titres**. Attention : sans Lecture intégrale, l’application ne vérifie plus que toutes les répliques ont été lues et ne rattrape plus automatiquement une réplique manquée.

Quand vous rouvrez une vidéo, les réglages enregistrés avec elle sont restaurés. Si cela change la Lecture intégrale, les exclusions ou le mode, un message vous le signale, car ces réglages restent ensuite actifs pour les vidéos suivantes.

## Vérifier que tout a été lu : le bilan

À la fin de la vidéo, un message indique si toutes les répliques ont été lues, ou combien restent à écouter.

Le **Bilan de vocalisation : occurrences, erreurs et intégrité**, dans **Paramètres → Diagnostic**, donne le détail : nombre de répliques attendues, répliques terminées, répliques interrompues, exclues ou passées lors d’une avance rapide. Le bouton **Répliques restantes** permet d’écouter une réplique précise, celles qui ont été dépassées, ou toutes celles qui restent. Pendant cette écoute, la vidéo reste en pause.

Une réplique exclue volontairement par vos réglages est comptée à part, comme « exclue ». Elle n’empêche pas de confirmer que tout le reste a été lu.

## Traduire les sous-titres

Dans l’onglet **Traduction**, choisissez :

- ce que vous traduisez : la piste de la vidéo ouverte, ou un fichier SRT seul ;
- le moteur : un modèle sur le téléphone, Google ML Kit sur le téléphone, ou un service en ligne (Google, Azure, DeepL, LibreTranslate) ;
- la langue d’origine.

Rien n’est envoyé ni calculé avant votre confirmation. Deux façons de traduire :

- **Traduction complète**, le choix par défaut : toute la piste est traduite avant la lecture.
- **Traduction progressive : regarder pendant la traduction** : la lecture commence après environ 30 secondes de texte traduit (réglable de 10 à 120 secondes). Si la traduction prend du retard, la vidéo attend ; elle ne saute jamais une réplique et ne lit jamais le texte d’origine à la place.

Une traduction interrompue reprend là où elle s’était arrêtée. Vous pouvez exporter le résultat en fichier SRT ou VTT ; le fichier d’origine n’est jamais modifié. L’affichage peut montrer l’original, le français, les deux, ou rien.

Les services en ligne peuvent imposer des quotas, des refus temporaires ou une facturation, même après une annulation. Consultez le [guide des moteurs de traduction](GUIDE_MOTEURS_TRADUCTION.md) et [les limites des services gratuits](TRADUCTION_GRATUITE_ET_LIMITES.md). Pour traduire sur le téléphone avec un modèle, lisez le [guide des modèles](modeles-traduction.md).

## Sous-titres en images et panneaux

Certains sous-titres, notamment sur les Blu-ray (formats PGS et VobSub), sont des images et non du texte. Pour les faire lire :

1. Dans le choix de piste de sous-titres, ouvrez **Panneaux et OCR**.
2. Touchez **Importer un modèle OCR local** et choisissez un fichier `.traineddata` de la bonne langue.
3. Préparez la piste en images. L’application propose un texte pour chaque image.
4. Relisez et corrigez chaque texte, puis validez.

La reconnaissance se fait sur le téléphone. Elle peut manquer une ligne en italique, peu contrastée ou un second texte du même écran : comparez avec la vidéo quand c’est possible. Chaque texte d’un même écran (par exemple un panneau en haut et un dialogue en bas) est proposé séparément.

Pour des panneaux fournis dans une seconde piste de sous-titres, touchez **Ajouter une piste de panneaux** : les deux pistes sont lues ensemble.

## Décaler les sous-titres

Si les sous-titres arrivent trop tôt ou trop tard, ouvrez **Paramètres → Synchronisation → Décalage, dérive et calibration des sous-titres**.

- **Décalage global** : une valeur positive retarde les sous-titres.
- **Décalage de narration** : décale seulement la voix, de −60 000 à +60 000 millisecondes.
- **Deux repères** : corrige un décalage qui grandit au fil du film.
- **Portions** : corrige une scène ajoutée ou supprimée, sans perdre de texte.

Utilisez **Prévisualiser**, puis **Conserver**, ou **Annuler** pour revenir en arrière. Les répliques encore à lire au moment du changement sont conservées et lues avant les suivantes.

## Reprendre plus tard

Quand vous rouvrez une vidéo, l’application retrouve votre position, vos pistes, votre voix, vos réglages et votre synchronisation. Elle commence toujours en pause. Choisissez **Reprendre**, ou **Relire la dernière réplique avant de reprendre**.

Si le fichier a été déplacé ou si la carte SD a été retirée, un parcours de réparation vous aide à retrouver la même vidéo. Si l’application ne peut pas être sûre qu’il s’agit du même montage, elle vous demande de le confirmer.

## Préparer à l’avance et écouter hors ligne

L’application prépare la voix des répliques à venir pour éviter les attentes. Le profil de préparation se règle dans **Paramètres → Stockage** :

- **Économie** : 64 Mo, 15 secondes d’avance.
- **Équilibré** (par défaut) : 512 Mo, 2 minutes d’avance.
- **Intensif** : 2 Go, 5 minutes d’avance.
- **Cache ample** : 8 Go, 15 minutes d’avance.

**Conserver pour une écoute hors ligne** prépare toute la voix d’un film à l’avance. L’application estime d’abord l’espace nécessaire, puis vous demande confirmation. Le film est « prêt hors ligne » seulement quand toutes les répliques, et leur traduction si vous en utilisez une, ont été préparées et vérifiées. La vidéo elle-même doit rester accessible : pour une vidéo sur internet, la voix préparée ne rend pas le film disponible sans connexion. Vous pouvez supprimer séparément la voix, les textes et l’index.

Restez dans l’application pendant ces préparations : le travail en arrière-plan n’est pas garanti par Android.

## Trouver et modifier un réglage

Les huit rubriques de **Paramètres** sont : **Voix, Synchronisation, Traduction, Sous-titres, Image, Son, Stockage** et **Diagnostic**. La recherche ignore les accents : tapez par exemple « vitesse », « bandes noires » ou « traduction ».

Les réglages s’appliquent immédiatement. **Fermer** les garde ; **Annuler modifications** rétablit les valeurs présentes à l’ouverture. Les réglages numériques ont des boutons **Moins** et **Plus**, **Minimum** et **Maximum**, et une saisie précise au clavier. Une valeur invalide est signalée et n’est pas appliquée.

## Image et son

**Image** : plein écran, zoom, déplacement, suppression des bandes noires, contraste et luminosité. Une protection empêche les modifications accidentelles du cadre ; retirer des marges demande une confirmation. Détails dans [les commandes d’image](historique/INTERFACE_IMAGE_ETAPE_4.md).

**Son** : volume du film et de la voix, baisse automatique du son du film pendant la voix, fondus. Le mode **audio expert** ajoute un égaliseur, la balance, le mode mono et un limiteur. Détails dans [les commandes audio](historique/COMMANDES_AUDIO_ETAPE_5.md) et [l’audio expert](historique/AUDIO_EXPERT_ETAPE_6.md).

## En cas de problème

- **Aucune voix** : vérifiez qu’une voix est installée et choisie dans **Paramètres → Voix**, faites l’essai vocal, vérifiez le volume.
- **Un texte est affiché mais pas lu** : vérifiez que la piste choisie est bien une piste de texte, puis consultez le bilan dans **Diagnostic**.
- **Un symbole seul, comme « ... » ou « ♪ »**, que la voix ne sait pas prononcer, est passé sans bloquer la lecture.
- **La voix prononce mal certains mots** : la langue de la piste est peut-être différente de celle de la voix. L’application vous le signale ; choisissez une voix de cette langue ou activez la traduction.
- **La vidéo attend une traduction** : vérifiez la connexion ou le service choisi. L’application attend plutôt que de sauter une réplique.
- **Le fichier n’est plus accessible** : la carte SD a peut-être été retirée ou le fichier déplacé ; utilisez le parcours de réparation.
- **Sous-titres en images** : préparez-les avec la reconnaissance de texte, ou ajoutez un fichier de sous-titres texte.
- **« Lecture impossible » ou vidéo qui ne s’affiche pas** : depuis la 1.2.0, si le téléphone ne sait pas décoder l’image ou le son, l’application passe d’elle-même au décodage logiciel FFmpeg et l’annonce par un message ; la lecture reprend au même endroit. Ce mode consomme davantage de batterie et les corrections d’image (contraste, luminosité) ne s’y appliquent pas. Un message d’erreur reste possible pour un format non pris en charge, comme l’AV1 sur un téléphone qui ne le décode pas, ou un fichier endommagé.
- **Vidéo sur internet sans vérification complète** : certains flux ne le permettent pas ; voir [les sources réseau](sources-medias.md#lecture-indexation-et-vocalisation).

Si le problème persiste, écrivez à **retired_vanilla783@simplelogin.com** ou [signalez-le](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/issues/new/choose) en indiquant la version, votre téléphone, la voix utilisée et les étapes. N’envoyez jamais de vidéo personnelle ni de mot de passe.
