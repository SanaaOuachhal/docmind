package dev.sanaa.docmind.ingest;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentTextExtractorTest {

    private final DocumentTextExtractor extractor = new DocumentTextExtractor();

    @Test
    void readsTextAndPageNumberFromAPdf() throws Exception {
        byte[] pdf;
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 14);
                stream.newLineAtOffset(72, 700);
                stream.showText("The Atlas Forge shuttle to Rabat leaves at 07:40.");
                stream.endText();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            pdf = out.toByteArray();
        }

        var pages = extractor.extract("shuttle.pdf", "application/pdf", pdf);

        assertThat(pages).hasSize(1);
        assertThat(pages.get(0).text()).contains("07:40");
        assertThat(pages.get(0).page()).isEqualTo(1);
    }

    @Test
    void readsMarkdownAsASingleUnpagedDocument() {
        var pages = extractor.extract("notes.md", "text/markdown", "Leave is 25 working days.".getBytes());
        assertThat(pages).singleElement().satisfies(page -> {
            assertThat(page.text()).contains("25 working days");
            assertThat(page.page()).isNull();
        });
    }
}
