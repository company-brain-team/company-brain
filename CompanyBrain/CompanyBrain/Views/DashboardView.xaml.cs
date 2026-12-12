
using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Documents;
using System.Windows.Input;
using System.Windows.Media;
using CompanyBrain.Models;
using CompanyBrain.Services;

namespace CompanyBrain.Views
{
    public partial class DashboardView : UserControl
    {
        private readonly ApiService _apiService = new();
        private readonly MarkdownService _markdownService = new();

        private bool _isBusy;

        public DashboardView()
        {
            InitializeComponent();

            // Load dashboard data automatically
            Loaded += DashboardView_Loaded;
        }

        // Load dashboard when the view is opened
        private async void DashboardView_Loaded(
            object sender, RoutedEventArgs e)
        {
            await LoadDashboardAsync();
        }

        // Refresh dashboard data
        private async void RefreshDashboardButton_Click(
            object sender, RoutedEventArgs e)
        {
            await LoadDashboardAsync();
        }

        // Retrieve dashboard statistics from the backend
        private async Task LoadDashboardAsync()
        {
            if (_isBusy)
                return;

            SetBusy(true);

            try
            {
                BackendStatusText.Text = "Connecting...";
                BackendStatusText.Foreground = Brushes.Gray;

                // Check backend health
                bool connected =
                    await _apiService.CheckHealthAsync();

                if (!connected)
                {
                    throw new InvalidOperationException(
                        "Backend health check failed.");
                }

                // Retrieve data concurrently
                var customersTask =
                    _apiService.GetCustomersAsync();

                var laptopsTask =
                    _apiService.GetLaptopsAsync();

                var ticketsTask =
                    _apiService.GetTicketsAsync();

                var guidesTask =
                    _apiService.GetGuidesAsync();

                await Task.WhenAll(
                    customersTask,
                    laptopsTask,
                    ticketsTask,
                    guidesTask);

                var customers = await customersTask;
                var laptops = await laptopsTask;
                var tickets = await ticketsTask;
                var guides = await guidesTask;

                // Update dashboard summary cards
                CustomerCountText.Text =
                    customers.Count.ToString();

                LaptopCountText.Text =
                    laptops.Count.ToString();

                TicketCountText.Text =
                    tickets.Count.ToString();

                GuideCountText.Text =
                    guides.Count.ToString();

                // Update ticket statistics
                UpdateTicketStatistics(tickets);

                BackendStatusText.Text = "Backend connected";
                BackendStatusText.Foreground = Brushes.Green;
            }
            catch (Exception ex)
            {
                BackendStatusText.Text = "Backend error";
                BackendStatusText.Foreground = Brushes.Red;

                ResetStatistics();

                MessageBox.Show(
                    $"Unable to load dashboard data.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                SetBusy(false);
            }
        }

        // Calculate support ticket statistics
        private void UpdateTicketStatistics(
            List<SupportTicket> tickets)
        {
            int total = tickets.Count;

            int open = tickets.Count(ticket =>
                string.Equals(ticket.Status, "open",
                    StringComparison.OrdinalIgnoreCase));

            int inProgress = tickets.Count(ticket =>
                string.Equals(ticket.Status, "in_progress",
                    StringComparison.OrdinalIgnoreCase));

            int resolved = tickets.Count(ticket =>
                string.Equals(ticket.Status, "resolved",
                    StringComparison.OrdinalIgnoreCase));

            int closed = tickets.Count(ticket =>
                string.Equals(ticket.Status, "closed",
                    StringComparison.OrdinalIgnoreCase));

            // Display ticket counts
            OpenTicketCountText.Text = open.ToString();

            InProgressTicketCountText.Text =
                inProgress.ToString();

            ResolvedTicketCountText.Text =
                resolved.ToString();

            ClosedTicketCountText.Text =
                closed.ToString();

            // Display percentage bars
            OpenTicketsBar.Value =
                CalculatePercentage(open, total);

            InProgressTicketsBar.Value =
                CalculatePercentage(inProgress, total);

            ResolvedTicketsBar.Value =
                CalculatePercentage(resolved, total);

            ClosedTicketsBar.Value =
                CalculatePercentage(closed, total);
        }

        // Calculate percentage safely
        private double CalculatePercentage(int count, int total)
        {
            return total == 0
                ? 0
                : count * 100.0 / total;
        }

        // Execute global search
        private async void GlobalSearchButton_Click(
            object sender, RoutedEventArgs e)
        {
            await SearchAsync();
        }

        // Execute search by pressing Enter
        private async void GlobalSearchBox_KeyDown(
            object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Enter)
            {
                e.Handled = true;
                await SearchAsync();
            }
        }

        // Search customers, laptops and support guides
        private async Task SearchAsync()
        {
            if (_isBusy)
                return;

            string query = GlobalSearchBox.Text.Trim();

            if (string.IsNullOrWhiteSpace(query))
            {
                ClearSearchResults();
                return;
            }

            SetBusy(true);

            SearchResultsPanel.Visibility = Visibility.Visible;
            SearchResultsListBox.ItemsSource = null;
            SearchResultsStatusText.Text = "Searching...";

            try
            {
                var customersTask =
                    _apiService.GetCustomersAsync(query);

                var laptopsTask =
                    _apiService.GetLaptopsAsync();

                var guidesTask =
                    _apiService.GetGuidesAsync(query);

                await Task.WhenAll(
                    customersTask,
                    laptopsTask,
                    guidesTask);

                var customers = await customersTask;
                var laptops = await laptopsTask;
                var guides = await guidesTask;

                var results = new List<SearchResult>();

                // Add matching customers
                foreach (var customer in customers)
                {
                    results.Add(new SearchResult
                    {
                        Title = customer.Company,
                        Category = "Customer",
                        Data = customer
                    });
                }

                // Add matching laptops
                foreach (var laptop in laptops)
                {
                    if (laptop.AssetTag.Contains(
                        query, StringComparison.OrdinalIgnoreCase))
                    {
                        results.Add(new SearchResult
                        {
                            Title =
                                $"{laptop.AssetTag} - {laptop.Model}",

                            Category = "Laptop",
                            Data = laptop
                        });
                    }
                }

                // Add matching support guides
                foreach (var guide in guides)
                {
                    results.Add(new SearchResult
                    {
                        Title = guide.Title,
                        Category = "Support Guide",
                        Data = guide
                    });
                }

                SearchResultsListBox.ItemsSource = results;

                SearchResultsStatusText.Text =
                    results.Count == 0
                        ? "No matching results found."
                        : $"{results.Count} result(s) found. Double-click to open.";
            }
            catch (Exception ex)
            {
                SearchResultsStatusText.Text = "Search failed.";

                MessageBox.Show(
                    $"Unable to complete search.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                SetBusy(false);
            }
        }

        // Open a selected search result
        private async void SearchResultsListBox_MouseDoubleClick(
            object sender, MouseButtonEventArgs e)
        {
            if (_isBusy)
                return;

            if (SearchResultsListBox.SelectedItem
                is not SearchResult result)
                return;

            if (e.OriginalSource is not DependencyObject source)
                return;

            if (ItemsControl.ContainerFromElement(
                SearchResultsListBox, source) is not ListBoxItem)
                return;

            SetBusy(true);

            try
            {
                switch (result.Data)
                {
                    // Open customer details
                    case Customer customer:

                        var customerDetails =
                            await _apiService.GetCustomerAsync(
                                customer.Id);

                        var customerWindow =
                            new CustomerDetailsWindow(customerDetails)
                            {
                                Owner = Window.GetWindow(this)
                            };

                        customerWindow.ShowDialog();

                        break;

                    // Open laptop details
                    case Laptop laptop:

                        var laptopDetails =
                            await _apiService.GetLaptopAsync(
                                laptop.AssetTag);

                        laptopDetails.Tickets =
                            await _apiService.GetLaptopTicketsAsync(
                                laptop.AssetTag);

                        var laptopWindow =
                            new LaptopDetailsWindow(laptopDetails)
                            {
                                Owner = Window.GetWindow(this)
                            };

                        laptopWindow.ShowDialog();

                        break;

                    // Open current support guide
                    case GuideSummary guide:

                        var document =
                            await _apiService.GetGuideAsync(
                                guide.Slug);

                        ShowGuideDocument(document);

                        break;
                }
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to open search result.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                SetBusy(false);
            }
        }

        // Display a formatted support guide
        private void ShowGuideDocument(GuideDocument guide)
        {
            var viewer = new FlowDocumentScrollViewer
            {
                Document = _markdownService.ConvertToDocument(
                    guide.Markdown),

                VerticalScrollBarVisibility =
                    ScrollBarVisibility.Auto,

                IsToolBarVisible = false,

                Margin = new Thickness(15)
            };

            var guideWindow = new Window
            {
                Title = $"{guide.Title} - Version {guide.Version}",
                Width = 750,
                Height = 600,
                MinWidth = 400,
                MinHeight = 300,
                Owner = Window.GetWindow(this),
                WindowStartupLocation =
                    WindowStartupLocation.CenterOwner,

                Content = viewer
            };

            guideWindow.ShowDialog();
        }

        // Clear search results
        private void ClearResultsButton_Click(
            object sender, RoutedEventArgs e)
        {
            if (_isBusy)
                return;

            GlobalSearchBox.Clear();
            ClearSearchResults();
        }

        private void ClearSearchResults()
        {
            SearchResultsListBox.ItemsSource = null;
            SearchResultsStatusText.Text = "";
            SearchResultsPanel.Visibility = Visibility.Collapsed;
        }

        // Prevent overlapping API requests
        private void SetBusy(bool busy)
        {
            _isBusy = busy;

            GlobalSearchButton.IsEnabled = !busy;
            GlobalSearchBox.IsEnabled = !busy;
            RefreshDashboardButton.IsEnabled = !busy;
            SearchResultsListBox.IsEnabled = !busy;
        }

        // Reset statistics if backend data is unavailable
        private void ResetStatistics()
        {
            CustomerCountText.Text = "--";
            LaptopCountText.Text = "--";
            TicketCountText.Text = "--";
            GuideCountText.Text = "--";

            OpenTicketCountText.Text = "--";
            InProgressTicketCountText.Text = "--";
            ResolvedTicketCountText.Text = "--";
            ClosedTicketCountText.Text = "--";

            OpenTicketsBar.Value = 0;
            InProgressTicketsBar.Value = 0;
            ResolvedTicketsBar.Value = 0;
            ClosedTicketsBar.Value = 0;
        }

        // Represents a global search result
        private class SearchResult
        {
            public string Title { get; set; } = "";
            public string Category { get; set; } = "";
            public object? Data { get; set; }
        }
    }
}
