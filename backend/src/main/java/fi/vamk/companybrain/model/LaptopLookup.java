package fi.vamk.companybrain.model;

import java.util.List;

public record LaptopLookup(
        Laptop laptop,
        Customer customer,
        List<AgreementInfo> agreements,
        List<Ticket> tickets
) {
}
