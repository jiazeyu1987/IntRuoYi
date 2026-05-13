package cn.iocoder.yudao.module.dcc.service.file;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Component;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Component
public class DccPdfStampService {

    public byte[] stamp(byte[] source, String stampText) throws IOException {
        try (PDDocument document = PDDocument.load(source); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            if (document.getNumberOfPages() == 0) {
                throw new IOException("PDF has no pages");
            }
            PDPage firstPage = document.getPage(0);
            try (PDPageContentStream contentStream = new PDPageContentStream(document, firstPage,
                    PDPageContentStream.AppendMode.APPEND, true, true)) {
                contentStream.setNonStrokingColor(Color.RED);
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 18);
                contentStream.newLineAtOffset(firstPage.getMediaBox().getWidth() - 190, firstPage.getMediaBox().getHeight() - 40);
                contentStream.showText(stampText);
                contentStream.endText();
            }
            document.save(outputStream);
            return outputStream.toByteArray();
        }
    }
}
