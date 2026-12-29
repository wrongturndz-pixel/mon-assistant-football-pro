# Mon Assistant Football PRO

Application Android de gestion de l'équipe **Séniors et vétérans de Bazoul** — saison 2026–2027.

## Fonctionnalités
- Gestion de l'effectif et fiches joueurs avec photos
- Programmation des matchs, saisie des résultats et sélection des buteurs
- Convocations et aperçu des compositions tactiques
- Suivi des entraînements
- Statistiques sportives et export CSV
- Paramètres locaux : identité de l'équipe, saison, listes personnalisables, langue et apparence préférées
- Protection par code PIN (PIN haché avant stockage)
- Export de sauvegarde JSON et copie automatique locale après les enregistrements

## Technologies
- Kotlin et Jetpack Compose
- Stockage local Android (SharedPreferences)
- GitHub Actions pour compiler l'APK

## Compilation
Le workflow GitHub Actions **Build Android APK** compile l'APK debug à chaque push sur `main`. L'artefact est disponible dans l'onglet Actions après réussite du workflow.

## Remarques
Les préférences de langue et d'apparence sont enregistrées localement. La traduction complète de toutes les vues, le changement visuel intégral clair/sombre, la restauration depuis un fichier et la programmation effective des notifications Android restent à finaliser.
