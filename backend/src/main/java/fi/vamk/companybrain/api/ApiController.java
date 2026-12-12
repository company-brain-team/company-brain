package fi.vamk.companybrain.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fi.vamk.companybrain.model.AgreementInfo;
import fi.vamk.companybrain.model.Customer;
import fi.vamk.companybrain.model.CustomerDetails;
import fi.vamk.companybrain.model.GuideDocument;
import fi.vamk.companybrain.model.GuideSummary;
import fi.vamk.companybrain.model.Laptop;
import fi.vamk.companybrain.model.LaptopLookup;
import fi.vamk.companybrain.model.Ticket;
import fi.vamk.companybrain.repo.AgreementFile;
import fi.vamk.companybrain.repo.CompanyRepository;

@RestController
public class ApiController {

    private final CompanyRepository repository;

    public ApiController(CompanyRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping("/api/customers")
    public Map<String, List<Customer>> customers(@RequestParam(name = "q", defaultValue = "") String query) {
        checkQuery(query);
        return Map.of("customers", repository.searchCustomers(query));
    }

    @GetMapping("/api/customers/{id}")
    public CustomerDetails customer(@PathVariable int id) {
        return repository.customer(id);
    }

    @GetMapping("/api/laptops")
    public Map<String, List<Laptop>> laptops() {
        return Map.of("laptops", repository.laptops());
    }

    @GetMapping("/api/laptops/{assetTag}")
    public LaptopLookup laptop(@PathVariable String assetTag) {
        if (!assetTag.startsWith("LT-")) {
            throw new BadRequestException("Asset tag must start with LT-");
        }
        return repository.laptop(assetTag);
    }

    @GetMapping("/api/laptops/{assetTag}/tickets")
    public Map<String, Object> laptopTickets(@PathVariable String assetTag) {
        return Map.of("assetTag", assetTag, "tickets", repository.ticketsForAsset(assetTag));
    }

    @GetMapping("/api/tickets")
    public Map<String, List<Ticket>> tickets() {
        return Map.of("tickets", repository.tickets());
    }

    @GetMapping("/api/tickets/{ticketNumber}")
    public Ticket ticket(@PathVariable String ticketNumber) {
        if (!ticketNumber.startsWith("TK-")) {
            throw new BadRequestException("Ticket number must start with TK-");
        }
        return repository.ticket(ticketNumber);
    }

    @GetMapping("/api/agreements/{id}")
    public AgreementInfo agreement(@PathVariable int id) {
        return repository.agreement(id);
    }

    @GetMapping("/api/agreements/{id}/file")
    public ResponseEntity<byte[]> agreementFile(@PathVariable int id) {
        AgreementFile file = repository.agreementFile(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "inline; filename=\"" + file.filename() + "\"")
                .body(file.bytes());
    }

    @GetMapping("/api/guides")
    public Map<String, List<GuideSummary>> guides(@RequestParam(name = "q", defaultValue = "") String query) {
        checkQuery(query);
        return Map.of("guides", repository.searchGuides(query));
    }

    @GetMapping("/api/guides/{slug}")
    public GuideDocument guide(@PathVariable String slug) {
        return repository.guide(slug);
    }

    private static void checkQuery(String query) {
        if (query.length() > 200) {
            throw new BadRequestException("Query q is too long");
        }
    }
}
