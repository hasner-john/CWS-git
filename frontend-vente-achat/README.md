# Frontend Angular — Vente et achat

Application Angular générique. Les écrans, champs, colonnes et actions sont décrits par le backend Java ; aucun composant métier propre à Vente ou Achat n’est créé.

## Démarrage local

Prérequis : Node.js 22 et npm 11. Le projet utilise Angular 21, compatible avec Node 22 selon la [table officielle Angular](https://angular.dev/reference/versions).

```bash
npm install
npm start
```

Angular démarre sur `http://localhost:4200`. Le proxy transfère `/arbiochem/api/**` vers `http://localhost:9000/arbiochem/api/**`. Connectez-vous d’abord à l’ERP sur le même nom d’hôte (`localhost`) pour réutiliser la session `JSESSIONID`. Ajustez le port du proxy si WildFly utilise un autre port.

## API

- `GET /arbiochem/api/v1/ui/screens` : catalogue.
- `GET /arbiochem/api/v1/ui/screens/{vente|achat}` : métadonnées écran.
- `GET /arbiochem/api/v1/ui/screens/{vente|achat}/records?page=0&size=25` : liste paginée ; `q=...` recherche dans les champs affichés, `dateFrom` et `dateTo` filtrent par date.
- `POST /arbiochem/api/v1/ui/screens/{vente|achat}/records` : création d’un document et de ses lignes.
- `POST /arbiochem/api/v1/ui/screens/{vente|achat}/records/{id}/actions/validate` : demande de validation APJ.

Les endpoints exigent une session ERP active. Le backend garde la liste des classes, tables et champs modifiables ; les écritures passent par `UserEJB` et la validation métier existante.

Le prototype fournit le catalogue, les métadonnées, des tableaux paginés, une recherche texte multi-colonnes, des filtres de dates, le tri des lignes de la page affichée, un formulaire générique mère/fille et l’action de validation. Les relations sont saisies par identifiant. Les listes de choix APJ, l’édition/suppression, les autres actions métier et l’authentification dédiée restent à compléter.

## Build

```bash
npm run build
```

Le build frontend est indépendant du build Ant/WildFly.
