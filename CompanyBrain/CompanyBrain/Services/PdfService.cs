
using System;
using System.Diagnostics;
using System.IO;
using System.Threading.Tasks;

namespace CompanyBrain.Services
{
    public class PdfService
    {
        private readonly ApiService _apiService = new();

        // Download and open a support agreement PDF
        public async Task OpenAgreementAsync(int agreementId)
        {
            // Download the PDF from the backend
            byte[] pdfData =
                await _apiService.GetAgreementPdfAsync(agreementId);

            // Create a temporary directory
            string folder = Path.Combine(
                Path.GetTempPath(),
                "CompanyBrain",
                Guid.NewGuid().ToString());

            Directory.CreateDirectory(folder);

            // Create a local PDF file
            string filePath = Path.Combine(
                folder,
                $"agreement_{agreementId}.pdf");

            await File.WriteAllBytesAsync(filePath, pdfData);

            // Open the PDF using the default Windows PDF reader
            Process.Start(new ProcessStartInfo
            {
                FileName = filePath,
                UseShellExecute = true
            });
        }
    }
}
