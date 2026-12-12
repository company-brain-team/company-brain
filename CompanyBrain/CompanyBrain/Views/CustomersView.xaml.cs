
using System;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using CompanyBrain.Services;

namespace CompanyBrain.Views
{
    public partial class CustomersView : UserControl
    {
        private readonly ApiService _apiService = new();

        public CustomersView()
        {
            InitializeComponent();

            // Load customers when the view is opened
            Loaded += CustomersView_Loaded;
        }

        // Load initial customer data
        private async void CustomersView_Loaded(
            object sender, RoutedEventArgs e)
        {
            await LoadCustomersAsync();
        }

        // Execute search when the button is clicked
        private async void SearchButton_Click(
            object sender, RoutedEventArgs e)
        {
            await LoadCustomersAsync();
        }

        // Execute search when Enter is pressed
        private async void CustomerSearchBox_KeyDown(
            object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Enter)
            {
                await LoadCustomersAsync();
            }
        }

        // Retrieve customers from the backend API
        private async Task LoadCustomersAsync()
        {
            if (!CustomerSearchButton.IsEnabled)
                return;

            try
            {
                CustomerSearchButton.IsEnabled = false;
                CustomerSearchButton.Content = "Loading...";

                string query = CustomerSearchBox.Text.Trim();

                var customers =
                    await _apiService.GetCustomersAsync(query);

                CustomersDataGrid.ItemsSource = customers;
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to load customers.\n\n{ex.Message}",
                    "Connection Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                CustomerSearchButton.IsEnabled = true;
                CustomerSearchButton.Content = "Search";
            }
        }
    }
}
