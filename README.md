# Company Brain

Three parts live in this repository.

| Part | Folder | Who |
| --- | --- | --- |
| Desktop client | `CompanyBrain/` | Eero |
| Backend API | `backend/` | Serhii |
| Database | `database/` | Jere |
| Infrastructure | `Infra/` | Natalia |

The infrastructure containers and Nginx are not in this repository yet. The client talks only to the API at `http://localhost:8090/`. The API reads MariaDB. The database password for this local run is `local-demo`. It is not the school password.

```powershell
docker compose up --build
```

The first start creates the tables, loads the seed files, and starts the API. Then open the desktop client, or open http://localhost:8090/api/laptops/LT-1042

Stop it with `docker compose down`.

The desktop client notes below were written by Eero.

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
