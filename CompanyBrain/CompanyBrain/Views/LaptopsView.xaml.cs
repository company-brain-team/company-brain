
using System;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using CompanyBrain.Services;
using CompanyBrain.Models;

namespace CompanyBrain.Views
{
    public partial class LaptopsView : UserControl
    {
        private readonly ApiService _apiService = new();

        public LaptopsView()
        {
            InitializeComponent();

            // Load laptops when the view is opened
            Loaded += LaptopsView_Loaded;
        }

        // Load initial laptop data
        private async void LaptopsView_Loaded(
            object sender, RoutedEventArgs e)
        {
            await LoadLaptopsAsync();
        }

        // Execute search when the button is clicked
        private async void SearchButton_Click(
            object sender, RoutedEventArgs e)
        {
            await LoadLaptopsAsync();
        }

        // Execute search when Enter is pressed
        private async void LaptopSearchBox_KeyDown(
            object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Enter)
            {
                await LoadLaptopsAsync();
            }
        }

        // Retrieve and filter laptops
        private async Task LoadLaptopsAsync()
        {
            if (!LaptopSearchButton.IsEnabled)
                return;

            try
            {
                LaptopSearchButton.IsEnabled = false;
                LaptopSearchButton.Content = "Loading...";

                string query = LaptopSearchBox.Text.Trim();

                // Retrieve laptops from the backend API
                var laptops = await _apiService.GetLaptopsAsync();

                // Filter laptops by asset tag
                if (!string.IsNullOrWhiteSpace(query))
                {
                    laptops = laptops
                        .Where(laptop => laptop.AssetTag.Contains(
                            query,
                            StringComparison.OrdinalIgnoreCase))
                        .ToList();
                }

                // Display laptop search results
                LaptopsDataGrid.ItemsSource = laptops;
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to load laptops.\n\n{ex.Message}",
                    "Connection Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                LaptopSearchButton.IsEnabled = true;
                LaptopSearchButton.Content = "Search";
            }
        }

        // Open laptop details when a laptop is double-clicked
        private async void LaptopsDataGrid_MouseDoubleClick(
            object sender, MouseButtonEventArgs e)
        {
            if (LaptopsDataGrid.SelectedItem is not Laptop laptop)
                return;

            if (e.OriginalSource is not DependencyObject source)
                return;

            if (ItemsControl.ContainerFromElement(
                LaptopsDataGrid, source) is not DataGridRow)
                return;

            if (!LaptopsDataGrid.IsEnabled)
                return;

            try
            {
                LaptopsDataGrid.IsEnabled = false;

                // Retrieve laptop details from the backend
                var details =
                    await _apiService.GetLaptopAsync(laptop.AssetTag);

                // Retrieve tickets linked to this laptop
                details.Tickets =
                    await _apiService.GetLaptopTicketsAsync(laptop.AssetTag);

                // Open the laptop details window
                var detailsWindow = new LaptopDetailsWindow(details)
                {
                    Owner = Window.GetWindow(this)
                };

                detailsWindow.ShowDialog();
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to load laptop details.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                LaptopsDataGrid.IsEnabled = true;
            }
        }
    }
}
