package fi.vamk.companybrain.repo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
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

@Component
@Profile("sample")
public class SampleCompanyRepository implements CompanyRepository {

    private static final Pattern AGREEMENT_NAME = Pattern.compile("agreement_(\\d+)\\.pdf");
    private static final Pattern GUIDE_NAME = Pattern.compile("(.+)_v(\\d+)\\.md");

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
        String needle = normalize(query);
        return customers.stream()
                .filter(customer -> needle.isEmpty() || haystack(customer).contains(needle))
                .sorted(Comparator.comparingInt(Customer::id))
                .toList();
    }

    @Override
    public CustomerDetails customer(int id) {
        Customer customer = requireCustomer(id);
        return new CustomerDetails(
                customer,
                laptops.stream().filter(laptop -> laptop.customerId() == id).sorted(Comparator.comparing(Laptop::assetTag)).toList(),
                agreementsFor(id),
                tickets.stream().filter(ticket -> ticket.customerId() == id).sorted(this::newestFirst).toList()
        );
    }

    @Override
    public LaptopLookup laptop(String assetTag) {
        Laptop laptop = requireLaptop(assetTag);
        return new LaptopLookup(
                laptop,
                requireCustomer(laptop.customerId()),
                agreementsFor(laptop.customerId()),
                ticketsFor(laptop)
        );
    }

    @Override
    public List<Ticket> ticketsForAsset(String assetTag) {
        return ticketsFor(requireLaptop(assetTag));
    }

    @Override
    public Ticket ticket(String ticketNumber) {
        return tickets.stream()
                .filter(ticket -> ticket.ticketNumber().equals(ticketNumber))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("No ticket with number " + ticketNumber));
    }

    @Override
    public AgreementInfo agreement(int id) {
        AgreementFile file = requireAgreement(id);
        return info(id, file);
    }

    @Override
    public AgreementFile agreementFile(int id) {
        return requireAgreement(id);
    }

    @Override
    public List<GuideSummary> searchGuides(String query) {
        String needle = normalize(query);
        return currentGuides.values().stream()
                .filter(guide -> needle.isEmpty() || (guide.title() + "\n" + guide.markdown()).toLowerCase(Locale.ROOT).contains(needle))
                .sorted(Comparator.comparing(GuideDocument::title))
                .map(guide -> new GuideSummary(guide.slug(), guide.title(), guide.version(), "/api/guides/" + guide.slug()))
                .toList();
    }

    @Override
    public GuideDocument guide(String slug) {
        GuideDocument document = currentGuides.get(slug);
        if (document == null) {
            throw new NotFoundException("No guide with slug " + slug);
        }
        return document;
    }

    private Customer requireCustomer(int id) {
        return customers.stream()
                .filter(customer -> customer.id() == id)
                .findFirst()
                .orElseThrow(() -> new NotFoundException("No customer with id " + id));
    }

    private Laptop requireLaptop(String assetTag) {
        return laptops.stream()
                .filter(laptop -> laptop.assetTag().equals(assetTag))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("No laptop with asset tag " + assetTag));
    }

    private AgreementFile requireAgreement(int id) {
        AgreementFile file = agreementFiles.get(id);
        if (file == null) {
            throw new NotFoundException("No agreement with id " + id);
        }
        return file;
    }

    private List<AgreementInfo> agreementsFor(int customerId) {
        AgreementFile file = agreementFiles.get(customerId);
        if (file == null) {
            return List.of();
        }
        return List.of(info(customerId, file));
    }

    private AgreementInfo info(int id, AgreementFile file) {
        return new AgreementInfo(id, id, file.filename(), "/api/agreements/" + id + "/file");
    }

    private List<Ticket> ticketsFor(Laptop laptop) {
        return tickets.stream()
                .filter(ticket -> ticket.laptopId() != null && ticket.laptopId() == laptop.id())
                .sorted(this::newestFirst)
                .toList();
    }

    private int newestFirst(Ticket left, Ticket right) {
        return Integer.compare(right.id(), left.id());
    }

    private static String normalize(String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    private static String haystack(Customer customer) {
        return (customer.id() + " " + customer.name() + " " + customer.email() + " "
                + customer.phone() + " " + customer.company()).toLowerCase(Locale.ROOT);
    }

    private static Map<Integer, AgreementFile> loadAgreements() throws IOException {
        Map<Integer, AgreementFile> found = new HashMap<>();
        for (Resource resource : resources("classpath:seed/agreements/agreement_*.pdf")) {
            String filename = resource.getFilename();
            if (filename == null) {
                continue;
            }
            Matcher matcher = AGREEMENT_NAME.matcher(filename);
            if (!matcher.matches()) {
                continue;
            }
            found.put(Integer.parseInt(matcher.group(1)), new AgreementFile(filename, readBytes(resource)));
        }
        if (found.isEmpty()) {
            throw new IOException("No agreement PDFs were found in the sample data");
        }
        return Map.copyOf(found);
    }

    private static Map<String, GuideDocument> loadGuides() throws IOException {
        Map<String, GuideDocument> current = new HashMap<>();
        for (Resource resource : resources("classpath:seed/guides/*_v*.md")) {
            String filename = resource.getFilename();
            if (filename == null) {
                continue;
            }
            Matcher matcher = GUIDE_NAME.matcher(filename);
            if (!matcher.matches()) {
                continue;
            }
            String slug = matcher.group(1);
            int version = Integer.parseInt(matcher.group(2));
            String markdown = new String(readBytes(resource), StandardCharsets.UTF_8);
            String title = markdown.lines().findFirst().orElse(slug).replaceFirst("^#+\\s*", "").trim();
            GuideDocument document = new GuideDocument(slug, title, version, markdown);
            GuideDocument existing = current.get(slug);
            if (existing == null || version > existing.version()) {
                current.put(slug, document);
            }
        }
        if (current.isEmpty()) {
            throw new IOException("No guides were found in the sample data");
        }
        return Map.copyOf(current);
    }

    private static Resource[] resources(String pattern) throws IOException {
        return new PathMatchingResourcePatternResolver().getResources(pattern);
    }

    private static byte[] readBytes(Resource resource) throws IOException {
        try (InputStream input = resource.getInputStream()) {
            return input.readAllBytes();
        }
    }
}
