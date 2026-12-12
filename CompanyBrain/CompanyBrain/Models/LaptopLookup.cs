using System.Collections.Generic;

namespace CompanyBrain.Models
{
    public class LaptopLookup
    {
        public Laptop Laptop { get; set; } = new();

        public Customer Customer { get; set; } = new();

        public List<SupportAgreement> Agreements { get; set; } = new();

        public List<SupportTicket> Tickets { get; set; } = new();
    }
}