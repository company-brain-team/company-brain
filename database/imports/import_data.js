
const fs = require("node:fs/promises");
const path = require("node:path");
const mysql = require("mysql2/promise");
const { parse } = require("csv-parse/sync");

const BASE_DIR = path.resolve(__dirname, "..");
const SEED_DIR = path.join(BASE_DIR, "seed");

async function readCSV(filename) {
    const content = await fs.readFile(
        path.join(SEED_DIR, filename), "utf8"
    );

    return parse(content, {
        columns: true,
        skip_empty_lines: true,
        bom: true
    });
}

async function importCustomers(db) {
    const customers = await readCSV("customers.csv");

    for (const row of customers) {
        await db.execute(`
            INSERT INTO customers
            (id, name, email, phone, company)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                name = VALUES(name),
                email = VALUES(email),
                phone = VALUES(phone),
                company = VALUES(company)
        `, [
            row.id,
            row.name,
            row.email,
            row.phone,
            row.company
        ]);
    }

    console.log("Customers imported.");
}

async function importLaptops(db) {
    const laptops = await readCSV("laptops.csv");

    for (const row of laptops) {
        await db.execute(`
            INSERT INTO laptops
            (id, asset_tag, customer_id, model, serial_number)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                asset_tag = VALUES(asset_tag),
                customer_id = VALUES(customer_id),
                model = VALUES(model),
                serial_number = VALUES(serial_number)
        `, [
            row.id,
            row.asset_tag,
            row.customer_id,
            row.model,
            row.serial_number
        ]);
    }

    console.log("Laptops imported.");
}

async function importTickets(db) {
    const content = await fs.readFile(
        path.join(SEED_DIR, "tickets.json"), "utf8"
    );

    const tickets = JSON.parse(content);

    for (const ticket of tickets) {
        await db.execute(`
            INSERT INTO tickets
            (id, ticket_number, customer_id, laptop_id,
             title, status, description)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                ticket_number = VALUES(ticket_number),
                customer_id = VALUES(customer_id),
                laptop_id = VALUES(laptop_id),
                title = VALUES(title),
                status = VALUES(status),
                description = VALUES(description)
        `, [
            ticket.id,
            ticket.ticket_number,
            ticket.customer_id,
            ticket.laptop_id,
            ticket.title,
            ticket.status,
            ticket.description
        ]);
    }

    console.log("Tickets imported.");
}

async function importAgreements(db) {
    const directory = path.join(SEED_DIR, "agreements");

    const files = (await fs.readdir(directory))
        .filter(file => file.endsWith(".pdf"))
        .sort();

    for (const filename of files) {
        const match = filename.match(/^agreement_(\d+)\.pdf$/);

        if (!match) {
            throw new Error(`Invalid agreement filename: ${filename}`);
        }

        const customerId = Number(match[1]);
        const pdfData = await fs.readFile(
            path.join(directory, filename)
        );

        const [existing] = await db.execute(`
            SELECT id FROM agreements
            WHERE customer_id = ? AND filename = ?
        `, [customerId, filename]);

        if (existing.length > 0) {
            await db.execute(`
                UPDATE agreements
                SET pdf_data = ?
                WHERE id = ?
            `, [pdfData, existing[0].id]);
        } else {
            await db.execute(`
                INSERT INTO agreements
                (customer_id, filename, pdf_data)
                VALUES (?, ?, ?)
            `, [customerId, filename, pdfData]);
        }
    }

    console.log("PDF agreements imported.");
}

async function importGuides(db) {
    const directory = path.join(SEED_DIR, "guides");

    const files = (await fs.readdir(directory))
        .filter(file => file.endsWith(".md"))
        .sort();

    for (const filename of files) {
        const match = filename.match(/^(.+)_v(\d+)\.md$/);

        if (!match) {
            throw new Error(`Invalid guide filename: ${filename}`);
        }

        const slug = match[1];
        const version = Number(match[2]);

        const content = await fs.readFile(
            path.join(directory, filename), "utf8"
        );

        const title = content.split(/\r?\n/)[0]
            .replace(/^#+/, "")
            .trim();

        await db.execute(`
            INSERT INTO guides (slug, title)
            VALUES (?, ?)
            ON DUPLICATE KEY UPDATE
                title = VALUES(title)
        `, [slug, title]);

        const [rows] = await db.execute(`
            SELECT id FROM guides WHERE slug = ?
        `, [slug]);

        const guideId = rows[0].id;

        await db.execute(`
            INSERT INTO guide_versions
            (guide_id, version_number, content)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE
                content = VALUES(content)
        `, [guideId, version, content]);

        await db.execute(`
            UPDATE guides
            SET current_version_id = (
                SELECT id
                FROM guide_versions
                WHERE guide_id = ?
                ORDER BY version_number DESC
                LIMIT 1
            )
            WHERE id = ?
        `, [guideId, guideId]);
    }

    console.log("Markdown guides imported.");
}

async function main() {
    if (process.env.DB_PASSWORD === undefined) {
        throw new Error("DB_PASSWORD is required.");
    }

    const db = await mysql.createConnection({
        host: process.env.DB_HOST || "127.0.0.1",
        user: "root",
        password: process.env.DB_PASSWORD,
        database: process.env.DB_NAME || "school_project",
        charset: "utf8mb4"
    });

    try {
        await db.beginTransaction();

        await importCustomers(db);
        await importLaptops(db);
        await importTickets(db);
        await importAgreements(db);
        await importGuides(db);

        await db.commit();

        console.log("All data imported successfully.");
    } catch (error) {
        await db.rollback();
        throw error;
    } finally {
        await db.end();
    }
}

main().catch(error => {
    console.error("Import failed:", error.message);
    process.exitCode = 1;
});
