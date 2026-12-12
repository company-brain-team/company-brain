
using System;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using CompanyBrain.Models;
using CompanyBrain.Services;

namespace CompanyBrain.Views
{
    public partial class LaptopDetailsWindow : Window
    {
        private readonly ApiService _apiService = new();
        private readonly PdfService _pdfService = new();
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

        // Open support agreement PDF
        private async void AgreementsDataGrid_MouseDoubleClick(
            object sender, MouseButtonEventArgs e)
        {
            if (sender is not DataGrid dataGrid)
                return;

            if (dataGrid.SelectedItem is not SupportAgreement agreement)
                return;

            if (e.OriginalSource is not DependencyObject source)
                return;

            if (ItemsControl.ContainerFromElement(
                dataGrid, source) is not DataGridRow)
                return;

            if (!dataGrid.IsEnabled)
                return;

            try
            {
                dataGrid.IsEnabled = false;

                await _pdfService.OpenAgreementAsync(agreement.Id);
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to open support agreement.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                dataGrid.IsEnabled = true;
            }
        }
    }
}
