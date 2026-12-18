# LinkGuard — Guide de démarrage

## 1. Ouvrir le projet
1. Extrayez `LinkGuard.zip` (clic droit > Extraire tout). Vous obtenez un dossier `LinkGuard/`.
2. Android Studio > **File > Open** > sélectionnez le dossier `LinkGuard` (celui qui contient `settings.gradle`).
3. Android Studio télécharge Gradle 8.7 et les dépendances (connexion Internet requise, JDK 17 intégré).
   Si une proposition de mise à jour d'AGP/Gradle apparaît, vous pouvez l'accepter ou l'ignorer.
4. Attendez la fin de **Sync Project with Gradle Files** (icône éléphant).

## 2. Configurer la clé URLhaus
L'API URLhaus exige désormais une clé gratuite (en-tête `Auth-Key`).
1. Créez-la sur le portail d'authentification abuse.ch (https://auth.abuse.ch/).
2. Dans l'application : icône clé (en haut à droite) > collez la clé > **Enregistrer**.
La clé est stockée uniquement sur l'appareil (jamais dans le code source). Sans clé, URLhaus est
clairement indiqué comme « non effectué » et le reste de l'analyse fonctionne.
RDAP ne nécessite aucune clé.

## 3. Lancer l'application
- Émulateur : Tools > Device Manager > Create Device (API 24+) > ▶ Run 'app'.
- Téléphone : activez les options développeur + débogage USB, branchez-le, choisissez-le dans la barre d'appareils, ▶ Run.
