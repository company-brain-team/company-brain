package fi.vamk.companybrain.model;

public record Ticket(
        int id,
        String ticketNumber,
        int customerId,
        Integer laptopId,
        String title,
        String status,
        String description
) {
}
