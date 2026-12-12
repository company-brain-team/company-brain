using System.Collections.Generic;

namespace CompanyBrain.Models
{
    public class CustomerDetails
    {
        public Customer Customer { get; set; } = new();

        public List<Laptop> Laptops { get; set; } = new();

        public List<SupportAgreement> Agreements { get; set; } = new();

        public List<SupportTicket> Tickets { get; set; } = new();
    }
}