# CAM — Studio visuel Android

CAM est une application Android native pour importer des images, organiser une petite bibliothèque de visuels et afficher un avatar dans un aperçu. Le suivi facial anime l'aperçu dans l'application à partir de la caméra avant.

## Fonctionnalités

- Interface sombre en français, pensée pour les écrans mobiles.
- Import de plusieurs images PNG/JPG depuis le sélecteur Android.
- Bibliothèque locale avec sélection et suppression des visuels.
- Aperçu d'image et mode de suivi facial avec ML Kit.
- Traitement local : les images sélectionnées ne sont pas envoyées à un serveur par cette version.
- Icône vectorielle intégrée et indépendante des services externes.

Toutes les fonctions présentes dans cette version sont accessibles sans abonnement ni achat intégré. Il n'y a pas de forfait Ultra ou de paiement de 49 € dans ce projet.

## Limites techniques importantes

Le suivi facial et l'avatar sont affichés dans CAM uniquement. Une application Android standard ne peut pas se déclarer comme caméra système universelle ni remplacer la caméra utilisée par Discord, WhatsApp ou d'autres applications. Pour présenter le contenu dans une autre application, utilise une fonction de partage d'écran Android lorsque celle-ci est disponible. Ne présente pas l'aperçu CAM comme une caméra physique.

Les modèles Live2D/VRM, l'entrée vidéo, le streaming réseau et une caméra virtuelle système ne sont pas implémentés dans cette version.

## Construire l'APK

Le projet utilise Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compileSdk 35 et Java 17.

1. Ouvre le dépôt dans Android Studio.
2. Laisse Gradle synchroniser les dépendances.
3. Lance la configuration `app` sur un appareil ou un émulateur.
4. Pour produire un APK : **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Le workflow GitHub Actions `.github/workflows/android.yml` compile le projet sur les pushes vers `main` et lors d'un lancement manuel.

## Confidentialité et autorisations

- L'autorisation caméra est demandée uniquement pour le suivi facial.
- Les images sont chargées depuis le sélecteur de documents Android et traitées localement.
- Cette version ne contient pas de connexion Discord, de collecte d'identifiants ni de téléversement d'images.

## Licence et propriété

Le dépôt et les modifications CAM restent sous le contrôle de son propriétaire. Les dépendances tierces conservent leurs licences respectives ; consulte leurs notices avant toute redistribution.
