package fi.vamk.companybrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;

import com.zaxxer.hikari.HikariDataSource;

import fi.vamk.companybrain.model.LaptopLookup;
import fi.vamk.companybrain.repo.MariaDbCompanyRepository;

@Testcontainers
class MariaDbRepositoryTest {

    @Container
    static final MariaDBContainer db = new MariaDBContainer("mariadb:11.8");

    @Test
    void readsTheTeamSchema() throws Exception {
        try (Connection connection = DriverManager.getConnection(db.getJdbcUrl(), db.getUsername(), db.getPassword())) {
            executeScript(connection, "schema/001_create_tables.sql");
            executeScript(connection, "schema/002_search_indexes.sql");
            insertRows(connection);
        }

        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(db.getJdbcUrl());
        dataSource.setUsername(db.getUsername());
        dataSource.setPassword(db.getPassword());
        try {
            MariaDbCompanyRepository repository = new MariaDbCompanyRepository(dataSource);

            LaptopLookup lookup = repository.laptop("LT-1042");
            assertEquals("Matti Virtanen", lookup.customer().name());
            assertEquals("Nordic IT Oy", lookup.customer().company());
            assertEquals("TK-1001", lookup.tickets().get(0).ticketNumber());
            assertEquals(1, repository.laptops().size());
            assertEquals(3, repository.tickets().size());
            assertEquals(2, repository.guide("after-hours-support").version());
            assertTrue(repository.guide("after-hours-support").markdown().contains("Emergency support procedure"));
            assertEquals(0, repository.searchGuides("Provide your laptop asset tag").size());
            assertTrue(new String(repository.agreementFile(1).bytes(), StandardCharsets.ISO_8859_1).startsWith("%PDF"));
            assertNull(repository.ticket("TK-2000").laptopId());
        } finally {
            dataSource.close();
        }
    }

    private static void executeScript(Connection connection, String path) throws Exception {
        String sql = new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        if (sql.startsWith("\uFEFF")) {
            sql = sql.substring(1);
        }
        try (Statement statement = connection.createStatement()) {
            for (String part : sql.split(";")) {
                String command = part.trim();
                if (!command.isEmpty()) {
                    statement.execute(command);
                }
            }
        }
    }

    private static void insertRows(Connection connection) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    INSERT INTO customers (id, name, email, phone, company)
                    VALUES (1, 'Matti Virtanen', 'matti@example.com', '0401234567', 'Nordic IT Oy')
                    """);
            statement.execute("""
                    INSERT INTO laptops (id, asset_tag, customer_id, model, serial_number)
                    VALUES (1, 'LT-1042', 1, 'Lenovo ThinkPad T14', 'SN100001')
                    """);
            statement.execute("""
                    INSERT INTO tickets (ticket_number, customer_id, laptop_id, title, status, description)
                    VALUES ('TK-1004', 1, 1, 'Windows update failure', 'closed', 'Windows updates were successfully installed.')
                    """);
            statement.execute("""
                    INSERT INTO tickets (ticket_number, customer_id, laptop_id, title, status, description)
                    VALUES ('TK-1001', 1, 1, 'Laptop does not start', 'open', 'Customer reports that laptop LT-1042 does not power on.')
                    """);
            statement.execute("""
                    INSERT INTO tickets (ticket_number, customer_id, laptop_id, title, status, description)
                    VALUES ('TK-2000', 1, NULL, 'No device', 'open', 'Account question')
                    """);
            statement.execute("""
                    INSERT INTO guides (slug, title) VALUES ('after-hours-support', 'After-hours support')
                    """);
            statement.execute("""
                    INSERT INTO guide_versions (guide_id, version_number, content)
                    VALUES (1, 1, 'Provide your laptop asset tag.')
                    """);
            statement.execute("""
                    INSERT INTO guide_versions (guide_id, version_number, content)
                    VALUES (1, 2, 'Emergency support procedure')
                    """);
            statement.execute("""
                    UPDATE guides
                    SET current_version_id = (SELECT id FROM guide_versions WHERE version_number = 2)
                    WHERE id = 1
                    """);
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO agreements (customer_id, filename, pdf_data) VALUES (1, 'agreement_1.pdf', ?)")) {
            statement.setBytes(1, "%PDF-1.1 sample".getBytes(StandardCharsets.US_ASCII));
            statement.execute();
        }
    }
}
