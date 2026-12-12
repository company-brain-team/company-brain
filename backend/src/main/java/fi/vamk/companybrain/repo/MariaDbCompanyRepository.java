package fi.vamk.companybrain.repo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import fi.vamk.companybrain.api.NotFoundException;
import fi.vamk.companybrain.model.AgreementInfo;
import fi.vamk.companybrain.model.Customer;
import fi.vamk.companybrain.model.CustomerDetails;
import fi.vamk.companybrain.model.GuideDocument;
import fi.vamk.companybrain.model.GuideSummary;
import fi.vamk.companybrain.model.Laptop;
import fi.vamk.companybrain.model.LaptopLookup;
import fi.vamk.companybrain.model.Ticket;

/**
 * Same answers as the sample repository, but each method runs one SQL query.
 * The ? marks are filled by setString or setInt, so the search text cannot change the query.
 */
public class MariaDbCompanyRepository implements CompanyRepository {

    private final DataSource dataSource;

    public MariaDbCompanyRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Customer> searchCustomers(String query) {
        String needle = query == null ? "" : query.trim();
        if (needle.isEmpty()) {
            String sql = "SELECT id, name, email, phone, company FROM customers ORDER BY id";
            List<Customer> found = new ArrayList<>();
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    found.add(readCustomer(rows));
                }
            } catch (SQLException exception) {
                throw new IllegalStateException("Database query failed", exception);
            }
            return found;
        }

        String sql = "SELECT id, name, email, phone, company FROM customers "
                + "WHERE LOWER(name) LIKE ? OR LOWER(email) LIKE ? "
                + "OR LOWER(IFNULL(phone, '')) LIKE ? OR LOWER(IFNULL(company, '')) LIKE ? "
                + "ORDER BY id";
        String like = "%" + needle.toLowerCase() + "%";
        List<Customer> found = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, like);
            statement.setString(2, like);
            statement.setString(3, like);
            statement.setString(4, like);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    found.add(readCustomer(rows));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        return found;
    }

    @Override
    public CustomerDetails customer(int id) {
        Customer customer = findCustomer(id);
        return new CustomerDetails(
                customer,
                laptopsOfCustomer(id),
                agreementsOfCustomer(id),
                ticketsOfCustomer(id)
        );
    }

    @Override
    public List<Laptop> laptops() {
        String sql = "SELECT id, asset_tag, customer_id, model, serial_number FROM laptops ORDER BY asset_tag";
        List<Laptop> found = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                found.add(readLaptop(rows));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        return found;
    }

    @Override
    public LaptopLookup laptop(String assetTag) {
        Laptop laptop = findLaptop(assetTag);
        Customer customer = findCustomer(laptop.customerId());
        return new LaptopLookup(
                laptop,
                customer,
                agreementsOfCustomer(laptop.customerId()),
                ticketsOfLaptop(laptop.id())
        );
    }

    @Override
    public List<Ticket> ticketsForAsset(String assetTag) {
        Laptop laptop = findLaptop(assetTag);
        return ticketsOfLaptop(laptop.id());
    }

    @Override
    public List<Ticket> tickets() {
        String sql = "SELECT id, ticket_number, customer_id, laptop_id, title, status, description "
                + "FROM tickets ORDER BY id DESC";
        List<Ticket> found = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                found.add(readTicket(rows));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        return found;
    }

    @Override
    public Ticket ticket(String ticketNumber) {
        String sql = "SELECT id, ticket_number, customer_id, laptop_id, title, status, description "
                + "FROM tickets WHERE ticket_number = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, ticketNumber);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return readTicket(rows);
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        throw new NotFoundException("No ticket with number " + ticketNumber);
    }

    @Override
    public AgreementInfo agreement(int id) {
        String sql = "SELECT id, customer_id, filename FROM agreements WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return readAgreement(rows);
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        throw new NotFoundException("No agreement with id " + id);
    }

    @Override
    public AgreementFile agreementFile(int id) {
        String sql = "SELECT filename, pdf_data FROM agreements WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return new AgreementFile(rows.getString("filename"), rows.getBytes("pdf_data"));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        throw new NotFoundException("No agreement with id " + id);
    }

    @Override
    public List<GuideSummary> searchGuides(String query) {
        String needle = query == null ? "" : query.trim();
        String sql;
        if (needle.isEmpty()) {
            sql = "SELECT g.slug, g.title, gv.version_number, gv.content "
                    + "FROM guides g "
                    + "JOIN guide_versions gv ON gv.id = g.current_version_id "
                    + "ORDER BY g.title";
        } else {
            sql = "SELECT g.slug, g.title, gv.version_number, gv.content "
                    + "FROM guides g "
                    + "JOIN guide_versions gv ON gv.id = g.current_version_id "
                    + "WHERE LOWER(g.title) LIKE ? OR LOWER(gv.content) LIKE ? "
                    + "ORDER BY g.title";
        }

        List<GuideSummary> found = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (!needle.isEmpty()) {
                String like = "%" + needle.toLowerCase() + "%";
                statement.setString(1, like);
                statement.setString(2, like);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    GuideDocument guide = readGuide(rows);
                    found.add(new GuideSummary(
                            guide.slug(),
                            guide.title(),
                            guide.version(),
                            "/api/guides/" + guide.slug()
                    ));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        return found;
    }

    @Override
    public GuideDocument guide(String slug) {
        // current_version_id points at the published version. Older rows stay in the table.
        String sql = "SELECT g.slug, g.title, gv.version_number, gv.content "
                + "FROM guides g "
                + "JOIN guide_versions gv ON gv.id = g.current_version_id "
                + "WHERE g.slug = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, slug);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return readGuide(rows);
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        throw new NotFoundException("No guide with slug " + slug);
    }

    private Customer findCustomer(int id) {
        String sql = "SELECT id, name, email, phone, company FROM customers WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return readCustomer(rows);
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        throw new NotFoundException("No customer with id " + id);
    }

    private Laptop findLaptop(String assetTag) {
        String sql = "SELECT id, asset_tag, customer_id, model, serial_number FROM laptops WHERE asset_tag = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, assetTag);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return readLaptop(rows);
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        throw new NotFoundException("No laptop with asset tag " + assetTag);
    }

    private List<Laptop> laptopsOfCustomer(int customerId) {
        String sql = "SELECT id, asset_tag, customer_id, model, serial_number "
                + "FROM laptops WHERE customer_id = ? ORDER BY asset_tag";
        List<Laptop> found = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    found.add(readLaptop(rows));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        return found;
    }

    private List<AgreementInfo> agreementsOfCustomer(int customerId) {
        String sql = "SELECT id, customer_id, filename FROM agreements WHERE customer_id = ? ORDER BY id";
        List<AgreementInfo> found = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    found.add(readAgreement(rows));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        return found;
    }

    private List<Ticket> ticketsOfCustomer(int customerId) {
        String sql = "SELECT id, ticket_number, customer_id, laptop_id, title, status, description "
                + "FROM tickets WHERE customer_id = ? ORDER BY id DESC";
        return readTickets(sql, customerId);
    }

    private List<Ticket> ticketsOfLaptop(int laptopId) {
        String sql = "SELECT id, ticket_number, customer_id, laptop_id, title, status, description "
                + "FROM tickets WHERE laptop_id = ? ORDER BY id DESC";
        return readTickets(sql, laptopId);
    }

    private List<Ticket> readTickets(String sql, int id) {
        List<Ticket> found = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    found.add(readTicket(rows));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Database query failed", exception);
        }
        return found;
    }

    private Customer readCustomer(ResultSet rows) throws SQLException {
        return new Customer(
                rows.getInt("id"),
                rows.getString("name"),
                rows.getString("email"),
                rows.getString("phone"),
                rows.getString("company")
        );
    }

    private Laptop readLaptop(ResultSet rows) throws SQLException {
        return new Laptop(
                rows.getInt("id"),
                rows.getString("asset_tag"),
                rows.getInt("customer_id"),
                rows.getString("model"),
                rows.getString("serial_number")
        );
    }

    private Ticket readTicket(ResultSet rows) throws SQLException {
        int laptopId = rows.getInt("laptop_id");
        Integer laptop = rows.wasNull() ? null : laptopId;
        return new Ticket(
                rows.getInt("id"),
                rows.getString("ticket_number"),
                rows.getInt("customer_id"),
                laptop,
                rows.getString("title"),
                rows.getString("status"),
                rows.getString("description")
        );
    }

    private AgreementInfo readAgreement(ResultSet rows) throws SQLException {
        int id = rows.getInt("id");
        return new AgreementInfo(
                id,
                rows.getInt("customer_id"),
                rows.getString("filename"),
                "/api/agreements/" + id + "/file"
        );
    }

    private GuideDocument readGuide(ResultSet rows) throws SQLException {
        return new GuideDocument(
                rows.getString("slug"),
                rows.getString("title"),
                rows.getInt("version_number"),
                rows.getString("content")
        );
    }
}
