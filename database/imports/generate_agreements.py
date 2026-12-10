
import csv
from pathlib import Path
from reportlab.lib.pagesizes import A4
from reportlab.pdfgen import canvas

BASE_DIR = Path(__file__).resolve().parent.parent
CUSTOMERS_FILE = BASE_DIR / "seed" / "customers.csv"
OUTPUT_DIR = BASE_DIR / "seed" / "agreements"

OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

with CUSTOMERS_FILE.open(encoding="utf-8") as file:
    customers = list(csv.DictReader(file))

for customer in customers:
    customer_id = customer["id"]
    filename = f"agreement_{customer_id}.pdf"
    filepath = OUTPUT_DIR / filename

    pdf = canvas.Canvas(str(filepath), pagesize=A4)

    pdf.setTitle("IT Support Agreement")

    pdf.setFont("Helvetica-Bold", 20)
    pdf.drawString(50, 780, "IT Support Agreement")

    pdf.setFont("Helvetica", 12)
    pdf.drawString(50, 730, f"Agreement ID: AGR-{customer_id}")
    pdf.drawString(50, 705, f"Customer: {customer['name']}")
    pdf.drawString(50, 680, f"Company: {customer['company']}")
    pdf.drawString(50, 655, f"Email: {customer['email']}")

    pdf.setFont("Helvetica-Bold", 14)
    pdf.drawString(50, 610, "Services included")

    pdf.setFont("Helvetica", 12)
    pdf.drawString(50, 580, "- Laptop maintenance and troubleshooting")
    pdf.drawString(50, 555, "- Remote technical support")
    pdf.drawString(50, 530, "- Software installation and updates")
    pdf.drawString(50, 505, "- After-hours emergency support")

    pdf.setFont("Helvetica-Bold", 14)
    pdf.drawString(50, 455, "Support hours")

    pdf.setFont("Helvetica", 12)
    pdf.drawString(50, 425, "Monday-Friday: 08:00-16:00")
    pdf.drawString(50, 400, "Emergency support outside business hours.")

    pdf.setFont("Helvetica-Oblique", 10)
    pdf.drawString(50, 80, "Fictional agreement for educational purposes only.")

    pdf.save()

    print(f"Created: {filename}")

print("All agreements generated successfully.")
