# Cam — ImageCam Android

Application Android native de démonstration : choisir une image depuis la galerie, l'afficher dans l'application et activer/désactiver son aperçu.

## Important : limites Android

Cette application affiche une image **dans sa propre interface**. Une application Android ordinaire ne peut pas se déclarer comme caméra système universelle ni remplacer la caméra utilisée par Discord, WhatsApp ou toutes les autres applications. Android et les fabricants contrôlent l'accès aux périphériques caméra virtuels au niveau système.

Aucune promesse de compatibilité universelle n'est faite. Une intégration dans d'autres applications nécessiterait un mécanisme officiellement pris en charge par l'appareil ou une intégration système spécifique.

## Construire l'APK

Le projet utilise Android Gradle Plugin 8.7.3, Kotlin 2.0.21 et compileSdk 35.

- Ouvre ce dépôt dans Android Studio.
- Laisse Gradle synchroniser les dépendances.
- Lance la configuration `app` sur un appareil ou émulateur Android.
- Pour produire un APK : **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Le workflow GitHub Actions `.github/workflows/android.yml` compile le projet et publie l'APK comme artefact à chaque push sur `main`.

## Confidentialité

L'image sélectionnée est lue localement par l'application. Cette version ne téléverse aucune image vers un serveur.
