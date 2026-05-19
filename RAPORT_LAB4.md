# Raport Lab 4 – Optimizarea performanței și bune practici

**Proiect:** `sgbd_lab1`  
**Autor:** Sara Munteanu  
**Data rulării benchmark-urilor:** 19 mai 2026  
**Mediu:** PostgreSQL 18.1, baza `Spitale`, Java 21, Hibernate 6.6.18, HikariCP

---

## Context

Laboratorul extinde aplicația din Lab 3 (ORM + connection pooling) cu tehnici de optimizare:

- demonstrarea și rezolvarea problemei **N+1**;
- **indexare** și analiză `EXPLAIN ANALYZE`;
- **paginare** OFFSET vs KEYSET;
- **cache** pentru entități read-only (departamente);
- **operații în masă** și reutilizare prepared statements;
- bune practici pentru conexiunea la baza de date.

**Set de date Lab 4:** 15 departamente, 10.000 angajați (`Lab4DataSeeder`).

---

## 0. Connection pooling (Lab 3 – referință la pornire)

| Variantă | Timp total (100 conexiuni) | Medie / conexiune |
|----------|----------------------------|-------------------|
| Fără pooling | 6208 ms | 62,08 ms          |
| Cu HikariCP | 19 ms | 0,19 ms           |

**Concluzie:** pool-ul reduce drastic costul obținerii conexiunilor. Demo-ul de leak confirmă epuizarea pool-ului când conexiunile nu sunt închise.

---

## 1. Problema N+1 și rezolvarea cu JOIN FETCH

### Sarcina A – Demonstrarea problemei

Pattern implementat în `NPlusOneBenchmark.runBad()`:

```java
// 1 interogare: SELECT d FROM Department d
// N interogări: SELECT ... FROM employees WHERE department_id = ? (lazy load)
```

### Sarcina B – Rezolvare cu JOIN FETCH

```java
SELECT DISTINCT d FROM Department d LEFT JOIN FETCH d.employees ORDER BY d.id
```

### Rezultate măsurate

| Metrică | N+1 (LAZY) | JOIN FETCH (EAGER) |
|---------|------------|---------------------|
| Timp execuție | **329 ms** | **250 ms** |
| Interogări JDBC (Session Metrics) | **16** | **1** |
| Departamente procesate | 15 | 15 |
| Reducere interogări | — | **93,75%** (16 → 1) |

**Notă:** Contorul Hibernate `queryExecutionCount` raportează „1 queries” în ambele cazuri; dovada reală a N+1 este în **Session Metrics** (`executing 16 JDBC statements` vs `executing 1 JDBC statement`).

### Analiză

- **Problema:** pentru fiecare departament, Hibernate execută o interogare separată pentru lista `employees` (relație `@OneToMany` LAZY).
- **Soluția:** `LEFT JOIN FETCH` încarcă departamentele și angajații într-o singură interogare SQL.
- **Compromis:** JOIN FETCH poate returna duplicate la departamente și transferă mai multe date dintr-o dată; folosiți-l doar când aveți nevoie de colecția asociată.

### Fragment EXPLAIN / plan (JOIN FETCH)

O singură interogare SQL cu join între `departments` și `employees` (confirmat: 1 JDBC statement, timp execuție SQL ~24 ms în Session Metrics).

---

## 2. Analiza performanței indexării

### Indexuri create (`sql/lab4_indexes.sql`)

```sql
CREATE INDEX idx_employees_email ON employees(email);
CREATE INDEX idx_employees_department_id ON employees(department_id);
CREATE INDEX idx_employees_salary ON employees(salary);
CREATE INDEX idx_employees_dept_salary ON employees(department_id, salary);
```

### Benchmark – 100 rulări / interogare, timp mediu (ms)

| Interogare | Fără index (ms) | Cu index (ms) | Îmbunătățire |
|------------|-----------------|---------------|--------------|
| Căutare email (`WHERE email = 'test@example.com'`) | 0,301 | 0,254 | **15,6%** |
| Căutare departament (`WHERE department_id = 5`) | 2,731 | 1,000 | **63,4%** |
| Interval salariu (`BETWEEN 50000 AND 80000`) | 10,676 | 11,284 | **-5,7%** |
| Multi-coloană (`department_id = 5 AND salary > 60000`) | 3,048 | 0,726 | **76,2%** |

### EXPLAIN ANALYZE – căutare email (cu index)

```
Index Scan using idx_employees_email on employees
  Index Cond: ((email)::text = 'test@example.com'::text)
  Execution Time: 0.068 ms
```

**Observație:** PostgreSQL folosește **Index Scan**, nu Sequential Scan.

### Analiză

| Interogare | De ce funcționează / nu funcționează indexul |
|------------|-----------------------------------------------|
| Email | Coloană unică, foarte selectivă → index eficient |
| Departament | Filtru pe FK → index reduce scanarea |
| Interval salariu | Returnează multe rânduri (~interval larg) → index pe `salary` singur poate fi mai lent decât seq scan |
| Multi-coloană | Index compus `(department_id, salary)` potrivit pentru ambele condiții |

---

## 3. Paginare – OFFSET vs KEYSET

**Set:** 10.000 angajați, dimensiune pagină 100, pagina din mijloc ≈ pagina 50/100.

| Scenariu | OFFSET (ms) | KEYSET (ms) |
|----------|-------------|-------------|
| Prima pagină | **44** | 118 |
| Pagina din mijloc (~50) | 33 | **9** |
| Ultima pagină | 27 | **6** |

### EXPLAIN ANALYZE

**OFFSET pagina 50** (`LIMIT 100 OFFSET 4900`):

- Index Scan pe `employees_pkey`, dar parcurge **~5000 rânduri** înainte de LIMIT.
- `Execution Time: 0,814 ms` (la nivel PostgreSQL; overhead Hibernate adaugă la OFFSET total).

**KEYSET** (`WHERE id > 4901 ORDER BY id LIMIT 100`):

- Index Scan cu `Index Cond: (id > 4901)`.
- Returnează direct **100 rânduri**.
- `Execution Time: 0,055 ms` la nivel PostgreSQL.

### Concluzie paginare

| Strategie | Când o folosiți |
|-----------|-----------------|
| **OFFSET** | Primele pagini, navigare la index de pagină arbitrar, seturi mici |
| **KEYSET** | Liste mari, scroll infinit, pagini adânci – performanță stabilă |

**UI:** tab „Lab 4 - Paginare angajati” – strategie OFFSET/KEYSET, dimensiuni 10/25/50/100, Anterior/Următor, total înregistrări.

---

## 4. Caching departamente

Implementare: `DepartmentCacheService` (EhCache programatic, TTL 5 minute).

| Eveniment | Timp măsurat | Observație |
|-----------|--------------|------------|
| Cache MISS (prima încărcare) | **12 ms** | Citire din PostgreSQL |
| Cache HIT (100 încărcări) | **0 ms** total | Date din memorie |
| Evicțiune la update | — | `cache.remove()` după `merge` |
| Reîncărcare după evicțiune | **2 ms** | Din nou din DB |

### Statistici cache

| Metrică | Valoare |
|---------|---------|
| Hits | 101 |
| Misses | 2 |
| Evictions | 1 |
| **Hit rate** | **98,1%** |

**Concluzie:** pentru date read-only accesate frecvent, cache-ul reduce latența; la actualizare este obligatorie invalidarea (evicțiune).

---

## 5. Operații în masă (667 angajați, departament id = 1)

Mărire salariu cu 10% – trei abordări:

| Abordare | Timp (ms) | Rânduri | Observație |
|----------|-----------|---------|------------|
| 1. Individual (`merge` în buclă) | **561** | 667 | ~667 UPDATE-uri JDBC |
| 2. Bulk UPDATE (`UPDATE ... WHERE department_id = ?`) | **89** | 667 | **Cea mai rapidă** |
| 3. Batch merge (flush/clear la 50) | **206** | 667 | Compromis |

**Session Metrics (individual):** 667 JDBC statements + 14 batches.  
**Session Metrics (bulk):** 1 JDBC statement.

### Compromisuri

| Abordare | Simplitate | Performanță | Flexibilitate |
|----------|------------|-------------|---------------|
| Individual | Mare | Scăzută | Maximă (logică per entitate) |
| Bulk UPDATE | Mare | Maximă | Minimă (fără listeners per rând) |
| Batch | Medie | Medie | Medie |

---

## 6. Reutilizare prepared statements (1000 iterații)

| Test | Timp (ms) |
|------|-----------|
| A – Query nou la fiecare iterație | **297** |
| B – Același `Query`, parametru schimbat | **208** |
| **Îmbunătățire** | **30,0%** |

**Concluzie:** reutilizarea obiectului `Query` Hibernate reduce overhead-ul de preparare.

---

## 7. Configurare conexiune și best practices

### Externalizare (`database.properties`)

- `jdbc.url`, `jdbc.user`, `jdbc.password` – nu sunt hardcodate în Java.
- Pool HikariCP: `maxSize=10`, `minIdle=5`, `connectionTimeoutMs=30000`, `idleTimeoutMs=600000`, `maxLifetimeMs=1800000`, `connectionTestQuery=SELECT 1`.

### Health check

```
{status=UP, database=Spitale, responseTimeMs=0}
```

Implementare: `DatabaseHealthCheck` + tab UI „Lab 4 - Health check DB”.

### Metrici Hibernate (după toate benchmark-urile)

| Metrică | Valoare |
|---------|---------|
| queryExecutionCount | 2012 |
| entityLoadCount | 15285 |
| sessionOpenCount | 17 |
| transactionCount | 4 |

---

## 8. Livrabile implementate

| Livrabil | Locație |
|----------|---------|
| Cod sursă optimizări | `src/main/java/ubbcluj/saramunteanu/` |
| Benchmark-uri automate | `benchmark/*`, `lab4/Lab4BenchmarkRunner` |
| Teste performanță | `src/test/java/.../Lab4PerformanceTest.java` |
| Scripturi SQL / indexuri | `sql/lab4_*.sql`, `src/main/resources/sql/` |
| Configurare pool + logging | `database.properties`, `hibernate.cfg.xml` |
| UI paginare + cache | `ui/EmployeePaginationFrame.java` |
| Raport | `RAPORT_LAB4.md` (acest fișier) |

---

## 9. Checklist producție

- [x] Evitare N+1 – `JOIN FETCH` demonstrat (16 → 1 interogări JDBC)
- [x] Indexuri pe coloane de filtrare – câștig 15–76% la interogări selective
- [x] Paginare KEYSET pentru pagini adânci
- [x] Cache cu invalidare la update (hit rate 98,1%)
- [x] Bulk UPDATE pentru volume mari (6× mai rapid decât individual)
- [x] Connection pool configurat extern
- [x] Health check DB
- [x] Metrici Hibernate

---

## 10. Lecții învățate

1. **Măsurați înainte de optimizare** – Session Metrics și `EXPLAIN ANALYZE` arată clar bottleneck-ul (16 query-uri vs 1).
2. **Indexurile nu ajută mereu** – interogările care returnează multe rânduri (interval salariu) pot prefera Sequential Scan.
3. **OFFSET nu scalează** la pagini adânci; KEYSET rămâne rapid (9 ms vs 33 ms la pagina 50).
4. **Cache-ul necesită invalidare** – fără evicțiune la update, datele devin stale.
5. **Bulk UPDATE** bate ORM per-rând când nu e nevoie de logică individuală.

## 11. Recomandări viitoare

- Migrări versionate (Flyway/Liquibase) pentru indexuri.
- `pg_stat_statements` pentru monitorizare interogări lente în producție.
- Second-level cache Hibernate (dacă se rezolvă compatibilitatea Java 21 + JAXB) sau Redis pentru cache distribuit.
- Export automat benchmark → JSON/CSV la fiecare rulare CI.

---

## 12. Rulare și reproducere

```bash
.\gradlew run
```

Pentru log-uri SQL în consolă (dovadă N+1 pentru profesor):

```properties
# database.properties
hibernate.show_sql=true
hibernate.format_sql=true
lab4.verbose=true
```

Pentru output scurt (implicit):

```properties
hibernate.show_sql=false
lab4.verbose=false
```

Teste automate (necesită PostgreSQL pornit):

```bash
.\gradlew test
```
