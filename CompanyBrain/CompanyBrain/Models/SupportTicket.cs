namespace CompanyBrain.Models
{
    public class SupportTicket
    {
        public int Id { get; set; }
        public string TicketNumber { get; set; } = "";
        public int CustomerId { get; set; }
        public int? LaptopId { get; set; }
        public string Title { get; set; } = "";
        public string Status { get; set; } = "";
        public string Description { get; set; } = "";
    }
}