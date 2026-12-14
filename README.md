# Company Brain

Internal support application for **Ember Island IT Services**, Cloud Computing final assignment, group 9.

A support technician can look up a laptop, see which customer owns it, open the customer's support agreement (PDF), review past tickets, and search the current support guides.

## Status

| Part | State |
|---|---|
| Desktop client (WPF) | Done, connects to the deployed server |
| Backend API (Spring Boot) | Done, running on LXC 2 as a systemd service |
| Database (MariaDB) | Done, running on LXC 3 with nightly backups |
| Infrastructure (Nginx, HTTPS, network) | Done, running on LXC 1 |
| End-to-end test (LT-1042 scenario) | Passes through the server, see [Testing](#testing) |

The system is live at **`https://vamk.net:33025/`**.

## Architecture

```
Desktop client --HTTPS--> vamk.net:33025 --> LXC 1 Nginx --HTTP--> LXC 2 API --SQL--> LXC 3 MariaDB
(Windows, WPF)            school port         10.0.3.125:80         10.0.3.126:8080      10.0.3.127:3306
                          forward             reverse proxy, TLS    Spring Boot, Java 21  school_project
```

- The three LXC containers run on the school's Proxmox server, on the internal network `10.0.3.0/24`.
- The outside world reaches them only through the teacher's port forwards on `vamk.net`. Only LXC 1 (Nginx) is meant to answer from outside.
- Nginx terminates HTTPS and forwards `/api/` requests to the API. Because only port 80 is forwarded, Nginx serves HTTPS on port 80.
- The API reads the database with a read-only account (`backend_user`, SELECT only).
- The database accepts connections only from the API container.

## Team

| Part | Folder | Who |
|---|---|---|
| Desktop client | [`CompanyBrain/`](#company-brain--desktop-client) (notes below) | Eero |
| Backend API | [`backend/`](backend/README.md) | Serhii |
| Database and data | [`database/`](database/README.md) | Jere |
| Infrastructure and deployment | [`infra/`](infra/README.md) | Natalia |

## Repository structure

```
CompanyBrain/        WPF desktop client (.NET 8)
backend/             Spring Boot API, Dockerfile, systemd unit (deploy/)
database/            SQL migrations, seed data (CSV, JSON, PDF, Markdown), import tool
infra/               Nginx config, setup and deploy scripts, firewall rules
docs/                ERD of the database
scripts/             Database backup script
docker-compose.yml   Whole stack locally (MariaDB + importer + API)
```

## Using the client

1. **Trust the server certificate (once per laptop).** The server uses a self-signed certificate, and the client refuses untrusted certificates:
   ```powershell
   scp -P 23025 root@vamk.net:/etc/nginx/ssl/company-brain.crt .
   certutil -user -addstore Root company-brain.crt
   ```
   Click **Yes** in the security warning. Check: `https://vamk.net:33025/api/health` opens in a browser without a warning.
2. **Run the client.** Open `CompanyBrain/CompanyBrain.sln` in Visual Studio and press **F5**.

The server address is set in `CompanyBrain/CompanyBrain/Services/ApiService.cs` (`BaseAddress`).

## Running everything locally

For development without the school servers (needs Docker Desktop):

```powershell
docker compose up --build
```

The first start creates the tables, loads the seed files and starts the API at http://localhost:8090. Try http://localhost:8090/api/laptops/LT-1042. Stop with `docker compose down`.

The local database password is `local-demo`. It is not a server password.

To use the client against the local stack, set `BaseAddress` in `ApiService.cs` to `http://localhost:8090/`.

## Deploying to the servers

Step-by-step guide: [`infra/README.md`](infra/README.md). In short:

| Container | What runs | How it is set up |
|---|---|---|
| LXC 1 | Nginx + TLS certificate | `infra/scripts/setup-nginx-lxc1.sh` |
| LXC 2 | API jar as `company-brain-api` systemd service | Build the jar with Docker, copy with `scp`, run `infra/scripts/deploy-backend-lxc2.sh` |
| LXC 3 | MariaDB, migrations, seed import, backups | [`database/README.md`](database/README.md) |

Passwords are never stored in this repository. The API's database password lives in `/etc/company-brain/api.env` on LXC 2 (root only).

## API

| Route | Returns |
|---|---|
| `GET /api/health` | Server status |
| `GET /api/customers?q=` | Customer search by name or ID |
| `GET /api/customers/{id}` | Customer with laptops, agreements and tickets |
| `GET /api/laptops`, `GET /api/laptops/{assetTag}` | Laptops, one laptop with its customer |
| `GET /api/laptops/{assetTag}/tickets` | Tickets for a laptop |
| `GET /api/tickets`, `GET /api/tickets/{ticketNumber}` | Tickets |
| `GET /api/agreements/{id}`, `GET /api/agreements/{id}/file` | Agreement metadata, the PDF |
| `GET /api/guides?q=`, `GET /api/guides/{slug}` | Guide search, current version of a guide |

Full contract: `backend/src/main/resources/static/openapi.yaml`, also served at `https://vamk.net:33025/openapi.yaml`.

## Testing

**Scenario from the assignment:** on a Friday evening laptop LT-1042 will not start.

1. Look up **LT-1042**: Lenovo ThinkPad T14, customer **Nordic IT Oy**, open ticket **TK-1001** "Laptop does not start"
2. Open the customer's support agreement PDF: does it include a loan laptop?
3. Search guides for **after**: open the after-hours support guide (current version 2)

**Automated server test**, run on LXC 1:

```bash
bash infra/scripts/check-stack.sh
```

Result on 13.12.2026: 8/8 PASS. All scenario steps through HTTPS, HTTP redirected to HTTPS, and the database is not reachable from LXC 1.

Each part has its own tests: see the [backend](backend/README.md), [database](database/README.md) and [client](#company-brain--desktop-client) READMEs. Network tests are in [`infra/firewall.md`](infra/firewall.md).

## Security

- HTTPS between the client and the server (TLS 1.2/1.3)
- Only Nginx is meant to face the internet; the API and database stay on the internal network
- Read-only database account for the API
- No passwords in Git; server secrets are in root-only files
- The template's Apache web server is disabled where it is not needed, so port 80 of LXC 2 and LXC 3 does not answer

## Known limitations

- **Self-signed certificate.** Each laptop must trust it manually. Production would use a certificate from a public CA, for example Let's Encrypt with a real domain.
- **Shared passwords.** The school gave one password for all containers, and the database account uses the same one. Production would use a separate password per account.
- **No login.** Anyone who can reach the server can read the data. The API is read-only.
- **Backups stay on LXC 3.** Losing that container would also lose its backups. External backup storage would fix this.
- **One server.** All containers run on one Proxmox host, so there is no redundancy.

---

# Company Brain – Desktop Client

## Overview

The Company Brain desktop client is a Windows application developed for the support staff of Ember Island IT Services.

It allows support technicians to search for customers and laptops, review support agreements and tickets, and read support guides.

The application is developed using **C#, .NET 8, WPF and XAML**.

## Architecture

The desktop client communicates with the backend through a REST API. It does not communicate directly with the database.

```text
Desktop Client (WPF)
        |
     REST API
        |
     Backend
        |
     Database
```

The backend returns data in JSON format, which is deserialized into C# objects and displayed in the user interface.

The current development API address is `http://localhost:8090/`.

## Project Structure

The desktop client is divided into three main folders:

- **Models:** Application data structures.
- **Services:** Backend communication and document processing.
- **Views:** User interface and application logic.

### Main Files

| File | Purpose |
|---|---|
| App.xaml | Application startup and shared resources |
| MainWindow.xaml | Main window layout and navigation sidebar |
| MainWindow.xaml.cs | Navigation logic and active view selection |
| CompanyBrain.csproj | Project configuration and dependencies |
| AssemblyInfo.cs | Assembly-level configuration |

## Models

Models represent the data received from the backend.

| File | Purpose |
|---|---|
| ApiResponses.cs | Structures for backend API responses |
| Customer.cs | Basic customer and contact information |
| CustomerDetails.cs | Customer information, laptops, agreements and tickets |
| Laptop.cs | Device ID, model, serial number and customer ID |
| LaptopLookup.cs | Detailed laptop information and related customer data |
| SupportAgreement.cs | Support agreement information and PDF references |
| SupportGuide.cs | Guide summaries, versions and Markdown content |
| SupportTicket.cs | Ticket information, description and status |

## Services

### ApiService.cs

Handles communication between the desktop client and backend.

- Uses a shared HttpClient instance.
- Sends HTTP GET requests to the REST API.
- Deserializes JSON responses into C# models.
- Uses asynchronous methods with async and await.
- Has a request timeout of 15 seconds.

Centralizing API communication prevents unnecessary code duplication between views.

### MarkdownService.cs

Converts Markdown content received from the backend into WPF FlowDocuments.

Supports headings, paragraphs, ordered lists, unordered lists and hyperlinks.

### PdfService.cs

Downloads support agreement PDFs through ApiService, saves them as temporary files and opens them using the default Windows PDF application.

This service is shared between the Support Agreements view and both detail windows.

## Views

Each view consists of two files:

- **.xaml:** Defines the visual layout, controls, styling and data bindings.
- **.xaml.cs:** Handles events, API requests, searches and application logic.

| View | Functionality |
|---|---|
| DashboardView | Backend status, statistics, global search and refresh |
| CustomersView | Search customers by organisation name or customer ID |
| CustomerDetailsWindow | Displays customer information, laptops, agreements and tickets |
| LaptopsView | Search laptops by device ID |
| LaptopDetailsWindow | Displays laptop information, owner, agreements and tickets |
| SupportAgreementsView | Lists support agreements and opens PDF documents |
| SupportTicketsView | Ticket search, status filtering and detailed descriptions |
| SupportGuidesView | Keyword search and formatted Markdown documentation |

The six main views are WPF UserControls displayed inside the MainWindow ContentControl. Customer and laptop details are displayed in separate windows.

## API Endpoints

| Endpoint | Purpose |
|---|---|
| GET /api/health | Check backend availability |
| GET /api/customers | Retrieve and search customers |
| GET /api/customers/{id} | Retrieve customer details |
| GET /api/laptops | Retrieve laptops |
| GET /api/laptops/{assetTag} | Retrieve laptop details |
| GET /api/laptops/{assetTag}/tickets | Retrieve laptop tickets |
| GET /api/tickets | Retrieve support tickets |
| GET /api/tickets/{ticketNumber} | Retrieve a specific ticket |
| GET /api/agreements/{id} | Retrieve agreement information |
| GET /api/agreements/{id}/file | Download agreement PDF |
| GET /api/guides | Retrieve and search guides |
| GET /api/guides/{slug} | Retrieve guide content |

Customer and support guide searches use the `q` query parameter. Laptop and ticket filtering is performed locally using data retrieved from the backend.

## Important Programming Concepts

- **Data Binding:** Connects C# model properties to WPF interface elements.
- **DataContext:** Defines the object used as the source for data bindings.
- **ItemsSource:** Connects collections to controls such as DataGrid and ListBox.
- **Async/Await:** Allows network requests without blocking the user interface.
- **LINQ:** Used for searching, filtering, counting and removing duplicate records.
- **Event Handlers:** Execute application logic when users interact with interface elements.
- **JSON Deserialization:** Converts backend responses into C# objects.
- **FlowDocument:** Displays formatted support guide content.

The application uses a code-behind architecture rather than a full MVVM implementation.

## Example: Laptop Search

When a technician searches for laptop LT-1042:

1. LaptopsView retrieves laptop data through ApiService.
2. Matching laptops are displayed in the DataGrid.
3. Double-clicking a laptop retrieves its detailed information and tickets.
4. LaptopDetailsWindow displays the device, customer and related support information.
5. The technician can open the customer's support agreement PDF or Customer Details window.

The technician can then use SupportGuidesView to find relevant troubleshooting instructions.

## Error Handling

The application uses try-catch-finally blocks to handle API errors, connection failures and unsuccessful document requests.

Buttons can be temporarily disabled during requests to prevent repeated operations.

The application displays error messages instead of crashing when the backend is unavailable.

## Testing

The desktop client has been tested against the current backend using sample data.

- All main views and navigation tested.
- Customer, laptop, ticket and guide searches tested.
- PDF opening tested.
- Markdown headings and lists tested.
- All 16 error-handling tests passed.
- Final build completed with 0 errors and 0 warnings.

Unused folders and unnecessary code have been removed. The desktop client retrieves its application data through the backend instead of using local mock data.

## Remaining Tasks

- Verify Markdown hyperlinks.
- Perform end-to-end testing with the integrated database.
- Configure the final backend API address.
- Package CompanyBrain.exe.
- Publish the final application through GitHub Releases.

The executable will contain the desktop client and its required runtime components. The backend and database must be deployed separately.
