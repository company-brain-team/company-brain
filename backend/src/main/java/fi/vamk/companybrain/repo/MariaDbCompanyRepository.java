package fi.vamk.companybrain.repo;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import fi.vamk.companybrain.api.NotFoundException;
import fi.vamk.companybrain.model.AgreementInfo;
import fi.vamk.companybrain.model.Customer;
import fi.vamk.companybrain.model.CustomerDetails;
import fi.vamk.companybrain.model.GuideDocument;
import fi.vamk.companybrain.model.GuideSummary;
import fi.vamk.companybrain.model.Laptop;
import fi.vamk.companybrain.model.LaptopLookup;
import fi.vamk.companybrain.model.Ticket;

public class MariaDbCompanyRepository implements CompanyRepository {

    private static final String CUSTOMER_COLUMNS = "id, name, email, phone, company";
    private static final String LAPTOP_COLUMNS = "id, asset_tag, customer_id, model, serial_number";
    private static final String TICKET_COLUMNS = "id, ticket_number, customer_id, laptop_id, title, status, description";
    private static final String CURRENT_GUIDE = """
            SELECT g.slug, g.title, gv.version_number, gv.content
            FROM guides g
            JOIN guide_versions gv ON gv.id = g.current_version_id
            """;

    private final JdbcTemplate jdbc;

    public MariaDbCompanyRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Customer> searchCustomers(String query) {
        String needle = query == null ? "" : query.trim();
        if (needle.isEmpty()) {
            return jdbc.query("SELECT " + CUSTOMER_COLUMNS + " FROM customers ORDER BY id", customer());
        }
        String like = like(needle);
        return jdbc.query("""
                SELECT id, name, email, phone, company
                FROM customers
                WHERE LOWER(name) LIKE ? ESCAPE '!'
                   OR LOWER(email) LIKE ? ESCAPE '!'
                   OR LOWER(IFNULL(phone, '')) LIKE ? ESCAPE '!'
                   OR LOWER(IFNULL(company, '')) LIKE ? ESCAPE '!'
                   OR CAST(id AS CHAR) LIKE ? ESCAPE '!'
                ORDER BY id
                """, customer(), like, like, like, like, like);
    }

    @Override
    public CustomerDetails customer(int id) {
        Customer customer = one(
                jdbc.query("SELECT " + CUSTOMER_COLUMNS + " FROM customers WHERE id = ?", customer(), id),
                "No customer with id " + id
        );
        return new CustomerDetails(
                customer,
                jdbc.query("SELECT " + LAPTOP_COLUMNS + " FROM laptops WHERE customer_id = ? ORDER BY asset_tag", laptop(), id),
                agreementsFor(id),
                jdbc.query("SELECT " + TICKET_COLUMNS + " FROM tickets WHERE customer_id = ? ORDER BY id DESC", ticket(), id)
        );
    }

    @Override
    public LaptopLookup laptop(String assetTag) {
        Laptop laptop = one(
                jdbc.query("SELECT " + LAPTOP_COLUMNS + " FROM laptops WHERE asset_tag = ?", laptop(), assetTag),
                "No laptop with asset tag " + assetTag
        );
        return new LaptopLookup(
                laptop,
                one(jdbc.query("SELECT " + CUSTOMER_COLUMNS + " FROM customers WHERE id = ?", customer(), laptop.customerId()),
                        "No customer with id " + laptop.customerId()),
                agreementsFor(laptop.customerId()),
                jdbc.query("SELECT " + TICKET_COLUMNS + " FROM tickets WHERE laptop_id = ? ORDER BY id DESC", ticket(), laptop.id())
        );
    }

    @Override
    public List<Ticket> ticketsForAsset(String assetTag) {
        Laptop laptop = one(
                jdbc.query("SELECT " + LAPTOP_COLUMNS + " FROM laptops WHERE asset_tag = ?", laptop(), assetTag),
                "No laptop with asset tag " + assetTag
        );
        return jdbc.query("SELECT " + TICKET_COLUMNS + " FROM tickets WHERE laptop_id = ? ORDER BY id DESC", ticket(), laptop.id());
    }

    @Override
    public Ticket ticket(String ticketNumber) {
        return one(
                jdbc.query("SELECT " + TICKET_COLUMNS + " FROM tickets WHERE ticket_number = ?", ticket(), ticketNumber),
                "No ticket with number " + ticketNumber
        );
    }

    @Override
    public AgreementInfo agreement(int id) {
        return one(agreementRows("WHERE id = ?", id), "No agreement with id " + id);
    }

    @Override
    public AgreementFile agreementFile(int id) {
        List<AgreementFile> files = jdbc.query("""
                SELECT filename, pdf_data
                FROM agreements
                WHERE id = ?
                """, (rs, row) -> new AgreementFile(rs.getString("filename"), rs.getBytes("pdf_data")), id);
        return one(files, "No agreement with id " + id);
    }

    @Override
    public List<GuideSummary> searchGuides(String query) {
        String needle = query == null ? "" : query.trim();
        if (needle.isEmpty()) {
            return jdbc.query(CURRENT_GUIDE + " ORDER BY g.title", guide()).stream().map(this::summary).toList();
        }
        String like = like(needle);
        return jdbc.query(CURRENT_GUIDE + """
                 WHERE LOWER(g.title) LIKE ? ESCAPE '!'
                    OR LOWER(gv.content) LIKE ? ESCAPE '!'
                 ORDER BY g.title
                """, guide(), like, like).stream().map(this::summary).toList();
    }

    @Override
    public GuideDocument guide(String slug) {
        return one(
                jdbc.query(CURRENT_GUIDE + " WHERE g.slug = ?", guide(), slug),
                "No guide with slug " + slug
        );
    }

    private List<AgreementInfo> agreementsFor(int customerId) {
        return agreementRows("WHERE customer_id = ? ORDER BY id", customerId);
    }

    private List<AgreementInfo> agreementRows(String where, Object argument) {
        return jdbc.query("""
                SELECT id, customer_id, filename
                FROM agreements
                """ + where, (rs, row) -> new AgreementInfo(
                rs.getInt("id"),
                rs.getInt("customer_id"),
                rs.getString("filename"),
                "/api/agreements/" + rs.getInt("id") + "/file"
        ), argument);
    }

    private GuideSummary summary(GuideDocument guide) {
        return new GuideSummary(guide.slug(), guide.title(), guide.version(), "/api/guides/" + guide.slug());
    }

    private static <T> T one(List<T> rows, String message) {
        if (rows.isEmpty()) {
            throw new NotFoundException(message);
        }
        return rows.get(0);
    }

    private static String like(String query) {
        return "%" + query.toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_") + "%";
    }

    private static RowMapper<Customer> customer() {
        return (rs, row) -> new Customer(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("company")
        );
    }

    private static RowMapper<Laptop> laptop() {
        return (rs, row) -> new Laptop(
                rs.getInt("id"),
                rs.getString("asset_tag"),
                rs.getInt("customer_id"),
                rs.getString("model"),
                rs.getString("serial_number")
        );
    }

    private static RowMapper<Ticket> ticket() {
        return (rs, row) -> new Ticket(
                rs.getInt("id"),
                rs.getString("ticket_number"),
                rs.getInt("customer_id"),
                nullableInt(rs, "laptop_id"),
                rs.getString("title"),
                rs.getString("status"),
                rs.getString("description")
        );
    }

    private static RowMapper<GuideDocument> guide() {
        return (rs, row) -> new GuideDocument(
                rs.getString("slug"),
                rs.getString("title"),
                rs.getInt("version_number"),
                rs.getString("content")
        );
    }

    private static Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
}
