# API du module Commune

## Adresse

Avec l’application déployée sur le WildFly local :

`http://localhost:9000/arbiochem/api/v1/commune`

Les réponses JSON suivent la forme `{ success, message, data }`. Les dates envoyées sont en `yyyy-MM-dd`. L’API accepte les appels du front local `http://localhost:4200` et conserve la session dans un cookie.

## Connexion

```bash
curl -i -c /tmp/commune-cookie.txt -H 'Content-Type: application/json' \
  -d '{"login":"admin","password":"VOTRE_MOT_DE_PASSE"}' \
  http://localhost:9000/arbiochem/api/v1/commune/auth/login
```

Vérifier la session :

```bash
curl -i -b /tmp/commune-cookie.txt \
  http://localhost:9000/arbiochem/api/v1/commune/auth/session
```

## Routes disponibles

- `GET references`, `GET communes`, `POST communes`
- `GET/POST fokotany`, `GET/POST lots`, `GET lots/{id}`, `PUT lots/{id}/position`
- `GET personnes`, `GET personnes/options`, `GET personnes/{id}`, `POST personnes`, `POST personnes/{id}/chef-foyer`
- `GET/POST residences`, `POST lots/{id}/demenagement`
- `GET/POST tarifs`, `GET actes`, `POST actes/{type}`, `POST actes/{id}/visa`, `POST actes/{id}/encaissement`, `POST actes/{id}/annulation`
- `GET actes/{id}/apercu`, `GET recus/{id}/apercu`, `GET mariages/dissolubles`
- `GET carte/fokotany`, `GET carte/lots`, `POST carte/contour`
- `GET dashboard`, `GET dashboard/export`

Les écritures vérifient les rôles et s’exécutent dans une transaction Oracle. Une requête sans session renvoie `401`; un rôle insuffisant renvoie `403`.

## Vérifier le déploiement

```bash
curl -i http://localhost:9000/arbiochem/api/v1/commune/references
```

Sans cookie, `401` avec `Session Commune absente ou expirée.` est attendu. Après login, la route retourne les références chargées depuis Oracle.

Le fichier `database/commune-schema.sql` est une référence extraite du todo. Les tables `CM_` sont déjà présentes dans le schéma Oracle utilisé; ne pas rejouer le script sur cette base.
