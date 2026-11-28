# CAHIER DES CHARGES --- OBSIDIAN PHONE

**Application Téléphone & Contacts Android**\
**Stack principale : TypeScript · React Native · Expo**\
**Direction artistique : Obsidian Black · Liquid Glass**\
**Version : 1.0 --- 28 novembre 2026**

------------------------------------------------------------------------

## 1. Vision du produit

OBSIDIAN PHONE est une application Android de téléphonie et de gestion
des contacts visant à offrir une expérience quotidienne plus élégante,
claire, rapide et utile que l'interface téléphonique classique.

Le projet ne doit pas être un simple prototype visuel. Les fonctions
affichées doivent être réellement opérationnelles, avec des permissions
Android explicites et une gestion honnête des limitations du système.

### Principes

-   **Utilité d'abord :** les appels, la recherche et les contacts
    doivent être rapides et faciles.
-   **Élégance :** interface minimaliste, noire, soignée, sans
    surcharge.
-   **Fluidité :** animations discrètes, navigation réactive, listes
    performantes.
-   **Clarté :** chaque action est compréhensible et accessible.
-   **Fiabilité :** erreurs, permissions refusées et données
    indisponibles sont gérées proprement.
-   **Respect de la vie privée :** pas de collecte inutile, pas de
    publicité, pas d'envoi de contacts vers un serveur.

------------------------------------------------------------------------

## 2. Objectifs

1.  Fournir un clavier de numérotation ergonomique.
2.  Permettre la recherche rapide de contacts et de numéros.
3.  Présenter un historique d'appels organisé et filtrable.
4.  Faciliter la consultation, la modification, la création et le
    partage des contacts.
5.  Proposer des favoris et des actions rapides.
6.  Ajouter des outils pratiques de gestion : doublons, export/import,
    partage, notes et rappels de suivi.
7.  Fournir une interface Liquid Glass premium sur fond noir profond.
8.  Fonctionner sur Android moderne, dans les limites des API et
    permissions disponibles.
9.  Livrer une application compilable, installable et testée --- pas
    uniquement une maquette.

------------------------------------------------------------------------

## 3. Plateforme et technologies

### 3.1 Stack

-   **TypeScript :** langage principal, strict mode activé.
-   **React Native :** UI mobile.
-   **Expo :** environnement et outils de développement; utiliser un
    development build si des modules natifs sont nécessaires.
-   **Expo Router :** navigation, si compatible avec la structure
    retenue.
-   **React Native Reanimated :** animations et transitions.
-   **React Native Gesture Handler :** gestes.
-   **Lucide icons / bibliothèque d'icônes compatible RN :** icônes
    homogènes.
-   **Kotlin / Android natif :** uniquement pour les fonctions système
    qui ne sont pas accessibles correctement depuis la couche
    TypeScript.
-   **GitHub Actions :** CI, tests et génération des APK.

### 3.2 Architecture de principe

-   Interface et logique applicative principalement en TypeScript.
-   Couche d'accès Android séparée derrière des services/interfaces.
-   Modules natifs minimaux, documentés et testables.
-   Aucun accès système directement dispersé dans les écrans.
-   Le code doit pouvoir être maintenu et étendu sans réécrire
    l'application.

### 3.3 Faisabilité Android

Les fonctions téléphoniques avancées dépendent de la version Android,
des permissions, du matériel, de l'opérateur et du rôle de
l'application.

-   L'application doit proposer la procédure Android pour devenir
    **application Téléphone par défaut** lorsque nécessaire.
-   Le rôle de dialer par défaut est requis pour certaines capacités,
    notamment l'intégration complète de l'expérience d'appel.
-   L'accès aux contacts et au journal d'appels doit être soumis aux
    permissions appropriées.
-   Les fonctions de journal d'appels, contrôle d'appel, SIM et écran
    d'appel doivent être validées sur appareil réel.
-   L'accès au journal d'appels et aux SMS est soumis aux règles
    Android/Google Play. Ne pas demander de permissions non
    indispensables.
-   Les fonctions non supportées sur un appareil doivent être
    désactivées ou expliquées, jamais simulées.

------------------------------------------------------------------------

## 4. Direction artistique et design system

### 4.1 Identité

**Nom de travail : OBSIDIAN PHONE**\
Signature : *Black. Fluid. Precise.*

Le design combine le noir obsidienne, les surfaces Liquid Glass, des
typographies nettes et une hiérarchie visuelle simple.

### 4.2 Palette

  Token            Couleur     Usage
  ---------------- ----------- -------------------------
  Obsidian         `#050607`   Fond principal
  Black Surface    `#0B0D0F`   Sections et surfaces
  Glass Surface    `#14171A`   Panneaux translucides
  Glass Edge       `#292D33`   Bordures fines
  Ice White        `#F0F3F6`   Texte principal
  Mist             `#A9B4C1`   Texte secondaire
  Ice Blue         `#8EA9C2`   Accent
  Incoming Green   `#BFD8C7`   Appel / action positive
  Alert Red        `#D97979`   Appel manqué / danger

Les accents doivent rester parcimonieux. Le noir AMOLED peut être
proposé comme option.

### 4.3 Liquid Glass

-   Surfaces translucides avec flou uniquement lorsque cela améliore la
    profondeur.
-   Reflets doux et fins; contours très subtils.
-   Éléments flottants réservés à la navigation et aux actions
    importantes.
-   Éviter l'effet verre sur chaque composant.
-   Maintenir le contraste et la lisibilité.
-   Prévoir un mode effets réduits et une option de transparence
    réduite.

### 4.4 Typographie

-   **Inter** ou une sans-serif moderne comparable pour l'interface.
-   Police monospace, par exemple **JetBrains Mono**, pour numéros,
    compteurs et durées.
-   Taille, poids et interligne cohérents.
-   Les numéros de téléphone doivent rester lisibles et ne pas être
    tronqués.

### 4.5 Mouvement et interactions

-   Animations courtes, généralement 180--300 ms.
-   Transitions de navigation douces.
-   Réponse visuelle et haptique au toucher, configurable.
-   Pas d'animations lourdes ou permanentes.
-   Réduire ou désactiver les animations selon le réglage utilisateur et
    les capacités du téléphone.

### 4.6 Ergonomie

-   Zones tactiles confortables (cible approximative 48 dp).
-   Actions principales accessibles en bas ou dans la zone naturelle du
    pouce.
-   Respect des safe areas, encoche, navigation système et clavier.
-   Compatibilité avec taille de texte Android et accessibilité.

------------------------------------------------------------------------

## 5. Structure de navigation

Navigation principale recommandée en quatre sections :

1.  **Clavier (Dial)** --- composer et lancer un appel.
2.  **Contacts** --- répertoire, favoris et recherche.
3.  **Récents** --- historique d'appels et filtres.
4.  **Outils** --- gestion, sécurité, import/export et paramètres.

Les profils de contacts sont des pages de détail accessibles depuis
Contacts, Récents ou les résultats de recherche.

L'interface ne doit pas imposer une navigation profonde pour une action
courante.

------------------------------------------------------------------------

## 6. Fonctionnalités --- Clavier et numérotation

### 6.1 Clavier

-   Pavé `0–9`, `*`, `#`.
-   Affichage du numéro saisi en grand et lisible.
-   Ajouter, retirer et corriger des chiffres.
-   Effacement d'un chiffre par pression; effacement complet par appui
    prolongé.
-   Copier le numéro saisi.
-   Coller un numéro depuis le presse-papiers avec action explicite.
-   Ajouter le numéro aux contacts.
-   Appeler le numéro.
-   États vides et erreurs gérés.

### 6.2 Recherche T9

-   Permettre la recherche de contacts par les chiffres correspondant
    aux lettres.
-   Mise à jour des résultats au fil de la saisie.
-   Résultats triés par pertinence.
-   Option pour désactiver la recherche T9.
-   La recherche ne doit pas ralentir la saisie.

### 6.3 Recherche numérique

-   Chercher les contacts dont le numéro correspond au texte saisi.
-   Prendre en compte les indicatifs internationaux et formats locaux de
    manière raisonnable.
-   Ne pas modifier automatiquement le numéro sans confirmation.

### 6.4 Double SIM

-   Si Android et le matériel le permettent, afficher les SIM
    disponibles pour les appels.
-   Choix SIM 1 / SIM 2, ou SIM préférée configurée par Android.
-   Respecter la sélection SIM système si l'information n'est pas
    disponible.
-   Ne jamais prétendre choisir une SIM lorsque le système ne le permet
    pas.

### 6.5 Actions et confirmations

-   Appel en un toucher lorsque le numéro est valide.
-   Confirmation facultative pour les appels accidentels.
-   Avertissement doux pour un numéro potentiellement incomplet, sans
    bloquer les numéros d'urgence.
-   Gestion des numéros d'urgence conformément aux règles Android;
    privilégier le dialer système lorsque requis.

------------------------------------------------------------------------

## 7. Fonctionnalités --- Contacts

### 7.1 Liste des contacts

-   Afficher les contacts autorisés par le système.
-   Recherche instantanée par nom, numéro et champs pertinents.
-   Tri alphabétique.
-   Index alphabétique si ergonomique.
-   Avatar photo ou initiales.
-   Favoris en zone dédiée.
-   Contacts fréquents, si les données nécessaires sont disponibles et
    autorisées.
-   États de chargement, liste vide, permission refusée et erreur.

### 7.2 Fiche contact

Afficher, selon les données présentes : - Nom et prénom. - Photo. -
Plusieurs numéros avec libellés (mobile, domicile, travail, etc.). -
Adresse e-mail. - Organisation et titre, si renseignés. - Adresse, si
renseignée. - Actions : appeler, message via app système, copier,
partager, modifier. - Historique d'appels associé, si l'accès est
autorisé. - Note personnelle locale à l'application, avec contrôle de
confidentialité. - Rappel de suivi facultatif.

### 7.3 Gestion des contacts

-   Créer un contact via l'éditeur Android ou une intégration
    compatible.
-   Modifier un contact.
-   Ajouter ou retirer des numéros.
-   Choisir un numéro préféré lorsque la plateforme le permet.
-   Supprimer un contact en passant par une confirmation système
    appropriée.
-   Ne pas écraser silencieusement les données d'autres comptes.

### 7.4 Favoris

-   Ajouter/retirer des favoris.
-   Réordonner les favoris.
-   Appel direct.
-   Favoris persistants et cohérents.
-   Favoris visuellement distincts, sans surcharger l'écran.

### 7.5 Contacts fréquents

-   Optionnel, fondée sur des données accessibles et autorisées.
-   Expliquer le critère de classement.
-   Possibilité de masquer ou désactiver.
-   Ne pas envoyer les habitudes d'appel à un service externe.

### 7.6 Notes contact

-   Notes privées locales à l'application.
-   Création, édition et suppression.
-   Ne pas modifier les champs standards du contact pour stocker des
    notes.
-   Protéger les notes des exports VCF par défaut.

------------------------------------------------------------------------

## 8. Fonctionnalités --- Historique des appels

### 8.1 Journal

-   Afficher les entrées accessibles du journal système.
-   Distinguer appels entrants, sortants, manqués, rejetés ou autres
    états si disponibles.
-   Montrer le nom/photo si le numéro correspond à un contact.
-   Sinon, montrer le numéro.
-   Afficher date, heure, durée et SIM si ces données sont accessibles.
-   Regrouper les appels répétés d'un même numéro dans une présentation
    compacte.
-   Le regroupement ne doit pas cacher les détails; ouvrir pour
    consulter les entrées individuelles.

### 8.2 Filtres

-   Tous.
-   Manqués.
-   Entrants.
-   Sortants.
-   Recherche par contact ou numéro.
-   Périodes : aujourd'hui, 7 jours, 30 jours, ou période personnalisée
    si simple à réaliser.

### 8.3 Actions

-   Rappeler.
-   Ouvrir la fiche contact.
-   Créer un contact pour un numéro inconnu.
-   Ajouter à un contact existant, lorsque possible.
-   Copier le numéro.
-   Bloquer, si le rôle et l'API Android permettent l'action.
-   Supprimer l'entrée ou le groupe, selon les API/permissions
    disponibles.

### 8.4 Statistiques

-   Nombre d'appels par contact.
-   Durée cumulée par contact.
-   Appels manqués à rappeler.
-   Statistiques simples et facultatives.
-   Pas de tableau de bord inutile; les statistiques doivent rester
    accessibles depuis les détails ou les filtres.

------------------------------------------------------------------------

## 9. Fonctions pendant l'appel

L'expérience d'appel dépend du rôle de dialer par défaut, de
l'intégration native, du système Android et du matériel.

### 9.1 Écran d'appel

-   Nom, numéro et photo du contact.
-   État de l'appel (sonnerie, connexion, actif, en attente, terminé).
-   Chronomètre après connexion.
-   Boutons : mute, haut-parleur, clavier, gestion d'appel si supportée.
-   Bouton raccrocher très distinct et accessible.
-   Feedback tactile configurable.

### 9.2 Actions additionnelles

-   Ouvrir ou créer une fiche contact pendant l'appel.
-   Ajouter une note locale.
-   Ajouter un rappel de suivi après l'appel.
-   Ajouter un autre appel ou gérer la conférence uniquement si les API
    et l'opérateur le permettent.
-   Les fonctions indisponibles doivent être signalées clairement.

### 9.3 Fin d'appel

-   Afficher un résumé léger : contact/numéro, heure, durée et SIM si
    disponible.
-   Proposer des actions facultatives : ajouter un contact, ajouter une
    note, créer un rappel.
-   Ne pas afficher une fenêtre intrusive après chaque appel;
    possibilité de désactiver ce résumé.

------------------------------------------------------------------------

## 10. Protection et gestion des numéros

### 10.1 Blocage

-   Liste locale des numéros bloqués, lorsque la gestion native est
    possible.
-   Ajouter ou retirer un numéro.
-   Confirmation avant blocage.
-   État clair si le blocage est effectué par Android ou uniquement
    inscrit dans une liste locale.

### 10.2 Identification des numéros inconnus

-   Identifier les numéros déjà présents dans les contacts.
-   Afficher le statut « non enregistré » pour les autres.
-   Les étiquettes de spam ne peuvent être affichées que si une source
    fiable est disponible.
-   Pas d'affirmation automatique qu'un numéro est dangereux sans
    vérification.

### 10.3 Liste personnelle de spam

-   L'utilisateur peut marquer un numéro comme indésirable.
-   Données stockées localement par défaut.
-   Possibilité d'exporter/importer cette liste.
-   Aucune contribution communautaire automatique.

------------------------------------------------------------------------

## 11. Outils de gestion des contacts

### 11.1 Détection des doublons

-   Comparaison de noms et numéros normalisés.
-   Détection de doublons exacts et probables.
-   Présentation des fiches à comparer avant toute fusion.
-   Aucun fusionnement automatique sans confirmation.

### 11.2 Fusion

-   Choisir les champs à conserver.
-   Prévisualiser le résultat.
-   Préserver les données originales autant que possible.
-   Action de fusion via mécanismes compatibles Android.
-   Confirmation et gestion des erreurs.

### 11.3 Import/export

-   Export VCF d'un contact ou d'une sélection.
-   Import VCF avec aperçu et choix de destination.
-   Export de sauvegarde de favoris, notes et préférences dans un format
    propre à l'application.
-   Import de sauvegarde avec validation, version et confirmation.
-   Les notes privées ne sont pas ajoutées au VCF standard.
-   Partage de fichier via le sélecteur/partage Android.

### 11.4 QR code

-   Générer un QR code vCard pour partager un contact.
-   Prévisualiser les informations avant génération.
-   Inclure uniquement les champs sélectionnés.
-   Permettre de partager ou enregistrer l'image.
-   Scanner un QR code vCard uniquement si une fonction caméra/scanner
    est retenue et autorisée.

------------------------------------------------------------------------

## 12. Rappels et suivi d'appel

-   Créer un rappel de rappel téléphonique à une date/heure.
-   Associer le rappel à un contact ou numéro.
-   Ajouter une note courte de suivi.
-   Voir les rappels à venir et en retard.
-   Marquer comme terminé, reporter ou supprimer.
-   Notifications locales configurables, avec permissions Android.
-   Aucun rappel créé automatiquement sans action ou préférence
    explicite.

------------------------------------------------------------------------

## 13. Paramètres

### 13.1 Apparence

-   Noir Obsidian ou noir AMOLED.
-   Intensité des surfaces Liquid Glass : discrète, équilibrée,
    accentuée.
-   Accent : Ice Blue, Silver, Violet ou Green.
-   Taille des chiffres.
-   Style des avatars.
-   Transparence réduite.
-   Animations réduites.

### 13.2 Comportement

-   Écran initial : Clavier, Contacts ou Récents.
-   Vibrations/haptique.
-   Confirmation avant appel.
-   T9 activé/désactivé.
-   Contacts fréquents activés/désactivés.
-   Résumé après appel activé/désactivé.
-   Rappels de suivi activés/désactivés.

### 13.3 Permissions

-   Liste des permissions accordées et leur utilité.
-   Bouton pour ouvrir les paramètres Android lorsqu'une permission est
    refusée.
-   Demande de permission au moment où la fonction en a besoin, pas au
    premier lancement pour tout.
-   Gestion des refus permanents et des permissions retirées
    ultérieurement.

------------------------------------------------------------------------

## 14. Confidentialité et sécurité

-   Fonctionnement local prioritaire.
-   Pas de compte obligatoire.
-   Pas de collecte analytique par défaut.
-   Aucun envoi du carnet d'adresses vers un serveur.
-   Notes et préférences stockées localement.
-   Les données sensibles ne doivent pas apparaître dans les logs de
    développement.
-   Utiliser le stockage Android approprié.
-   Valider les fichiers importés.
-   Ne pas exposer les contacts ou le journal d'appels dans les
    sauvegardes non protégées sans avertissement.
-   Documenter précisément les permissions et leur usage.
-   Aucun accès SMS si aucune fonctionnalité SMS n'est prévue.
-   Aucun service de reconnaissance de spam distant dans le périmètre
    initial.

------------------------------------------------------------------------

## 15. Performance et stabilité

-   Recherche fluide même avec un répertoire important.
-   Listes virtualisées.
-   Éviter les re-renders inutiles.
-   Animations adaptées aux capacités du téléphone.
-   Pas de chargement bloquant sur le thread UI.
-   Gestion des erreurs et états de chargement.
-   Pas de crash si une photo, un champ ou un numéro manque.
-   Support de différentes densités, tailles d'écran et orientation
    portrait.
-   Prévoir les appareils modestes : effets de blur limités, animations
    désactivables.
-   Réduire la consommation mémoire et batterie.
-   Tests sur appareil réel, notamment appels, double SIM, permissions
    et rôles.

------------------------------------------------------------------------

## 16. Accessibilité et ergonomie

-   Contraste texte/fond suffisant.
-   Taille de texte ajustable.
-   Zones tactiles confortables.
-   Noms accessibles pour les icônes et boutons.
-   Les informations ne reposent pas uniquement sur la couleur.
-   Respect des préférences Android d'accessibilité.
-   Réduction des mouvements et effets.
-   Numéros de téléphone lisibles, sélectionnables et copiables.

------------------------------------------------------------------------

## 17. Écrans détaillés

### Écran 1 --- Clavier

-   Numéro saisi.
-   Pavé numérique.
-   Recherche T9/numérique.
-   Ajouter contact.
-   Appeler.
-   Choix SIM si supporté.
-   Effacement et copie.

### Écran 2 --- Contacts

-   Barre de recherche.
-   Favoris.
-   Liste alphabétique.
-   Contacts fréquents optionnels.
-   Action rapide d'appel.
-   Création de contact.

### Écran 3 --- Récents

-   Filtres.
-   Recherche.
-   Appels groupés.
-   Rappels de rappel.
-   Actions sur chaque entrée.

### Écran 4 --- Fiche contact

-   Photo/initiales.
-   Nom.
-   Numéros.
-   Actions.
-   Historique.
-   Notes.
-   Rappels.
-   Édition.

### Écran 5 --- Détails d'un appel

-   Numéro/contact.
-   Type d'appel.
-   Date, heure, durée.
-   SIM si disponible.
-   Rappeler, copier, enregistrer, bloquer.

### Écran 6 --- Gestion des contacts

-   Doublons.
-   Import/export.
-   QR code.
-   Sauvegarde/restauration.

### Écran 7 --- Rappels

-   À venir.
-   En retard.
-   Terminés.
-   Reporter/terminer/supprimer.

### Écran 8 --- Paramètres

-   Apparence.
-   Comportement.
-   Permissions.
-   À propos.
-   Informations de version.

------------------------------------------------------------------------

## 18. Hors périmètre initial

Ne pas ajouter au lancement : - Messagerie SMS complète. - Répondeur
vocal intégré. - Enregistrement automatique des appels. -
Synchronisation cloud propriétaire. - Réseau social ou base
communautaire de numéros. - Assistant IA qui analyse les
conversations. - Widgets décoratifs multiples. - Publicités. -
Statistiques excessives. - Animations lourdes. - Fonctions simulées.

Ces idées pourront être évaluées ultérieurement si elles répondent à un
besoin réel et sont techniquement/politiquement réalisables.

------------------------------------------------------------------------

## 19. Tests et critères d'acceptation

Une fonctionnalité est considérée comme livrée lorsque :

-   Elle fonctionne sur appareil ou émulateur compatible.
-   Les permissions requises sont documentées et correctement demandées.
-   Les états loading, vide, erreur et refus de permission sont gérés.
-   Les actions importantes ont été testées.
-   Aucun bouton n'est décoratif ou inactif sans indication.
-   Le rendu est cohérent avec le design system.
-   Les performances sont acceptables.
-   Les erreurs sont traitées sans crash.
-   La fonction est documentée.
-   Le build de production/debug est réussi.

### Tests minimums

-   Composer et effacer un numéro.
-   Coller et copier un numéro.
-   Recherche T9.
-   Appeler un numéro et vérifier la SIM lorsque supporté.
-   Accorder/refuser la permission Contacts.
-   Afficher, rechercher et ouvrir un contact.
-   Créer/modifier une fiche.
-   Favoris.
-   Journal d'appels et filtres, selon permissions/role.
-   Rappeler depuis l'historique.
-   Import/export VCF.
-   Détection des doublons et prévisualisation de fusion.
-   Rappels et notifications.
-   Réglages visuels persistants.
-   Parcours sans permission et après révocation.
-   Test sur appareil réel.

------------------------------------------------------------------------

## 20. Livrables

Le projet doit produire :

1.  Code source complet, organisé et commenté lorsque nécessaire.
2.  Application Android compilable.
3.  APK de débogage installable.
4.  APK de release si la configuration de signature est fournie.
5.  Workflow GitHub Actions pour tests et build.
6.  Documentation d'installation et de compilation.
7.  Guide de permissions et de rôle Téléphone par défaut.
8.  Liste des fonctionnalités réellement opérationnelles.
9.  Liste des limitations Android/device constatées.
10. Rapport de tests.
11. Captures des écrans principaux.
12. Pas d'archive incomplète ou de fichiers factices présentés comme
    livrables.

------------------------------------------------------------------------

## 21. Définition de réussite du projet

OBSIDIAN PHONE sera considéré comme réussi si l'application :

-   Présente une interface premium, cohérente et élégante.
-   Permet d'utiliser le clavier téléphonique et d'effectuer des appels
    réellement compatibles.
-   Gère les contacts de manière fiable.
-   Rend l'historique plus clair et utile, selon les permissions.
-   Offre une recherche rapide.
-   Intègre des outils pratiques de gestion et de suivi.
-   Respecte la vie privée.
-   Reste fluide sur un Android de gamme modeste.
-   Se compile et s'installe correctement.
-   Ne contient aucune fonction fictive ni écran trompeur.

------------------------------------------------------------------------

## 22. Règle de développement

**Ne pas privilégier la quantité de fonctionnalités au détriment de la
qualité.**

Chaque fonction doit être : - utile au quotidien ; - techniquement
réalisable ; - bien intégrée à l'interface ; - testée ; - documentée.

La priorité est une application Téléphone solide, élégante, fluide et
fiable. Le Liquid Glass donne son identité, mais c'est la qualité des
interactions qui fera d'OBSIDIAN PHONE une application réellement
utilisable.

------------------------------------------------------------------------

**OBSIDIAN PHONE**\
*Black. Fluid. Precise.*
