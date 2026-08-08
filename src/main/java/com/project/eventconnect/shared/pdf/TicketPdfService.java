package com.project.eventconnect.shared.pdf;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import lombok.extern.slf4j.Slf4j;
import com.project.eventconnect.shared.exception.PdfGenerationException;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
public class TicketPdfService {
    public byte[] generateTicketPdf(
            String eventTitle,
            BigDecimal price,
            LocalDateTime start,
            LocalDateTime end,
            byte[] qrImage,
            String ticketNumber
    ) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();

            PdfWriter writer = new PdfWriter(out);
            PdfDocument pdf = new PdfDocument(writer);
            Document doc = new Document(pdf);

            doc.add(new Paragraph("EVENT TICKET").setBold().setFontSize(18));

            doc.add(new Paragraph("Event: " + eventTitle));
            doc.add(new Paragraph("Price: Rs " + price));
            doc.add(new Paragraph("Check-in: " + start));
            doc.add(new Paragraph("Check-out: " + end));

            doc.add(new Paragraph("Terms & Conditions"));

            doc.add(new Paragraph("1. A valid ticket with QR code must be presented at the entry gate."));
            doc.add(new Paragraph("2. Each ticket is valid for one person only and cannot be reused."));
            doc.add(new Paragraph("3. Attendees must carry a valid identification document if requested."));
            doc.add(new Paragraph("4. Entry may be denied to anyone involved in misconduct or disruptive behavior."));
            doc.add(new Paragraph("5. Outside food, beverages, alcohol, weapons, or illegal substances are strictly prohibited."));
            doc.add(new Paragraph("6. The organizer is not responsible for loss, theft, or damage of personal belongings."));

            ImageData imageData = ImageDataFactory.create(qrImage);
            Image qr = new Image(imageData);
            // The source PNG is 250px, which iText lays out as 250pt — roughly
            // 8.8cm, swallowing the page. 130pt still scans reliably from a
            // phone while leaving room for the rest of the ticket.
            qr.setWidth(130);
            doc.add(qr);

            doc.add(new Paragraph("Ticket No: " + ticketNumber));

            doc.close();

            return out.toByteArray();

        } catch (Exception e) {
            log.error("Failed to generate PDF ticket for ticket number:{}",ticketNumber,e);
            throw new PdfGenerationException("Failed To Generate PDF");
        }
    }
}