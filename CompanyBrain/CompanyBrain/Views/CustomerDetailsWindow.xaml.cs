
using System.Windows;
using CompanyBrain.Models;

namespace CompanyBrain.Views
{
    public partial class CustomerDetailsWindow : Window
    {
        public CustomerDetailsWindow(CustomerDetails details)
        {
            InitializeComponent();

            // Bind customer details to the window
            DataContext = details;
        }
    }
}
