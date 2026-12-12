# Company Brain API

Java backend for person 3. Version 0.1 is read-only and uses the same customers, laptops, tickets, guides and agreement PDFs as the database branch seed.

`LT-1042` belongs to Matti Virtanen at Nordic IT Oy. The open ticket is `TK-1001`. The current after-hours guide is version 2. Version 1 is stored and is not returned by search.

## Run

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
| Laptop lookup | `GET /api/laptops/LT-1042` |
| Laptop tickets | `GET /api/laptops/LT-1042/tickets` |
| One ticket | `GET /api/tickets/TK-1001` |
| Agreement | `GET /api/agreements/1` |
| Agreement PDF | `GET /api/agreements/1/file` |
| Guide search | `GET /api/guides?q=laptop` |
| Guide content | `GET /api/guides/after-hours-support` |

An unknown laptop, customer, ticket, agreement or guide returns `404`. A search with no hits returns `200` and an empty list. In this sample profile the agreement id is the same number as the customer id.

The contract is `src/main/resources/static/openapi.yaml`. It is also served at `/openapi.yaml`.

## Not in this version

MariaDB, login, creating tickets, and the systemd service. The database branch already documents the read-only account on `10.0.3.127`. The next slice connects this API to that database without changing these routes.
