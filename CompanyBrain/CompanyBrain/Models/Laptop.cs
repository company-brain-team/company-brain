namespace CompanyBrain.Models
{
    public class Laptop
    {
        public int Id { get; set; }
        public string AssetTag { get; set; } = "";
        public int CustomerId { get; set; }
        public string Model { get; set; } = "";
        public string SerialNumber { get; set; } = "";
    }
}