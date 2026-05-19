# Raport de comparatie Lab 3 (JDBC vs ORM)

## Context

In Lab 1, aplicatia a fost implementata cu JDBC pur (interogari SQL manuale, `PreparedStatement`, mapare manuala `ResultSet` -> obiecte).  
In Lab 3, aceeasi aplicatie a fost refactorizata pentru:

- Hibernate ORM (cu adnotari JPA)
- Connection pooling (HikariCP)
- Pastrarea functionalitatii CRUD si a UI-ului master-detail

Modelul de date este format din:

- `Spital` (parinte)
- `SectieSpital` (`Sectii_Spital`, copil)

Relatia este 1-la-N (`Spital` -> mai multe `SectieSpital`).

---

## 1) Comparatie cod: inainte (JDBC) vs dupa (ORM)

### Inainte (JDBC)

Caracteristici:

- SQL scris manual pentru fiecare operatie
- management manual al conexiunii, statement-ului si result set-ului
- mapare manuala pe obiecte
- tratare explicita a resurselor in fiecare metoda

Exemplu de stil JDBC (Lab 1):


```text
String sql = "SELECT cod_sectie, nume_sectie, cod_spital FROM Sectii_Spital WHERE cod_spital = ? ORDER BY nume_sectie";
try (Connection conn = getConnection();
     PreparedStatement ps = conn.prepareStatement(sql)) {
    ps.setInt(1, codSpital);
    try (ResultSet rs = ps.executeQuery()) {
        List<SectieSpital> list = new ArrayList<>();
        while (rs.next()) {
            list.add(new SectieSpital(
                rs.getInt("cod_sectie"),
                rs.getString("nume_sectie"),
                rs.getInt("cod_spital")
            ));
        }
        return list;
    }
}
```

### Dupa (ORM + Hibernate)

Caracteristici:

- entitati mapate cu JPA (`@Entity`, `@Table`, `@OneToMany`, `@ManyToOne`)
- query-uri HQL/JPA in loc de SQL manual
- tranzactii ORM (`beginTransaction`, `commit`, `rollback`)
- Hibernate genereaza SQL-ul automat

Exemplu ORM:

```text
return session.createQuery(
        "from SectieSpital sec where sec.spital.codSpital = :id order by sec.numeSectie",
        SectieSpital.class)
    .setParameter("id", codSpital)
    .getResultList();
```

si pentru scriere:

```text
tx = session.beginTransaction();
session.persist(new SectieSpital(numeSectie, parent));
tx.commit();
```

Concluzie comparatie: codul este mai orientat pe modelul domeniului (obiecte/entitati), nu pe detalii de SQL si mapare manuala.

---

## 2) Analiza reducerii liniilor de cod

Reducerea este vizibila in special in metodele CRUD:

- La JDBC, fiecare metoda includea:
  - SQL string
  - deschidere conexiune
  - prepared statement
  - setare parametri
  - executie
  - mapare rezultat (la SELECT)
- La ORM, aceleasi operatii folosesc:
  - query HQL mai scurt
  - `session.find`, `persist`, `remove`
  - mapare automata pe entitati

Observatie importanta: numarul total de fisiere a crescut (entitati + utilitar Hibernate + benchmark), dar boilerplate-ul JDBC per operatie a scazut semnificativ.  
Practic, codul de acces la date este mai curat si mai usor de mentinut/extins.

---

## 3) Rezultatele masurarilor de performanta si interpretarea lor

Masurare realizata in `ConnectionPoolBenchmark`:

- 100 conexiuni fara pooling
- 100 conexiuni cu HikariCP pooling

Rezultate obtinute la rulare:

- **Fara pooling:** total `3040 ms`, medie `30.40 ms/conexiune`
- **Cu pooling (HikariCP):** total `8 ms`, medie `0.08 ms/conexiune`

Interpretare:

- Costul de creare repetata a conexiunilor este mare.
- Pooling-ul reutilizeaza conexiuni existente si reduce drastic latenta.
- Diferenta observata confirma rolul connection pooling-ului in aplicatii cu acces frecvent la DB.

---

## 4) Avantaje si dezavantaje ORM observate

### Avantaje

- cod CRUD mai curat, mai putin repetitiv
- mapare naturala intre tabele si clase
- mentenanta mai usoara cand modelul evolueaza
- tranzactii gestionate uniform
- query-uri exprimabile la nivel de obiecte (HQL)

### Dezavantaje

- configurare initiala mai complexa (entitati, SessionFactory, datasource)
- curba de invatare ORM/Hibernate
- SQL-ul generat trebuie monitorizat (sa nu devina ineficient in cazuri complexe)
- managementul loading-ului LAZY/EAGER trebuie inteles corect

---

## 5) Provocari intampinate in timpul migrarii

- Trecerea de la `SQLException` la modelul de exceptii runtime din Hibernate.
- Ajustarea configurarii Hibernate pentru a elimina warning-uri (DTD vechi si dialect explicit inutil).
- Clarificarea relatiei LAZY vs EAGER:
  - default LAZY in entitati
  - exemplu EAGER cu `left join fetch` in DAO
- Validarea faptului ca UI-ul existent (Swing master-detail) continua sa functioneze fara schimbari de flux.
- Demonstratia de leak/pool exhaustion a necesitat configurarea unui pool mic si timeout scurt pentru reproducere clara.

---

## Concluzie

Migrarea de la JDBC la ORM a simplificat codul de acces la date si a crescut mentenabilitatea aplicatiei.  
Implementarea connection pooling (HikariCP) a adus o imbunatatire foarte mare de performanta la obtinerea conexiunilor.  
Cerintele Lab 3 au fost acoperite: mapare entitati, CRUD prin ORM, tranzactii, configurare externalizata, masurare performanta, demonstratie leak/pool exhaustion, logging SQL generat.
