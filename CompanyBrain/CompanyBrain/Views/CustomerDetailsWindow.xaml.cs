
using System;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using CompanyBrain.Models;
using CompanyBrain.Services;

namespace CompanyBrain.Views
{
    public partial class CustomerDetailsWindow : Window
    {
        private readonly PdfService _pdfService = new();

        public CustomerDetailsWindow(CustomerDetails details)
        {
            InitializeComponent();

            // Bind customer details to the window
            DataContext = details;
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
