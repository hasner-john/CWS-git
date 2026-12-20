# Mode d’emploi — Interface Angular Vente / Achat

## 1. À quoi sert ce projet ?

Cette interface est un premier frontend séparé pour les modules **Vente** et **Achat**. Le navigateur affiche des écrans génériques à partir des métadonnées JSON produites par le backend Java/APJ. Il n’existe pas de composant Angular codé spécialement pour chaque document métier.

Le backend REST s’exécute dans le WAR `arbiochem` sur WildFly. L’application Angular est dans `frontend-vente-achat/` et tourne séparément sur le port `4200`.

## 2. Démarrage

Prérequis : Node.js 22, npm 11, Docker (si les conteneurs sont arrêtés) et les conteneurs `oracle11g` et `wildfly10` configurés pour ce projet.

Si les conteneurs sont arrêtés, depuis un terminal :

```bash
docker start oracle11g
docker start wildfly10
```

Attendre que WildFly soit opérationnel, puis démarrer Angular depuis la racine du dépôt :

```bash
cd frontend-vente-achat
npm start
```

Ouvrir ensuite **http://localhost:4200**. Le serveur de développement relaie les requêtes `/arbiochem/api` vers `http://localhost:9000/arbiochem/api`.

## 3. Connexion

1. Dans le même navigateur, ouvrir l’ERP sur **http://localhost:9000/arbiochem** et se connecter avec un compte autorisé.
2. Garder le même nom d’hôte (`localhost`; éviter de mélanger `localhost` et `127.0.0.1`).
3. Ouvrir ou recharger **http://localhost:4200**.

L’interface réutilise la session ERP (`JSESSIONID`). Sans session valide, le backend répond `401 UNAUTHENTICATED` et l’interface affiche un message demandant de se connecter.

## 4. Utilisation

- Choisir **Ventes** ou **Demandes d’achat** dans le menu à gauche.
- Rechercher par identifiant, client/fournisseur, désignation, état ou autre texte visible; la recherche s’applique à toutes les pages.
- Renseigner une date de début et/ou de fin pour filtrer la date du document. Cliquer sur **Effacer** pour réinitialiser les critères.
- Cliquer sur un titre de colonne pour trier les lignes de la page affichée; recliquer inverse l’ordre. La pagination et la recherche restent côté serveur.
- Utiliser les boutons de pagination pour parcourir les résultats filtrés.
- Cliquer une ligne pour afficher ses informations et, si le compte le permet, utiliser **Valider** pour demander la validation métier APJ.
- Cliquer sur **Nouveau**, renseigner les champs et ajouter ou retirer les lignes avant **Enregistrer**.

Pour l’instant, les références (client, produit, magasin, fournisseur, etc.) se saisissent sous forme d’ID. La sélection assistée, la modification et les autres actions métier ne sont pas encore implémentées.

## 5. API exposée

Base : `http://localhost:9000/arbiochem/api/v1/ui`

| Méthode | Route | Fonction |
| --- | --- | --- |
| `GET` | `/screens` | Catalogue des écrans autorisés |
| `GET` | `/screens/vente` ou `/screens/achat` | Métadonnées d’un écran |
| `GET` | `/screens/{module}/records?page=0&size=25` | Liste paginée; `q=...` recherche dans les colonnes; `dateFrom`/`dateTo` filtrent la date |
| `POST` | `/screens/{module}/records` | Création du document et de ses lignes |
| `POST` | `/screens/{module}/records/{id}/actions/validate` | Validation via les règles APJ |

Les routes nécessitent la session utilisateur ERP. Les classes, tables et champs modifiables sont définis côté Java; le navigateur ne peut pas choisir librement une table SQL.

## 6. Vérifier que les services répondent

```bash
curl -i http://localhost:9000/arbiochem/api/v1/ui/screens
```

- `401` avec `UNAUTHENTICATED` sans cookie : attendu; la ressource REST est joignable, mais il faut une session ERP.
- `404` : vérifier le contexte `/arbiochem`, l’état du déploiement WildFly et l’URL.
- Erreur proxy sur `localhost:4200` : vérifier que WildFly écoute sur le port `9000` et que `frontend-vente-achat/proxy.conf.json` pointe vers ce port.
- Si le chargement tourne sans fin, recharger l’onglet après le démarrage du serveur Angular. Le renderer marque maintenant la vue après chaque réponse HTTP (Angular 21 est configuré sans ZoneJS).
- Si l’API de liste répond `500`, consulter `docker logs --since 10m wildfly10`. L’endpoint ouvre sa connexion Oracle avant d’appeler la pagination APJ et la ferme après lecture.

Dans l’application Angular, la compilation de production se fait avec :

```bash
cd frontend-vente-achat
npm run build
```

## 7. Périmètre actuel et suites

La tranche actuelle fournit le catalogue, les métadonnées, les listes paginées, le détail basé sur les colonnes, la création mère/fille et la validation. Il reste à ajouter les listes de choix APJ, la modification, les autres actions métier, puis à vérifier les parcours avec une session autorisée et des données de test.

Le WAR a été compilé et déployé sur le conteneur WildFly `wildfly10`. Le build Ant d’origine nettoie des répertoires d’artefacts; éviter de le lancer dans un workspace contenant des fichiers locaux à conserver. Le frontend peut être développé et lancé indépendamment du déploiement du WAR.
