package com.example.library.service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.library.entity.Ticket;
import com.example.library.entity.TicketReply;

/**
 * Service for exporting tickets to PDF format using Apache PDFBox
 */
@Service
public class TicketExportService {

    @Autowired
    private org.thymeleaf.TemplateEngine templateEngine;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_ONLY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    // PDFBox 2.0.x uses these constants directly
    private final PDType1Font font = PDType1Font.HELVETICA;
    private final PDType1Font fontBold = PDType1Font.HELVETICA_BOLD;

    /**
     * Generate PDF for a single ticket (A5 receipt format)
     */
    public byte[] exportTicketToPdf(Ticket ticket) throws Exception {
        return exportTicketToPdf(ticket, null, null);
    }
    
    /**
     * Generate PDF for a single ticket with replies
     */
    public byte[] exportTicketToPdf(Ticket ticket, List<TicketReply> replies) throws Exception {
        return exportTicketToPdf(ticket, replies, null);
    }
    
    /**
     * Generate PDF for a single ticket with replies and exporter info
     */
    public byte[] exportTicketToPdf(Ticket ticket, List<TicketReply> replies, String exportedBy) throws Exception {
        PDDocument document = new PDDocument();
        
        try {
            // A5 receipt size - compact and neat
            PDPage page = new PDPage(PDRectangle.A5);
            document.addPage(page);
            
            float margin = 40;
            float yPosition = 550;
            float pageWidth = page.getMediaBox().getWidth();
            float contentWidth = pageWidth - (2 * margin);
            
            PDPageContentStream contentStream = new PDPageContentStream(document, page);
            
            // Color scheme
            java.awt.Color primaryColor = new java.awt.Color(41, 128, 185);    // Blue
            java.awt.Color accentColor = new java.awt.Color(39, 174, 96);       // Green
            java.awt.Color lightGray = new java.awt.Color(245, 245, 245);
            java.awt.Color darkGray = new java.awt.Color(80, 80, 80);
            java.awt.Color mediumGray = new java.awt.Color(120, 120, 120);
            
            try {
                // HEADER - Modern design with background
                contentStream.setNonStrokingColor(primaryColor);
                contentStream.addRect(0, yPosition + 30, pageWidth, 60);
                contentStream.fill();
                
                // Title
                contentStream.setNonStrokingColor(java.awt.Color.WHITE);
                contentStream.setFont(fontBold, 20);
                String ticketId = "TKT-" + String.format("%05d", ticket.getId());
                float titleWidth = fontBold.getStringWidth("RECEIPT") / 1000 * 20;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - titleWidth) / 2, yPosition + 40);
                contentStream.drawString("RECEIPT");
                contentStream.endText();
                
                // Ticket ID
                contentStream.setFont(font, 12);
                float idWidth = font.getStringWidth(ticketId) / 1000 * 12;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - idWidth) / 2, yPosition + 20);
                contentStream.drawString(ticketId);
                contentStream.endText();
                
                yPosition = 520;
                
                // Info row - Created & Exported date
                contentStream.setNonStrokingColor(darkGray);
                contentStream.setFont(font, 8);
                String infoLine = "Created: " + (ticket.getCreatedAt() != null ? DATE_FORMATTER.format(ticket.getCreatedAt()) : "-") 
                                + "    |    Exported: " + DATE_FORMATTER.format(java.time.LocalDateTime.now());
                float infoWidth = font.getStringWidth(infoLine) / 1000 * 8;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - infoWidth) / 2, yPosition);
                contentStream.drawString(infoLine);
                contentStream.endText();
                
                yPosition -= 25;
                
                // READER SECTION - Compact card style
                drawColoredSection(contentStream, "READER INFO", yPosition, margin, contentWidth, primaryColor);
                yPosition -= 20;
                
                // Reader card with light background
                contentStream.setNonStrokingColor(lightGray);
                contentStream.addRect(margin, yPosition - 55, contentWidth, 65);
                contentStream.fill();
                contentStream.setNonStrokingColor(darkGray);
                
                yPosition = drawCompactRow(contentStream, "Name:", ticket.getReaderName(), yPosition, margin, 75);
                yPosition = drawCompactRow(contentStream, "ID:", ticket.getReaderUserCode(), yPosition, margin, 75);
                yPosition = drawCompactRow(contentStream, "Email:", ticket.getReaderEmail(), yPosition, margin, 75);
                
                yPosition -= 15;
                
                // BOOK SECTION
                drawColoredSection(contentStream, "BOOK INFO", yPosition, margin, contentWidth, primaryColor);
                yPosition -= 20;
                
                contentStream.setNonStrokingColor(lightGray);
                contentStream.addRect(margin, yPosition - 55, contentWidth, 65);
                contentStream.fill();
                contentStream.setNonStrokingColor(darkGray);
                
                yPosition = drawCompactRow(contentStream, "Title:", ticket.getBookTitle(), yPosition, margin, 75);
                yPosition = drawCompactRow(contentStream, "Author:", ticket.getBookAuthor(), yPosition, margin, 75);
                yPosition = drawCompactRow(contentStream, "Code:", ticket.getBookCode(), yPosition, margin, 75);
                
                yPosition -= 15;
                
                // DATES SECTION - Side by side layout
                drawColoredSection(contentStream, "DATES", yPosition, margin, contentWidth, accentColor);
                yPosition -= 20;
                
                contentStream.setNonStrokingColor(lightGray);
                contentStream.addRect(margin, yPosition - 35, contentWidth, 45);
                contentStream.fill();
                contentStream.setNonStrokingColor(darkGray);
                
                // Dates in a row
                float dateCol1 = margin + 10;
                float dateCol2 = margin + contentWidth / 3;
                float dateCol3 = margin + 2 * contentWidth / 3;
                
                yPosition = drawDateRow(contentStream, "Borrow", formatDateShort(ticket.getBorrowDate()), yPosition, dateCol1);
                yPosition = drawDateRow(contentStream, "Due", formatDateShort(ticket.getDueDate()), yPosition, dateCol2);
                yPosition = drawDateRow(contentStream, "Return", formatDateShort(ticket.getReturnDate()), yPosition, dateCol3);
                
                yPosition -= 20;
                
                // FEES SECTION
                drawColoredSection(contentStream, "PAYMENT DETAILS", yPosition, margin, contentWidth, primaryColor);
                yPosition -= 20;
                
                contentStream.setNonStrokingColor(lightGray);
                contentStream.addRect(margin, yPosition - 50, contentWidth, 60);
                contentStream.fill();
                contentStream.setNonStrokingColor(darkGray);
                
                yPosition = drawCompactRow(contentStream, "Rental Fee:", formatCurrency(ticket.getRentalFee()), yPosition, margin, 90);
                yPosition = drawCompactRow(contentStream, "Late Fee:", formatCurrency(ticket.getLateFee()), yPosition, margin, 90);
                yPosition = drawCompactRow(contentStream, "Other:", formatCurrency(ticket.getOtherFee()), yPosition, margin, 90);
                
                yPosition -= 15;
                
                // TOTAL - Highlighted
                contentStream.setLineWidth(1.5f);
                contentStream.moveTo(margin, yPosition);
                contentStream.lineTo(pageWidth - margin, yPosition);
                contentStream.stroke();
                yPosition -= 18;
                
                contentStream.setNonStrokingColor(accentColor);
                contentStream.setFont(fontBold, 14);
                String totalText = "TOTAL: " + formatCurrency(ticket.getTotalPrice());
                float totalWidth = fontBold.getStringWidth(totalText) / 1000 * 14;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - totalWidth) / 2, yPosition);
                contentStream.drawString(totalText);
                contentStream.endText();
                
                yPosition -= 25;
                
                // STATUS & STAFF
                contentStream.setNonStrokingColor(mediumGray);
                contentStream.setFont(font, 9);
                
                String statusText = "Status: " + (ticket.getStatus() != null ? ticket.getStatus() : "OPEN") 
                                  + "    |    Staff: " + (ticket.getUserName() != null ? ticket.getUserName() : "-");
                float statusWidth = font.getStringWidth(statusText) / 1000 * 9;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - statusWidth) / 2, yPosition);
                contentStream.drawString(statusText);
                contentStream.endText();
                
                // SIGNATURES
                yPosition -= 30;
                contentStream.setLineWidth(0.5f);
                contentStream.setNonStrokingColor(darkGray);
                contentStream.setFont(font, 8);
                
                // Staff signature line
                contentStream.beginText();
                contentStream.moveTextPositionByAmount(margin + 20, yPosition);
                contentStream.drawString("Staff Signature");
                contentStream.endText();
                contentStream.moveTo(margin + 20, yPosition - 5);
                contentStream.lineTo(margin + 90, yPosition - 5);
                
                // Reader signature line
                contentStream.beginText();
                contentStream.moveTextPositionByAmount(pageWidth - margin - 70, yPosition);
                contentStream.drawString("Reader Signature");
                contentStream.endText();
                contentStream.moveTo(pageWidth - margin - 70, yPosition - 5);
                contentStream.lineTo(pageWidth - margin - 20, yPosition - 5);
                contentStream.stroke();
                
                // FOOTER
                yPosition = 35;
                contentStream.setNonStrokingColor(mediumGray);
                contentStream.setFont(font, 7);
                String footer = "Library Management System | Generated automatically";
                float footerWidth = font.getStringWidth(footer) / 1000 * 7;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - footerWidth) / 2, yPosition);
                contentStream.drawString(footer);
                contentStream.endText();
                
            } finally {
                contentStream.close();
            }
            
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            document.save(outputStream);
            return outputStream.toByteArray();
            
        } finally {
            document.close();
        }
    }

    /**
     * Generate PDF for multiple tickets (A4 list format)
     */
    public byte[] exportTicketsToPdf(List<Ticket> tickets) throws Exception {
        return exportTicketsToPdf(tickets, null);
    }
    
    /**
     * Generate PDF for multiple tickets with exporter info
     */
    public byte[] exportTicketsToPdf(List<Ticket> tickets, String exportedBy) throws Exception {
        PDDocument document = new PDDocument();
        
        // Colors
        java.awt.Color primaryColor = new java.awt.Color(41, 128, 185);
        java.awt.Color headerBg = new java.awt.Color(240, 245, 250);
        java.awt.Color alternateRow = new java.awt.Color(250, 250, 250);
        java.awt.Color darkGray = new java.awt.Color(60, 60, 60);
        
        try {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            
            float margin = 25;
            float yPosition = 800;
            float pageWidth = page.getMediaBox().getWidth();
            float pageHeight = page.getMediaBox().getHeight();
            
            PDPageContentStream contentStream = new PDPageContentStream(document, page);
            
            try {
                // HEADER - Modern styled
                contentStream.setNonStrokingColor(primaryColor);
                contentStream.addRect(0, yPosition + 20, pageWidth, 50);
                contentStream.fill();
                
                contentStream.setNonStrokingColor(java.awt.Color.WHITE);
                contentStream.setFont(fontBold, 20);
                String headerText = "RECEIPT LIST";
                float headerWidth = fontBold.getStringWidth(headerText) / 1000 * 20;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - headerWidth) / 2, yPosition + 40);
                contentStream.drawString(headerText);
                contentStream.endText();
                
                yPosition += 15;
                contentStream.setFont(font, 10);
                String subHeader = "Library Management System";
                float subWidth = font.getStringWidth(subHeader) / 1000 * 10;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - subWidth) / 2, yPosition + 25);
                contentStream.drawString(subHeader);
                contentStream.endText();
                
                yPosition -= 10;
                contentStream.setNonStrokingColor(darkGray);
                contentStream.setFont(font, 9);
                String exportDateStr = "Export Date: " + DATE_FORMATTER.format(java.time.LocalDateTime.now());
                float dateWidth = font.getStringWidth(exportDateStr) / 1000 * 9;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - dateWidth) / 2, yPosition + 10);
                contentStream.drawString(exportDateStr);
                contentStream.endText();
                
                // Exported By and Total
                String exporter = exportedBy != null ? exportedBy : "System";
                String infoText = "Exported By: " + exporter + "    |    Total: " + tickets.size() + " receipts";
                float infoWidth = font.getStringWidth(infoText) / 1000 * 9;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - infoWidth) / 2, yPosition - 5);
                contentStream.drawString(infoText);
                contentStream.endText();
                
                yPosition -= 25;
                
                // Table Header - Modern styled
                float[] columnWidths = {50, 75, 90, 38, 38, 38, 50, 45, 55, 45};
                float x = margin;
                
                // Header background
                contentStream.setNonStrokingColor(headerBg);
                contentStream.addRect(margin, yPosition - 12, pageWidth - 2 * margin, 18);
                contentStream.fill();
                
                // Header text
                contentStream.setNonStrokingColor(darkGray);
                contentStream.setFont(fontBold, 8);
                String[] headers = {"ID", "Reader", "Book", "Borrow", "Due", "Return", "Rental", "Late", "Total", "Status"};
                
                for (int i = 0; i < headers.length; i++) {
                    float headerWidth2 = columnWidths[i];
                    float textWidth = fontBold.getStringWidth(headers[i]) / 1000 * 8;
                    float textX = x + (headerWidth2 - textWidth) / 2;
                    
                    contentStream.beginText();
                    contentStream.moveTextPositionByAmount(textX, yPosition - 2);
                    contentStream.drawString(headers[i]);
                    contentStream.endText();
                    
                    x += headerWidth2;
                }
                
                yPosition -= 15;
                
                // Table Rows
                int rowIndex = 0;
                for (Ticket ticket : tickets) {
                    if (yPosition < margin + 30) {
                        // New page needed
                        contentStream.stroke();
                        page = new PDPage(PDRectangle.A4);
                        document.addPage(page);
                        contentStream.close();
                        contentStream = new PDPageContentStream(document, page);
                        yPosition = pageHeight - margin;
                        
                        // Redraw header on new page
                        contentStream.setNonStrokingColor(headerBg);
                        contentStream.addRect(margin, yPosition - 12, pageWidth - 2 * margin, 18);
                        contentStream.fill();
                        
                        contentStream.setNonStrokingColor(darkGray);
                        contentStream.setFont(fontBold, 8);
                        x = margin;
                        for (int i = 0; i < headers.length; i++) {
                            float headerWidth2 = columnWidths[i];
                            float textWidth = fontBold.getStringWidth(headers[i]) / 1000 * 8;
                            float textX = x + (headerWidth2 - textWidth) / 2;
                            contentStream.beginText();
                            contentStream.moveTextPositionByAmount(textX, yPosition - 2);
                            contentStream.drawString(headers[i]);
                            contentStream.endText();
                            x += headerWidth2;
                        }
                        yPosition -= 15;
                    }
                    
                    // Alternating row colors
                    if (rowIndex % 2 == 1) {
                        contentStream.setNonStrokingColor(alternateRow);
                        contentStream.addRect(margin, yPosition - 10, pageWidth - 2 * margin, 14);
                        contentStream.fill();
                    }
                    
                    contentStream.setNonStrokingColor(darkGray);
                    contentStream.setFont(font, 7);
                    
                    String[] values = {
                        "TKT-" + String.format("%05d", ticket.getId()),
                        truncateText(ticket.getReaderName(), 10),
                        truncateText(ticket.getBookTitle(), 12),
                        formatDateShort(ticket.getBorrowDate()),
                        formatDateShort(ticket.getDueDate()),
                        formatDateShort(ticket.getReturnDate()),
                        formatCurrencyCompact(ticket.getRentalFee()),
                        formatCurrencyCompact(ticket.getLateFee()),
                        formatCurrencyCompact(ticket.getTotalPrice()),
                        ticket.getStatus() != null ? ticket.getStatus() : "OPEN"
                    };
                    
                    x = margin;
                    for (int i = 0; i < values.length; i++) {
                        float cellWidth = columnWidths[i];
                        float textWidth = font.getStringWidth(values[i]) / 1000 * 7;
                        float textX = x + (cellWidth - textWidth) / 2;
                        
                        contentStream.beginText();
                        contentStream.moveTextPositionByAmount(textX, yPosition);
                        contentStream.drawString(values[i]);
                        contentStream.endText();
                        
                        x += cellWidth;
                    }
                    
                    yPosition -= 14;
                    rowIndex++;
                }
                
                // Footer
                yPosition -= 15;
                contentStream.setNonStrokingColor(new java.awt.Color(150, 150, 150));
                contentStream.setFont(font, 7);
                String footer = "Generated: " + DATE_FORMATTER.format(java.time.LocalDateTime.now()) + " | Library Management System";
                float footerWidth = font.getStringWidth(footer) / 1000 * 7;
                contentStream.beginText();
                contentStream.moveTextPositionByAmount((pageWidth - footerWidth) / 2, yPosition);
                contentStream.drawString(footer);
                contentStream.endText();
                
            } finally {
                contentStream.close();
            }
            
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            document.save(outputStream);
            return outputStream.toByteArray();
            
        } finally {
            document.close();
        }
    }
    
    // Helper to truncate text for table
    private String truncateText(String text, int maxLength) {
        if (text == null) return "-";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 2) + "..";
    }
    
    // Compact currency format
    private String formatCurrencyCompact(Double amount) {
        if (amount == null) return "-";
        if (amount == 0) return "0";
        java.text.NumberFormat formatter = java.text.NumberFormat.getInstance(java.util.Locale.US);
        formatter.setMinimumFractionDigits(0);
        formatter.setMaximumFractionDigits(0);
        return formatter.format(amount);
    }
    
    // Helper methods for PDF drawing
    
    private void drawCenteredText(PDPageContentStream contentStream, String text, float pageWidth, float yPosition, PDType1Font font, float fontSize) throws Exception {
        contentStream.setFont(font, fontSize);
        float textWidth = font.getStringWidth(text) / 1000 * fontSize;
        float xPosition = (pageWidth - textWidth) / 2;
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(xPosition, yPosition);
        contentStream.drawString(text);
        contentStream.endText();
    }
    
    private float drawSection(PDPageContentStream contentStream, String title, float yPosition, float pageWidth, float margin) throws Exception {
        contentStream.setFont(fontBold, 10);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin, yPosition);
        contentStream.drawString(title);
        contentStream.endText();
        
        contentStream.setLineWidth(0.5f);
        contentStream.moveTo(margin, yPosition - 3);
        contentStream.lineTo(pageWidth - margin, yPosition - 3);
        contentStream.stroke();
        
        return yPosition - 18;
    }
    
    private float drawRow(PDPageContentStream contentStream, String label, String value, float yPosition, float margin, float pageWidth) throws Exception {
        return drawRow(contentStream, label, value, yPosition, margin, pageWidth, false);
    }
    
    private float drawRow(PDPageContentStream contentStream, String label, String value, float yPosition, float margin, float pageWidth, boolean bold) throws Exception {
        contentStream.setFont(bold ? fontBold : font, 10);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin, yPosition);
        contentStream.drawString(label);
        contentStream.endText();
        
        float valueX = margin + 100;
        
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(valueX, yPosition);
        
        // Simple truncation if too long
        if (value != null && value.length() > 35) {
            value = value.substring(0, 32) + "...";
        }
        contentStream.drawString(value != null ? value : "-");
        contentStream.endText();
        
        return yPosition - 18;
    }
    
    // New helper methods for improved PDF design
    private float drawTicketIdBox(PDPageContentStream contentStream, Ticket ticket, float yPosition, float pageWidth, float margin) throws Exception {
        // Draw a box for ticket ID
        contentStream.setNonStrokingColor(new java.awt.Color(240, 240, 250));
        contentStream.addRect(margin, yPosition - 30, pageWidth - 2 * margin, 40);
        contentStream.fill();
        
        contentStream.setNonStrokingColor(java.awt.Color.BLACK);
        contentStream.setFont(fontBold, 18);
        String ticketId = "TKT-" + String.format("%05d", ticket.getId());
        float idWidth = fontBold.getStringWidth(ticketId) / 1000 * 18;
        contentStream.beginText();
        contentStream.moveTextPositionByAmount((pageWidth - idWidth) / 2, yPosition);
        contentStream.drawString(ticketId);
        contentStream.endText();
        
        return yPosition - 45;
    }
    
    private float drawInfoRow(PDPageContentStream contentStream, String label, String value, float yPosition, float margin, float pageWidth) throws Exception {
        contentStream.setFont(font, 9);
        contentStream.setNonStrokingColor(java.awt.Color.GRAY);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin, yPosition);
        contentStream.drawString(label);
        contentStream.endText();
        
        contentStream.setNonStrokingColor(java.awt.Color.BLACK);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + 80, yPosition);
        contentStream.drawString(value != null ? value : "-");
        contentStream.endText();
        
        return yPosition - 15;
    }
    
    private float drawColoredSection(PDPageContentStream contentStream, String title, float yPosition, float margin, float width) throws Exception {
        // Draw section header with background
        contentStream.setNonStrokingColor(new java.awt.Color(67, 97, 238));
        contentStream.addRect(margin, yPosition - 5, width, 18);
        contentStream.fill();
        
        contentStream.setNonStrokingColor(java.awt.Color.WHITE);
        contentStream.setFont(fontBold, 10);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + 5, yPosition);
        contentStream.drawString(title);
        contentStream.endText();
        
        contentStream.setNonStrokingColor(java.awt.Color.BLACK);
        return yPosition - 30;
    }
    
    // Overloaded version with custom color
    private float drawColoredSection(PDPageContentStream contentStream, String title, float yPosition, float margin, float width, java.awt.Color color) throws Exception {
        contentStream.setNonStrokingColor(color);
        contentStream.addRect(margin, yPosition - 5, width, 18);
        contentStream.fill();
        
        contentStream.setNonStrokingColor(java.awt.Color.WHITE);
        contentStream.setFont(fontBold, 10);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + 5, yPosition);
        contentStream.drawString(title);
        contentStream.endText();
        
        contentStream.setNonStrokingColor(java.awt.Color.BLACK);
        return yPosition - 30;
    }
    
    // Compact row for single ticket - label on left, value on right with fixed width
    private float drawCompactRow(PDPageContentStream contentStream, String label, String value, float yPosition, float margin, float labelWidth) throws Exception {
        contentStream.setFont(font, 9);
        
        // Label
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + 5, yPosition);
        contentStream.drawString(label);
        contentStream.endText();
        
        // Value
        String displayValue = value != null ? value : "-";
        if (displayValue.length() > 25) {
            displayValue = displayValue.substring(0, 22) + "...";
        }
        
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + labelWidth, yPosition);
        contentStream.drawString(displayValue);
        contentStream.endText();
        
        return yPosition - 16;
    }
    
    // Date row for side-by-side date display
    private float drawDateRow(PDPageContentStream contentStream, String label, String value, float yPosition, float x) throws Exception {
        contentStream.setFont(font, 8);
        contentStream.setNonStrokingColor(new java.awt.Color(100, 100, 100));
        
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(x, yPosition);
        contentStream.drawString(label + ":");
        contentStream.endText();
        
        contentStream.setFont(fontBold, 9);
        contentStream.setNonStrokingColor(new java.awt.Color(40, 40, 40));
        
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(x, yPosition - 12);
        contentStream.drawString(value != null ? value : "-");
        contentStream.endText();
        
        return yPosition;
    }
    
    // Short date format for compact display
    private String formatDateShort(java.time.LocalDateTime dateTime) {
        if (dateTime == null) return "-";
        return dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yy"));
    }
    
    private float drawSimpleRow(PDPageContentStream contentStream, String label, String value, float yPosition, float margin) throws Exception {
        contentStream.setFont(font, 10);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + 10, yPosition);
        contentStream.drawString(label + " ");
        contentStream.endText();
        
        float labelWidth = font.getStringWidth(label + " ") / 1000 * 10;
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + 10 + labelWidth, yPosition);
        
        String displayValue = value != null ? value : "-";
        if (displayValue.length() > 45) {
            displayValue = displayValue.substring(0, 42) + "...";
        }
        contentStream.drawString(displayValue);
        contentStream.endText();
        
        return yPosition - 18;
    }
    
    private float drawFeeRow(PDPageContentStream contentStream, String label, String value, float yPosition, float col1, float col2) throws Exception {
        contentStream.setFont(font, 10);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(col1, yPosition);
        contentStream.drawString(label);
        contentStream.endText();
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(col2, yPosition);
        contentStream.drawString(value != null ? value : "0.00");
        contentStream.endText();
        return yPosition - 15;
    }
    
    private float drawStatusBox(PDPageContentStream contentStream, String status, float yPosition, float margin, float width) throws Exception {
        // Determine color based on status
        java.awt.Color statusColor;
        if ("RETURNED".equals(status) || "RESOLVED".equals(status) || "CLOSED".equals(status)) {
            statusColor = new java.awt.Color(25, 135, 84); // Green
        } else if ("OVERDUE".equals(status) || "CANCELLED".equals(status)) {
            statusColor = new java.awt.Color(220, 53, 69); // Red
        } else if ("PENDING".equals(status)) {
            statusColor = new java.awt.Color(255, 193, 7); // Yellow
        } else {
            statusColor = new java.awt.Color(13, 110, 253); // Blue
        }
        
        contentStream.setNonStrokingColor(statusColor);
        contentStream.addRect(margin, yPosition - 8, 80, 24);
        contentStream.fill();
        
        contentStream.setNonStrokingColor(java.awt.Color.WHITE);
        contentStream.setFont(fontBold, 10);
        float statusWidth = fontBold.getStringWidth(status) / 1000 * 10;
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + (80 - statusWidth) / 2 - 5, yPosition);
        contentStream.drawString(status);
        contentStream.endText();
        
        contentStream.setNonStrokingColor(java.awt.Color.BLACK);
        return yPosition - 35;
    }
    
    private float drawSignatureSection(PDPageContentStream contentStream, float yPosition, float margin, float width) throws Exception {
        contentStream.setFont(font, 9);
        contentStream.setNonStrokingColor(java.awt.Color.GRAY);
        
        // Staff signature
        String staffLabel = "Staff Signature";
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin + 20, yPosition);
        contentStream.drawString(staffLabel);
        contentStream.endText();
        
        // Reader signature
        String readerLabel = "Reader Signature";
        float readerX = margin + width / 2 + 20;
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(readerX, yPosition);
        contentStream.drawString(readerLabel);
        contentStream.endText();
        
        yPosition -= 25;
        
        // Draw lines
        contentStream.setNonStrokingColor(java.awt.Color.BLACK);
        contentStream.setLineWidth(0.5f);
        contentStream.moveTo(margin + 20, yPosition);
        contentStream.lineTo(margin + 100, yPosition);
        contentStream.moveTo(readerX, yPosition);
        contentStream.lineTo(readerX + 80, yPosition);
        contentStream.stroke();
        
        return yPosition - 20;
    }
    
    private void drawRowSimple(PDPageContentStream contentStream, String text, float x, float y, PDType1Font font) throws Exception {
        contentStream.setFont(font, 9);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(x, y);
        contentStream.drawString(text);
        contentStream.endText();
    }
    
    private void drawSignatureLine(PDPageContentStream contentStream, float x, float y) throws Exception {
        contentStream.setLineWidth(0.5f);
        contentStream.moveTo(x, y);
        contentStream.lineTo(x + 80, y);
        contentStream.stroke();
    }
    
    private void drawTableHeader(PDPageContentStream contentStream, float x, float y, float[] widths, String[] headers) throws Exception {
        contentStream.setFont(fontBold, 7);
        
        for (int i = 0; i < headers.length; i++) {
            float headerWidth = widths[i];
            float textWidth = fontBold.getStringWidth(headers[i]) / 1000 * 7;
            float textX = x + (headerWidth - textWidth) / 2;
            
            contentStream.beginText();
            contentStream.moveTextPositionByAmount(textX, y);
            contentStream.drawString(headers[i]);
            contentStream.endText();
            
            // Draw cell border
            contentStream.setLineWidth(0.3f);
            contentStream.addRect(x, y - 12, headerWidth, 12);
            contentStream.stroke();
            
            x += headerWidth;
        }
    }
    
    private void drawTableRow(PDPageContentStream contentStream, float x, float y, float[] widths, String[] values) throws Exception {
        contentStream.setFont(font, 7);
        
        for (int i = 0; i < values.length; i++) {
            float cellWidth = widths[i];
            float textX = x + 3; // Left margin
            
            // Truncate if too long
            String displayValue = values[i];
            if (displayValue != null && displayValue.length() > 12) {
                displayValue = displayValue.substring(0, 10) + "..";
            }
            
            contentStream.beginText();
            contentStream.moveTextPositionByAmount(textX, y);
            contentStream.drawString(displayValue != null ? displayValue : "-");
            contentStream.endText();
            
            // Draw cell border
            contentStream.setLineWidth(0.3f);
            contentStream.addRect(x, y - 12, cellWidth, 12);
            contentStream.stroke();
            
            x += cellWidth;
        }
    }
    
    private String formatDate(java.time.LocalDateTime dateTime) {
        if (dateTime == null) return "-";
        return DATE_ONLY_FORMATTER.format(dateTime);
    }
    
    private String formatCurrency(Double amount) {
        if (amount == null) return "0.00";
        java.text.NumberFormat formatter = java.text.NumberFormat.getInstance(java.util.Locale.US);
        formatter.setMinimumFractionDigits(2);
        formatter.setMaximumFractionDigits(2);
        return "$" + formatter.format(amount);
    }
    
    private float drawRepliesSection(PDPageContentStream contentStream, List<TicketReply> replies, 
                                       float yPosition, float pageWidth, float margin) throws Exception {
        // Draw section title
        contentStream.setFont(fontBold, 10);
        contentStream.beginText();
        contentStream.moveTextPositionByAmount(margin, yPosition);
        contentStream.drawString("REPLIES & NOTES");
        contentStream.endText();
        
        contentStream.setLineWidth(0.5f);
        contentStream.moveTo(margin, yPosition - 3);
        contentStream.lineTo(pageWidth - margin, yPosition - 3);
        contentStream.stroke();
        
        yPosition -= 18;
        
        int replyCount = 0;
        for (TicketReply reply : replies) {
            if (replyCount >= 3) {
                contentStream.setFont(font, 8);
                contentStream.beginText();
                contentStream.moveTextPositionByAmount(margin, yPosition);
                contentStream.drawString("... and " + (replies.size() - 3) + " more replies (see full history in system)");
                contentStream.endText();
                break;
            }
            
            // Reply header
            contentStream.setFont(fontBold, 8);
            contentStream.beginText();
            contentStream.moveTextPositionByAmount(margin, yPosition);
            String replyHeader = reply.getAuthorName() + " (" + reply.getAuthorRole() + ") - ";
            if (reply.getCreatedAt() != null) {
                replyHeader += DATE_FORMATTER.format(reply.getCreatedAt());
            }
            contentStream.drawString(replyHeader);
            contentStream.endText();
            
            yPosition -= 12;
            
            // Reply content (wrap text)
            contentStream.setFont(font, 8);
            String content = reply.getContent() != null ? reply.getContent() : "";
            int maxChars = 50;
            while (content.length() > maxChars) {
                String line = content.substring(0, maxChars);
                contentStream.beginText();
                contentStream.moveTextPositionByAmount(margin, yPosition);
                contentStream.drawString(line);
                contentStream.endText();
                content = content.substring(maxChars);
                yPosition -= 10;
            }
            contentStream.beginText();
            contentStream.moveTextPositionByAmount(margin, yPosition);
            contentStream.drawString(content);
            contentStream.endText();
            
            yPosition -= 15;
            replyCount++;
        }
        
        return yPosition;
    }
}
