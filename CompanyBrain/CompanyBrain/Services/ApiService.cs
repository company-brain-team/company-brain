using System;
using System.Collections.Generic;
using System.Net.Http;
using System.Net.Http.Json;
using System.Threading.Tasks;
using CompanyBrain.Models;

namespace CompanyBrain.Services
{
    public class ApiService
    {
        private static readonly HttpClient _client = new()
        {
            BaseAddress = new Uri("https://vamk.net:33025/"),
            Timeout = TimeSpan.FromSeconds(15)
        };

        // General GET request
        private async Task<T> GetAsync<T>(string endpoint)
        {
            var result = await _client.GetFromJsonAsync<T>(endpoint);

            return result ?? throw new InvalidOperationException(
                "The server returned an empty response.");
        }

        // Check backend connection
        public async Task<bool> CheckHealthAsync()
        {
            var result = await GetAsync<HealthResponse>("api/health");
            return result.Status == "ok";
        }

        // Search customers
        public async Task<List<Customer>> GetCustomersAsync(
            string query = "")
        {
            var result = await GetAsync<CustomersResponse>(
                $"api/customers?q={Uri.EscapeDataString(query)}");

            return result.Customers;
        }

        // Get customer details
        public Task<CustomerDetails> GetCustomerAsync(int id)
        {
            return GetAsync<CustomerDetails>($"api/customers/{id}");
        }

        // Get all laptops
        public async Task<List<Laptop>> GetLaptopsAsync()
        {
            var result = await GetAsync<LaptopsResponse>("api/laptops");
            return result.Laptops;
        }

        // Find laptop by asset tag
        public Task<LaptopLookup> GetLaptopAsync(string assetTag)
        {
            return GetAsync<LaptopLookup>(
                $"api/laptops/{Uri.EscapeDataString(assetTag)}");
        }

        // Get tickets linked to a laptop
        public async Task<List<SupportTicket>> GetLaptopTicketsAsync(
            string assetTag)
        {
            var result = await GetAsync<LaptopTicketsResponse>(
                $"api/laptops/{Uri.EscapeDataString(assetTag)}/tickets");

            return result.Tickets;
        }

        // Get all support tickets
        public async Task<List<SupportTicket>> GetTicketsAsync()
        {
            var result = await GetAsync<TicketsResponse>("api/tickets");
            return result.Tickets;
        }

        // Get individual support ticket
        public Task<SupportTicket> GetTicketAsync(string ticketNumber)
        {
            return GetAsync<SupportTicket>(
                $"api/tickets/{Uri.EscapeDataString(ticketNumber)}");
        }

        // Get support agreement
        public Task<SupportAgreement> GetAgreementAsync(int id)
        {
            return GetAsync<SupportAgreement>(
                $"api/agreements/{id}");
        }

        // Download agreement PDF
        public Task<byte[]> GetAgreementPdfAsync(int id)
        {
            return _client.GetByteArrayAsync(
                $"api/agreements/{id}/file");
        }

        // Search support guides
        public async Task<List<GuideSummary>> GetGuidesAsync(
            string query = "")
        {
            var result = await GetAsync<GuidesResponse>(
                $"api/guides?q={Uri.EscapeDataString(query)}");

            return result.Guides;
        }

        // Get current version of a support guide
        public Task<GuideDocument> GetGuideAsync(string slug)
        {
            return GetAsync<GuideDocument>(
                $"api/guides/{Uri.EscapeDataString(slug)}");
        }
    }
}