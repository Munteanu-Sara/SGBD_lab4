# SGBD Lab 3 + Lab 4 - ORM, Pooling & Performance

This project includes:
- **Lab 3:** ORM (Hibernate), HikariCP, Swing UI Spitale/Secții
- **Lab 4:** N+1, indexare, paginare, cache, bulk updates, benchmark-uri

## Lab 4 quick start

1. PostgreSQL database `Spitale` (same as Lab 3)
2. Run app: `./gradlew run` – seeds 10k employees if missing, runs benchmarks to console (quiet by default)
3. For SQL logs in console (report): set `hibernate.show_sql=true` in `database.properties`
3. UI tabs: Spitale | Paginare angajați | Health check
4. Report: `RAPORT_LAB4.md`

Optional SQL (manual):
```bash
psql -U postgres -d Spitale -f sql/lab4_schema.sql
psql -U postgres -d Spitale -f sql/lab4_indexes.sql
```

---

# SGBD Lab 3 - ORM + Connection Pooling

Lab 3 scope:
- Hibernate ORM (JPA annotations)
- HikariCP connection pooling
- Swing UI (same master-detail idea: `Spital` -> `Sectii_Spital`)

## 1) Database setup

Create database (if missing):

```sql
CREATE DATABASE Spitale;
```

Run script:

```bash
psql -U postgres -d Spitale -f sql/schema_and_data.sql
```

## 2) Configuration (externalized)

Edit `src/main/resources/database.properties`:

- `jdbc.url`
- `jdbc.user`
- `jdbc.password`
- `pool.maxSize`
- `pool.minIdle`
- `pool.connectionTimeoutMs`

No DB credentials are hardcoded in Java code.

## 3) ORM implementation

Entities:
- `model/Spital.java`
- `model/SectieSpital.java`

Mapping includes:
- primary keys
- FK relation 1-N
- column mappings
- navigation properties

Query style:
- HQL/ORM API in `dao/DatabaseManager.java`
- No manual SQL in CRUD code

Transactions:
- all write operations use Hibernate transactions

Lazy/Eager:
- default relation loading is LAZY
- eager example with `left join fetch` in `getAllSpitaleWithSectiiEager()`

## 4) Connection pooling + performance

`benchmark/ConnectionPoolBenchmark.java` prints:
- 100 connections without pooling
- 100 connections with HikariCP pooling
- total and average times
- leak scenario (pool exhaustion when not closing connections), then fixed

Run app and check console output.

## 5) Run

From IDE: run `Main`

Or:

```bash
./gradlew run
```
