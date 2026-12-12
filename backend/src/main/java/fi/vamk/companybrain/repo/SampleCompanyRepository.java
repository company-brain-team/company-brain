package fi.vamk.companybrain.repo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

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
 * Answers from the lists and files shipped with this project.
 * Used when the school database is not available.
 */
@Component
@Profile("sample")
public class SampleCompanyRepository implements CompanyRepository {

    private final List<Customer> customers = List.of(
            new Customer(1, "Matti Virtanen", "matti@example.com", "0401234567", "Nordic IT Oy"),
            new Customer(2, "Anna Korhonen", "anna@example.com", "0402345678", "Vaasa Consulting Oy"),
            new Customer(3, "Mikko Laine", "mikko@example.com", "0403456789", "West Coast Solutions Oy"),
            new Customer(4, "Laura Nieminen", "laura@example.com", "0404567890", "FinTech Services Oy"),
            new Customer(5, "Pekka Makinen", "pekka@example.com", "0405678901", "Digital Office Oy")
    );

    private final List<Laptop> laptops = List.of(
            new Laptop(1, "LT-1042", 1, "Lenovo ThinkPad T14", "SN100001"),
            new Laptop(2, "LT-1043", 2, "Dell Latitude 5440", "SN100002"),
            new Laptop(3, "LT-1044", 3, "HP EliteBook 840", "SN100003"),
            new Laptop(4, "LT-1045", 4, "Lenovo ThinkPad X1", "SN100004"),
            new Laptop(5, "LT-1046", 5, "Dell Latitude 7440", "SN100005"),
            new Laptop(6, "LT-1047", 1, "HP ProBook 450", "SN100006")
    );

    private final List<Ticket> tickets = List.of(
            new Ticket(1, "TK-1001", 1, 1, "Laptop does not start", "open",
                    "Customer reports that laptop LT-1042 does not power on."),
            new Ticket(2, "TK-1002", 2, 2, "VPN connection failure", "in_progress",
                    "Customer cannot connect to the company VPN."),
            new Ticket(3, "TK-1003", 3, 3, "Slow computer performance", "resolved",
                    "Unnecessary startup applications were disabled."),
            new Ticket(4, "TK-1004", 1, 1, "Windows update failure", "closed",
                    "Windows updates were successfully installed."),
            new Ticket(5, "TK-1005", 4, 4, "Password reset", "open",
                    "Customer requires assistance resetting their password."),
            new Ticket(6, "TK-1006", 5, 5, "Wi-Fi connection issues", "in_progress",
                    "Laptop frequently disconnects from wireless networks.")
    );

    private final Map<Integer, AgreementFile> agreementFiles;
    private final Map<String, GuideDocument> currentGuides;

    public SampleCompanyRepository() {
        try {
            this.agreementFiles = loadAgreements();
            this.currentGuides = loadGuides();
        } catch (IOException exception) {
            throw new IllegalStateException("Sample data could not be loaded", exception);
        }
    }

    @Override
    public List<Customer> searchCustomers(String query) {
        List<Customer> found = new ArrayList<>();
        String needle = clean(query);
        for (Customer customer : customers) {
            String text = customer.id() + " " + customer.name() + " " + customer.email()
                    + " " + customer.phone() + " " + customer.company();
            if (needle.isEmpty() || text.toLowerCase().contains(needle)) {
                found.add(customer);
            }
        }
        return found;
    }

    @Override
    public CustomerDetails customer(int id) {
        Customer customer = findCustomer(id);
        List<Laptop> ownLaptops = new ArrayList<>();
        List<Ticket> ownTickets = new ArrayList<>();
        for (Laptop laptop : laptops) {
            if (laptop.customerId() == id) {
                ownLaptops.add(laptop);
            }
        }
        for (Ticket ticket : tickets) {
            if (ticket.customerId() == id) {
                ownTickets.add(ticket);
            }
        }
        sortTicketsNewestFirst(ownTickets);
        return new CustomerDetails(customer, ownLaptops, agreementsFor(id), ownTickets);
    }

    @Override
    public List<Laptop> laptops() {
        return new ArrayList<>(laptops);
    }

    @Override
    public LaptopLookup laptop(String assetTag) {
        Laptop laptop = findLaptop(assetTag);
        return new LaptopLookup(
                laptop,
                findCustomer(laptop.customerId()),
                agreementsFor(laptop.customerId()),
                ticketsForLaptop(laptop.id())
        );
    }

    @Override
    public List<Ticket> ticketsForAsset(String assetTag) {
        Laptop laptop = findLaptop(assetTag);
        return ticketsForLaptop(laptop.id());
    }

    @Override
    public List<Ticket> tickets() {
        List<Ticket> copy = new ArrayList<>(tickets);
        sortTicketsNewestFirst(copy);
        return copy;
    }

    @Override
    public Ticket ticket(String ticketNumber) {
        for (Ticket ticket : tickets) {
            if (ticket.ticketNumber().equals(ticketNumber)) {
                return ticket;
            }
        }
        throw new NotFoundException("No ticket with number " + ticketNumber);
    }

    @Override
    public AgreementInfo agreement(int id) {
        AgreementFile file = agreementFiles.get(id);
        if (file == null) {
            throw new NotFoundException("No agreement with id " + id);
        }
        return new AgreementInfo(id, id, file.filename(), "/api/agreements/" + id + "/file");
    }

    @Override
    public AgreementFile agreementFile(int id) {
        AgreementFile file = agreementFiles.get(id);
        if (file == null) {
            throw new NotFoundException("No agreement with id " + id);
        }
        return file;
    }

    @Override
    public List<GuideSummary> searchGuides(String query) {
        List<GuideSummary> found = new ArrayList<>();
        String needle = clean(query);
        for (GuideDocument guide : currentGuides.values()) {
            String text = guide.title() + "\n" + guide.markdown();
            if (needle.isEmpty() || text.toLowerCase().contains(needle)) {
                found.add(new GuideSummary(
                        guide.slug(),
                        guide.title(),
                        guide.version(),
                        "/api/guides/" + guide.slug()
                ));
            }
        }
        return found;
    }

    @Override
    public GuideDocument guide(String slug) {
        GuideDocument guide = currentGuides.get(slug);
        if (guide == null) {
            throw new NotFoundException("No guide with slug " + slug);
        }
        return guide;
    }

    private Customer findCustomer(int id) {
        for (Customer customer : customers) {
            if (customer.id() == id) {
                return customer;
            }
        }
        throw new NotFoundException("No customer with id " + id);
    }

    private Laptop findLaptop(String assetTag) {
        for (Laptop laptop : laptops) {
            if (laptop.assetTag().equals(assetTag)) {
                return laptop;
            }
        }
        throw new NotFoundException("No laptop with asset tag " + assetTag);
    }

    private List<Ticket> ticketsForLaptop(int laptopId) {
        List<Ticket> found = new ArrayList<>();
        for (Ticket ticket : tickets) {
            if (ticket.laptopId() != null && ticket.laptopId() == laptopId) {
                found.add(ticket);
            }
        }
        sortTicketsNewestFirst(found);
        return found;
    }

    private List<AgreementInfo> agreementsFor(int customerId) {
        AgreementFile file = agreementFiles.get(customerId);
        if (file == null) {
            return new ArrayList<>();
        }
        List<AgreementInfo> found = new ArrayList<>();
        found.add(new AgreementInfo(customerId, customerId, file.filename(), "/api/agreements/" + customerId + "/file"));
        return found;
    }

    private void sortTicketsNewestFirst(List<Ticket> list) {
        list.sort((left, right) -> Integer.compare(right.id(), left.id()));
    }

    private String clean(String query) {
        if (query == null) {
            return "";
        }
        return query.trim().toLowerCase();
    }

    private Map<Integer, AgreementFile> loadAgreements() throws IOException {
        Map<Integer, AgreementFile> files = new HashMap<>();
        for (int id = 1; id <= 5; id++) {
            String filename = "agreement_" + id + ".pdf";
            byte[] bytes = readBytes("seed/agreements/" + filename);
            files.put(id, new AgreementFile(filename, bytes));
        }
        return files;
    }

    private Map<String, GuideDocument> loadGuides() throws IOException {
        String[] filenames = {
                "after-hours-support_v1.md",
                "after-hours-support_v2.md",
                "laptop-troubleshooting_v1.md",
                "password-reset_v1.md",
                "vpn-connection_v1.md",
                "wifi-troubleshooting_v1.md",
                "windows-updates_v1.md"
        };
        Map<String, GuideDocument> current = new HashMap<>();
        for (String filename : filenames) {
            GuideDocument guide = readGuide(filename);
            GuideDocument previous = current.get(guide.slug());
            // after-hours-support_v2.md replaces version 1 because 2 is higher.
            if (previous == null || guide.version() > previous.version()) {
                current.put(guide.slug(), guide);
            }
        }
        return current;
    }

    private GuideDocument readGuide(String filename) throws IOException {
        String markdown = new String(readBytes("seed/guides/" + filename), StandardCharsets.UTF_8);
        int versionStart = filename.lastIndexOf("_v");
        int dot = filename.lastIndexOf('.');
        String slug = filename.substring(0, versionStart);
        int version = Integer.parseInt(filename.substring(versionStart + 2, dot));
        return new GuideDocument(slug, titleOf(markdown), version, markdown);
    }

    private String titleOf(String markdown) {
        String firstLine = markdown;
        int newline = markdown.indexOf('\n');
        if (newline >= 0) {
            firstLine = markdown.substring(0, newline);
        }
        firstLine = firstLine.trim();
        if (firstLine.startsWith("#")) {
            firstLine = firstLine.substring(1).trim();
        }
        return firstLine;
    }

    private byte[] readBytes(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStream input = resource.getInputStream()) {
            return input.readAllBytes();
        }
    }
}
