
const fs = require("node:fs");
const path = require("node:path");
const PDFDocument = require("pdfkit");
const { parse } = require("csv-parse/sync");
const { finished } = require("node:stream/promises");

const BASE_DIR = path.resolve(__dirname, "..");
const CUSTOMERS_FILE = path.join(BASE_DIR, "seed", "customers.csv");

const OUTPUT_DIR = process.env.OUTPUT_DIR ||
    path.join(BASE_DIR, "seed", "agreements");

async function main() {
    fs.mkdirSync(OUTPUT_DIR, { recursive: true });

    const customers = parse(
        fs.readFileSync(CUSTOMERS_FILE, "utf8"),
        {
            columns: true,
            skip_empty_lines: true,
            bom: true
        }
    );

    for (const customer of customers) {
        const customerId = customer.id;
        const filename = `agreement_${customerId}.pdf`;
        const filepath = path.join(OUTPUT_DIR, filename);

        const pdf = new PDFDocument({
            size: "A4",
            margin: 50,
            info: {
                Title: "IT Support Agreement"
            }
        });

        const stream = fs.createWriteStream(filepath);
        pdf.pipe(stream);

        pdf.font("Helvetica-Bold")
            .fontSize(20)
            .text("IT Support Agreement", 50, 50);

        pdf.font("Helvetica")
            .fontSize(12)
            .text(`Agreement ID: AGR-${customerId}`, 50, 100)
            .text(`Customer: ${customer.name}`, 50, 125)
            .text(`Company: ${customer.company}`, 50, 150)
            .text(`Email: ${customer.email}`, 50, 175);

        pdf.font("Helvetica-Bold")
            .fontSize(14)
            .text("Services included", 50, 220);

        pdf.font("Helvetica")
            .fontSize(12)
            .text("- Laptop maintenance and troubleshooting", 50, 250)
            .text("- Remote technical support", 50, 275)
            .text("- Software installation and updates", 50, 300)
            .text("- After-hours emergency support", 50, 325);

        pdf.font("Helvetica-Bold")
            .fontSize(14)
            .text("Support hours", 50, 375);

        pdf.font("Helvetica")
            .fontSize(12)
            .text("Monday-Friday: 08:00-16:00", 50, 405)
            .text("Emergency support outside business hours.", 50, 430);

        pdf.font("Helvetica-Oblique")
            .fontSize(10)
            .text(
                "Fictional agreement for educational purposes only.",
                50, 750
            );

        pdf.end();
        await finished(stream);

        console.log(`Created: ${filename}`);
    }

    console.log("All agreements generated successfully.");
}

main().catch(error => {
    console.error("Generation failed:", error.message);
    process.exitCode = 1;
});
