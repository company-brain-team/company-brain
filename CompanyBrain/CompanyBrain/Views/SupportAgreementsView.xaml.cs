
using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using CompanyBrain.Models;
using CompanyBrain.Services;

namespace CompanyBrain.Views
{
    public partial class SupportAgreementsView : UserControl
    {
        private readonly ApiService _apiService = new();
        private readonly PdfService _pdfService = new();

        public SupportAgreementsView()
        {
            InitializeComponent();

            // Load agreements when the view is opened
            Loaded += SupportAgreementsView_Loaded;
        }

        // Load initial agreement data
        private async void SupportAgreementsView_Loaded(
            object sender, RoutedEventArgs e)
        {
            await LoadAgreementsAsync();
        }

        // Retrieve support agreements from the backend
        private async Task LoadAgreementsAsync()
        {
            if (!AgreementsDataGrid.IsEnabled)
                return;

            try
            {
                AgreementsDataGrid.IsEnabled = false;

                var agreements = new List<SupportAgreement>();

                // Retrieve all customers
                var customers =
                    await _apiService.GetCustomersAsync();

                // Retrieve agreements associated with each customer
                foreach (var customer in customers)
                {
                    var details =
                        await _apiService.GetCustomerAsync(customer.Id);

                    agreements.AddRange(details.Agreements);
                }

                // Display unique support agreements
                AgreementsDataGrid.ItemsSource = agreements
                    .DistinctBy(agreement => agreement.Id)
                    .ToList();
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to load support agreements.\n\n{ex.Message}",
                    "Connection Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                AgreementsDataGrid.IsEnabled = true;
            }
        }

        // Open a support agreement when double-clicked
        private async void AgreementsDataGrid_MouseDoubleClick(
            object sender, MouseButtonEventArgs e)
        {
            if (AgreementsDataGrid.SelectedItem
                is not SupportAgreement agreement)
                return;

            if (e.OriginalSource is not DependencyObject source)
                return;

            if (ItemsControl.ContainerFromElement(
                AgreementsDataGrid, source) is not DataGridRow)
                return;

            if (!AgreementsDataGrid.IsEnabled)
                return;

            try
            {
                AgreementsDataGrid.IsEnabled = false;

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
                AgreementsDataGrid.IsEnabled = true;
            }
        }
    }
}
