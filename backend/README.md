# Company Brain API

Java backend for person 3. Version 0.3 is read-only and uses the same customers, laptops, tickets, guides and agreement PDFs as the database branch seed.

The classes are ordinary Java. `ApiController` receives the request. `SampleCompanyRepository` walks the lists with a `for` loop. `MariaDbCompanyRepository` runs one SQL query per method and reads the rows with `while (rows.next())`. A record such as `Customer` is only the fields of one row.

`LT-1042` belongs to Matti Virtanen at Nordic IT Oy. The open ticket is `TK-1001`. The current after-hours guide is version 2. Version 1 is stored and is not returned by search.

## Run

From the repository root, `docker compose up --build` starts MariaDB, loads the seed, and serves this API at http://localhost:8090. The local password is `local-demo`.

To run only the sample lists, without MariaDB:

```powershell
cd backend
mvn spring-boot:run
```

Then open http://localhost:8080

With Docker the host port is 8090:

```powershell
cd backend
docker compose up --build
```

Tests:

```powershell
mvn test
```

## Routes

| Need | Route |
| --- | --- |
| Customer search | `GET /api/customers?q=nordic` |
| Customer details | `GET /api/customers/1` |
| All laptops | `GET /api/laptops` |
| Laptop lookup | `GET /api/laptops/LT-1042` |
| Laptop tickets | `GET /api/laptops/LT-1042/tickets` |
| All tickets | `GET /api/tickets` |
| One ticket | `GET /api/tickets/TK-1001` |
| Agreement | `GET /api/agreements/1` |
| Agreement PDF | `GET /api/agreements/1/file` |
| Guide search | `GET /api/guides?q=laptop` |
| Guide content | `GET /api/guides/after-hours-support` |

An unknown laptop, customer, ticket, agreement or guide returns `404`. A search with no hits returns `200` and an empty list. In this sample profile the agreement id is the same number as the customer id.

The contract is `src/main/resources/static/openapi.yaml`. It is also served at `/openapi.yaml`.

## MariaDB

The `sample` profile is the default, so the API runs without the school network. The `mariadb` profile reads the database from person 2. The routes stay the same. The password is not stored in git.

```powershell
$env:SPRING_PROFILES_ACTIVE = "mariadb"
$env:DB_HOST = "10.0.3.127"
$env:DB_PORT = "3306"
$env:DB_NAME = "school_project"
$env:DB_USER = "backend_user"
$env:DB_PASSWORD = "the password shared for backend_user"
mvn spring-boot:run
```

Those host values are already the defaults. Only `DB_PASSWORD` has to be set. The account is read-only. Guide search uses the current version. In the database that is the row pointed to by `current_version_id`. In the sample files, `after-hours-support_v2.md` replaces version 1 because the number 2 is higher.

## On the server

`deploy/company-brain-api.service` is the systemd unit for LXC 2. The password stays in `/etc/company-brain/api.env` as one line, `DB_PASSWORD=...`, and that file is not part of git.

## Not in this version

Login and creating tickets.
