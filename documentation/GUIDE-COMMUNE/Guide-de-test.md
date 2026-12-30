# Guide de test du module Commune

Ce guide sert à vérifier le module REST Commune dans l’environnement local Oracle 11g + WildFly 10. Les tests d’écriture créent de vraies lignes dans Oracle : utilisez des noms préfixés par `TEST-` et ne relancez pas deux fois une étape de création sans vérifier son résultat.

## 1. Préparer l’environnement

Démarrer les conteneurs et vérifier leur état :

```bash
docker ps --format '{{.Names}} {{.Status}}' | grep -E '^(oracle11g|wildfly10) '
```

Base de l’API :

```bash
BASE=http://localhost:9000/arbiochem/api/v1/commune
COOKIE=/tmp/commune-admin-cookie.txt
```

Les requêtes JSON utilisent les dates `yyyy-MM-dd`; remplacez les dates d’exemple par une date cohérente avec le jour du test. Les symboles `…` dans les commandes représentent des identifiants retournés par l’étape précédente : remplacez-les avant exécution. Les réponses ont la forme `{ "success", "message", "data" }`. Pour une création, récupérer l’identifiant dans `data.id`, puis le réutiliser dans les étapes suivantes.

## 2. Connexion et vérification de session

Se connecter avec un compte ERP existant autorisé au module Commune. Le mot de passe n’est pas fourni dans ce guide :

```bash
curl -i -c "$COOKIE" -H 'Content-Type: application/json' \
  -d '{"login":"admin","password":"VOTRE_MOT_DE_PASSE"}' \
  "$BASE/auth/login"
```

Résultat attendu : HTTP `200`, `success: true`, rôle `dg` et cookie de session enregistré.

```bash
curl -i -b "$COOKIE" "$BASE/auth/session"
curl -i -b "$COOKIE" "$BASE/references"
```

Résultat attendu : session active, puis les communes, fokotany et types d’actes de la base. Sans cookie, les routes protégées doivent renvoyer `401`. À la fin de la recette, invalider la session :

```bash
curl -i -b "$COOKIE" -X POST "$BASE/auth/logout"
curl -i -b "$COOKIE" "$BASE/references"  # attendu : 401
```

Pour les requêtes suivantes, utiliser ces fonctions Bash :

```bash
get() { curl -sS -b "$COOKIE" -c "$COOKIE" "$BASE/$1"; }
post() { curl -sS -b "$COOKIE" -c "$COOKIE" -H 'Content-Type: application/json' -d "$2" "$BASE/$1"; }
put() { curl -sS -b "$COOKIE" -c "$COOKIE" -X PUT -H 'Content-Type: application/json' -d "$2" "$BASE/$1"; }
```

## 3. Territoire, carte et lots

Choisir une commune renvoyée par `GET references`, ou créer une commune avec le rôle `dg` :

```bash
post communes '{"nom":"TEST-Commune-YYYYMMDD","region":"Analamanga","district":"Test"}'
```

Créer un fokotany avec l’identifiant de commune retourné :

```bash
post fokotany '{"idCommune":"COM…","nom":"TEST-Fokotany-YYYYMMDD","code":"TEST01"}'
```

Créer deux lots. Les coordonnées peuvent être absentes au départ :

```bash
post lots '{"idFokotany":"FKT…","numeroLot":"TEST-A-01","adresse":"Rue test"}'
post lots '{"idFokotany":"FKT…","numeroLot":"TEST-A-02"}'
```

Ajouter un contour de trois points minimum, puis placer le second lot :

```bash
post carte/contour '{"idFokotany":"FKT…","points":[[-18.90,47.52],[-18.91,47.53],[-18.92,47.51]]}'
put lots/LOT…/position '{"latitude":-18.91,"longitude":47.53}'
```

Vérifier :

```bash
get carte/fokotany
get 'carte/lots?fokotany=FKT…'
get lots/LOT…
```

La fiche du lot doit contenir ses occupants, anciens occupants, recettes, événements et le contour du fokotany.

## 4. Personnes, résidence et chef de foyer

Créer deux personnes majeures, un homme et une femme. Les champs `idPere`, `idMere` et `numeroCin` sont facultatifs :

```bash
post personnes '{"nom":"TEST-RAKOTO","prenoms":"Jean","sexe":"M","dateNaissance":"1990-05-10","numeroCin":"TEST-CIN-YYYYMMDD-01"}'
post personnes '{"nom":"TEST-RASOA","prenoms":"Marie","sexe":"F","dateNaissance":"1992-03-02","estExterne":1}'
```

Installer la première personne dans le lot A-01, puis la désigner chef :

```bash
post residences '{"idPersonne":"PER…","idLot":"LOT…","dateDebut":"2020-01-01","motif":"Installation"}'
post personnes/PER…/chef-foyer '{"idLot":"LOT…"}'
```

Vérifier les fiches et l’historique :

```bash
get personnes/PER…
get 'personnes/options?filtre=vivants&q=TEST'
get 'residences?personne=PER…'
get lots/LOT…
```

## 5. Actes, visa et paiements

Chaque création d’acte exige un tarif en vigueur. Vérifier d’abord :

```bash
get tarifs
```

Pour ajouter ou modifier un tarif, utiliser un compte `dg` et un type d’acte existant :

```bash
post tarifs '{"idTypeActe":"TACERTIF","prix":1000,"dateDebut":"2026-01-01"}'
```

Créer un acte de certification :

```bash
post actes/certification '{"idPersonne":"PER…","typeDocument":"CIN","refDocument":"TEST-REF-01","dateActe":"2026-12-30"}'
```

Le nouvel acte est en état créé (`1`). Vérifier son détail et son aperçu brouillon :

```bash
get actes/ACTE…
get actes/ACTE…/apercu
```

Viser l’acte avec un compte `dg`, `maire` ou `etatcivil` :

```bash
post actes/ACTE…/visa '{}'
```

L’état attendu est visé (`11`). Pour encaisser, se connecter avec un compte `caisse` ou `dg`, dans un **autre** cookie jar :

```bash
COOKIE=/tmp/commune-caisse-cookie.txt
curl -i -c "$COOKIE" -H 'Content-Type: application/json' \
  -d '{"login":"caisse","password":"VOTRE_MOT_DE_PASSE"}' "$BASE/auth/login"
curl -i -b "$COOKIE" -c "$COOKIE" -H 'Content-Type: application/json' \
  -d '{"montant":400,"mode":"Especes"}' "$BASE/actes/ACTE…/encaissement"
```

Modes acceptés : `Especes`, `Mobile money`, `Cheque`. Un versement partiel doit laisser un reste à payer. Le reçu est `REC-` suivi de l’identifiant d’encaissement ; l’aperçu s’ouvre avec :

```bash
curl -b "$COOKIE" "$BASE/recus/ECS…/apercu"
```

## 6. Parcours des autres types d’acte

Un acte de résidence exige une résidence active :

```bash
post actes/residence '{"idPersonne":"PER…","dateActe":"2026-12-30","motif":"Dossier administratif"}'
get actes/ACR…/apercu
post actes/ACR…/visa '{}'
```

La certification a été créée dans la section précédente. Tester aussi la légalisation :

```bash
post actes/legalisation '{"idPersonne":"PER…","document":"Signature","signataire":"TEST-Signataire","objet":"TEST-Document","dateActe":"2026-12-30"}'
```

Pour un acte créé, `POST actes/{id}/annulation` doit l’annuler. Un acte déjà visé ne doit pas pouvoir être annulé. Une deuxième demande de visa doit également être refusée.

L’exonération nécessite le rôle `dg` et un motif :

```bash
post actes/legalisation '{"idPersonne":"PER…","document":"TEST","signataire":"TEST","motifExoneration":"Décision de test","dateActe":"2026-12-30"}'
```

Résultat attendu : montant égal à zéro et motif conservé. Avec un rôle autre que `dg`, la même demande doit renvoyer `403`.

## 7. Parcours naissance, mariage, déménagement et divorce

Ces scénarios demandent des personnes et des tarifs de test adaptés. Utiliser des dates cohérentes avec les résidences actuelles.

### Naissance

Créer l’acte sans `idPersonne`; l’enfant est créé au visa. `idLot` est facultatif : sans lot explicite, le service cherche le logement de la mère, puis celui du père.

```bash
post actes/naissance '{"nomEnfant":"TEST-ENFANT","prenomsEnfant":"Aina","sexe":"F","dateNaissance":"2026-12-01","idPere":"PER…","idMere":"PER…","dateActe":"2026-12-30"}'
post actes/ACN…/visa '{}'
get actes/ACN…
```

Après visa, vérifier `IDENFANT` dans le détail de l’acte et l’enfant dans la fiche de chaque parent.

### Mariage

L’époux doit être de sexe M, l’épouse de sexe F; les deux doivent être majeurs, vivants et non mariés. Au moins l’un doit avoir une résidence active. Pour un conjoint externe sans commune d’origine, fournir `communeOrigine`.

```bash
post actes/mariage '{"idEpoux":"PER…","idEpouse":"PER…","dateMariage":"2026-12-30","communeOrigine":"Antsirabe"}'
post actes/ACM…/visa '{}'
```

Vérifier l’état civil des deux personnes et leur lot courant. L’acte de mariage doit être visible dans les fiches des conjoints.

### Déménagement

Un déménagement interne de foyer se crée lot par lot. Le visa déplace aussi les enfants mineurs résidant avec le parent :

```bash
post lots/LOT-ORIGINE…/demenagement '{"idLotDestination":"LOT-DESTINATION…","dateDemenagement":"2026-12-30"}'
get actes
post actes/ACG…/visa '{}'
```

Pour un départ hors commune, omettre `idLotDestination` et fournir `communeDestination`.

### Divorce et décès

Le divorce exige un mariage visé et une référence de jugement :

```bash
post actes/divorce '{"idPersonne":"PER-EPOUX…","idMariage":"ACM…","refJugement":"TEST-JUG-01","dateJugement":"2026-12-30"}'
post actes/ACV…/visa '{}'
```

Le décès exige une personne vivante et une date de décès entre sa naissance et la date de l’acte :

```bash
post actes/deces '{"idPersonne":"PER…","dateDeces":"2026-12-30","dateActe":"2026-12-30"}'
post actes/ACD…/visa '{}'
```

Vérifier le statut vital, la clôture de résidence et l’état civil du conjoint si la personne était mariée.

## 8. Lectures, carte, dashboard et export

```bash
get actes
get mariages/dissolubles
get 'dashboard?du=2026-01-01&au=2026-12-30&pas=mois'
get 'dashboard?du=2026-01-01&au=2026-12-30&commune=COM…&fokotany=FKT…&lot=LOT…&type=TACERTIF&pas=jour'
curl -sS -b "$COOKIE" "$BASE/dashboard/export?du=2026-01-01&au=2026-12-30&commune=COM…&fokotany=FKT…&lot=LOT…&type=TACERTIF" -o commune-dashboard.csv
```

Contrôler que les reçus et les recettes du dashboard correspondent, que les filtres combinés réduisent les résultats, et que le CSV s’ouvre avec le séparateur `;`.

## 9. Refus à vérifier

Effectuer ces tentatives avec des données de test; elles ne doivent pas créer de ligne supplémentaire :

- créer deux communes du même nom sans tenir compte de la casse : `409`;
- créer deux fokotany du même nom dans une commune : `409`;
- créer deux lots du même numéro dans un fokotany : `409`;
- créer deux personnes avec le même CIN : `409`;
- créer une résidence qui chevauche une résidence active : `409`;
- ouvrir une résidence avant la naissance ou dans un lot inactif : `409`;
- viser un acte deux fois : le deuxième visa doit être refusé;
- payer un acte non visé ou payer plus que son reste : `409`;
- attribuer chef de foyer à une personne qui n’habite pas le lot : `409`;
- créer un acte pour une personne décédée : `409`;
- créer un mariage avec un conjoint mineur, déjà marié ou parent proche : `409`;
- avec le cookie `caisse`, tenter `POST actes/certification` : `403`;
- envoyer `GET references` sans cookie : `401`.

## 10. Si un test échoue

Conserver l’URL, le corps JSON envoyé, le statut HTTP et le message JSON. Pour les erreurs `500`, lire la fin du journal WildFly :

```bash
docker exec wildfly10 sh -lc 'tail -n 120 /opt/jboss/wildfly/standalone/log/server.log'
```

Ne pas exécuter `database/commune-schema.sql` : les tables Commune sont déjà installées dans le schéma Oracle de ce projet. Les créations de test restent dans la base; préfixer les noms par `TEST-` et utiliser des CIN distincts.
