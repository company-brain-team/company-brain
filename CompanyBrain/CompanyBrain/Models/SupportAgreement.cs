namespace CompanyBrain.Models
{
    public class SupportAgreement
    {
        public int Id { get; set; }
        public int CustomerId { get; set; }
        public string Filename { get; set; } = "";
        public string FileUrl { get; set; } = "";
    }
}