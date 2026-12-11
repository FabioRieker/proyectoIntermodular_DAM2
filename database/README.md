# Database

The backend and the SQL scripts in this folder build the same database. They are two separate
routes and each one starts from its own empty database.

| Route | What creates the tables | Use it to |
| :--- | :--- | :--- |
| 1. Backend + Flyway | `backend/src/main/resources/db/migration` (schema and roles) and `db/dev` (test users) | Run the application, the tests and Postman |
| 2. SQL scripts | `schema.sql` + `data.sql` | Review the data model and the sample data with `psql` only |

`schema.sql` creates the same structure as `V1__esquema_inicial.sql`. Keep both files in step when
the model changes.

All the commands are run from the root of the repository, with the database container started
(`docker compose up -d`). The container is `vulnfollowup-db` and the user is `vuln_admin`, unless you
changed `POSTGRES_USER` in `.env`.

## Route 1: set up the backend database with Flyway

The backend database must be empty only the first time you set it up. The `vulnfollowup` database
that `docker compose` creates is empty, so you only need to start the backend:

```bash
# Terminal 1, at the root of the repository. The subshell keeps this terminal there.
(cd backend && bash ./mvnw spring-boot:run)
```

On that first start, Flyway creates the tables, the `flyway_schema_history` table, the three roles
and the test users. Later starts reuse the same database, with its data and the Flyway history:
Flyway finds nothing new to apply and the data stays. Do not empty the database before each start.

Do not run `schema.sql` or `data.sql` on this database. To load the sample data, use
`api/cargar-datos.sh` (see the main [README](../README.md)).

The backend keeps running in terminal 1. Run the commands below from another terminal, also at the
root of the repository. `comprobar.sql` also works on this database. It runs inside a transaction
and undoes its changes at the end:

```bash
docker exec -i vulnfollowup-db psql -X -v ON_ERROR_STOP=1 -U vuln_admin -d vulnfollowup < database/comprobar.sql
```

## Route 2: check the SQL scripts on a separate empty database

Create a separate database, `vulnfollowup_sql`, and run the three scripts in this order:

```bash
docker exec vulnfollowup-db createdb -U vuln_admin vulnfollowup_sql

docker exec -i vulnfollowup-db psql -X -v ON_ERROR_STOP=1 -U vuln_admin -d vulnfollowup_sql < database/schema.sql
docker exec -i vulnfollowup-db psql -X -v ON_ERROR_STOP=1 -U vuln_admin -d vulnfollowup_sql < database/data.sql
docker exec -i vulnfollowup-db psql -X -v ON_ERROR_STOP=1 -U vuln_admin -d vulnfollowup_sql < database/comprobar.sql
```

- `schema.sql` creates the tables, constraints and indexes.
- `data.sql` loads the three roles, the test users, two providers, four assets and one
  vulnerability linked to two assets with its CVSS assessment.
- `comprobar.sql` prints four `NOTICE` lines that start with `OK:` and leaves the data unchanged.

`data.sql` is meant for an empty database: if you run it twice, PostgreSQL rejects the duplicate
roles.

**Optional reset.** To repeat route 2 from the start, drop the disposable `vulnfollowup_sql`
database and run the steps again. This deletes only `vulnfollowup_sql`; the backend database
(`vulnfollowup`) and its data are not touched:

```bash
docker exec vulnfollowup-db dropdb -U vuln_admin vulnfollowup_sql
```

## Flyway error when the backend uses the script database

If you start the backend with `DB_URL` pointing at a database created with `schema.sql`, it stops
with this error:

```text
Found non-empty schema(s) "public" but no schema history table. Use baseline() or set
baselineOnMigrate to true to initialize the schema history table.
```

The scripts create the tables but not `flyway_schema_history`, so Flyway cannot know which
migrations have been applied. It refuses to work on a schema it did not create.

The fix is to start the backend on the database from route 1 or on another empty one. Do not turn
on `baselineOnMigrate` for this: Flyway would mark `V1` as applied without checking that the schema
matches it.
