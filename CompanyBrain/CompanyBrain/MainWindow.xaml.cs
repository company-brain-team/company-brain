
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using CompanyBrain.Views;

namespace CompanyBrain
{
    public partial class MainWindow : Window
    {
        private Button? _activeButton;

        private readonly Brush _activeColor =
            new SolidColorBrush(Color.FromRgb(37, 99, 235));

        private readonly Brush _defaultColor =
            new SolidColorBrush(Color.FromRgb(51, 65, 85));

        public MainWindow()
        {
            InitializeComponent();

            // Display dashboard on application startup
            NavigateTo(new DashboardView(), DashboardButton);
        }

        // Change the current view and highlight its navigation button
        private void NavigateTo(UserControl view, Button button)
        {
            // Reset the previously active button
            if (_activeButton != null)
            {
                _activeButton.Background = _defaultColor;
            }

            // Highlight the selected navigation button
            button.Background = _activeColor;

            _activeButton = button;

            // Display the selected view
            MainContent.Content = view;
        }

        // Open dashboard
        private void Dashboard_Click(object sender, RoutedEventArgs e)
        {
            NavigateTo(new DashboardView(), DashboardButton);
        }

        // Open customers
        private void Customers_Click(object sender, RoutedEventArgs e)
        {
            NavigateTo(new CustomersView(), CustomersButton);
        }

        // Open laptops
        private void Laptops_Click(object sender, RoutedEventArgs e)
        {
            NavigateTo(new LaptopsView(), LaptopsButton);
        }

        // Open support agreements
        private void SupportAgreements_Click(object sender, RoutedEventArgs e)
        {
            NavigateTo(
                new SupportAgreementsView(),
                SupportAgreementsButton);
        }

        // Open support tickets
        private void SupportTickets_Click(object sender, RoutedEventArgs e)
        {
            NavigateTo(
                new SupportTicketsView(),
                SupportTicketsButton);
        }

        // Open support guides
        private void SupportGuides_Click(object sender, RoutedEventArgs e)
        {
            NavigateTo(
                new SupportGuidesView(),
                SupportGuidesButton);
        }
    }
}
