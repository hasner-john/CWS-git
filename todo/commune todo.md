# TODO : refaire le projet « Gestion Commune » en Java 8

Ce document sert à refaire le **backend** (SQL, modèles, règles métier, web service) avec **Java 8**
et le **framework maison** (`ClassMAPTable`, `ClassEtat`, `CGenUtil`, `UtilDB`, `Utilitaire`).
Il reprend les mêmes noms de classes, de tables et de fonctions que le projet d'origine.

---

## 1. Le besoin

Application d'administration d'une **commune de Madagascar** :
fokotany, logements (lots), habitants, **actes administratifs payants**, **carte (SIG)** et **tableau de bord financier**.

```
COMMUNE 1—n FOKOTANY 1—n LOT 1—n RESIDENCE n—1 PERSONNE
FOKOTANY 1—n POINT_FOKOTANY (contour)
PERSONNE 1—n ACTE_xxx        ACTE_xxx 1—n ENCAISSEMENT
TYPE_ACTE 1—n TARIF_ACTE
```

### Décisions validées (à ne pas remettre en cause)

1. **Foyer = lot** : « fiche foyer » et « lot » sont la même entité (logement + occupants + chef de foyer).
2. **Une personne n'a qu'un seul lot actif**. L'historique est conservé.
3. Table **`CM_RESIDENCE`** : `IDPERSONNE`, `IDLOT`, `DATEDEBUT`, `DATEFIN`. **`DATEFIN` vide = la personne y habite.**
4. Un **déménagement ferme l'ancienne ligne** (date de fin = date de début de la nouvelle) et **ouvre une nouvelle ligne**, dans la même transaction.
5. Les actes sont **rattachés au lieu de résidence à la délivrance** (`IDFOKOTANY` et `IDLOT` figés dans l'acte). Le dashboard reste exact si la personne déménage ensuite.
6. Le **prix** vient de la grille `CM_TARIF_ACTE` (tarif en vigueur à la date de l'acte). Il est **figé** dans `MONTANT`. L'agent ne peut pas le modifier.
7. **Exonération** (prix à 0) : réservée à l'administrateur (`dg`), avec un motif obligatoire.
8. **Un acte visé est définitif.** Seul un acte créé peut être annulé ou modifié.
9. **Paiement partiel ou différé** : plusieurs encaissements par acte. Reste à payer = montant − somme des encaissements.
10. **Mariage avec un époux externe** : le mariage et le déménagement externe entrant sont facturés chacun à son propre prix.
11. **Enfants mineurs (moins de 18 ans)** : ils suivent automatiquement leur parent qui déménage, s'ils sont dans le même lot.
12. Une personne **externe à la commune** peut être enregistrée (`ESTEXTERNE=1`) sans lot actif tant qu'elle n'a pas emménagé.
13. Plusieurs communes sont possibles. Chaque fokotany appartient à une commune.
14. **Pas de reprise de données** : la base démarre vide. Les utilisateurs et rôles existent déjà.
15. Pas de suppression physique : `ETAT` pour les actes, `ACTIF` pour lots et fokotany.
16. Application réservée aux agents de la commune (pas de portail citoyen).

---

## 2. Technique

| Sujet | Choix |
|---|---|
| Langage | **Java 8** : pas de `var`, `List.of`, records, blocs texte ni `switch` expression. Lambdas et `try-with-resources` autorisés. |
| Serveur | WildFly, JAX-RS (`javax.ws.rs`) et `javax.json`, comme `VenteResource` |
| Base | Oracle (schéma existant). Toutes les nouvelles tables sont préfixées **`CM_`**. |
| Persistance | Framework maison avec les mêmes noms (voir section 3) |
| Dates | `java.sql.Date` dans les modèles, `LocalDate` pour les calculs |
| Montants | `double`, colonnes `NUMBER(18,2)` |
| Transactions | `CommuneUtil.transaction(c -> ...)` : `UtilDB().GetConn()`, `setAutoCommit(false)`, commit/rollback/close |

Tables **déjà présentes** à ne pas recréer : `UTILISATEUR`, `PARAMCRYPT`, `MENUDYNAMIQUE`, `USERMENU`, `HISTORIQUE`.

### Valeurs normalisées (sans accent, en minuscules)

| Colonne | Valeurs |
|---|---|
| `ETAT` | 0 annulé, 1 créé, 11 visé |
| `ETATCIVIL` | `celibataire`, `marie`, `divorce`, `veuf` |
| `STATUTVITAL` | `vivant`, `decede` |
| `SEXE` | `M`, `F` |
| `TYPEDEMENAGEMENT` | `INTERNE_LOT`, `INTERNE_FOKOTANY`, `EXTERNE_ENTRANT`, `EXTERNE_SORTANT` |
| Rôles (`UTILISATEUR.IDROLE`) | `dg` (administrateur), `maire`, `etatcivil`, `caisse`, `lecteur`, `cheffkt` |
| Types d'actes | `TANAIS`, `TADECES`, `TAMARIAGE`, `TADIVORCE`, `TARESIDENCE`, `TACERTIF`, `TALEGAL`, `TADEMENAG` |

Ces identifiants sont écrits en dur dans les vues SQL : ils doivent être identiques dans le Java.

---

## 3. Pièges du framework Java (à lire avant de coder)

| Constat | Conséquence |
|---|---|
| `ClassEtat.annulerObject` appelle **`controleAnnule`**, alors que `annuler` appelle **`controleAnnuler`** | `ActeBase` surcharge **les deux** avec la même règle (« seulement si créé ») |
| `ClassEtat.annulerObject` ne vérifie pas l'état en base | Verrouiller la ligne (`SELECT ... FOR UPDATE`) puis relire `ETAT` |
| `validerObject` n'empêche pas un double visa | `ActeBase.validerObject` verrouille et relit `ETAT` avant : sinon la naissance créerait deux enfants |
| `getById` passe par `makeWhere` : **tout champ `String` renseigné devient un filtre `LIKE`** | Aucun `String` avec valeur par défaut dans les modèles. Appeler `new Xxx().getById(id, null, c)` sur un objet vide. |
| `makeWhere` ignore les `double` et `int` | Un `double` ou `int` renseigné n'est jamais un filtre |
| `double` et `int` ne peuvent pas être null | Latitude et longitude à `0` signifient « lot non placé ». `idAgent` est un `int`. |
| `ETATCIVIL` et `STATUTVITAL` ont une valeur par défaut | Les fixer dans `controler`, jamais dans le champ |
| Pas de champ hors table dans un modèle | Les données hors table (ex. origine du conjoint externe) sont enregistrées **avant** l'acte par une méthode statique |
| `insertToTableWithHisto` écrit dans `HISTORIQUE` | Le paramètre `u` doit être le **`REFUSER`** de la session (id valide) |
| Les propriétés `iduser`/`etat` du framework | Vérifier que `ListeColonneTable.getChampBase` ignore les champs absents de la table |
| `ClassMere` / `ClassFille` | **Non utilisés** : un acte n'a pas de lignes |

### Convention des identifiants

`preparePk("PREFIXE", "GETSEQxxx")` puis `makePK(c)` donne préfixe + séquence sur 6 chiffres.
Les préfixes sont : `COM`, `FKT`, `PFK`, `LOT`, `PER`, `RSD`, `TRF`, `ECS`, `ACN`, `ACD`, `ACM`, `ACV`, `ACR`, `ACC`, `ACL`, `ACG`.
Le préfixe de l'acte sert à retrouver sa classe (`ActeBase.charger`).

---

## 4. Arborescence

```
commune/            métier : modèles, constantes, services
  CommuneException, AccesRefuseException, ConstanteCommune, CommuneUtil
  Commune, Fokotany, PointFokotany, Lot, Personne, Residence, TarifActe, Foyer, Encaissement
  ActeBase, ActeResidence, ActeCertification, ActeLegalisation,
  ActeNaissance, ActeDeces, ActeDemenagement, ActeMariage, ActeDivorce
  Fiches, Carte, Dashboard, Apercus      (lectures)
rest/commune/       web service
  CommuneApi, CommuneSession, Rest, BaseResource, SecurityFilter, Dto
  AuthResource, ReferenceResource, CommuneResource, FokotanyResource, LotResource, PersonneResource,
  ResidenceResource, ActeResource, RecuResource, MariageResource, TarifResource, CarteResource, DashboardResource
```

---

## 5. SQL complet (à exécuter dans l'ordre, connecté au schéma existant)

Vérification préalable (ne doit rien retourner) :

```sql
SELECT object_name, object_type FROM user_objects WHERE object_name LIKE '%CM\_%' ESCAPE '\';
```

### 5.1 Tables

```sql
CREATE TABLE CM_COMMUNE (ID VARCHAR2(50) PRIMARY KEY, NOM VARCHAR2(200) NOT NULL, REGION VARCHAR2(100),
  DISTRICT VARCHAR2(100), ADRESSE VARCHAR2(250), MAIRE VARCHAR2(200));

CREATE TABLE CM_FOKOTANY (ID VARCHAR2(50) PRIMARY KEY, IDCOMMUNE VARCHAR2(50) NOT NULL REFERENCES CM_COMMUNE,
  NOM VARCHAR2(200) NOT NULL, CODE VARCHAR2(30), CHEFFOKOTANY VARCHAR2(200), ACTIF NUMBER(1) DEFAULT 1);

CREATE TABLE CM_POINT_FOKOTANY (ID VARCHAR2(50) PRIMARY KEY, IDFOKOTANY VARCHAR2(50) NOT NULL REFERENCES CM_FOKOTANY,
  ORDRE NUMBER NOT NULL, LATITUDE NUMBER(10,7), LONGITUDE NUMBER(10,7));

CREATE TABLE CM_PERSONNE (ID VARCHAR2(50) PRIMARY KEY, NOM VARCHAR2(200) NOT NULL, PRENOMS VARCHAR2(250),
  SEXE VARCHAR2(1), DATENAISSANCE DATE, LIEUNAISSANCE VARCHAR2(200), NATIONALITE VARCHAR2(100),
  PROFESSION VARCHAR2(150), NUMEROCIN VARCHAR2(20) UNIQUE, DATEDELIVRANCECIN DATE, LIEUDELIVRANCECIN VARCHAR2(200),
  IDPERE VARCHAR2(50) REFERENCES CM_PERSONNE, IDMERE VARCHAR2(50) REFERENCES CM_PERSONNE,
  NOMPERE VARCHAR2(250), NOMMERE VARCHAR2(250), ETATCIVIL VARCHAR2(20) DEFAULT 'celibataire',
  STATUTVITAL VARCHAR2(20) DEFAULT 'vivant', DATEDECES DATE, TELEPHONE VARCHAR2(50), PHOTO VARCHAR2(250),
  ESTEXTERNE NUMBER(1) DEFAULT 0, COMMUNEORIGINE VARCHAR2(200), DATECREATION DATE DEFAULT SYSDATE);

CREATE TABLE CM_LOT (ID VARCHAR2(50) PRIMARY KEY, IDFOKOTANY VARCHAR2(50) NOT NULL REFERENCES CM_FOKOTANY,
  NUMEROLOT VARCHAR2(50) NOT NULL, ADRESSE VARCHAR2(250), TYPELOGEMENT VARCHAR2(50),
  LATITUDE NUMBER(10,7), LONGITUDE NUMBER(10,7), IDCHEFFOYER VARCHAR2(50) REFERENCES CM_PERSONNE,
  ACTIF NUMBER(1) DEFAULT 1, UNIQUE (IDFOKOTANY, NUMEROLOT));

-- = table « ADRESSE » : idpersonne, idlot, datedebut, datefin (vide = y habite)
CREATE TABLE CM_RESIDENCE (ID VARCHAR2(50) PRIMARY KEY, IDPERSONNE VARCHAR2(50) NOT NULL REFERENCES CM_PERSONNE,
  IDLOT VARCHAR2(50) NOT NULL REFERENCES CM_LOT, DATEDEBUT DATE NOT NULL, DATEFIN DATE,
  MOTIF VARCHAR2(250), IDACTE VARCHAR2(50), CHECK (DATEFIN IS NULL OR DATEFIN >= DATEDEBUT));

CREATE TABLE CM_TYPE_ACTE (ID VARCHAR2(50) PRIMARY KEY, VAL VARCHAR2(100), DESCE VARCHAR2(250));
CREATE TABLE CM_TARIF_ACTE (ID VARCHAR2(50) PRIMARY KEY, IDTYPEACTE VARCHAR2(50) NOT NULL REFERENCES CM_TYPE_ACTE,
  PRIX NUMBER(18,2) NOT NULL CHECK (PRIX >= 0), DATEDEBUT DATE NOT NULL, DATEFIN DATE);
CREATE TABLE CM_COMPTEUR_ACTE (IDTYPEACTE VARCHAR2(50) REFERENCES CM_TYPE_ACTE, ANNEE NUMBER(4),
  DERNIER NUMBER DEFAULT 0, PRIMARY KEY (IDTYPEACTE, ANNEE));
CREATE TABLE CM_ENCAISSEMENT (ID VARCHAR2(50) PRIMARY KEY, IDACTE VARCHAR2(50) NOT NULL,
  IDTYPEACTE VARCHAR2(50) REFERENCES CM_TYPE_ACTE, MONTANT NUMBER(18,2) CHECK (MONTANT > 0),
  DATYPAIEMENT DATE NOT NULL, MODEPAIEMENT VARCHAR2(30), NUMERORECU VARCHAR2(50) UNIQUE,
  IDFOKOTANY VARCHAR2(50), IDLOT VARCHAR2(50), IDAGENT NUMBER);
CREATE TABLE CM_USER_FOKOTANY (REFUSER NUMBER REFERENCES UTILISATEUR,
  IDFOKOTANY VARCHAR2(50) REFERENCES CM_FOKOTANY, PRIMARY KEY (REFUSER, IDFOKOTANY));
```

### 5.2 Les huit tables d'actes (colonnes communes, puis spécifiques)

```sql
BEGIN
  FOR t IN (SELECT COLUMN_VALUE n FROM TABLE(sys.odcivarchar2list('NAISSANCE','DECES','MARIAGE','DIVORCE',
            'RESIDENCE','CERTIFICATION','LEGALISATION','DEMENAGEMENT'))) LOOP
    EXECUTE IMMEDIATE 'CREATE TABLE CM_ACTE_' || t.n || ' (ID VARCHAR2(50) PRIMARY KEY,
      NUMEROACTE VARCHAR2(50) UNIQUE, DATEACTE DATE NOT NULL, IDPERSONNE VARCHAR2(50) REFERENCES CM_PERSONNE,
      IDFOKOTANY VARCHAR2(50) REFERENCES CM_FOKOTANY, IDLOT VARCHAR2(50) REFERENCES CM_LOT,
      MONTANT NUMBER(18,2) DEFAULT 0, EXONERE NUMBER(1) DEFAULT 0, MOTIFEXONERATION VARCHAR2(500),
      ETAT NUMBER DEFAULT 1, IDAGENT NUMBER, OBSERVATIONS VARCHAR2(4000))';
  END LOOP;
END;
/
ALTER TABLE CM_ACTE_NAISSANCE ADD (IDENFANT VARCHAR2(50), NOMENFANT VARCHAR2(200), PRENOMSENFANT VARCHAR2(250),
  SEXE VARCHAR2(1), DATENAISSANCE DATE, LIEUNAISSANCE VARCHAR2(200), HEURENAISSANCE VARCHAR2(5),
  IDPERE VARCHAR2(50), IDMERE VARCHAR2(50), DECLARANT VARCHAR2(250), TEMOIN1 VARCHAR2(250), TEMOIN2 VARCHAR2(250));
ALTER TABLE CM_ACTE_DECES ADD (DATEDECES DATE, HEUREDECES VARCHAR2(5), LIEUDECES VARCHAR2(200),
  CAUSE VARCHAR2(500), DECLARANT VARCHAR2(250));
ALTER TABLE CM_ACTE_MARIAGE ADD (IDEPOUX VARCHAR2(50), IDEPOUSE VARCHAR2(50), DATEMARIAGE DATE,
  LIEUCELEBRATION VARCHAR2(200), REGIME VARCHAR2(100), TEMOIN1 VARCHAR2(250), TEMOIN2 VARCHAR2(250),
  TEMOIN3 VARCHAR2(250), TEMOIN4 VARCHAR2(250), OFFICIER VARCHAR2(250));
ALTER TABLE CM_ACTE_DIVORCE ADD (IDMARIAGE VARCHAR2(50) REFERENCES CM_ACTE_MARIAGE,
  REFJUGEMENT VARCHAR2(100), DATEJUGEMENT DATE);
ALTER TABLE CM_ACTE_RESIDENCE ADD (DUREE VARCHAR2(50), MOTIF VARCHAR2(250));
ALTER TABLE CM_ACTE_CERTIFICATION ADD (TYPEDOCUMENT VARCHAR2(50), REFDOCUMENT VARCHAR2(100), NOMFICHIER VARCHAR2(250));
ALTER TABLE CM_ACTE_LEGALISATION ADD (DOCUMENT VARCHAR2(250), SIGNATAIRE VARCHAR2(250), OBJET VARCHAR2(500));
ALTER TABLE CM_ACTE_DEMENAGEMENT ADD (TYPEDEMENAGEMENT VARCHAR2(30), IDLOTORIGINE VARCHAR2(50),
  IDLOTDESTINATION VARCHAR2(50), COMMUNEORIGINE VARCHAR2(200), COMMUNEDESTINATION VARCHAR2(200),
  DATEDEMENAGEMENT DATE);
```

### 5.3 Séquences, fonctions `GETSEQ`, index

```sql
BEGIN
  FOR t IN (SELECT COLUMN_VALUE n FROM TABLE(sys.odcivarchar2list('COMMUNE','FOKOTANY','POINT_FOKOTANY','LOT',
            'PERSONNE','RESIDENCE','TARIF_ACTE','ENCAISSEMENT','ACTE_NAISSANCE','ACTE_DECES','ACTE_MARIAGE',
            'ACTE_DIVORCE','ACTE_RESIDENCE','ACTE_CERTIFICATION','ACTE_LEGALISATION','ACTE_DEMENAGEMENT'))) LOOP
    EXECUTE IMMEDIATE 'CREATE SEQUENCE SEQCM_' || t.n;
    EXECUTE IMMEDIATE 'CREATE FUNCTION GETSEQCM_' || t.n || ' RETURN NUMBER IS r NUMBER;
      BEGIN SELECT SEQCM_' || t.n || '.NEXTVAL INTO r FROM DUAL; RETURN r; END;';
  END LOOP;
END;
/
-- UNE seule résidence active par personne (les lignes terminées ne sont pas indexées)
CREATE UNIQUE INDEX UX_CM_RESIDENCE_ACTIVE ON CM_RESIDENCE (CASE WHEN DATEFIN IS NULL THEN IDPERSONNE END);
CREATE INDEX IX_CM_PERSONNE_NOM ON CM_PERSONNE (UPPER(NOM), UPPER(PRENOMS));
CREATE INDEX IX_CM_RESIDENCE_LOT ON CM_RESIDENCE (IDLOT);
CREATE INDEX IX_CM_ENCAISSEMENT ON CM_ENCAISSEMENT (DATYPAIEMENT, IDFOKOTANY, IDLOT);
```

La fonction du modèle est `"GETSEQ" + getNomTable()`, par exemple `GETSEQCM_ACTE_NAISSANCE`.

### 5.4 Vues

```sql
CREATE VIEW V_CM_PERSONNE_LOT AS
SELECT p.*, r.IDLOT, l.NUMEROLOT, l.ADRESSE, l.IDFOKOTANY, f.NOM FOKOTANYLIB
FROM CM_PERSONNE p LEFT JOIN CM_RESIDENCE r ON r.IDPERSONNE=p.ID AND r.DATEFIN IS NULL
LEFT JOIN CM_LOT l ON l.ID=r.IDLOT LEFT JOIN CM_FOKOTANY f ON f.ID=l.IDFOKOTANY;

CREATE VIEW V_CM_HISTORIQUE_LOGEMENT AS
SELECT r.*, l.NUMEROLOT, l.ADRESSE, l.IDFOKOTANY, f.NOM FOKOTANYLIB
FROM CM_RESIDENCE r JOIN CM_LOT l ON l.ID=r.IDLOT JOIN CM_FOKOTANY f ON f.ID=l.IDFOKOTANY;

CREATE VIEW V_CM_LOT_OCCUPANTS AS
SELECT p.ID, p.NOM, p.PRENOMS, p.SEXE, p.DATENAISSANCE, r.IDLOT, l.IDFOKOTANY, r.DATEDEBUT,
  CASE WHEN l.IDCHEFFOYER=p.ID THEN 1 ELSE 0 END ESTCHEF
FROM CM_RESIDENCE r JOIN CM_PERSONNE p ON p.ID=r.IDPERSONNE JOIN CM_LOT l ON l.ID=r.IDLOT
WHERE r.DATEFIN IS NULL;

CREATE VIEW V_CM_ACTE AS
SELECT 'TANAIS' IDTYPEACTE, ID, NUMEROACTE, DATEACTE, IDPERSONNE, IDFOKOTANY, IDLOT, MONTANT, ETAT FROM CM_ACTE_NAISSANCE
UNION ALL SELECT 'TADECES', ID, NUMEROACTE, DATEACTE, IDPERSONNE, IDFOKOTANY, IDLOT, MONTANT, ETAT FROM CM_ACTE_DECES
UNION ALL SELECT 'TAMARIAGE', ID, NUMEROACTE, DATEACTE, IDPERSONNE, IDFOKOTANY, IDLOT, MONTANT, ETAT FROM CM_ACTE_MARIAGE
UNION ALL SELECT 'TADIVORCE', ID, NUMEROACTE, DATEACTE, IDPERSONNE, IDFOKOTANY, IDLOT, MONTANT, ETAT FROM CM_ACTE_DIVORCE
UNION ALL SELECT 'TARESIDENCE', ID, NUMEROACTE, DATEACTE, IDPERSONNE, IDFOKOTANY, IDLOT, MONTANT, ETAT FROM CM_ACTE_RESIDENCE
UNION ALL SELECT 'TACERTIF', ID, NUMEROACTE, DATEACTE, IDPERSONNE, IDFOKOTANY, IDLOT, MONTANT, ETAT FROM CM_ACTE_CERTIFICATION
UNION ALL SELECT 'TALEGAL', ID, NUMEROACTE, DATEACTE, IDPERSONNE, IDFOKOTANY, IDLOT, MONTANT, ETAT FROM CM_ACTE_LEGALISATION
UNION ALL SELECT 'TADEMENAG', ID, NUMEROACTE, DATEACTE, IDPERSONNE, IDFOKOTANY, IDLOT, MONTANT, ETAT FROM CM_ACTE_DEMENAGEMENT;

CREATE VIEW V_CM_ACTE_SOLDE AS
SELECT a.*, NVL(e.PAYE,0) PAYE, CASE WHEN a.ETAT=0 THEN 0 ELSE a.MONTANT-NVL(e.PAYE,0) END RESTE,
  CASE WHEN a.ETAT=0 THEN 'annulé' WHEN NVL(e.PAYE,0)>=a.MONTANT THEN 'soldé'
       WHEN NVL(e.PAYE,0)=0 THEN 'non payé' ELSE 'partiel' END STATUT
FROM V_CM_ACTE a LEFT JOIN (SELECT IDACTE, SUM(MONTANT) PAYE FROM CM_ENCAISSEMENT GROUP BY IDACTE) e
  ON e.IDACTE=a.ID;
```

### 5.5 Données de base

Tarifs **provisoires** (à remplacer par la vraie grille de la commune) :

```sql
INSERT ALL
  INTO CM_TYPE_ACTE (ID,VAL) VALUES ('TANAIS','Naissance')
  INTO CM_TYPE_ACTE (ID,VAL) VALUES ('TADECES','Décès')
  INTO CM_TYPE_ACTE (ID,VAL) VALUES ('TAMARIAGE','Mariage')
  INTO CM_TYPE_ACTE (ID,VAL) VALUES ('TADIVORCE','Divorce')
  INTO CM_TYPE_ACTE (ID,VAL) VALUES ('TARESIDENCE','Résidence')
  INTO CM_TYPE_ACTE (ID,VAL) VALUES ('TACERTIF','Certification')
  INTO CM_TYPE_ACTE (ID,VAL) VALUES ('TALEGAL','Légalisation')
  INTO CM_TYPE_ACTE (ID,VAL) VALUES ('TADEMENAG','Déménagement')
SELECT 1 FROM DUAL;

INSERT INTO CM_TARIF_ACTE (ID, IDTYPEACTE, PRIX, DATEDEBUT)
SELECT 'TRF'||LPAD(GETSEQCM_TARIF_ACTE,6,'0'), ID, 1000, DATE '2026-01-01' FROM CM_TYPE_ACTE;

INSERT INTO CM_COMMUNE (ID, NOM) VALUES ('COM'||LPAD(GETSEQCM_COMMUNE,6,'0'), 'Nom de la commune');
COMMIT;
```

Compte de test chef de fokotany (le mot de passe « test » est stocké chiffré `paop`) :

```sql
INSERT INTO UTILISATEUR (REFUSER,LOGINUSER,PWDUSER,NOMUSER,IDROLE)
VALUES (990002,'cheffkt','paop','Chef fokotany','cheffkt');
INSERT INTO PARAMCRYPT (ID,NIVEAU,CROISSANTE,IDUTILISATEUR) VALUES ('CMCRY2',4,1,'990002');
-- après création du fokotany :
INSERT INTO CM_USER_FOKOTANY SELECT 990002, ID FROM CM_FOKOTANY WHERE NOM='Ankadifotsy';
COMMIT;
```

### Tâches SQL

- [ ] Vérifier qu'aucun objet `CM_` n'existe, puis exécuter 5.1 à 5.4 sans erreur `ORA-`.
- [ ] Exécuter 5.5, puis contrôler : `SELECT t.VAL, a.PRIX FROM CM_TYPE_ACTE t LEFT JOIN CM_TARIF_ACTE a ON a.IDTYPEACTE=t.ID;` doit donner 8 lignes.
- [ ] Vérifier que la table `HISTORIQUE` du framework existe.
- [ ] Tester l'index unique : deux `INSERT` de résidence avec `DATEFIN` vide pour la même personne, le second doit échouer.
- [ ] Obtenir la vraie grille tarifaire, la liste des communes et fokotany, les contours et coordonnées.

---

## 6. Rôles et sécurité

| Rôle | Droits |
|---|---|
| `dg` | Tout, y compris communes, tarifs, exonération et dashboard |
| `etatcivil` | Fokotany, lots, personnes, résidences, tous les actes (création, visa, annulation, encaissement) |
| `caisse` | Consultation et **encaissement** uniquement |
| `maire`, `lecteur` | Consultation et dashboard |
| `cheffkt` | **Lecture seule** de son fokotany : lots, personnes, carte (`CM_USER_FOKOTANY`) |

### Règles d'accès (`BaseResource` et `SecurityFilter`)

- Pas de session : **401**. Rôle insuffisant : **403** (`AccesRefuseException`). Règle métier violée : **409** (`CommuneException`). Autre erreur : **500** (détail dans `server.log`, jamais renvoyé au client).
- `exiger()` : `dg` ou `etatcivil`. `exigerCaisse()` : `caisse`, sinon `exiger()`. `exigerAdmin()` : `dg`.
- `chef()` renvoie le `REFUSER` du chef de fokotany, sinon `null`. Les requêtes ajoutent :

```sql
AND (? IS NULL OR f.ID IN (SELECT IDFOKOTANY FROM CM_USER_FOKOTANY WHERE REFUSER=?))
```
  avec `chef()` passé **deux fois** en paramètre.
- Le `cheffkt` accède seulement en `GET` à `carte/*`, `references`, `lots`, `lots/{id}`, `personnes`, `personnes/{id}`. Pour une fiche, vérifier que l'id est dans son fokotany. `personnes/options` lui est refusé.
- Le dashboard est réservé à `dg`, `maire` et `lecteur`.
- Les données saisies ne vont jamais dans le SQL : toujours des paramètres `?`. Le nom de table d'un filtre vient d'une liste fermée.
- Les textes affichés dans les pages HTML passent par `h(...)`.
- Les cellules du CSV commençant par `= + - @` sont préfixées par `'`.

### Authentification

- [ ] Login : `UTILISATEUR` (`UPPER(LOGINUSER)=UPPER(?)`) + `PARAMCRYPT` (`NIVEAU`, `CROISSANTE`, `IDUTILISATEUR=REFUSER`), comparaison avec `Utilitaire.cryptWord(passe, niveau, croissante)`.
- [ ] Refuser identifiant ou mot de passe vide, ou mot de passe égal à `%`.
- [ ] Refuser un rôle absent de la liste (`dg`, `maire`, `etatcivil`, `caisse`, `lecteur`, `cheffkt`).
- [ ] La session contient `login`, `ref`, `nom`, `role`. L'attribut ERP `u` (`UserEJB`) est reconnu aussi.
- [ ] Le paramètre `u` passé au framework est le `REFUSER`.

---

## 7. Règles de gestion détaillées, classe par classe

### 7.1 `CommuneUtil` (équivalent de `CinemaUtil`)

- [ ] `transaction(c -> ...)`, `lecture(c -> ...)`
- [ ] `lire`, `premier`, `valeur`, `executer` : SQL avec `?`, `Connection` nulle autorisée (ouverte puis fermée sur place)
- [ ] `texte`, `nombre`, `date`, `has`, `jour` : lecture d'une ligne `Map<String,Object>` (clés en **MAJUSCULES**)
- [ ] `vide`, `nul`, `requis` (message « X obligatoire »), `jourSql`, `fr`, `h`, `obj`
- [ ] `PERIM` : la clause de périmètre du chef de fokotany

### 7.2 `Commune`
- [ ] Préfixe `COM`, `GETSEQCM_COMMUNE`. Nom obligatoire.
- [ ] **Nom unique** (insensible à la casse) : « Cette commune existe déjà ».

### 7.3 `Fokotany`
- [ ] Préfixe `FKT`. Commune et nom obligatoires.
- [ ] La commune doit exister (verrou `FOR UPDATE`).
- [ ] Nom unique **dans la commune**. `actif` à 1 par défaut.

### 7.4 `PointFokotany`
- [ ] Préfixe `PFK`. Méthode `remplacer(idFokotany, double[][] points, u, c)` : **au moins 3 points**, chaque point est `[lat, lng]`.
- [ ] Verrouiller le fokotany, supprimer les anciens points, recréer avec `ORDRE` 1..n.

### 7.5 `Lot`
- [ ] Préfixe `LOT`. Fokotany et numéro obligatoires. Numéro enregistré en **majuscules**.
- [ ] Le fokotany doit exister et être actif. Numéro **unique par fokotany**.
- [ ] Latitude et longitude **ensemble ou aucune** (0 et 0 = non placé). Plages : latitude −90..90, longitude −180..180.
- [ ] Le **chef de foyer** doit résider dans ce lot (résidence sans date de fin).
- [ ] `designerChef(idPersonne, u, c)` : la personne doit avoir un logement actuel.

### 7.6 `Personne`
- [ ] Préfixe `PER`. Nom obligatoire (stocké en majuscules). Sexe **M ou F**.
- [ ] Date de naissance non future.
- [ ] **CIN unique** si renseigné.
- [ ] Père : sexe M. Mère : sexe F. Ils doivent exister, ne pas être la personne elle-même, et être **nés avant l'enfant**.
- [ ] Défauts posés dans `controler` : `etatCivil='celibataire'`, `statutVital='vivant'`, `dateCreation=aujourd'hui`.
- [ ] `estExterne` à 1 pour une personne hors commune sans logement.

### 7.7 `Residence`
- [ ] Préfixe `RSD`. Toutes les méthodes verrouillent la personne (`FOR UPDATE`).
- [ ] **`ouvrir(idPersonne, idLot, date, motif, idActe, u, c)`**
  - personne existante et vivante ;
  - date : ni future, ni avant la naissance ;
  - lot existant et actif ;
  - **pas de chevauchement** : aucune résidence avec `DATEFIN` vide ou postérieure à la date ;
  - met `ESTEXTERNE=0`.
- [ ] **`cloturer(idPersonne, date, u, c)`**
  - une résidence active doit exister ;
  - date : ni future, ni avant `DATEDEBUT` ;
  - si la personne était chef de foyer du lot : `IDCHEFFOYER=NULL`.
- [ ] **`changerLot(...)`**
  - refuser si la personne habite déjà ce lot ;
  - clôturer l'ancienne résidence **à la date de début de la nouvelle** (si elle existe) ;
  - ouvrir la nouvelle, le tout dans la transaction de l'appelant.
- [ ] **`deplacerAvecEnfants(idParent, idLot, date, motif, idActe, u, c)`** :
  - enfants = personnes dont `IDPERE` ou `IDMERE` est le parent, **dans le même lot d'origine**, mineures (`DATENAISSANCE > ADD_MONTHS(date, -216)`, soit moins de 18 ans) ;
  - liste calculée **avant** de déplacer le parent, puis `changerLot` pour le parent et chaque enfant.

### 7.8 `TarifActe`
- [ ] Préfixe `TRF`. `definir(idType, prix, debut, u, c)` : type existant (verrou), prix ≥ 0, date obligatoire.
- [ ] Refuser s'il existe déjà un tarif commençant **à cette date ou après**.
- [ ] Fermer le tarif précédent : `DATEFIN = debut − 1 jour` (là où `DATEFIN` est vide ou ≥ début), puis insérer.

### 7.9 `Foyer.demenager(idLot, destination, date, communeDestination, agent, c)`
- [ ] Crée **un acte de déménagement par occupant**, sans le viser.
- [ ] Exclut les mineurs dont un parent habite aussi le lot : ils suivent au visa.
- [ ] Erreur « Aucun occupant » si le lot est vide. Retourne le nombre d'actes créés.

### 7.10 `ActeBase` (extends `ClassEtat`), le cœur du système

Champs communs : `id`, `numeroActe`, `dateActe`, `idPersonne`, `idFokotany`, `idLot`, `montant`, `exonere`, `motifExoneration`, `etat`, `idAgent` (**int**), `observations`.

Méthodes à redéfinir par type : `typeActe()`, `prefixe()`, `exigeResidence()`, `accepteDecede()`, `verifierSpecifique(c)`, `verifierAvantVisa(c)`, `appliquerEffets(u, c)`, `fixerLieu(c)`, `verifierPersonne(c)`.

**Création (`controler`)**, dans cet ordre :
1. `etat = 1`. Date de l'acte = aujourd'hui par défaut, **jamais future**.
2. `verifierPersonne` : personne obligatoire et existante (verrou). **Une personne décédée est refusée**, sauf `accepteDecede()`.
3. `fixerLieu` : `IDLOT` et `IDFOKOTANY` pris dans la résidence active (`V_CM_PERSONNE_LOT`).
4. Si `exigeResidence()` et pas de lot : « Cette personne n'a pas de résidence active ».
5. `verifierSpecifique`.
6. **Prix** : si `exonere=1` → motif obligatoire, montant 0. Sinon le tarif en vigueur à la date de l'acte (`DATEDEBUT <= date` et `DATEFIN` vide ou `>= date`, le plus récent). Aucun tarif : « Aucun tarif en vigueur ».
7. **Numérotation** `PREFIXE-ANNEE-000001` : verrouiller la ligne du type dans `CM_TYPE_ACTE` (`FOR UPDATE`), puis `UPDATE CM_COMPTEUR_ACTE ... DERNIER+1`. Si 0 ligne modifiée, `INSERT` avec 1. Le numéro est **sans trou**, par type et par année.

**Modification, visa, annulation**

- [ ] `exigerCree(c)` : verrouille la ligne de l'acte puis relit `ETAT`, qui doit valoir **1**.
- [ ] `updateObject`, `controleAnnule` **et** `controleAnnuler` appellent `exigerCree`.
- [ ] `validerObject` : `exigerCree` → `verifierAvantVisa` (par défaut `verifierPersonne`) → `super.validerObject` → `appliquerEffets`.
- [ ] `charger(id, c)` : le préfixe de l'id donne la classe (`ACR`, `ACC`, `ACL`, `ACN`, `ACD`, `ACG`, `ACM`, `ACV`).
- [ ] `delivrer(id, verse, mode, u, c)` : visa, puis si `verse > 0` un encaissement **dans la même transaction**.

### 7.11 `Encaissement`
- [ ] Préfixe `ECS`. Le **numéro de reçu** est `REC-` + id.
- [ ] `encaisser(idActe, montant, mode, u, c)` : verrouiller l'acte et lire `V_CM_ACTE_SOLDE`.
- [ ] L'acte doit être **visé** (11). Montant arrondi à 2 décimales, **> 0 et ≤ reste à payer**.
- [ ] Copier `IDFOKOTANY` et `IDLOT` de l'acte (base du dashboard). Date de paiement = aujourd'hui. Plusieurs encaissements possibles.
- [ ] Mode : Espèces, Mobile money ou Chèque. `idAgent` est un entier.

### 7.12 Les actes

| Acte | Préfixe, table | Règles |
|---|---|---|
| **Résidence** | `ACR`, `CM_ACTE_RESIDENCE` | Résidence active exigée. Durée calculée depuis `DATEDEBUT` de la résidence : « X an(s) Y mois ». Si la date de l'acte précède l'entrée : erreur. **Avant le visa** : la personne doit toujours habiter le même lot. |
| **Certification** | `ACC`, `CM_ACTE_CERTIFICATION` | Type de document (CIN, Taratasy) et référence obligatoires. |
| **Légalisation** | `ACL`, `CM_ACTE_LEGALISATION` | Document et signataire obligatoires. Objet facultatif. |
| **Naissance** | `ACN`, `CM_ACTE_NAISSANCE` | Voir 7.13 |
| **Décès** | `ACD`, `CM_ACTE_DECES` | Voir 7.14 |
| **Déménagement** | `ACG`, `CM_ACTE_DEMENAGEMENT` | Voir 7.15 |
| **Mariage** | `ACM`, `CM_ACTE_MARIAGE` | Voir 7.16 |
| **Divorce** | `ACV`, `CM_ACTE_DIVORCE` | Voir 7.17 |

### 7.13 `ActeNaissance`
- [ ] L'enfant **n'existe pas** avant le visa : `verifierPersonne` ne fait rien.
- [ ] Lot : celui choisi, sinon celui de la **mère**, sinon celui du **père**. Sans lot, l'enfant sera externe. Le fokotany est celui du lot.
- [ ] Obligatoires : nom de l'enfant, sexe M/F, date de naissance **≤ date de l'acte**.
- [ ] **Au visa** : créer la `Personne` (parents, `estExterne=1` si pas de lot), ouvrir sa résidence à la date de naissance (motif « Naissance », `IDACTE` = l'acte), renseigner `IDENFANT` et `IDPERSONNE`, puis `updateToTable`.

### 7.14 `ActeDeces`
- [ ] La personne doit être vivante. Date de décès entre la naissance et la date de l'acte. **Un seul acte de décès non annulé par personne.**
- [ ] **Au visa** :
  - clôturer la résidence active à la date du décès (le chef de foyer est retiré) ;
  - si la personne est mariée : le conjoint passe `veuf`, via un mariage **visé** non dissous par un divorce **visé** ;
  - `statutVital='decede'` et `dateDeces`.
- [ ] Après le visa, avertir si le lot a encore des occupants et plus de chef de foyer.

### 7.15 `ActeDemenagement`
- [ ] Lot d'origine = lot actuel de la personne. Sans lot actuel mais avec destination, le lot de l'acte est la destination.
- [ ] Sans destination : origine obligatoire et commune de destination obligatoire, type **`EXTERNE_SORTANT`**.
- [ ] Destination = origine : erreur. Sans origine : commune d'origine obligatoire, type **`EXTERNE_ENTRANT`**.
- [ ] Sinon : même fokotany → `INTERNE_LOT`, fokotany différent → `INTERNE_FOKOTANY`.
- [ ] Date de déménagement ≤ date de l'acte.
- [ ] **Avant le visa** : le lot actuel de la personne doit être égal au lot d'origine de l'acte.
- [ ] **Au visa** : la personne **et ses enfants mineurs du même lot** suivent.
  - Sortant : clôture des résidences et `ESTEXTERNE=1`.
  - Autres cas : `changerLot` avec motif « Déménagement » et `IDACTE` = l'acte.
  - Entrant : renseigner `COMMUNEORIGINE`.

### 7.16 `ActeMariage`
Avant la création, `preparerOrigine(idEpoux, idEpouse, origine, c)` met `COMMUNEORIGINE` sur le conjoint externe sans logement.

- [ ] Époux (sexe M) et épouse (sexe F) obligatoires. Date du mariage obligatoire, **≤ date de l'acte**.
- [ ] Chacun : existant, de bon sexe, **vivant**, **pas déjà marié**.
- [ ] **Âge ≥ 18 ans** à la date du mariage (constante `AGE_MARIAGE`, à confirmer). La date de naissance est obligatoire.
- [ ] **L'un des deux doit résider dans la commune**, sinon refus. Le **lot commun** est celui choisi, sinon celui du conjoint résident. `idPersonne` = époux.
- [ ] Parenté interdite : l'un est parent de l'autre, ils ont un parent commun, ou un grand-parent de l'un est l'autre. Les oncles et tantes ne sont pas contrôlés (limite connue).
- [ ] Refuser s'il existe un autre mariage **créé** non visé pour l'un des deux.
- [ ] Conjoint sans logement : il doit être `estExterne=1` (sinon « Installez d'abord X dans un logement ») et avoir une **commune d'origine**.
- [ ] **Au visa**, tout est relu puis, dans la même transaction :
  - un conjoint résident ailleurs est déplacé avec ses enfants (`deplacerAvecEnfants`, motif « Mariage ») ;
  - un conjoint externe reçoit un **`ActeDemenagement` entrant créé puis visé**, facturé à son propre prix, **sans paiement automatique** ;
  - les deux passent en `ETATCIVIL='marie'`.

### 7.17 `ActeDivorce`
- [ ] Mariage **visé** obligatoire. Pas de divorce non annulé pour ce mariage. Aucun des deux époux ne doit être décédé.
- [ ] Référence du jugement obligatoire. Date du jugement entre la date du mariage et la date de l'acte. `idPersonne` = l'époux.
- [ ] **Au visa** : les deux passent en `divorce`.
- [ ] Il n'y a pas de colonne « dissous » : un mariage est dissous s'il existe un divorce **visé**.
- [ ] Un changement de logement après divorce se fait par un acte de déménagement.

---

## 8. Lectures

### 8.1 `Fiches`
- [ ] **Personne** : identité, état civil, parents (lien si présents en base, sinon nom libre), logement actuel, enfants, **historique des logements** (avec n° d'acte), **actes**.
  - Les actes incluent ceux où la personne est **l'épouse** d'un mariage ou d'un divorce, qui ne portent pas son `IDPERSONNE`.
- [ ] **Lot** : infos, position, **recettes du lot** (somme des encaissements), **occupants actuels** (`DATEFIN` vide, chef en premier), **anciens occupants**, **événements** (naissances, décès et mariages visés), contour du fokotany.

### 8.2 `Carte`
- [ ] Fokotany : id, nom, commune, nombre de lots, nombre d'habitants, points triés par `ORDRE`.
- [ ] Lots actifs : coordonnées, nombre d'habitants, chef. Coordonnées vides si le lot n'est pas placé.
- [ ] Les deux lectures respectent le périmètre du chef de fokotany.

### 8.3 `Dashboard`
Filtres combinables : période (`du`, `au`, défaut du 1er janvier à aujourd'hui), commune, fokotany, lot, type d'acte, pas (`jour`, `mois`, `annee`).

- [ ] **L'argent se compte à la date de chaque encaissement.**
- [ ] Indicateurs : recettes, nombre de ventes (reçus), actes visés (`DATEACTE` dans la période), montant moyen, reste à payer, habitants actuels, période précédente (même durée juste avant) et variation.
- [ ] Trois tableaux **par commune, par fokotany, par lot** (50 premiers) : habitants, lots, actes, ventes, recettes, reste. Tri par recettes puis habitants. Un id vide s'affiche « Non localisé ».
- [ ] Séries : recettes par date et par type d'acte.
- [ ] **Export CSV** : séparateur `;`, BOM UTF-8, filtres identiques.

### 8.4 `Apercus`
- [ ] Page HTML autonome et imprimable : en-tête « République de Madagascar », commune, fokotany, titre, numéro, corps selon le type, signature et cachet.
- [ ] Filigrane **« PROJET »** avant le visa et **« ANNULÉ »** si annulé. Mention « Acte délivré à titre gratuit » si exonéré. Liens vers les reçus.
- [ ] **Reçu** imprimable : numéro, date, payeur, objet, montant, mode, caissier.

---

## 9. Web service REST (`/api`, JSON `{ success, message, data }`)

Les ressources sont liées par un `@NameBinding` (`@CommuneApi`) au `SecurityFilter`, pour ne pas toucher aux autres API de l'ERP.

| Zone | Routes |
|---|---|
| Auth | `POST auth/login`, `POST auth/logout`, `GET auth/session` |
| Listes | `GET references` (communes, fokotany, lots, types), `GET personnes/options?filtre=&q=` (50 max) |
| Territoire | `GET/POST communes`, `GET/POST fokotany`, `GET/POST lots`, `GET lots/{id}`, `PUT lots/{id}/position`, `POST lots/{id}/demenagement` |
| Personnes | `GET personnes?q=` (100 max), `GET personnes/{id}`, `POST personnes`, `POST personnes/{id}/chef-foyer`, `GET/POST residences` (50 dernières) |
| Actes | `GET actes?type=` (100 max), `POST actes/{type}` (`residence`, `certification`, `legalisation`, `naissance`, `deces`, `demenagement`, `mariage`, `divorce`), `POST actes/{id}/visa`, `POST actes/{id}/encaissement`, `POST actes/{id}/annulation`, `GET actes/{id}/apercu` (HTML), `GET recus/{id}/apercu` (HTML), `GET mariages/dissolubles` |
| Autres | `GET/POST tarifs`, `GET carte/fokotany`, `GET carte/lots`, `POST carte/contour`, `GET dashboard`, `GET dashboard/export` (CSV) |

Filtres des listes de personnes (`filtre=`, valeurs d'une liste fermée) :

| Valeur | Condition |
|---|---|
| `vivants` | `STATUTVITAL='vivant'` |
| `residents` | vivants avec un lot |
| `hommes` / `femmes` | `SEXE='M'` / `'F'` |
| `epoux` | homme, vivant, `NVL(ETATCIVIL,'-')<>'marie'` |
| `epouses` | femme, vivante, même condition |

Règles d'accès par route :
- [ ] Création, visa et annulation d'acte : `exiger()`. **Encaissement** : `exigerCaisse()`.
- [ ] Exonération (`motifExoneration` renseigné) : `exigerAdmin()`, et l'acte porte `EXONERE=1`.
- [ ] Création d'une commune et définition d'un tarif : `exigerAdmin()`.
- [ ] Création de fokotany, lots, personnes, résidences, position, contour, chef de foyer et déménagement de foyer : `exiger()`.
- [ ] Création d'un mariage : appeler `ActeMariage.preparerOrigine(...)` dans la même transaction, avant `createObject`.
- [ ] **Chaque écriture est dans `CommuneUtil.transaction`** : une erreur annule tout.
- [ ] Un champ vide du JSON est converti en `null` (`nul(...)`). Les dates arrivent en `yyyy-MM-dd`.

---

## 10. TodoList de réalisation

### Phase 0 : cadrage
- [ ] Récupérer la grille tarifaire réelle, la liste des communes et fokotany, les contours et coordonnées.
- [ ] Confirmer l'**âge légal du mariage** (18 ans par défaut).
- [ ] Confirmer les rôles et comptes de test.

### Phase 1 : base de données (section 5)
- [ ] Tables, actes, séquences et fonctions, index, vues, données de base.
- [ ] Contrôles : 8 types d'actes, un tarif par type, une commune.

### Phase 2 : socle Java
- [ ] Projet Maven Java 8 (dépendances : framework maison, `javax.ws.rs`, `javax.json`, `javax.servlet`).
- [ ] `CommuneException`, `AccesRefuseException`, `ConstanteCommune`, `CommuneUtil`.
- [ ] Test de connexion via `new UtilDB().GetConn()`.

### Phase 3 : territoire (7.2 à 7.5)
- [ ] `Commune`, `Fokotany`, `PointFokotany`, `Lot`, avec tous leurs contrôles.
- [ ] Tests : doublons de nom ou de numéro, coordonnées partielles, fokotany inactif.

### Phase 4 : personnes et résidences (7.6 et 7.7)
- [ ] `Personne`, `Residence` (`ouvrir`, `cloturer`, `changerLot`, `deplacerAvecEnfants`).
- [ ] Tests : une seule résidence active, chevauchement refusé, mineurs qui suivent, chef de foyer retiré à la clôture.

### Phase 5 : moteur des actes (7.8 à 7.11)
- [ ] `TarifActe`, `ActeBase`, `Encaissement`, `Foyer`.
- [ ] Tests : numérotation sans trou, prix figé après changement de tarif, exonération, **double visa impossible**, **annulation d'un acte visé impossible** (les deux voies), encaissement supérieur au reste refusé.

### Phase 6 : actes par type (7.12 à 7.17)
- [ ] Résidence, certification, légalisation.
- [ ] Naissance, décès, déménagement.
- [ ] Mariage (avec `preparerOrigine`) puis divorce.
- [ ] Tests prioritaires : mariage avec conjoint externe, décès d'une personne mariée, déménagement avec enfants, divorce puis déménagement.

### Phase 7 : lectures (section 8)
- [ ] `Fiches`, `Carte`, `Dashboard`, `Apercus`.
- [ ] Contrôle du dashboard : les totaux doivent égaler la somme des reçus.

### Phase 8 : web service (sections 6 et 9)
- [ ] `CommuneApi`, `CommuneSession`, `Rest`, `BaseResource`, `SecurityFilter`, `Dto`.
- [ ] Toutes les ressources, enregistrées comme `VenteResource`.
- [ ] Tests par rôle : `caisse` ne peut pas créer d'acte, `cheffkt` ne voit que son fokotany, `lecteur` voit le dashboard, un rôle inconnu reçoit 403.

### Phase 9 : recette (scénario bout en bout)

Utiliser le compte `admin` (rôle `dg`), puis `caisse`. Les valeurs attendues sont à vérifier à chaque étape.

| # | Action | Résultat attendu |
|---|---|---|
| 1 | Créer la commune | Elle apparaît dans les listes |
| 2 | Créer le fokotany « Ankadifotsy » | Rattaché à la commune |
| 3 | Créer les lots A-01 et A-02 | 0 occupant chacun |
| 4 | Enregistrer un contour (4 points) et placer les 2 lots | Polygone et 2 points |
| 5 | Personne Rakoto Jean, M, né le 10/05/1990 | Numéro `PER...` |
| 6 | Personne Rasoa Marie, F, née le 02/03/1992, **externe** | Sans lot |
| 7 | Nouvelle résidence : Rakoto dans A-01 au 01/01/2020, puis chef de foyer | Chef visible sur la fiche foyer |
| 8 | Mariage Rakoto + Rasoa (origine « Antsirabe »), date du jour | Acte créé, aperçu « PROJET » |
| 9 | Viser le mariage avec 1000 | Les deux dans A-01, un déménagement entrant créé et visé, **non payé** |
| 10 | Naissance d'un enfant (parents = eux), viser avec 400 | Enfant créé dans A-01, statut « partiel » |
| 11 | Encaisser 600 sur cette naissance | « soldé », 2 reçus sur l'aperçu |
| 12 | Certificat de résidence de Rakoto, viser sans montant | « non payé » |
| 13 | Compte `caisse` : encaisser 1000 sur ce certificat | « soldé » |
| 14 | Déménagement de Rakoto vers A-02, viser | L'enfant le suit, Rasoa reste en A-01 |
| 15 | Divorce (jugement et date du jour), viser | Les deux en `divorce` |
| 16 | Décès de Rakoto, viser | Statut décédé, résidence clôturée |
| 17 | Dashboard (année en cours) | Voir ci-dessous |
| 18 | Export CSV | 4 lignes |

Dashboard attendu : recettes **3 000 Ar**, **4** reçus, **7** actes visés, reste à payer **4 000 Ar**, **2** habitants (Rasoa en A-01, l'enfant en A-02).

Refus à tester (message métier, code 409) :
- [ ] Deux lots de même numéro dans un fokotany, ou deux personnes avec le même CIN.
- [ ] Encaisser plus que le reste à payer, ou sur un acte non visé.
- [ ] Remarier une personne déjà mariée, ou marier deux proches parents.
- [ ] Mariage dont aucun époux ne réside dans la commune.
- [ ] Créer un acte pour une personne décédée.
- [ ] Viser deux fois le même acte.
- [ ] Annuler un acte visé (par `annuler` comme par `annulerObject`).
- [ ] Exonérer avec un rôle autre que `dg`.

### Phase 10 : déploiement
- [ ] Sauvegarde Oracle (Data Pump) et scripts SQL versionnés.
- [ ] Changer les mots de passe de test.
- [ ] Tarifs réels saisis, communes et fokotany chargés.

---

## 11. Limites connues et évolutions

- Le contrôle de parenté ne couvre pas les oncles, tantes, neveux et nièces.
- Les listes sont limitées (personnes 100, actes 100, résidences 50, options 50) : prévoir `CGenUtil.rechercherPage` si le volume augmente.
- Pas d'historique des modifications des fiches (`MapHistorique` seulement pour les créations et mises à jour du framework).
- Pas de pièces jointes (`UploadPj`) ni de PDF : les aperçus HTML s'impriment depuis le navigateur.
- Le déménagement groupé crée des actes à viser un par un.