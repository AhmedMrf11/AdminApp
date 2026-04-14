# Firebase Cloud Functions Setup for Automating Notifications

Cette application client Android s'abonne désormais automatiquement aux topics FCM pour recevoir des notifications en direct pour les équipes favorites. Afin de déclencher ces notifications de manière automatique, vous devez déployer ce script Cloud Function sur votre projet Firebase.

## Comment déployer ce script backend

1. Assurez-vous d'avoir installé **Node.js** (https://nodejs.org/)
2. Installez le Firebase CLI globalement en ouvrant votre terminal et en tapant :
   `npm install -g firebase-tools`
3. Connectez-vous à Firebase depuis la console :
   `firebase login`
4. Initialisez les fonctions Firebase en naviguant dans un terminal jusqu'au dossier racine de votre projet (soit `d:\MyApplicationUserFixed` ou tout autre projet) :
   `firebase init functions`
   *(Sélectionnez JavaScript, oui pour ESLint, et oui pour écraser `package.json` et `index.js` avec vos fichiers récemment créés ou bien copiez leurs contenus après).*
5. Remplacez ensuite les fichiers générés par défaut par les fichiers `index.js` et `package.json` qui se trouvent dans ce dossier.
6. Assurez-vous de lancer l'installation des paquets Node :
   Dans le dossier `functions/` (ou là où est situé package.json), tapez :
   `npm install`
7. Déployez votre fonction !
   `firebase deploy --only functions`

**Remarque :** Firebase Cloud Functions requiert l'activation du plan tarifaire "Blaze" (Pay-as-you-go) dans la console Firebase. C'est l'exigence imposée par Google pour l'exécution automatique de scripts backend.
