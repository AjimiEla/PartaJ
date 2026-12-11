# PartaJ — Gestion et partage des dépenses de groupe

**PartaJ** est une application Android (hors ligne) pour partager les dépenses d'un groupe : colocation, voyage, sortie entre amis. On crée un groupe, on y ajoute des membres, on enregistre qui a payé quoi et pour qui, et l'application calcule **qui doit combien à qui** avec un minimum de virements.

Projet d'examen TP « Développement mobile » (ISSAT Sousse, Mme Safa Ezzehi)
Étudiante : Ajimi Ela — ING-A3-GL-AL-03 (Groupe 3) — Version finale

## Aperçu

| Soldes du groupe | Filtre par membre et catégorie | Remboursements proposés |
|:--:|:--:|:--:|
| <img src="captures/04_soldes_apres_depense_1.png" width="220"> | <img src="captures/06_soldes_et_filtre_membre_categorie.png" width="220"> | <img src="captures/07_remboursements_proposes.png" width="220"> |

| Formulaire de dépense (aperçu des parts) | Contrôle de saisie |
|:--:|:--:|
| <img src="captures/03_formulaire_depense_apercu_repartition.png" width="220"> | <img src="captures/19_erreur_montant_nul.png" width="220"> |

(Données de démonstration fictives.)

## Ce que fait l'application
- **Groupes** : créer plusieurs groupes (ex. « Colocation »), refuser les noms vides ou en doublon.
- **Membres** : ajouter ou supprimer des membres ; la suppression d'un membre déjà utilisé dans une dépense est refusée pour garder des comptes cohérents.
- **Dépenses partagées** : ajouter, modifier ou supprimer une dépense avec description, montant, catégorie (Courses, Sorties, …), payeur et participants ; aperçu de la part de chacun avant l'enregistrement (répartition en parts égales).
- **Soldes** : pour chaque membre, ce qu'il a avancé moins sa part (positif = il doit récupérer de l'argent, négatif = il doit de l'argent) et le total des dépenses du groupe.
- **Filtres** : afficher les dépenses d'un membre précis et/ou d'une catégorie.
- **Remboursements** : calcul des virements pour solder le groupe (au plus n−1 virements) et bouton « Marquer comme réglé » qui met les soldes à jour.
- **Contrôles de saisie** : montant invalide ou ≤ 0, aucun participant, payeur absent, noms vides ou en doublon.
- **Argent sans erreur d'arrondi** : les montants sont stockés en millimes (entiers, 1 DT = 1000 millimes).
- **Données conservées** : tout est enregistré sur le téléphone (base Room/SQLite), sans compte ni connexion Internet.

## Architecture
- `metier/` : logique pure testable (calcul des soldes, répartition, contrôle des dépenses, montants, catégories) — couverte par 7 tests unitaires (`MetierTest`).
- `data/` : entités, DAO, base Room et dépôt (`PartajRepository`).
- `ui/` : ViewModels (LiveData) et utilitaires d'interface.
- Activities : `MainActivity` (groupes), `GroupeActivity` (membres, dépenses, soldes), `DepenseActivity` (formulaire), `RemboursementsActivity`.

## Technologie
Android natif, **Kotlin**, vues **XML** (Material 3), Activities + Intent, **Room** (SQLite), ViewModel + LiveData.
Application hors ligne, montants stockés en **millimes** (entiers, 1 DT = 1000 millimes).

| Outil | Version |
|---|---|
| Android Studio / Android Gradle Plugin | AGP 9.4.1 (Kotlin intégré) |
| Gradle (wrapper) | 9.6.0 |
| KSP / Room | 2.3.4 / 2.8.4 |
| Material Components / Lifecycle | 1.12.0 / 2.9.4 |
| minSdk / targetSdk / compileSdk | 26 / 37 / 37 |
| Émulateur utilisé | Pixel 6, API 37.2 |

## Lancer le projet
1. Cloner le dépôt, puis dans Android Studio : **File > Open** et choisir le dossier `projet/`.
2. Laisser la synchronisation Gradle se terminer (connexion Internet nécessaire la première fois). Android Studio crée `local.properties` tout seul.
3. Choisir un émulateur (ex. Pixel 6) ou un téléphone, puis **Run 'app'**.
4. Tests unitaires : clic droit sur `app/src/test/java/tn/tp/partaj/MetierTest.kt` > **Run**. 7 tests attendus, tous réussis.

## Scénario de démonstration (données fictives)
1. Écran d'accueil : créer le groupe « Colocation ».
2. Ouvrir le groupe, ajouter les membres Ela, Isra, Sami.
3. « Ajouter une dépense » : 30 DT, payée par Ela, catégorie Courses, 3 participants (10,000 DT chacun). Puis 15 DT payés par Isra, catégorie Sorties, participants Isra et Sami (7,500 DT chacun).
4. Soldes attendus : Ela +20,000 ; Isra −2,500 ; Sami −17,500 (total des dépenses 45,000 DT).
5. Filtrer par membre et catégorie ; modifier la description d'une dépense.
6. « Voir les remboursements » : Sami doit 17,500 DT à Ela, Isra doit 2,500 DT à Ela ; « Marquer comme réglé » met les soldes à jour.

## Fonctionnalités (4 actions)
- Créer un groupe et gérer ses membres (ajouter/supprimer).
- Ajouter / modifier / supprimer une dépense partagée.
- Consulter les soldes et filtrer les dépenses (membre, catégorie).
- Calculer les remboursements et les marquer comme réglés.

## Cas d'erreur gérés
Nom de membre vide ou en doublon ; groupe vide/doublon ; montant invalide ou ≤ 0 ; aucun participant ; payeur absent ; suppression d'un membre utilisé dans une dépense refusée.

## Contenu du dépôt
`projet/` (sources), `rapport.pdf`, `captures/` (21 captures réelles de l'émulateur), `validation/` (fiche validée), `DECLARATION_SOURCES.md`.

## Limites connues
- Les remboursements proposés sont limités à n−1 virements (algorithme glouton), sans preuve de minimalité.
- Les filtres ne sont pas conservés après fermeture complète de l'application (les données, elles, le sont).
- Un règlement enregistré ne peut pas être annulé ; les membres ne peuvent pas être renommés.
- Les captures 08–10 (modification) ont été prises avant une correction d'affichage du montant en saisie (« 30.000 » devenu « 30 »).
