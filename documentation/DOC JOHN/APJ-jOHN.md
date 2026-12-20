# Documentation du framework APJ

## 1. Objet du document

APJ est le framework interne utilisé par le projet Arbiochem/Async Standard.
Il fournit une couche commune pour :

- représenter les tables Oracle par des classes Java ;
- rechercher et afficher les données dans les pages JSP ;
- générer les formulaires d'insertion et de modification ;
- centraliser les opérations CRUD ;
- gérer les états, l'historique et les relations mère/fille ;
- construire les menus dynamiques ;
- compiler et déployer séparément l'EJB et le WAR.

Cette documentation est basée sur le code existant et sur le module `cinema`.
Les classes génériques du framework sont principalement dans les bibliothèques
APJ (`apj-core.jar` et `apj-core2.jar`), alors que les classes métier sont dans
`arbiochem-ejb/src/java`.

## 2. Architecture générale

Le projet est organisé en deux parties :

```text
arbiochem-ejb/
  src/java/
    bean/           Classes génériques APJ
    affichage/      PageInsert, PageRecherche, PageConsulte, Liste...
    user/           UserEJB et services utilisateurs
    cinema/         Classes métier du module cinéma

arbiochem-war/
  web/
    pages/          Pages JSP et écrans
  src/java/         Servlets et code web Java
```

Le navigateur appelle généralement :

```text
pages/module.jsp?but=chemin/vers-page.jsp
```

`module.jsp` :

1. vérifie la session ;
2. initialise la variable de session `lien` ;
3. inclut le menu ;
4. inclut dynamiquement la page indiquée par le paramètre `but`.

La page JSP utilise ensuite les objets APJ pour afficher les données ou
préparer un formulaire.

## 3. Modèle métier APJ

### 3.1 `ClassMAPTable`

Une classe représentant une table hérite généralement de `ClassMAPTable`.

Exemple simplifié :

```java
public class Film extends ClassMAPTable {
    private String id;
    private String titre;
    private int duree;

    public Film() {
        setNomTable("CIN_FILM");
    }

    @Override
    public String getTuppleID() {
        return id;
    }

    @Override
    public String getAttributIDName() {
        return "id";
    }
}
```

Méthodes importantes :

- `setNomTable("NOM_TABLE")` : définit la table ou la vue utilisée ;
- `getTuppleID()` : retourne la valeur de la clé primaire ;
- `getAttributIDName()` : retourne le nom de l'attribut Java de la clé ;
- `construirePK(Connection)` : prépare la génération de la clé ;
- `getValColLibelle()` : libellé utilisé dans les listes APJ ;
- `getMotCles()` et `getValMotCles()` : colonnes utilisées pour les recherches.

Le nom historique `TuppleID` est utilisé par le framework. Il faut conserver
exactement cette signature, même si le terme devrait normalement être
`TupleID`.

### 3.2 Génération des clés

Le module cinéma utilise une séquence Oracle par table :

```java
@Override
public void construirePK(Connection c) throws Exception {
    preparePk("CFLM", "GETSEQCIN_FILM");
    setId(makePK(c));
}
```

La première valeur (`CFLM`) est le préfixe de l'identifiant. La deuxième est
la séquence ou fonction Oracle utilisée pour obtenir le numéro suivant.

Lors de l'ajout d'une nouvelle table :

1. créer la séquence Oracle ;
2. choisir un préfixe unique ;
3. implémenter `construirePK` ;
4. vérifier que le nom de la colonne Java correspond à la colonne Oracle.

### 3.3 Modes d'objet

Les setters métier vérifient souvent le mode de modification :

```java
private boolean modif() {
    return "modif".equalsIgnoreCase(getMode());
}
```

Le contrôle est généralement appliqué seulement lorsque le framework charge ou
prépare un objet en modification. Les contrôles importants doivent toutefois
être répétés dans `createObject` ou `updateObject`, car une requête HTTP peut
être falsifiée.

### 3.4 Relations mère/fille

Pour une relation mère/fille, les classes spécialisées sont utilisées :

- `ClassMere` pour la mère ;
- `ClassFille` pour la fille.

Exemple du cinéma :

```java
public class Reservation extends ClassMere {
    public Reservation() throws Exception {
        setNomTable("CIN_RESERVATION");
        setLiaisonFille("idReservation");
        setNomClasseFille("cinema.Billet");
    }
}
```

```java
public class Billet extends ClassFille {
    @Override
    public String getNomClasseMere() {
        return "cinema.Reservation";
    }

    @Override
    public String getLiaisonMere() {
        return "idReservation";
    }
}
```

Il faut surcharger les méthodes de liaison lorsque plusieurs modules utilisent
des classes filles, car certaines propriétés historiques de `ClassFille` sont
statiques.

### 3.5 Gestion des états

Les classes `ClassEtat` et les méthodes APJ d'état servent aux objets qui
passent par plusieurs étapes.

Dans le cinéma :

- `1` signifie généralement créé, en attente ou payable ;
- `11` signifie validé ou payé ;
- `0` signifie annulé.

Un objet déjà validé ne doit plus être modifiable. Cette règle est protégée
côté serveur dans `updateObject`, et non uniquement par l'interface.

## 4. Pages d'affichage APJ

### 4.1 `PageRecherche`

`PageRecherche` affiche une liste filtrable et paginée.

Structure courante :

```java
Film o = new Film();
o.setNomTable("CIN_FILM");

String[] criteres = { "id", "titre" };
String[] criteresEntiers = {};
String[] colonnes = { "id", "titre", "duree" };

PageRecherche pr = new PageRecherche(
    o, request, criteres, criteresEntiers,
    4, colonnes, colonnes.length
);
pr.setUtilisateur(u);
pr.setLien(lien);
pr.setApres("cinema/film-liste.jsp");
pr.creerObjetPage(colonnes, null);
```

Méthodes fréquemment utilisées :

- `setTitre(...)` ;
- `setUtilisateur(...)` ;
- `setLien(...)` ;
- `setApres(...)` ;
- `setAWhere(...)` pour ajouter un filtre SQL contrôlé ;
- `creerObjetPage(...)` ;
- `getFormu().getHtmlEnsemble()` ;
- `getTableau().getHtml()` ;
- `getTableauRecap().getHtml()` ;
- `getBasPage()`.

Pour rendre une colonne cliquable :

```java
pr.getTableau().setLien(new String[] {
    lien + "?but=cinema/film-fiche.jsp"
});
pr.getTableau().setColonneLien(new String[] { "id" });
pr.getTableau().setAttLien(new String[] { "id" });
```

### 4.2 `PageConsulte`

`PageConsulte` affiche une fiche détaillée à partir de l'identifiant reçu dans
la requête :

```java
Film o = new Film();
o.setNomTable("CIN_FILM");
PageConsulte pc = new PageConsulte(o, request, u);
Film base = (Film) pc.getBase();
```

On configure ensuite les libellés et l'ordre :

```java
pc.getChampByName("titre").setLibelle("Titre");
pc.setOrdre(new String[] { "id", "titre", "duree" });
out.println(pc.getHtml());
```

Toujours vérifier que `pc.getBase()` n'est pas nul avant d'afficher la fiche.

### 4.3 `PageInsert`

`PageInsert` prépare un formulaire d'insertion ou de modification :

```java
Film o = new Film();
o.setNomTable("CIN_FILM");
PageInsert pi = new PageInsert(o, request, u);
pi.setLien(lien);
pi.getFormu().getChamp("titre").setLibelle("Titre");
pi.getFormu().setOrdre(new String[] { "titre", "duree" });
pi.preparerDataFormu();
pi.getFormu().makeHtmlInsertTabIndex();
```

La page doit fournir les champs cachés suivants :

```html
<input name="acte" value="insert">
<input name="bute" value="cinema/film-fiche.jsp">
<input name="classe" value="cinema.Film">
<input name="nomtable" value="CIN_FILM">
```

Pour une modification, ajouter aussi l'identifiant :

```html
<input name="id" value="...">
```

### 4.4 `Liste`

`Liste` transforme un champ texte en liste de choix basée sur une classe APJ :

```java
Liste[] listes = new Liste[2];
listes[0] = new Liste("idFilm", new Film(), "titre", "id");
listes[1] = new Liste("idSalle", new Salle(), "nom", "id");
pi.getFormu().changerEnChamp(listes);
```

La syntaxe signifie :

```text
champ formulaire, objet source, colonne affichée, colonne valeur
```

## 5. Cycle CRUD standard

Les formulaires standards envoient leurs données à :

```text
pages/apresTarif.jsp
```

Cette page lit notamment :

- `acte` : `insert`, `update`, `delete`, etc. ;
- `classe` : nom Java complet, par exemple `cinema.Film` ;
- `nomtable` : table ou vue cible ;
- `id` : identifiant en cas de modification ou suppression ;
- `bute` : page de redirection après l'opération.

Pour un insert standard, le flux est :

```text
PageInsert
  -> getObjectAvecValeur()
  -> UserEJB.createObject(...)
  -> ClassMAPTable.createObject(...)
  -> insertion Oracle
  -> redirection vers bute
```

Pour une modification :

```text
PageInsert
  -> objet chargé avec id
  -> setters remplis par la requête
  -> UserEJB.updateObject(...)
  -> ClassMAPTable.updateObject(...)
```

Pour une suppression, la page centrale instancie la classe, place l'identifiant
et appelle `UserEJB.deleteObject(...)`.

Les opérations métier complexes ne doivent pas être forcées dans
`apresTarif.jsp`. Elles ont leur propre JSP d'action et leur propre méthode de
service, comme `apresReservationCinema.jsp` et `CinemaService.reserver(...)`.

## 6. `UserEJB`

`UserEJB` est la façade principale appelée depuis les JSP.

Méthodes courantes :

```java
u.createObject(objet);
u.createObject(objet, connexion);
u.updateObject(objet);
u.updateObject(objet, connexion);
u.deleteObject(objet);
u.deleteObject(objet, connexion);
u.validerObject(objet);
```

La session contient généralement :

```java
UserEJB u = (UserEJB) session.getValue("u");
String lien = (String) session.getValue("lien");
```

Avant chaque écran protégé, il faut vérifier l'utilisateur et son rôle.
Le module cinéma utilise :

```java
CinemaService.verifierAdmin(u);
```

## 7. Transactions et JDBC

### 7.1 Opérations simples

Les opérations standards peuvent être déléguées à `UserEJB`, qui utilise la
connexion APJ appropriée.

### 7.2 Opérations complexes

Pour une opération métier comprenant plusieurs écritures, ouvrir une seule
connexion et la transmettre à toutes les méthodes :

```java
Connection c = null;
try {
    c = new UtilDB().GetConn();
    c.setAutoCommit(false);
    // Toutes les opérations utilisent c.
    c.commit();
} catch (Throwable e) {
    if (c != null) c.rollback();
    throw e;
} finally {
    if (c != null) c.close();
}
```

Règles importantes :

- `autoCommit` doit être à `false` pour une transaction métier ;
- ne pas ouvrir une deuxième connexion au milieu de la transaction ;
- faire `commit` seulement après la réussite de toutes les étapes ;
- faire `rollback` dans le chemin d'erreur ;
- fermer la connexion dans `finally`.

### 7.3 `CinemaDb`

Le module cinéma utilise `CinemaDb` pour les requêtes JDBC paramétrées :

- `lignes(...)` : retourne plusieurs lignes sous forme de `List<String[]>` ;
- `un(...)` : retourne la première colonne de la première ligne ;
- `entier(...)` : retourne un entier ;
- `decimal(...)` : retourne un nombre décimal ;
- `maj(...)` : exécute une modification.

Exemple :

```java
int n = CinemaDb.entier(
    c,
    "select count(*) from CIN_BILLET where IDPROJECTION = ?",
    idProjection
);
```

Ne jamais concaténer une valeur provenant d'un formulaire dans une requête
SQL. Utiliser `?` et les paramètres JDBC.

## 8. Validation métier et sécurité

Une validation affichée dans le formulaire n'est pas suffisante.
Toute règle importante doit être contrôlée côté serveur :

1. dans les setters pour améliorer le retour utilisateur ;
2. dans `createObject` pour les insertions ;
3. dans `updateObject` pour les modifications ;
4. dans le service transactionnel pour les opérations multi-objets ;
5. si nécessaire dans Oracle avec une contrainte ou un trigger.

Exemple du cinéma :

```java
@Override
public ClassMAPTable createObject(String u, Connection c) throws Exception {
    if (CinemaDb.vide(idFilm)) {
        throw new Exception("Le film est obligatoire");
    }
    return super.createObject(u, c);
}
```

Dans les JSP :

- échapper les valeurs HTML avec `CinemaHtml.h(...)` ;
- échapper les messages JavaScript avec `CinemaErreur.pourJs(...)` ;
- ne pas afficher directement une valeur utilisateur dans HTML ou JavaScript ;
- ne pas faire confiance aux champs cachés `classe`, `nomtable`, `id` ou `montant`.

## 9. Architecture du module cinéma

Le module cinéma illustre les trois niveaux APJ :

### Classes de table

```text
Film
Salle
Categorie
Place
Projection
Reservation
Billet
Paiement
PaiementBillet
Remise
```

### Classes de vues

```text
ProjectionCpl
SalleCpl
ReservationCpl
RemiseCpl
```

Une classe `Cpl` correspond généralement à une vue Oracle enrichie avec les
libellés et calculs nécessaires à l'affichage.

### Services

[CinemaService](/home/john/PROJET%20ITU%20S5/PROJET%20PROG%20-%20P/Projet%203%20-%20Cinema/cinema/projet-standard%20-%20Copie/arbiochem-ejb/src/java/cinema/service/CinemaService.java)
contient les opérations qui dépassent un simple CRUD :

- génération des places ;
- réservation ;
- expiration des réservations ;
- paiement ;
- annulation ;
- mouvements de caisse ;
- facturation ;
- changement de catégorie d'une rangée ;
- application des remises.

### Pages d'action

Les pages `apres...Cinema.jsp` sont des contrôleurs JSP spécialisés.
Elles doivent :

1. vérifier que la requête est en `POST` ;
2. vérifier l'utilisateur ;
3. ouvrir la transaction ;
4. appeler le service ;
5. faire `commit` ou `rollback` ;
6. rediriger ou afficher une erreur.

## 10. Remises du cinéma

La table `CIN_REMISE` contient :

```text
ID
IDCATEGORIERESERVEE
NOMBRE
VALEUR
IDCATEGORIEREMISEE
```

Signification :

- `IDCATEGORIERESERVEE` : catégorie qui déclenche la règle ;
- `NOMBRE` : nombre minimum de places de cette catégorie ;
- `VALEUR` : pourcentage de remise ;
- `IDCATEGORIEREMISEE` : catégorie qui reçoit la remise.

Exemple :

```text
5 places VIP -> 50 % sur les places FAIBLE
2 places VIP -> 75 % sur les places TENA FAIBLE
```

La condition est évaluée sur toutes les places d'une même réservation.
La remise est appliquée pendant la création de la réservation et le prix
résultant est ensuite figé dans `CIN_BILLET`.

Cela garantit qu'une modification ultérieure du paramétrage ne change pas le
prix d'un billet déjà réservé.

## 11. Menus dynamiques

Les menus sont stockés dans :

- `MENUDYNAMIQUE` : libellé, icône, URL, niveau, rang, parent ;
- `USERMENU` : autorisation par utilisateur, rôle ou `*`.

Exemple de menu parent :

```sql
INSERT INTO MENUDYNAMIQUE
    (ID, LIBELLE, ICONE, HREF, RANG, NIVEAU, ID_PERE)
VALUES
    ('MENDYNCINEMA', 'Cinema', 'movie', '#', 9, 1, NULL);
```

Exemple d'enfant :

```sql
INSERT INTO MENUDYNAMIQUE
    (ID, LIBELLE, ICONE, HREF, RANG, NIVEAU, ID_PERE)
VALUES
    ('MENDYNCINE05', 'Films', 'theaters',
     'module.jsp?but=cinema/film-liste.jsp&currentMenu=MENDYNCINE05',
     5, 2, 'MENDYNCINEMA');
```

Autorisation globale :

```sql
INSERT INTO USERMENU
    (ID, REFUSER, IDMENU, IDROLE, INTERDIT)
VALUES
    ('UMMENDYNCINEMA', '*', 'MENDYNCINEMA', NULL, 0);
```

`INTERDIT = 0` signifie que l'accès est autorisé.
Après une modification des menus, le cache du menu peut nécessiter un
redémarrage de WildFly ou une nouvelle session utilisateur.

## 12. Base Oracle et scripts SQL

Les scripts du module cinéma se trouvent dans :

```text
projet-standard - Copie/database/
```

Bonnes pratiques :

- utiliser `SET DEFINE OFF` si le script contient des caractères spéciaux ;
- utiliser `MERGE` pour les paramètres et menus réexécutables ;
- utiliser des contraintes `PRIMARY KEY`, `FOREIGN KEY`, `UNIQUE` et `CHECK` ;
- terminer les scripts par `COMMIT` ;
- exécuter les scripts dans le bon ordre ;
- vérifier les noms et types réels avec `DESCRIBE`.

Connexion utilisée dans l'environnement Docker :

```text
Utilisateur : cinema
Mot de passe : cinema
Service     : EE.oracle.docker
```

La configuration applicative correspondante se trouve dans
`arbiochem-ejb/src/java/apj.properties`.

## 13. Compilation et déploiement

Le fichier principal de l'environnement Docker est :

```text
projet-standard - Copie/build-jenkins.xml
```

Il réalise les étapes suivantes :

1. nettoyage de `build-file/arbiochem_jar` et `build-file/arbiochem_war` ;
2. copie du contenu web ;
3. compilation EJB avec Java 8 ;
4. création de `arbiochem-ejb.jar` ;
5. compilation du WAR ;
6. copie des propriétés ;
7. déploiement dans `deployments/arbiochem.war` ;
8. copie dans le conteneur Docker `wildfly10`.

Commande habituelle :

```bash
export JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
ant -f build-jenkins.xml deploy
```

Le build utilise Java 8 explicitement, car le projet dépend d'API et de
comportements compatibles avec Java 8 et WildFly 10.

## 14. Méthode recommandée pour ajouter un nouveau module

### Étape 1 : analyser la base

- identifier les tables et vues ;
- identifier les clés primaires et séquences ;
- identifier les contraintes ;
- identifier les relations mère/fille ;
- identifier les états.

### Étape 2 : créer les classes EJB

Pour chaque table :

1. créer une classe dans un package métier ;
2. hériter de `ClassMAPTable`, `ClassMere` ou `ClassFille` ;
3. déclarer les champs ;
4. ajouter getters et setters ;
5. définir `setNomTable` ;
6. implémenter la clé primaire ;
7. ajouter les validations métier ;
8. protéger `createObject` et `updateObject`.

### Étape 3 : créer les JSP

Créer au minimum :

```text
module-liste.jsp
module-fiche.jsp
module-saisie.jsp
```

Ajouter une page `apres...jsp` pour toute opération transactionnelle ou
spécifique.

### Étape 4 : ajouter la navigation

- créer le menu parent dans `MENUDYNAMIQUE` ;
- créer les menus enfants ;
- ajouter les autorisations dans `USERMENU` ;
- utiliser `currentMenu` dans les liens ;
- redémarrer WildFly ou invalider le cache si nécessaire.

### Étape 5 : tester

Tester au minimum :

- affichage de la liste ;
- recherche ;
- création ;
- modification ;
- suppression ;
- accès sans session ;
- accès avec un rôle non autorisé ;
- données invalides ;
- doublons ;
- contraintes de suppression ;
- concurrence et rollback transactionnel.

## 15. Erreurs fréquentes

### La page est blanche ou inaccessible

Vérifier :

- la session `u` ;
- le paramètre `but` ;
- le chemin relatif de la JSP ;
- le nom complet de la classe dans `classe` ;
- le log WildFly.

### Le menu n'apparaît pas

Vérifier :

- l'existence du parent dans `MENUDYNAMIQUE` ;
- `ID_PERE` des enfants ;
- `NIVEAU` et `RANG` ;
- l'existence d'une ligne `USERMENU` ;
- `INTERDIT = 0` ;
- le cache de session `MENU` ;
- l'attribut global `tabMenu` après modification.

### Une insertion ne fonctionne pas

Vérifier :

- `nomtable` ;
- `classe` ;
- `acte` ;
- les noms des champs du formulaire ;
- `construirePK` ;
- les séquences Oracle ;
- les contraintes de la base ;
- le mode `modif`.

### Une modification contourne une règle

Ne pas corriger uniquement le JSP.
Ajouter la règle dans `updateObject`, le service transactionnel et, si la règle
est structurelle, dans une contrainte Oracle.

### Une transaction laisse des données partielles

Vérifier qu'une seule connexion est utilisée partout et que toutes les méthodes
reçoivent cette connexion. Vérifier également que le `rollback` est exécuté
avant la fermeture.

## 16. Références du projet

- Classes métier cinéma :
  `projet-standard - Copie/arbiochem-ejb/src/java/cinema/`
- Pages cinéma :
  `projet-standard - Copie/arbiochem-war/web/pages/cinema/`
- Service cinéma :
  `projet-standard - Copie/arbiochem-ejb/src/java/cinema/service/CinemaService.java`
- Action CRUD centrale :
  `projet-standard - Copie/arbiochem-war/web/pages/apresTarif.jsp`
- Build Docker :
  `projet-standard - Copie/build-jenkins.xml`
- Scripts SQL :
  `projet-standard - Copie/database/`