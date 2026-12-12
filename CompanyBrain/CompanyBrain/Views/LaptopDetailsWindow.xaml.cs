
using System;
using System.Windows;
using CompanyBrain.Models;
using CompanyBrain.Services;

namespace CompanyBrain.Views
{
    public partial class LaptopDetailsWindow : Window
    {
        private readonly ApiService _apiService = new();
        private readonly LaptopLookup _details;

        public LaptopDetailsWindow(LaptopLookup details)
        {
            InitializeComponent();

            // Store and display laptop details
            _details = details;
            DataContext = details;
        }

        // Open the customer associated with the laptop
        private async void OpenCustomerButton_Click(
            object sender, RoutedEventArgs e)
        {
            try
            {
                OpenCustomerButton.IsEnabled = false;

                var customerDetails =
                    await _apiService.GetCustomerAsync(
                        _details.Customer.Id);

                var customerWindow =
                    new CustomerDetailsWindow(customerDetails)
                    {
                        Owner = this
                    };

                customerWindow.ShowDialog();
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to load customer details.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                OpenCustomerButton.IsEnabled = true;
            }
        }
    }
}
