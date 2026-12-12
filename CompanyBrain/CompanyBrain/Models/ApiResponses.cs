using System.Collections.Generic;

namespace CompanyBrain.Models
{
    public class CustomersResponse
    {
        public List<Customer> Customers { get; set; } = new();
    }

    public class LaptopsResponse
    {
        public List<Laptop> Laptops { get; set; } = new();
    }

    public class TicketsResponse
    {
        public List<SupportTicket> Tickets { get; set; } = new();
    }

    public class GuidesResponse
    {
        public List<GuideSummary> Guides { get; set; } = new();
    }

    public class LaptopTicketsResponse
    {
        public string AssetTag { get; set; } = "";

        public List<SupportTicket> Tickets { get; set; } = new();
    }

    public class HealthResponse
    {
        public string Status { get; set; } = "";
    }
}