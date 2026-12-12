namespace CompanyBrain.Models
{
    public class GuideSummary
    {
        public string Slug { get; set; } = "";
        public string Title { get; set; } = "";
        public int Version { get; set; }
        public string Url { get; set; } = "";
    }

    public class GuideDocument
    {
        public string Slug { get; set; } = "";
        public string Title { get; set; } = "";
        public int Version { get; set; }
        public string Markdown { get; set; } = "";
    }
}