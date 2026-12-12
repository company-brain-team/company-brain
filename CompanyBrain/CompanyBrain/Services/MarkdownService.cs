
using System;
using System.Diagnostics;
using System.Windows;
using System.Windows.Documents;
using System.Windows.Media;
using Markdig;
using Markdig.Syntax;
using Markdig.Syntax.Inlines;

namespace CompanyBrain.Services
{
    public class MarkdownService
    {
        // Convert Markdown content into a WPF FlowDocument
        public FlowDocument ConvertToDocument(string markdown)
        {
            var document = new FlowDocument
            {
                FontFamily = new FontFamily("Segoe UI"),
                FontSize = 14,
                Foreground = new SolidColorBrush(
                    Color.FromRgb(51, 65, 85)),
                PagePadding = new Thickness(5)
            };

            var parsedDocument =
                Markdown.Parse(markdown ?? "");

            foreach (var block in parsedDocument)
            {
                AddBlock(document.Blocks, block);
            }

            return document;
        }

        // Convert Markdown block elements
        private void AddBlock(
            BlockCollection blocks,
            Markdig.Syntax.Block block)
        {
            switch (block)
            {
                // Markdown headings
                case HeadingBlock heading:

                    var headingParagraph = new Paragraph
                    {
                        FontSize = Math.Max(
                            16, 30 - heading.Level * 3),

                        FontWeight = FontWeights.Bold,

                        Margin = new Thickness(0, 15, 0, 8)
                    };

                    AddInlines(
                        headingParagraph.Inlines,
                        heading.Inline);

                    blocks.Add(headingParagraph);
                    break;

                // Normal text paragraphs
                case ParagraphBlock paragraph:

                    var textParagraph = new Paragraph
                    {
                        Margin = new Thickness(0, 5, 0, 10)
                    };

                    AddInlines(
                        textParagraph.Inlines,
                        paragraph.Inline);

                    blocks.Add(textParagraph);
                    break;

                // Ordered and unordered lists
                case ListBlock list:

                    var wpfList =
                        new System.Windows.Documents.List
                        {
                            MarkerStyle = list.IsOrdered
                                ? TextMarkerStyle.Decimal
                                : TextMarkerStyle.Disc,

                            Margin = new Thickness(20, 5, 0, 10)
                        };

                    foreach (var item in list)
                    {
                        if (item is ListItemBlock listItem)
                        {
                            var wpfItem = new ListItem();

                            foreach (var child in listItem)
                            {
                                AddBlock(wpfItem.Blocks, child);
                            }

                            wpfList.ListItems.Add(wpfItem);
                        }
                    }

                    blocks.Add(wpfList);
                    break;

                // Code blocks
                case CodeBlock code:

                    var codeParagraph = new Paragraph(
                        new Run(code.Lines.ToString()))
                    {
                        FontFamily = new FontFamily("Consolas"),

                        Background = new SolidColorBrush(
                            Color.FromRgb(226, 232, 240)),

                        Padding = new Thickness(10)
                    };

                    blocks.Add(codeParagraph);
                    break;

                // Quoted text
                case QuoteBlock quote:

                    var section = new Section
                    {
                        BorderBrush = Brushes.SlateGray,
                        BorderThickness =
                            new Thickness(3, 0, 0, 0),

                        Padding = new Thickness(10, 0, 0, 0)
                    };

                    foreach (var child in quote)
                    {
                        AddBlock(section.Blocks, child);
                    }

                    blocks.Add(section);
                    break;
            }
        }

        // Convert inline Markdown formatting
        private void AddInlines(
            InlineCollection target,
            ContainerInline? container)
        {
            if (container == null)
                return;

            foreach (var inline in container)
            {
                switch (inline)
                {
                    // Plain text
                    case LiteralInline literal:

                        target.Add(
                            new Run(literal.Content.ToString()));

                        break;

                    // Bold and italic text
                    case EmphasisInline emphasis:

                        Span formattedText =
                            emphasis.DelimiterCount == 2
                                ? new Bold()
                                : new Italic();

                        AddInlines(
                            formattedText.Inlines,
                            emphasis);

                        target.Add(formattedText);
                        break;

                    // Hyperlinks
                    case LinkInline link:

                        if (!link.IsImage &&
                            Uri.TryCreate(
                                link.Url,
                                UriKind.Absolute,
                                out var uri) &&
                            (uri.Scheme == Uri.UriSchemeHttp ||
                             uri.Scheme == Uri.UriSchemeHttps))
                        {
                            var hyperlink = new Hyperlink
                            {
                                NavigateUri = uri,
                                Foreground = Brushes.RoyalBlue
                            };

                            AddInlines(
                                hyperlink.Inlines,
                                link);

                            hyperlink.RequestNavigate +=
                                (sender, e) =>
                                {
                                    try
                                    {
                                        Process.Start(
                                            new ProcessStartInfo
                                            {
                                                FileName =
                                                    e.Uri.AbsoluteUri,

                                                UseShellExecute = true
                                            });
                                    }
                                    catch (Exception ex)
                                    {
                                        MessageBox.Show(
                                            ex.Message,
                                            "Unable to open link");
                                    }

                                    e.Handled = true;
                                };

                            target.Add(hyperlink);
                        }
                        else
                        {
                            AddInlines(target, link);
                        }

                        break;

                    // Inline code
                    case CodeInline code:

                        target.Add(new Run(code.Content)
                        {
                            FontFamily =
                                new FontFamily("Consolas"),

                            Background = Brushes.LightGray
                        });

                        break;

                    // Line breaks
                    case LineBreakInline lineBreak:

                        if (lineBreak.IsHard)
                            target.Add(new LineBreak());
                        else
                            target.Add(new Run(" "));

                        break;

                    // Other inline containers
                    case ContainerInline nested:

                        AddInlines(target, nested);
                        break;
                }
            }
        }
    }
}
