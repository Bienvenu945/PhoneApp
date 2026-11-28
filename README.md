# OBSIDIAN PHONE

*Black. Fluid. Precise.*

Application Android native (Kotlin · Jetpack Compose · Material 3) de téléphonie et gestion des contacts, conçue avec une esthétique **Pure AMOLED Black / Liquid Glass**, une approche **100 % locale** et un respect strict des permissions Android.

## Fonctionnalités opérationnelles

- **Clavier (Dialer)** : Pavé `0–9`, `*`, `#`, appui long `0` pour `+`, copier/coller explicite, effacement rapide & appui long, avertissement doux de numéro incomplet sans bloquer les numéros d’urgence (`112`, `15`, `17`, `18`, `911`, etc.), confirmation facultative avant appel, recherche T9 avec normalisation des accents et correspondance numérique, sélecteur Double SIM (`TelecomManager`).
- **Contacts** : Répertoire alphabétique avec index rapide, recherche instantanée, favoris réordonnables, contacts fréquents optionnels (basés localement sur les compteurs Android), fiche contact complète avec numéro préféré, création/édition/suppression, notes personnelles locales (Room, exclues des VCF).
- **Récents** : Journal d’appels Android (`CallLog.Calls`), regroupement des appels consécutifs avec expansion, filtres par type (`Tous`, `Manqués`, `Entrants`, `Sortants`) et période (`Tout`, `Aujourd’hui`, `7 jours`, `30 jours`, `Personnalisé`), statistiques par contact, détails d’appel et blocage/liste spam.
- **Téléphone par défaut & InCallService** : Demande du rôle `ROLE_DIALER` via `RoleManager`, écran d’appel entrant/sortant/actif (`ObsidianInCallService` + `InCallActivity`) avec notification haute priorité, chronomètre `JetBrains Mono`, Muet, Haut-parleur, Clavier DTMF, Attente/Permutation (si supportés), prise de note & rappel pendant l’appel, et résumé post-appel configurable.
- **Outils & Rappels** : Détection de doublons (numéros normalisés et similarité de noms) avec prévisualisation et fusion, import/export `.vcf` RFC 3.0 via SAF, sauvegarde/restauration `.json` versionnée, génération et scan hors ligne de QR codes vCard (`ZXing` + `CameraX`), et rappels de suivi avec notifications locales (`AlarmManager`).
- **Paramètres** : Thèmes AMOLED `#000000`, Obsidian `#050607` et **Clair Glacier `#F3F6FA`**, intensité Liquid Glass, 4 couleurs d’accent, icônes vectorielles géométriques sur mesure, taille des chiffres, style d’avatars, transparence réduite, animations réduites, écran initial, audit des permissions.

## À propos & Contact

**Obsidian Phone** est une application de téléphonie et de gestion des contacts axée sur la précision, l’ergonomie Liquid Glass (sombre AMOLED et clair Glacier) et la confidentialité 100 % locale sans publicité ni télémétrie.

- **E-mail** : `bienvenukalenga07@gmail.com`
- **Contact** : `+243 83 244 12 50`

## Permissions Android & Rôle Téléphone par défaut

Les permissions sont demandées **au moment où la fonction est utilisée** :
- `READ_CONTACTS` / `WRITE_CONTACTS` : lecture, création, édition, fusion et import/export VCF.
- `READ_CALL_LOG` / `WRITE_CALL_LOG` : affichage, filtrage, statistiques et suppression de l’historique.
- `CALL_PHONE` / `READ_PHONE_STATE` / `ANSWER_PHONE_CALLS` : appels directs, détection Double SIM et contrôle d’appel.
- `CAMERA` : scan hors ligne de QR codes vCard uniquement.
- `POST_NOTIFICATIONS` : alertes d’appels entrants et rappels de suivi locaux.

## Limitations Android / Appareil

- Le blocage système Android (`BlockedNumberContract`) et l’écran d’appel personnalisé (`InCallService`) nécessitent que l’application soit définie comme **Application Téléphone par défaut**. Sans ce rôle, le blocage bascule honnêtement sur une liste locale d’indésirables et les appels passent par le dialer système.
- La sélection Double SIM et les fonctions Attente/Permutation dépendent des `PhoneAccountHandle` et capacités `Call.Details` exposés par l’appareil et l’opérateur.

## Compilation et Tests

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
```
