-- Migration 002: Search indexes

CREATE INDEX idx_customer_name
ON customers(name);

CREATE INDEX idx_customer_company
ON customers(company);

CREATE INDEX idx_ticket_status
ON tickets(status);

CREATE FULLTEXT INDEX idx_guide_title
ON guides(title);

CREATE FULLTEXT INDEX idx_guide_content
ON guide_versions(content);
