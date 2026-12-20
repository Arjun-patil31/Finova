package com.finova.report;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public final class FinovaPdfHelper {

    public static final Color NAVY = new Color(15, 31, 56);
    public static final Color EMERALD = new Color(16, 185, 129);
    public static final Color SLATE_LIGHT = new Color(241, 245, 249);
    public static final Color SLATE_BORDER = new Color(203, 213, 225);
    public static final Color TEXT_DARK = new Color(15, 23, 42);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    public static final Font FONT_BRAND = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.WHITE);
    public static final Font FONT_TAGLINE = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(167, 243, 208));
    public static final Font FONT_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, NAVY);
    public static final Font FONT_SUBTITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, NAVY);
    public static final Font FONT_BODY = FontFactory.getFont(FontFactory.HELVETICA, 9, TEXT_DARK);
    public static final Font FONT_BODY_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, TEXT_DARK);
    public static final Font FONT_MUTED = FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_MUTED);
    public static final Font FONT_TH = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
            .withZone(ZoneOffset.UTC);

    private FinovaPdfHelper() {
    }

    public static Document openDocument(ByteArrayOutputStream out, String docTitle, String refNumber) {
        Document doc = new Document(PageSize.A4, 36, 36, 40, 48);
        PdfWriter writer = PdfWriter.getInstance(doc, out);
        writer.setPageEvent(new FooterPageEvent(refNumber));
        doc.open();
        addHeaderBanner(doc, docTitle, refNumber);
        return doc;
    }

    private static void addHeaderBanner(Document doc, String docTitle, String refNumber) throws DocumentException {
        PdfPTable banner = new PdfPTable(2);
        banner.setWidthPercentage(100);
        banner.setWidths(new float[]{65f, 35f});

        PdfPCell left = new PdfPCell();
        left.setBackgroundColor(NAVY);
        left.setBorder(Rectangle.NO_BORDER);
        left.setPadding(14);
        left.addElement(new Paragraph("FINOVA DIGITAL BANKING", FONT_BRAND));
        left.addElement(new Paragraph("Banking Smarter. Borrowing Better. (Simulated Platform)", FONT_TAGLINE));

        PdfPCell right = new PdfPCell();
        right.setBackgroundColor(NAVY);
        right.setBorder(Rectangle.NO_BORDER);
        right.setPadding(14);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph refP = new Paragraph("Ref: " + refNumber, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE));
        refP.setAlignment(Element.ALIGN_RIGHT);
        Paragraph dtP = new Paragraph("Generated: " + TS_FMT.format(Instant.now()), FONT_TAGLINE);
        dtP.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(refP);
        right.addElement(dtP);

        banner.addCell(left);
        banner.addCell(right);
        banner.setSpacingAfter(12);
        doc.add(banner);

        Paragraph title = new Paragraph(docTitle, FONT_TITLE);
        title.setSpacingAfter(4);
        doc.add(title);

        Paragraph disclaimer = new Paragraph(
                "SIMULATED BANKING DEMONSTRATION DOCUMENT — VIRTUAL MONEY & SAMPLE RECORDS ONLY.",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, EMERALD.darker())
        );
        disclaimer.setSpacingAfter(10);
        doc.add(disclaimer);
    }

    public static void addSectionHeading(Document doc, String text) throws DocumentException {
        Paragraph p = new Paragraph(text, FONT_SUBTITLE);
        p.setSpacingBefore(8);
        p.setSpacingAfter(5);
        doc.add(p);
    }

    public static void addKeyValueGrid(Document doc, Map<String, String> pairs) throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{36f, 64f});
        table.setSpacingAfter(10);

        boolean shaded = false;
        for (Map.Entry<String, String> entry : pairs.entrySet()) {
            PdfPCell kCell = new PdfPCell(new Phrase(entry.getKey(), FONT_BODY_BOLD));
            PdfPCell vCell = new PdfPCell(new Phrase(entry.getValue() != null ? entry.getValue() : "—", FONT_BODY));
            Color bg = shaded ? SLATE_LIGHT : Color.WHITE;
            kCell.setBackgroundColor(bg);
            vCell.setBackgroundColor(bg);
            kCell.setBorderColor(SLATE_BORDER);
            vCell.setBorderColor(SLATE_BORDER);
            kCell.setPadding(6);
            vCell.setPadding(6);
            table.addCell(kCell);
            table.addCell(vCell);
            shaded = !shaded;
        }
        doc.add(table);
    }

    public static void addDataTable(
            Document doc,
            List<String> headers,
            List<List<String>> rows,
            float[] columnWidths
    ) throws DocumentException {
        PdfPTable table = new PdfPTable(headers.size());
        table.setWidthPercentage(100);
        if (columnWidths != null && columnWidths.length == headers.size()) {
            table.setWidths(columnWidths);
        }
        table.setHeaderRows(1);
        table.setSpacingAfter(10);

        for (String h : headers) {
            PdfPCell th = new PdfPCell(new Phrase(h, FONT_TH));
            th.setBackgroundColor(NAVY);
            th.setBorderColor(NAVY);
            th.setPadding(6);
            table.addCell(th);
        }

        if (rows.isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("No records found for selected criteria.", FONT_MUTED));
            empty.setColspan(headers.size());
            empty.setPadding(10);
            empty.setHorizontalAlignment(Element.ALIGN_CENTER);
            empty.setBorderColor(SLATE_BORDER);
            table.addCell(empty);
        } else {
            boolean alt = false;
            for (List<String> row : rows) {
                Color bg = alt ? SLATE_LIGHT : Color.WHITE;
                for (String cellVal : row) {
                    PdfPCell td = new PdfPCell(new Phrase(cellVal != null ? cellVal : "—", FONT_BODY));
                    td.setBackgroundColor(bg);
                    td.setBorderColor(SLATE_BORDER);
                    td.setPadding(5);
                    table.addCell(td);
                }
                alt = !alt;
            }
        }
        doc.add(table);
    }

    public static String formatInr(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        DecimalFormat df = new DecimalFormat("#,##0.00");
        return "INR " + df.format(safe);
    }

    public static String formatInstant(Instant instant) {
        return instant == null ? "—" : TS_FMT.format(instant);
    }

    private static class FooterPageEvent extends PdfPageEventHelper {
        private final String refNumber;

        FooterPageEvent(String refNumber) {
            this.refNumber = refNumber;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Rectangle page = document.getPageSize();
            Phrase footer = new Phrase(
                    "Finova Simulated Banking Document | Ref: " + refNumber + " | Page " + writer.getPageNumber(),
                    FONT_MUTED
            );
            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_CENTER,
                    footer,
                    (page.getLeft() + page.getRight()) / 2f,
                    22f,
                    0f
            );
        }
    }
}
