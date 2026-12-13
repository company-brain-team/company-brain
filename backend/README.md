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

## API design

The desktop client calls this service over HTTP and never opens the database itself. Every response is JSON with camelCase names, except the agreement file, which is the PDF bytes.

A list route returns an object with one array, for example `{"customers":[...]}`. A single record is the object itself. Search uses `?q=`. An empty search returns every row. A search with no hits returns `200` and an empty list.

`404` means the record does not exist. `400` means the request is badly shaped: the query is longer than 200 characters, a laptop tag does not start with `LT-`, or a ticket number does not start with `TK-`. `LT-9999` is a valid shape, so a missing laptop is `404`.

The same routes are listed in `src/main/resources/static/openapi.yaml`.

## Business logic

A laptop lookup is the Friday-evening case. `GET /api/laptops/LT-1042` loads the laptop, then the customer who owns it, then that customer's agreements, then the tickets whose `laptop_id` is that laptop. The tickets are returned with the newest id first.

Guide search and guide content use only the current version. In MariaDB that is the row `guides.current_version_id` points to. In the sample files, `after-hours-support_v2.md` replaces version 1 because 2 is higher. The older file stays stored and is not returned.

The service does not decide whether a loan laptop is allowed. It returns the agreement PDF. The account `backend_user` is allowed to run `SELECT` only, so this service cannot insert or update rows.

## Testing

`ApiTest` calls the HTTP routes with the sample lists. It checks the `LT-1042` customer, both ticket numbers, a `404` for `LT-9999`, a `400` for the tag `hello`, customer search, the current guide version, an empty search for text that exists only in version 1, the PDF header, and the full laptop and ticket lists.

`MariaDbRepositoryTest` starts MariaDB 11.8, runs the team migrations, inserts the same kind of rows, and checks the SQL methods.

`docker compose up --build` was also run on this computer. The importer loaded Jere's seed, and `GET /api/laptops/LT-1042` on port 8090 returned Matti Virtanen, the agreement PDF, and tickets `TK-1001` and `TK-1004`.

## Still needs the school servers

The systemd file is in the repository. It has not been installed on LXC 2, because that needs the container and the real `DB_PASSWORD`. Nginx, the firewall, and the three LXC containers are the infrastructure part and are not in this repository. Login and creating tickets are not part of this read-only service. The optional wiki editor and the question-answering feature have not been started.
