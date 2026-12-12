package fi.vamk.companybrain.repo;

import java.util.List;

import fi.vamk.companybrain.model.AgreementInfo;
import fi.vamk.companybrain.model.Customer;
import fi.vamk.companybrain.model.CustomerDetails;
import fi.vamk.companybrain.model.GuideDocument;
import fi.vamk.companybrain.model.GuideSummary;
import fi.vamk.companybrain.model.Laptop;
import fi.vamk.companybrain.model.LaptopLookup;
import fi.vamk.companybrain.model.Ticket;

public interface CompanyRepository {

    List<Customer> searchCustomers(String query);

    CustomerDetails customer(int id);

    List<Laptop> laptops();

    LaptopLookup laptop(String assetTag);

    List<Ticket> ticketsForAsset(String assetTag);

    List<Ticket> tickets();

    Ticket ticket(String ticketNumber);

    AgreementInfo agreement(int id);

    AgreementFile agreementFile(int id);

    List<GuideSummary> searchGuides(String query);

    GuideDocument guide(String slug);
}
