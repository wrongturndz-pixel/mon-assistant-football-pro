# Mon Assistant Football PRO

Application Android de gestion de l'équipe **Séniors et vétérans de Bazoul** — saison 2026–2027.

## Objectif
Application personnelle de gestion du football à 11, utilisable hors ligne et conçue pour accueillir une synchronisation en ligne ultérieure.

## Modules prévus
- Tableau de bord
- Effectif et fiches joueurs
- Calendrier et programmation des matchs
- Convocations, titulaires, remplaçants et capitaine
- Résultats, buteurs, cartons et remplacements
- Entraînements et présences
- Statistiques et historique des saisons
- Sauvegarde et synchronisation

## Technologies
- Kotlin et Jetpack Compose
- Android Gradle Plugin
- Room (prévu pour la persistance locale)
- Supabase (prévu pour la synchronisation)
- GitHub Actions pour compiler l'APK

## Compiler
Le workflow GitHub Actions **Build Android APK** compile l'application et publie l'APK comme artefact à chaque push sur `main`.

> Première version de démarrage : l'interface et la structure initiale sont en place. Les modules métier et la synchronisation seront ajoutés progressivement.
