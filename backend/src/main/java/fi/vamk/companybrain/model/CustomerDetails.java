package fi.vamk.companybrain.model;

import java.util.List;

public record CustomerDetails(
        Customer customer,
        List<Laptop> laptops,
        List<AgreementInfo> agreements,
        List<Ticket> tickets
) {
}
