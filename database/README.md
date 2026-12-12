# School Project – Database and Data

## 1. Overview

The database component provides centralized storage for customers, laptops, support tickets, customer agreements and technical support guides.

The database is hosted on LXC 3 using MariaDB 11.8. The backend application connects from LXC 2 using a dedicated read-only database account.

## 2. Technologies

- MariaDB 11.8
- Node.js and npm
- mysql2
- PDFKit and csv-parse
- SQL migrations
- CSV, JSON, PDF and Markdown
- Cron and mariadb-dump
- Mermaid ERD

## 3. Project Structure

```text
school-project/
├── database/
│   ├── migrations/
│   │   ├── 001_create_tables.sql
│   │   └── 002_search_indexes.sql
│   ├── seed/
│   │   ├── customers.csv
│   │   ├── laptops.csv
│   │   ├── tickets.json
│   │   ├── agreements/
│   │   └── guides/
│   ├── imports/
│   │   ├── generate_agreements.js
│   │   ├── generate_guides.js
│   │   └── import_data.js
│   ├── backups/
│   ├── package.json
│   └── package-lock.json
├── docs/
│   └── erd.md
├── scripts/
│   └── backup.sh
└── README.md
```

## 4. Database Model

The database contains six tables:

| Table | Purpose |
|---|---|
| customers | Customer information |
| laptops | Customer-owned laptops |
| tickets | Technical support requests |
| agreements | Customer agreements stored as PDF binary data |
| guides | Guide metadata and current version reference |
| guide_versions | Markdown content and version history |

Primary keys, foreign keys and unique constraints maintain relationships and data integrity.

The entity relationship diagram is available in `docs/erd.md`.

## 5. Sample Data

| Data | Format | Quantity |
|---|---|---:|
| Customers | CSV | 5 |
| Laptops | CSV | 6 |
| Support tickets | JSON | 6 |
| Customer agreements | PDF | 5 |
| Technical guides | Markdown | 6 |
| Guide versions | Markdown | 7 |

All sample customer information is fictional.

The dataset includes laptop LT-1042, its associated customer and support tickets, and an after-hours support guide.

## 6. Database Setup

Create the database on a fresh MariaDB installation:

```sql
CREATE DATABASE school_project
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

Apply the migrations in order:

```bash
cd /opt/school-project

mariadb -u root -p school_project \
  < database/migrations/001_create_tables.sql

mariadb -u root -p school_project \
  < database/migrations/002_search_indexes.sql
```

These migrations are intended for initial database setup.

## 7. Data Import

Install the Node.js dependencies:

```bash
cd /opt/school-project/database

npm ci
```

Run the import tool:

```bash
read -rsp "MariaDB root password: " DB_PASSWORD
echo
DB_PASSWORD="$DB_PASSWORD" node imports/import_data.js
unset DB_PASSWORD
```

The import tool reads CSV, JSON, PDF and Markdown files and inserts or updates the corresponding database records.

Parameterized SQL statements and database transactions are used. Failed imports are rolled back.

Repeated sequential imports were tested and did not create duplicate records.

## 8. Guide Versioning

Guides and their versions are stored in separate tables.

Each guide has a unique slug. Each version has a version number and Markdown content.

The import tool selects the highest version number as the current version and updates the current_version_id reference.

Older versions remain stored in the database. Backend guide retrieval and search should use only the current version.

## 9. Search

Database indexes support customer searches and ticket filtering.

FULLTEXT indexes are provided for guide titles and guide version content.

Example current-version content search:

```sql
SELECT g.title, gv.version_number
FROM guides g
JOIN guide_versions gv
    ON g.current_version_id = gv.id
WHERE MATCH(gv.content)
AGAINST('emergency' IN NATURAL LANGUAGE MODE);
```

## 10. Backups

Database backups are created using mariadb-dump.

The automated backup script is located at:

```text
/opt/school-project/scripts/backup.sh
```

Backups are stored in:

```text
/opt/school-project/database/backups/
```

The backup schedule runs daily at 02:00 server time. Automated backup files are retained for approximately 14 days.

The backup process uses a dedicated database account and a protected credentials file.

Manual backup creation, automated script execution and database restoration have been tested successfully. The first scheduled cron execution was verified successfully on December 10, 2026.

## 11. Backend Connection

| Setting | Value |
|---|---|
| Database host | 10.0.3.127 |
| Database port | 3306 |
| Database name | school_project |
| Username | backend_user |
| Permissions | SELECT |
| Backend IP | 10.0.3.126 |

The database password is shared securely with the backend developer and is not included in the documentation.

MariaDB listens on localhost and the internal LXC 3 IP address.

Container-level firewall rules restrict database access to localhost and LXC 2. Further infrastructure security verification is coordinated with Person 1.

## 12. Testing

The following tests were completed successfully:

- Database migration execution
- Sample data import
- Repeated import without duplicate records
- Customer and laptop relationships
- LT-1042 laptop lookup
- PDF binary storage
- Guide version selection
- Full-text guide search
- Database backup creation
- Database restoration
- Automated backup script execution
- Remote database connection from LXC 2
- Backend read-only permission verification
- JavaScript importer tested against a separate restore database
- All 35 database records verified after JavaScript import
- JavaScript PDF generator tested successfully with five PDF files
- JavaScript Markdown generator tested with seven files identical to the original files
- Scheduled nightly backup execution verified

## 13. Limitations and Further Work

MariaDB was selected because it was already installed in the provided container. The assignment specifies PostgreSQL backup tooling, so the MariaDB substitution has been approved by the project team.

Guide ownership of the current version and consistency between ticket customers and laptop owners are handled by the import process rather than additional database constraints.

Backups are currently stored on the database container. External backup storage would provide additional protection against container failure.

Final infrastructure security verification and backend application integration are coordinated with the other team members.
