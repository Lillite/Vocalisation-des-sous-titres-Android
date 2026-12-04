# Sous-titres en voix

**Une application Android gratuite qui lit à voix haute les sous-titres de vos vidéos.**

Sous-titres en voix s’adresse d’abord aux personnes aveugles, malvoyantes ou qui lisent difficilement les sous-titres : films et séries en langue étrangère, documentaires, panneaux et textes affichés à l’écran. Pendant que la vidéo joue, une voix de synthèse prononce chaque sous-titre. Si une phrase est longue, la vidéo attend la fin de la voix au lieu de couper la phrase.

**Version actuelle : 1.2.0** · [Télécharger l’application](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/latest) · [Guide d’utilisation](docs/guide-utilisateur.md) · [Questions fréquentes](docs/faq.md) · [Présentation pour les associations](docs/presentation.md)

## Ce que fait l’application

- **Elle lit tous les sous-titres**, y compris les panneaux, les répétitions et les répliques simultanées de plusieurs personnages. Elle vérifie à la fin qu’aucune réplique n’a été oubliée et vous dit s’il en reste à écouter.
- **Elle laisse le temps d’écouter.** En mode Confort, la vidéo se met en attente tant que la voix n’a pas terminé sa phrase. Le mode Adaptatif accélère un peu la voix avant de faire attendre l’image.
- **Elle peut traduire en français** les sous-titres d’une autre langue, sur le téléphone ou avec un service en ligne de votre choix, puis les lire.
- **Elle utilise les voix déjà présentes sur votre téléphone**, ou toute voix Android que vous installez.
- **Elle ouvre vos vidéos** depuis le téléphone, une carte SD, un lien internet ou un serveur de la maison. Elle accepte les sous-titres intégrés aux vidéos et les fichiers SRT, VTT et ASS.
- **Elle lit aussi les vidéos que le téléphone ne sait pas décoder**, par exemple les animes en H.264 10 bits (« Hi10P ») ou un son AC-3 ou DTS : l’application passe alors toute seule à ses propres décodeurs, issus de FFmpeg.
- **Elle se pilote avec des commandes claires** : quatre onglets, des boutons nommés, des réglages précis avec saisie au clavier et boutons Minimum et Maximum.

## Installer l’application

L’application ne passe pas par le Play Store. Elle s’installe à partir d’un fichier APK publié sur cette page GitHub.

1. Sur votre téléphone Android (version 8 ou plus récente), ouvrez la page [Télécharger l’application](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/latest).
2. Dans la liste « Assets », touchez **SousTitresVoix-1.2.0.apk** pour le télécharger.
3. Ouvrez le fichier téléchargé. Si Android le demande, autorisez votre navigateur ou votre gestionnaire de fichiers à installer des applications, puis touchez **Installer**.
4. Ouvrez **Sous-titres en voix**.

Pour une mise à jour, installez simplement la nouvelle version par-dessus l’ancienne : vos réglages sont conservés. **Ne désinstallez pas l’application avant**, sinon vos réglages et vos préparations seront perdus. Le [guide d’installation détaillé](docs/guide-utilisateur.md#installer-ou-mettre-à-jour) explique aussi comment vérifier le fichier.

## Premiers pas

1. Dans l’onglet **Paramètres**, ouvrez **Voix** et choisissez une voix française. Touchez l’essai vocal pour l’écouter.
2. Dans l’onglet **Accueil**, lancez **Essai intégré : sous-titres et mire de cadrage**. Cette courte démonstration vous permet d’entendre l’application fonctionner sans utiliser vos propres vidéos.
3. Ouvrez ensuite une de vos vidéos, choisissez la piste de sous-titres et touchez **Lire**.

Le [guide d’utilisation](docs/guide-utilisateur.md) détaille chaque étape, les modes de lecture et les réglages.

## Accessibilité

L’application est conçue pour être utilisée sans voir l’écran : boutons et réglages nommés, grande police prise en charge, réglages saisissables au clavier, messages d’erreur explicites plutôt que silencieux. La voix qui lit les sous-titres est indépendante de celle de TalkBack : vous pouvez choisir deux voix différentes.

Les tests automatiques vérifient notamment l’affichage en grande police et le comportement des commandes. **L’utilisation complète avec TalkBack sur de nombreux téléphones n’a pas encore été évaluée par des utilisateurs aveugles.** Vos retours sont précieux : voir [Donner votre avis](#donner-votre-avis-ou-signaler-un-problème).

## Respect de la vie privée

- Aucun compte, aucune publicité. L’application elle-même ne collecte aucune donnée. Le module de traduction Google ML Kit, si vous choisissez de l’utiliser, applique ses propres conditions et sa télémétrie technique.
- Vos vidéos ne quittent jamais le téléphone. La lecture des sous-titres et la traduction sur le téléphone fonctionnent sans internet.
- Si vous choisissez vous-même un service de traduction en ligne, seul le texte des sous-titres lui est envoyé, après votre confirmation. Ces services ont leurs propres conditions, quotas ou tarifs.
- Les mots de passe des serveurs sont chiffrés sur le téléphone.

## Ce que l’application ne fait pas encore

- Elle ne lit pas les vidéos protégées des services de streaming (Netflix, Disney+, etc.) : elle n’a pas accès à leurs sous-titres.
- Elle ne décrit pas l’image : ce n’est pas une audiodescription automatique.
- Les sous-titres en images (fréquents sur les Blu-ray) demandent une étape de reconnaissance de texte, avec relecture.
- Sur certains flux en direct, la vérification « aucune réplique oubliée » n’est pas possible ; l’application l’indique.
- La lecture en arrière-plan, écran éteint, n’est pas garantie.

La liste complète et précise figure dans les [questions fréquentes](docs/faq.md) et les [notes de version](docs/releases/1.2.0.md#limites-restantes).

## Donner votre avis ou signaler un problème

Écrivez à **retired_vanilla783@simplelogin.com**, ou utilisez le [formulaire de signalement GitHub](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/issues/new/choose). Indiquez la version de l’application, votre modèle de téléphone, la voix utilisée et ce qui s’est passé. N’envoyez jamais de vidéo personnelle ni de mot de passe.

## Documentation

| Pour… | Lire |
| --- | --- |
| Découvrir le projet ou le présenter | [Présentation pour les associations](docs/presentation.md) |
| Utiliser l’application pas à pas | [Guide d’utilisation](docs/guide-utilisateur.md) |
| Trouver une réponse rapide | [Questions fréquentes](docs/faq.md) |
| Ouvrir des vidéos sur une carte SD, un lien ou un serveur | [Sources locales et réseau](docs/sources-medias.md) |
| Traduire avec un service en ligne ou sur le téléphone | [Moteurs de traduction](docs/GUIDE_MOTEURS_TRADUCTION.md), [modèles sur le téléphone](docs/modeles-traduction.md) |
| Voir les nouveautés de chaque version | [Journal des changements](CHANGELOG.md) |
| Reprendre, adapter ou corriger le code | [Espace développeurs](docs/developpeurs/README.md) |

## Réalisation et licence

**Ce projet est réalisé intégralement par intelligence artificielle : la conception de l’application, l’écriture du code, les corrections, les tests automatisés et la documentation sont produits par IA à partir des demandes, des indications et des retours de son utilisateur.** Cette mention concerne le travail propre au projet. Android, Kotlin, Media3, llama.cpp, les moteurs vocaux, les services de traduction et les autres composants tiers restent les créations de leurs auteurs respectifs ; voir les [attributions](ATTRIBUTIONS.md).

Le travail propre au projet (code, tests, outils et documentation) est publié sous **licence MIT** : chacun peut l’utiliser, le modifier, l’adapter et le redistribuer librement, à la seule condition de conserver la mention des auteurs et le texte de la [licence](LICENSE). Les composants tiers gardent leurs propres licences, listées dans les [attributions](ATTRIBUTIONS.md).
