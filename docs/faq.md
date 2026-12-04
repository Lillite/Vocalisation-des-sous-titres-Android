# Questions fréquentes

[Accueil du projet](../README.md) · [Guide d’utilisation](guide-utilisateur.md) · [Présentation](presentation.md)

## Généralités

### À quoi sert Sous-titres en voix ?

À entendre les sous-titres d’une vidéo au lieu de les lire. Pendant la lecture, une voix de synthèse prononce chaque sous-titre. L’application peut aussi traduire les sous-titres en français avant de les lire.

### Est-ce gratuit ?

Oui. Il n’y a ni publicité, ni abonnement, ni compte. Seuls certains services de traduction en ligne, si vous choisissez de les utiliser, peuvent avoir leurs propres limites ou tarifs.

### Sur quels téléphones fonctionne-t-elle ?

Sur les téléphones et tablettes Android 8 ou plus récents. Elle n’existe pas pour iPhone.

### Pourquoi n’est-elle pas sur le Play Store ?

Elle est distribuée directement sous forme de fichier APK sur sa page GitHub. Voir [Installer ou mettre à jour](guide-utilisateur.md#installer-ou-mettre-à-jour).

### Puis-je réutiliser ou modifier le code ?

Oui. Le projet est publié sous [licence MIT](../LICENSE) : vous pouvez l’utiliser, le modifier et le redistribuer librement, y compris dans un autre projet, à condition de conserver la mention des auteurs et le texte de la licence. La [documentation pour les développeurs](developpeurs/README.md) explique comment reprendre le code.

### Qui a créé cette application ?

Elle a été entièrement réalisée par intelligence artificielle, à partir des demandes et des retours de la personne qui porte le projet. Les composants tiers, comme les voix de synthèse ou le lecteur vidéo Media3, restent l’œuvre de leurs auteurs.

## Accessibilité

### Puis-je l’utiliser avec TalkBack ?

L’application est conçue pour être utilisée sans voir l’écran : boutons nommés, grande police, réglages saisissables au clavier, messages explicites. Son utilisation complète avec TalkBack n’a pas encore été évaluée par un large groupe d’utilisateurs aveugles. Si vous rencontrez une difficulté, [signalez-la](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/issues/new/choose) : chaque retour aide à améliorer l’application.

### La voix des sous-titres va-t-elle se mélanger avec TalkBack ?

Les deux voix sont indépendantes et vous pouvez choisir une voix différente pour les sous-titres. Pendant la vidéo, TalkBack parle quand vous touchez l’écran et peut annoncer les messages importants de l’application, comme une pause ou une erreur.

### La vidéo va-t-elle trop vite pour la voix ?

Non, en mode Confort ou Adaptatif : la vidéo attend que la voix ait fini sa phrase. Le mode Adaptatif accélère d’abord un peu la voix, jusqu’à la limite que vous choisissez.

### Puis-je régler la vitesse de la voix ?

Oui, dans **Paramètres → Voix**. Les réglages acceptent une saisie au clavier, des boutons Plus et Moins, Minimum et Maximum.

## Lecture des sous-titres

### Est-ce que tous les sous-titres sont lus ?

Avec **Lecture intégrale**, activée par défaut, oui : chaque réplique de la piste choisie est lue, y compris les panneaux et les répétitions. À la fin de la vidéo, l’application vérifie que toutes les répliques ont été lues. S’il en reste, elle l’indique et vous permet de les écouter.

Cette vérification n’est pas possible sur certains flux en direct ; l’application le signale alors.

### Que se passe-t-il si j’avance dans la vidéo ?

Les répliques que vous sautez ne sont pas lues, comme vous l’avez demandé. Elles restent listées dans le bilan, où vous pouvez les écouter.

### Je ne veux pas entendre « [musique] » ou les noms des personnages. Est-ce possible ?

Oui. Décochez **Lecture intégrale** dans **Synchronisation**, puis choisissez les exclusions dans **Sous-titres**. Sans Lecture intégrale, l’application ne vérifie plus que toutes les autres répliques ont été lues.

### Mon fichier de sous-titres est mal fait. Va-t-il fonctionner ?

Dans la plupart des cas, oui. Les erreurs fréquentes sont réparées sans perdre de texte : ligne vide au milieu d’une réplique, séparation oubliée, minutage avec un point. Si un passage reste illisible, l’application vous le dit au lieu de l’ignorer.

### Quels formats de sous-titres sont acceptés ?

Les sous-titres texte intégrés aux vidéos, et les fichiers SRT, VTT, ASS et SSA. Les sous-titres en images des Blu-ray (PGS, VobSub) demandent une reconnaissance de texte sur le téléphone, puis votre relecture.

### Quelles vidéos peut-on lire ?

Les formats courants : MKV, MP4, WebM, AVI, MPEG-TS, entre autres. Quand le téléphone ne sait pas décoder une image ou un son, l’application utilise ses propres décodeurs, issus de FFmpeg. C’est le cas notamment de la vidéo H.264 10 bits (« Hi10P », fréquente dans les animes), de MPEG-2, VC-1, DivX ou Xvid, et des sons AC-3, E-AC-3, DTS ou TrueHD. Le changement est automatique et annoncé par un message. Ce décodage logiciel consomme plus de batterie ; sur un téléphone ancien, une vidéo très haute définition peut saccader. L’AV1 reste lu seulement si le téléphone le décode.

### Les sous-titres sont décalés. Que faire ?

Utilisez **Paramètres → Synchronisation → Décalage, dérive et calibration des sous-titres**. Voir [Décaler les sous-titres](guide-utilisateur.md#décaler-les-sous-titres).

## Traduction

### Comment traduire des sous-titres anglais en français ?

Dans l’onglet **Traduction**, choisissez la piste, la langue d’origine et un moteur, puis confirmez. Voir [Traduire les sous-titres](guide-utilisateur.md#traduire-les-sous-titres).

### La traduction fonctionne-t-elle sans internet ?

Oui, avec Google ML Kit après le téléchargement de la langue, ou avec un modèle de traduction importé sur le téléphone. Les services en ligne demandent une connexion.

### Mes vidéos sont-elles envoyées à un service ?

Jamais. Seul le texte des sous-titres est envoyé, et seulement si vous choisissez un service en ligne et confirmez.

## Vidéos et fichiers

### Puis-je regarder Netflix, YouTube ou une autre plateforme ?

Non. Ces services protègent leurs vidéos et leurs sous-titres ; aucune autre application ne peut y accéder.

### Où l’application trouve-t-elle les vidéos ?

Sur le téléphone, la carte SD, un lien internet direct ou un serveur personnel (FTP, SFTP, WebDAV, partage Windows). Voir [Sources locales et réseau](sources-medias.md).

### Puis-je écouter sans connexion ?

Oui, pour les vidéos enregistrées sur le téléphone. **Conserver pour une écoute hors ligne** prépare aussi toute la voix d’un film à l’avance.

### L’application fonctionne-t-elle écran éteint ?

Ce n’est pas garanti : Android peut interrompre une application en arrière-plan. Restez dans l’application pendant la lecture et les préparations.

## Confidentialité et sécurité

### Quelles données sont collectées ?

L’application elle-même ne collecte aucune donnée. Si vous utilisez Google ML Kit, ce module applique ses propres conditions et sa télémétrie technique.

### Comment savoir si le fichier téléchargé est authentique ?

Téléchargez-le uniquement depuis la [page officielle des versions](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/releases/latest). Chaque version indique l’empreinte du fichier et du certificat de signature, pour les personnes qui souhaitent les vérifier.

## Mise à jour et aide

### Comment mettre à jour l’application ?

Installez la nouvelle version par-dessus l’ancienne, sans la désinstaller. Vos réglages sont conservés.

### Où signaler un problème ou proposer une amélioration ?

Par e-mail à **retired_vanilla783@simplelogin.com**, ou dans le [formulaire de signalement](https://github.com/Lillite/Vocalisation-des-sous-titres-Android/issues/new/choose). Indiquez la version, votre téléphone, la voix utilisée et ce qui s’est passé. N’envoyez jamais de vidéo personnelle ni de mot de passe.
