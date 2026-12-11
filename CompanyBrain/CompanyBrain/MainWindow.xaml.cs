using System.Windows;
using CompanyBrain.Views;

namespace CompanyBrain
{
    public partial class MainWindow : Window
    {
        public MainWindow()
        {
            InitializeComponent();

            // Display the dashboard when the application starts
            MainContent.Content = new DashboardView();
        }

        // Open the dashboard view
        private void Dashboard_Click(object sender, RoutedEventArgs e)
        {
            MainContent.Content = new DashboardView();
        }

        // Open the customer search view
        private void Customers_Click(object sender, RoutedEventArgs e)
        {
            MainContent.Content = new CustomersView();
        }

        // Open the laptop search view
        private void Laptops_Click(object sender, RoutedEventArgs e)
        {
            MainContent.Content = new LaptopsView();
        }

        // Open the support agreements view
        private void SupportAgreements_Click(object sender, RoutedEventArgs e)
        {
            MainContent.Content = new SupportAgreementsView();
        }

        // Open the support tickets view
        private void SupportTickets_Click(object sender, RoutedEventArgs e)
        {
            MainContent.Content = new SupportTicketsView();
        }

        // Open the support guides view
        private void SupportGuides_Click(object sender, RoutedEventArgs e)
        {
            MainContent.Content = new SupportGuidesView();
        }
    }
}