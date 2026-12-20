# TODO — Exposer Vente/Achat en REST et générer l’UI Angular depuis Java

## Objectif et périmètre

Faire un premier vertical slice d’architecture Server-Driven UI, limité aux modules **vente** et **achat** de l’application existante : les écrans sont décrits côté Java, fournis en JSON par REST et rendus par un moteur Angular générique. Les opérations passent par les classes métier/APJ et les règles métier existantes. Pas d’écran Angular spécifique à une entité.

Le projet existant utilise Java 8, Ant, WildFly 10, un WAR et les bibliothèques APJ. Le dépôt ne contient pas de frontend Angular ni de ressource JAX-RS explicite. Vérifier les possibilités REST fournies par le WildFly installé avant d’ajouter une dépendance.

### Limites fonctionnelles du premier lot

- Vente : liste/recherche, fiche, formulaire création/modification et actions métier des ventes.
- Achat : liste/recherche, fiche, formulaire création/modification et actions métier des achats.
- Réutiliser les règles de validation, états, liaisons mère/fille et services existants ; ne pas exposer une écriture SQL générique pilotée par le navigateur.
- L’API doit autoriser explicitement les classes, champs et actions exposés. Les noms de classe/table fournis par le client ne sont jamais considérés comme fiables.
- Le renderer Angular prend en charge au minimum les types de champs réellement requis par ces deux modules, tableaux, boutons/actions, navigation, erreurs et chargement.

## Étapes

### A. Audit et contrat

- [ ] Inventorier les parcours réellement retenus en vente et achat (objets, vues, actions, relations, restrictions de rôles).
- [ ] Examiner les classes APJ et vérifier les types/champs utiles à la génération des métadonnées.
- [ ] Vérifier le support JAX-RS/JSON du WildFly 10 et les dépendances réellement disponibles ; fixer le chemin d’activation compatible Java 8.
- [ ] Définir le contrat JSON versionné : catalogue d’écrans, schéma de formulaire/tableau, valeurs de listes, erreurs, pagination, actions et endpoints.
- [ ] Définir l’authentification, les autorisations, CORS pour le serveur Angular et la gestion de session/token avec le mode de connexion réellement utilisé.

### B. Backend REST et moteur de métadonnées Java

- [x] Ajouter l’application JAX-RS et ses ressources/services REST sans casser le déploiement JSP existant.
- [ ] Créer le modèle Java neutre de métadonnées UI (écran, formulaire, champ, colonne, bouton, action, validation, choix).
- [ ] Ajouter un générateur basé sur les objets APJ et une configuration explicite par écran pour les libellés, ordre, champs masqués, listes, types et actions.
- [x] Fournir les endpoints REST de catalogue, métadonnées, listes paginées/recherche par ID; les options de listes restent à faire.
- [x] Fournir les opérations de création mère/fille et validation pour vente et achat via UserEJB; modification et autres actions restent à faire.
- [ ] Valider côté serveur chaque action, champ et objet autorisé ; retourner des erreurs JSON cohérentes sans exposer stack traces ni SQL.

### C. Frontend Angular générique

- [x] Créer l’application Angular dans un répertoire distinct du WAR, compatible avec l’environnement disponible.
- [x] Ajouter un client HTTP configurable via proxy, utilisant la session ERP et présentant les erreurs.
- [x] Créer le renderer générique de métadonnées : tableaux/recherche/pagination, formulaires répétables, actions et fiche; les choix de listes restent à ajouter.
- [x] Ajouter navigation par catalogue et chargement dynamique des écrans vente/achat.
- [ ] Ne créer aucun composant métier propre à Vente ou Achat ; seuls les composants de rendu par type de contrôle sont spécifiques au renderer.

### D. Intégration et vérification

- [x] Mettre à jour le build/deploy; compilation et déploiement effectués depuis une copie temporaire pour préserver les artefacts du workspace.
- [x] Vérifier compilation backend et frontend, démarrage Angular et route REST; l’API renvoie `401` sans session, conformément au contrôle d’authentification.
- [ ] Vérifier les parcours de création, modification, validation et erreurs sur des données de test sûres, ainsi que les refus d’accès.
- [ ] Documenter démarrage local, URL REST, configuration Angular, build et déploiement.

## Intervention utilisateur possiblement requise

- Identifiants de test vente/achat et rôles autorisés si aucun compte de développement adéquat n’est disponible.
- Accès à l’instance WildFly/Oracle ou lancement manuel des commandes si elle n’est pas accessible depuis cet environnement.
- Choix des écrans et actions prioritaires si les deux modules couvrent plus de parcours que le premier vertical slice ne peut raisonnablement porter.

## Notes d’exécution

- Préserver toutes les modifications déjà présentes dans le workspace. Ne pas lancer un build Ant qui supprime/recrée les répertoires de déploiement avant d’avoir vérifié ses effets.
- Mettre à jour les cases à cocher au fur et à mesure et noter ici les décisions qui affectent le contrat ou le périmètre.

## État d’exécution — 17/12/2026

### Réalisé dans cette première tranche

- [x] Audit initial des classes de création et de lecture vente/achat, de leurs objets fils, et des fonctions APJ (`getDataPage`, `createObjectMultiple`, `validerObject`).
- [x] Retenu un catalogue REST explicite pour `vente` et `achat`; aucune classe/table n'est choisie par le navigateur.
- [x] Ajouté les ressources JAX-RS `/api/v1/ui` : catalogue, métadonnées, liste paginée/recherche par ID, création mère/fille, validation métier.
- [x] Ajouté un frontend Angular générique dans `frontend-vente-achat/` avec navigation, tableau, pagination, détail, formulaire répétable et action de validation.
- [x] Ajouté la dépendance JAX-RS de compilation Java 8 et empêché son inclusion dans les WAR WildFly qui doivent utiliser l'implémentation fournie par le serveur.
- [x] Documenté le démarrage du frontend et le proxy vers `/arbiochem` dans `frontend-vente-achat/README.md`.
- [x] Compilation isolée des trois classes REST avec Java 8 réussie; `npm run build` réussi.

### À faire avant de considérer le todo terminé

- [ ] Compléter les options de référence (clients, magasins, produits, fournisseurs, catégories, services) pour remplacer la saisie d'IDs.
- [ ] Implémenter et valider la modification de documents; le formulaire actuel couvre uniquement la création.
- [ ] Confirmer les actions métier vente/achat autorisées par rôle et leur comportement d'annulation/suppression; seul le chemin de validation est exposé à ce stade.
- [ ] Vérifier le total et les pages sur l'implémentation Oracle/APJ réelle.
- [ ] Vérifier authentification/session, proxy et parcours de lecture/écriture avec un compte ERP connecté et une base de test.
- [ ] Tester les erreurs métier, les droits, les contraintes et la compatibilité du fournisseur JSON de WildFly 10.

### Contraintes et intervention

- Node 22 est présent; Angular 21 a été retenu selon sa matrice officielle. La version système npm 9 a échoué pendant l'installation; l'installation a réussi avec npm 11 et un cache sous `/tmp`.
- Le WAR complet a été compilé et déployé depuis `/tmp/cinema-rest-build`; le script Ant d'origine nettoie des artefacts suivis et modifiés, donc il n'a pas été lancé dans le workspace.
- WildFly a enregistré `api.ApiApplication` et `api.UiResource`. La requête sans cookie vers `/arbiochem/api/v1/ui/screens` renvoie `401 UNAUTHENTICATED` comme prévu.
- [x] Corriger la lecture paginée : les journaux ont montré un `NullPointerException` dans `CGenUtil.rechercherPage`, car l'API transmettait une connexion JDBC nulle. L'API ouvre désormais la connexion via `UtilDB`, passe `nomColSomme = null` pour le compteur APJ et ferme la connexion dans `finally`.
- [x] Recompiler et redéployer ce correctif sur `wildfly10` depuis la copie temporaire `/tmp/cinema-rest-build`.
- [x] Corriger la recherche : APJ attend deux valeurs par critère d’intervalle; l’ancien filtre `id` à valeur unique provoquait `ArrayIndexOutOfBoundsException`. La recherche globale passe maintenant par un prédicat sur les colonnes explicitement autorisées.
- [x] Ajouter les filtres de dates `dateFrom`/`dateTo` et le tri ascendant/descendant des colonnes de la page courante.
- Le serveur Angular tourne sur `http://localhost:4200/`; le proxy relaie vers WildFly sur le port `9000`.
- Il reste à ouvrir l’interface avec une session ERP valide et à vérifier les flux sur des données de test. L’utilisateur doit se connecter depuis le navigateur; aucun autre accès physique n’est nécessaire pour cette vérification.
