
using System;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Documents;
using System.Windows.Input;
using CompanyBrain.Models;
using CompanyBrain.Services;

namespace CompanyBrain.Views
{
    public partial class SupportGuidesView : UserControl
    {
        private readonly ApiService _apiService = new();

        private readonly MarkdownService _markdownService = new();

        private bool _isLoadingGuide;

        public SupportGuidesView()
        {
            InitializeComponent();

            // Load available guides when the view is opened
            Loaded += SupportGuidesView_Loaded;
        }

        // Load guides automatically
        private async void SupportGuidesView_Loaded(
            object sender, RoutedEventArgs e)
        {
            await LoadGuidesAsync();
        }

        // Search button
        private async void SearchButton_Click(
            object sender, RoutedEventArgs e)
        {
            await LoadGuidesAsync();
        }

        // Search by pressing Enter
        private async void GuideSearchBox_KeyDown(
            object sender, KeyEventArgs e)
        {
            if (e.Key == Key.Enter)
            {
                e.Handled = true;
                await LoadGuidesAsync();
            }
        }

        // Retrieve matching guides from the backend
        private async Task LoadGuidesAsync()
        {
            if (!SearchButton.IsEnabled || _isLoadingGuide)
                return;

            try
            {
                SearchButton.IsEnabled = false;
                GuideSearchBox.IsEnabled = false;
                GuidesListBox.IsEnabled = false;

                string query = GuideSearchBox.Text.Trim();

                var guides =
                    await _apiService.GetGuidesAsync(query);

                GuidesListBox.ItemsSource = guides;

                GuidesListBox.SelectedIndex = -1;

                GuideTitleText.Text = "Guide Content";
                GuideVersionText.Text = "";

                if (guides.Count == 0)
                {
                    ShowMessage("No matching support guides found.");
                }
                else
                {
                    ShowMessage(
                        "Select a support guide to view its content.");
                }
            }
            catch (Exception ex)
            {
                MessageBox.Show(
                    $"Unable to load support guides.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                SearchButton.IsEnabled = true;
                GuideSearchBox.IsEnabled = true;
                GuidesListBox.IsEnabled = true;
            }
        }

        // Open the selected support guide
        private async void GuidesListBox_SelectionChanged(
            object sender, SelectionChangedEventArgs e)
        {
            if (GuidesListBox.SelectedItem is not GuideSummary guide)
                return;

            if (_isLoadingGuide || !SearchButton.IsEnabled)
                return;

            try
            {
                _isLoadingGuide = true;

                GuidesListBox.IsEnabled = false;
                SearchButton.IsEnabled = false;
                GuideSearchBox.IsEnabled = false;

                GuideTitleText.Text = guide.Title;
                GuideVersionText.Text = "";

                ShowMessage("Loading support guide...");

                // Retrieve the current version from the backend
                var document =
                    await _apiService.GetGuideAsync(guide.Slug);

                GuideTitleText.Text = document.Title;

                GuideVersionText.Text =
                    $"Version {document.Version}";

                // Convert Markdown into formatted WPF content
                GuideContentViewer.Document =
                    _markdownService.ConvertToDocument(
                        document.Markdown);
            }
            catch (Exception ex)
            {
                ShowMessage("Unable to display support guide.");

                MessageBox.Show(
                    $"Unable to load support guide.\n\n{ex.Message}",
                    "Error",
                    MessageBoxButton.OK,
                    MessageBoxImage.Error);
            }
            finally
            {
                _isLoadingGuide = false;

                GuidesListBox.IsEnabled = true;
                SearchButton.IsEnabled = true;
                GuideSearchBox.IsEnabled = true;
            }
        }

        // Display a message inside the document viewer
        private void ShowMessage(string message)
        {
            GuideContentViewer.Document =
                new FlowDocument(
                    new Paragraph(
                        new Run(message)));
        }
    }
}
