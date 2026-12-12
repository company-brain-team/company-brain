
using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using CompanyBrain.Models;
using CompanyBrain.Services;

namespace CompanyBrain.Views
{
    public partial class SupportTicketsView : UserControl
    {
        private readonly ApiService _apiService = new();

        private List<SupportTicket> _allTickets = new();

        public SupportTicketsView()
        {
            InitializeComponent();

            // Load tickets when the view is opened
            Loaded += SupportTicketsView_Loaded;
        }

        // Load tickets automatically
        private async void SupportTicketsView_Loaded(
            object sender, RoutedEventArgs e)
        {
            await LoadTicketsAsync();
        }

        // Retrieve support tickets from the backend
        private async Task LoadTicketsAsync()
        {
            if (!RefreshButton.IsEnabled)
                return;

            try
            {
                RefreshButton.IsEnabled = false;
                SearchTextBox.IsEnabled = false;
                StatusComboBox.IsEnabled = false;
                TicketsDataGrid.IsEnabled = false;

                // Retrieve all tickets from the API
                _allTickets = await _apiService.GetTicketsAsync();

                // Create status filters from backend data
                var statuses = _allTickets
                    .Select(ticket => ticket.Status)
                    .Where(status => !string.IsNullOrWhiteSpace(status))
                    .Distinct(StringComparer.OrdinalIgnoreCase)
                    .OrderBy(status => status)
                    .ToList();

                statuses.Insert(0, "All statuses");

                StatusComboBox.ItemsSource = statuses;
                StatusComboBox.SelectedIndex = 0;

                ApplyFilters();
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to load support tickets.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                RefreshButton.IsEnabled = true;
                SearchTextBox.IsEnabled = true;
                StatusComboBox.IsEnabled = true;
                TicketsDataGrid.IsEnabled = true;
            }
        }

        // Filter tickets when the search text changes
        private void SearchTextBox_TextChanged(
            object sender, TextChangedEventArgs e)
        {
            ApplyFilters();
        }

        // Filter tickets when the selected status changes
        private void StatusComboBox_SelectionChanged(
            object sender, SelectionChangedEventArgs e)
        {
            ApplyFilters();
        }

        // Refresh ticket data from the backend
        private async void RefreshButton_Click(
            object sender, RoutedEventArgs e)
        {
            await LoadTicketsAsync();
        }

        // Apply search and status filters
        private void ApplyFilters()
        {
            if (TicketsDataGrid == null ||
                SearchTextBox == null ||
                StatusComboBox == null)
                return;

            string search = SearchTextBox.Text.Trim();

            string selectedStatus =
                StatusComboBox.SelectedItem as string
                ?? "All statuses";

            IEnumerable<SupportTicket> filteredTickets =
                _allTickets;

            // Filter by ticket number, title or description
            if (!string.IsNullOrWhiteSpace(search))
            {
                filteredTickets = filteredTickets.Where(ticket =>
                    ticket.TicketNumber.Contains(
                        search, StringComparison.OrdinalIgnoreCase) ||

                    ticket.Title.Contains(
                        search, StringComparison.OrdinalIgnoreCase) ||

                    ticket.Description.Contains(
                        search, StringComparison.OrdinalIgnoreCase) ||

                    ticket.CustomerId.ToString().Contains(search) ||

                    (ticket.LaptopId?.ToString().Contains(search)
                        ?? false));
            }

            // Filter by ticket status
            if (selectedStatus != "All statuses")
            {
                filteredTickets = filteredTickets.Where(ticket =>
                    string.Equals(
                        ticket.Status,
                        selectedStatus,
                        StringComparison.OrdinalIgnoreCase));
            }

            // Display filtered tickets
            TicketsDataGrid.ItemsSource =
                filteredTickets.ToList();
        }
    }
}
