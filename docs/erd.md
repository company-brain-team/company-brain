# Database Entity Relationship Diagram

```mermaid
erDiagram
    customers ||--o{ laptops : owns
    customers ||--o{ tickets : submits
    customers ||--o{ agreements : has
    laptops o|--o{ tickets : relates_to
    guides ||--o{ guide_versions : contains
    guides o{--o| guide_versions : current_version

    customers {
        int id PK
        varchar name
        varchar email UK
        varchar phone
        varchar company
        timestamp created_at
    }

    laptops {
        int id PK
        int customer_id FK
        varchar asset_tag UK
        varchar model
        varchar serial_number UK
        timestamp created_at
    }

    tickets {
        int id PK
        int customer_id FK
        int laptop_id FK
        varchar ticket_number UK
        varchar title
        varchar status
        text description
        timestamp created_at
        timestamp updated_at
    }

    agreements {
        int id PK
        int customer_id FK
        varchar filename
        varchar mime_type
        longblob pdf_data
        timestamp created_at
    }

    guides {
        int id PK
        varchar slug UK
        varchar title
        int current_version_id FK
        timestamp created_at
    }

    guide_versions {
        int id PK
        int guide_id FK
        int version_number
        mediumtext content
        timestamp created_at
    }
```
