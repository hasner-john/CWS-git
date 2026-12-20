-- Module cinema : remises configurables sur les categories de places.
SET DEFINE OFF;

ALTER TABLE CIN_BILLET DROP CONSTRAINT CK_CIN_BILLET_PRIX;
ALTER TABLE CIN_BILLET ADD CONSTRAINT CK_CIN_BILLET_PRIX CHECK (PRIX >= 0);

CREATE TABLE CIN_REMISE (
    ID VARCHAR2(50) PRIMARY KEY,
    IDCATEGORIERESERVEE VARCHAR2(50) NOT NULL,
    NOMBRE NUMBER(10) DEFAULT 1 NOT NULL,
    VALEUR NUMBER(10,2) NOT NULL,
    IDCATEGORIEREMISEE VARCHAR2(50) NOT NULL,
    CONSTRAINT FK_REM_CAT_SOURCE FOREIGN KEY (IDCATEGORIERESERVEE) REFERENCES CIN_CATEGORIE(ID),
    CONSTRAINT FK_REM_CAT_CIBLE FOREIGN KEY (IDCATEGORIEREMISEE) REFERENCES CIN_CATEGORIE(ID),
    CONSTRAINT CK_REM_NOMBRE CHECK (NOMBRE > 0),
    CONSTRAINT CK_REM_VALEUR CHECK (VALEUR > 0 AND VALEUR <= 100),
    CONSTRAINT CK_REM_CATEGORIES CHECK (IDCATEGORIERESERVEE <> IDCATEGORIEREMISEE),
    CONSTRAINT UN_REM_CATEGORIES UNIQUE (IDCATEGORIERESERVEE, IDCATEGORIEREMISEE)
);

CREATE SEQUENCE GETSEQCIN_REMISE START WITH 1 INCREMENT BY 1 NOCACHE;

CREATE OR REPLACE VIEW CIN_REMISE_CPL AS
SELECT r.*,
       cs.NOM AS CATEGORIERESERVEELIB,
       ct.NOM AS CATEGORIEREMISEELIB
  FROM CIN_REMISE r
  JOIN CIN_CATEGORIE cs ON cs.ID = r.IDCATEGORIERESERVEE
  JOIN CIN_CATEGORIE ct ON ct.ID = r.IDCATEGORIEREMISEE;

MERGE INTO MENUDYNAMIQUE m
USING (SELECT 'MENDYNCINE13' id, 'Remises cinema' libelle, 'discount' icone,
              'module.jsp?but=cinema/remise-liste.jsp&currentMenu=MENDYNCINE13' href,
              12 rang, 2 niveau, 'MENDYNCINEMA' id_pere FROM dual) s
ON (m.id = s.id)
WHEN MATCHED THEN UPDATE SET m.libelle=s.libelle, m.icone=s.icone, m.href=s.href, m.rang=s.rang, m.niveau=s.niveau, m.id_pere=s.id_pere
WHEN NOT MATCHED THEN INSERT (id,libelle,icone,href,rang,niveau,id_pere)
VALUES (s.id,s.libelle,s.icone,s.href,s.rang,s.niveau,s.id_pere);

MERGE INTO MENUDYNAMIQUE m
USING (
 SELECT 'MENDYNCINE14' id, 'Categories' libelle, 'category' icone, 'module.jsp?but=cinema/categorie-liste.jsp&currentMenu=MENDYNCINE14' href, 13 rang, 2 niveau, 'MENDYNCINEMA' id_pere FROM dual
 UNION ALL SELECT 'MENDYNCINE15', 'Projections', 'schedule', 'module.jsp?but=cinema/projection-liste.jsp&currentMenu=MENDYNCINE15', 14, 2, 'MENDYNCINEMA' FROM dual
 UNION ALL SELECT 'MENDYNCINE16', 'Paiements', 'payments', 'module.jsp?but=cinema/paiement-liste.jsp&currentMenu=MENDYNCINE16', 15, 2, 'MENDYNCINEMA' FROM dual
) s
ON (m.id = s.id)
WHEN MATCHED THEN UPDATE SET m.libelle=s.libelle, m.icone=s.icone, m.href=s.href, m.rang=s.rang, m.niveau=s.niveau, m.id_pere=s.id_pere
WHEN NOT MATCHED THEN INSERT (id,libelle,icone,href,rang,niveau,id_pere)
VALUES (s.id,s.libelle,s.icone,s.href,s.rang,s.niveau,s.id_pere);

MERGE INTO USERMENU t
USING (SELECT 'UM' || m.ID AS ID, m.ID AS IDMENU
         FROM MENUDYNAMIQUE m
        WHERE m.ID IN ('MENDYNCINE13','MENDYNCINE14','MENDYNCINE15','MENDYNCINE16') OR m.ID_PERE='MENDYNCINEMA') s
ON (t.ID=s.ID)
WHEN NOT MATCHED THEN INSERT (ID,REFUSER,IDMENU,IDROLE,INTERDIT)
VALUES (s.ID,'*',s.IDMENU,NULL,0);

MERGE INTO MENUDYNAMIQUE m
USING (
    SELECT 'MENDYNCINEMA' id, 'Cinema' libelle, 'movie' icone, '#' href, 9 rang, 1 niveau, CAST(NULL AS VARCHAR2(50)) id_pere FROM dual
    UNION ALL SELECT 'MENDYNCINE04', 'Salles', 'meeting_room', 'module.jsp?but=cinema/salle-liste.jsp&currentMenu=MENDYNCINE04', 4, 2, 'MENDYNCINEMA' FROM dual
    UNION ALL SELECT 'MENDYNCINE05', 'Films', 'theaters', 'module.jsp?but=cinema/film-liste.jsp&currentMenu=MENDYNCINE05', 5, 2, 'MENDYNCINEMA' FROM dual
    UNION ALL SELECT 'MENDYNCINE15', 'Projections', 'schedule', 'module.jsp?but=cinema/projection-liste.jsp&currentMenu=MENDYNCINE15', 6, 2, 'MENDYNCINEMA' FROM dual
    UNION ALL SELECT 'MENDYNCINE07', 'Reservations', 'confirmation_number', 'module.jsp?but=cinema/reservation-liste.jsp&currentMenu=MENDYNCINE07', 7, 2, 'MENDYNCINEMA' FROM dual
    UNION ALL SELECT 'MENDYNCINE16', 'Paiements', 'payments', 'module.jsp?but=cinema/paiement-liste.jsp&currentMenu=MENDYNCINE16', 8, 2, 'MENDYNCINEMA' FROM dual
    UNION ALL SELECT 'MENDYNCINE14', 'Categories', 'category', 'module.jsp?but=cinema/categorie-liste.jsp&currentMenu=MENDYNCINE14', 9, 2, 'MENDYNCINEMA' FROM dual
    UNION ALL SELECT 'MENDYNCINE13', 'Remises', 'discount', 'module.jsp?but=cinema/remise-liste.jsp&currentMenu=MENDYNCINE13', 10, 2, 'MENDYNCINEMA' FROM dual
    UNION ALL SELECT 'MENDYNCINE11', 'Vente de billets', 'event_seat', 'module.jsp?but=cinema/accueil-cinema.jsp&currentMenu=MENDYNCINE11', 11, 2, 'MENDYNCINEMA' FROM dual
) s
ON (m.id=s.id)
WHEN MATCHED THEN UPDATE SET m.libelle=s.libelle, m.icone=s.icone, m.href=s.href, m.rang=s.rang, m.niveau=s.niveau, m.id_pere=s.id_pere
WHEN NOT MATCHED THEN INSERT (id,libelle,icone,href,rang,niveau,id_pere)
VALUES (s.id,s.libelle,s.icone,s.href,s.rang,s.niveau,s.id_pere);

MERGE INTO USERMENU t
USING (
    SELECT 'UM' || m.ID AS ID, m.ID AS IDMENU
      FROM MENUDYNAMIQUE m
     WHERE m.ID='MENDYNCINEMA' OR m.ID_PERE='MENDYNCINEMA'
) s
ON (t.ID=s.ID)
WHEN NOT MATCHED THEN INSERT (ID,REFUSER,IDMENU,IDROLE,INTERDIT)
VALUES (s.ID,'*',s.IDMENU,NULL,0);

COMMIT;
