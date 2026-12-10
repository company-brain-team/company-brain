
import csv
import json
import re
import pymysql

from pathlib import Path
from getpass import getpass

BASE_DIR = Path(__file__).resolve().parent.parent
SEED_DIR = BASE_DIR / "seed"

connection = pymysql.connect(
    host="127.0.0.1",
    user="root",
    password=getpass("MariaDB password: "),
    database="school_project",
    charset="utf8mb4",
    autocommit=False
)


def import_customers(cursor):
    with (SEED_DIR / "customers.csv").open(
        encoding="utf-8"
    ) as file:
        for row in csv.DictReader(file):
            cursor.execute("""
                INSERT INTO customers
                (id, name, email, phone, company)
                VALUES (%s, %s, %s, %s, %s)
                ON DUPLICATE KEY UPDATE
                    name = VALUES(name),
                    email = VALUES(email),
                    phone = VALUES(phone),
                    company = VALUES(company)
            """, (
                row["id"],
                row["name"],
                row["email"],
                row["phone"],
                row["company"]
            ))

    print("Customers imported.")


def import_laptops(cursor):
    with (SEED_DIR / "laptops.csv").open(
        encoding="utf-8"
    ) as file:
        for row in csv.DictReader(file):
            cursor.execute("""
                INSERT INTO laptops
                (id, asset_tag, customer_id, model, serial_number)
                VALUES (%s, %s, %s, %s, %s)
                ON DUPLICATE KEY UPDATE
                    asset_tag = VALUES(asset_tag),
                    customer_id = VALUES(customer_id),
                    model = VALUES(model),
                    serial_number = VALUES(serial_number)
            """, (
                row["id"],
                row["asset_tag"],
                row["customer_id"],
                row["model"],
                row["serial_number"]
            ))

    print("Laptops imported.")


def import_tickets(cursor):
    with (SEED_DIR / "tickets.json").open(
        encoding="utf-8"
    ) as file:
        tickets = json.load(file)

    for ticket in tickets:
        cursor.execute("""
            INSERT INTO tickets
            (id, ticket_number, customer_id, laptop_id,
             title, status, description)
            VALUES (%s, %s, %s, %s, %s, %s, %s)
            ON DUPLICATE KEY UPDATE
                ticket_number = VALUES(ticket_number),
                customer_id = VALUES(customer_id),
                laptop_id = VALUES(laptop_id),
                title = VALUES(title),
                status = VALUES(status),
                description = VALUES(description)
        """, (
            ticket["id"],
            ticket["ticket_number"],
            ticket["customer_id"],
            ticket["laptop_id"],
            ticket["title"],
            ticket["status"],
            ticket["description"]
        ))

    print("Tickets imported.")


def import_agreements(cursor):
    for filepath in sorted(
        (SEED_DIR / "agreements").glob("*.pdf")
    ):
        customer_id = int(filepath.stem.split("_")[1])
        pdf_data = filepath.read_bytes()

        cursor.execute("""
            SELECT id FROM agreements
            WHERE customer_id = %s AND filename = %s
        """, (customer_id, filepath.name))

        existing = cursor.fetchone()

        if existing:
            cursor.execute("""
                UPDATE agreements
                SET pdf_data = %s
                WHERE id = %s
            """, (pdf_data, existing[0]))
        else:
            cursor.execute("""
                INSERT INTO agreements
                (customer_id, filename, pdf_data)
                VALUES (%s, %s, %s)
            """, (
                customer_id,
                filepath.name,
                pdf_data
            ))

    print("PDF agreements imported.")


def import_guides(cursor):
    for filepath in sorted(
        (SEED_DIR / "guides").glob("*.md")
    ):
        match = re.fullmatch(
            r"(.+)_v(\d+)", filepath.stem
        )

        if not match:
            raise ValueError(
                f"Invalid guide filename: {filepath.name}"
            )

        slug = match.group(1)
        version = int(match.group(2))

        content = filepath.read_text(encoding="utf-8")
        title = content.splitlines()[0].lstrip("#").strip()

        cursor.execute("""
            INSERT INTO guides (slug, title)
            VALUES (%s, %s)
            ON DUPLICATE KEY UPDATE
                title = VALUES(title)
        """, (slug, title))

        cursor.execute("""
            SELECT id FROM guides WHERE slug = %s
        """, (slug,))

        guide_id = cursor.fetchone()[0]

        cursor.execute("""
            INSERT INTO guide_versions
            (guide_id, version_number, content)
            VALUES (%s, %s, %s)
            ON DUPLICATE KEY UPDATE
                content = VALUES(content)
        """, (guide_id, version, content))

        cursor.execute("""
            UPDATE guides
            SET current_version_id = (
                SELECT id
                FROM guide_versions
                WHERE guide_id = %s
                ORDER BY version_number DESC
                LIMIT 1
            )
            WHERE id = %s
        """, (guide_id, guide_id))

    print("Markdown guides imported.")


try:
    with connection.cursor() as cursor:
        import_customers(cursor)
        import_laptops(cursor)
        import_tickets(cursor)
        import_agreements(cursor)
        import_guides(cursor)

    connection.commit()
    print("All data imported successfully.")

except Exception as error:
    connection.rollback()
    print(f"Import failed: {error}")
    raise

finally:
    connection.close()
