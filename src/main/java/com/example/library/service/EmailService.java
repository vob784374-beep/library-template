package com.example.library.service;

import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.example.library.entity.Ticket;
import com.example.library.entity.TicketReply;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;

/**
 * Service for sending emails
 */
@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private TemplateEngine templateEngine;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String FROM_EMAIL = "library@example.com";

    /**
     * Send HTML email with custom content
     */
    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(FROM_EMAIL);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            
            mailSender.send(message);
            System.out.println("HTML email sent successfully to: " + to);
        } catch (Exception e) {
            System.err.println("Failed to send HTML email: " + e.getMessage());
        }
    }

    /**
     * Send email notification to reader when a public reply is added
     */
    public void sendReplyNotification(Ticket ticket, TicketReply reply) {
        if (ticket.getReaderEmail() == null || ticket.getReaderEmail().isEmpty()) {
            return; // No email address, skip
        }

        try {
            // Create HTML email using Thymeleaf template
            Context context = new Context();
            context.setVariable("ticket", ticket);
            context.setVariable("reply", reply);
            context.setVariable("dateFormatter", DATE_FORMATTER);
            context.setVariable("baseUrl", "http://localhost:8081");
            
            String htmlContent = templateEngine.process("emails/ticket-reply", context);
            
            // Send HTML email
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(FROM_EMAIL);
            helper.setTo(ticket.getReaderEmail());
            helper.setSubject("Library Response - Ticket #" + ticket.getId());
            helper.setText(htmlContent, true);
            
            mailSender.send(message);
        } catch (Exception e) {
            // Log error but don't fail the reply submission
            System.err.println("Failed to send email notification: " + e.getMessage());
        }
    }

    /**
     * Send simple plain text email (fallback)
     */
    public void sendSimpleReplyNotification(Ticket ticket, TicketReply reply) {
        if (ticket.getReaderEmail() == null || ticket.getReaderEmail().isEmpty()) {
            return; // No email address, skip
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(FROM_EMAIL);
            message.setTo(ticket.getReaderEmail());
            message.setSubject("Library Response - Ticket #" + ticket.getId());
            
            String content = buildReplyEmailContent(ticket, reply);
            message.setText(content);
            
            mailSender.send(message);
        } catch (Exception e) {
            // Log error but don't fail the reply submission
            System.err.println("Failed to send email notification: " + e.getMessage());
        }
    }

    private String buildReplyEmailContent(Ticket ticket, TicketReply reply) {
        StringBuilder sb = new StringBuilder();
        
        // Email header
        sb.append("=================================================\n");
        sb.append("           LIBRARY TICKET RESPONSE\n");
        sb.append("=================================================\n\n");
        
        // Greeting
        String readerName = ticket.getReaderName() != null ? ticket.getReaderName() : "Reader";
        sb.append("Dear ").append(readerName).append(",\n\n");
        
        sb.append("We have received a new response to your ticket.\n\n");
        
        // Ticket information section
        sb.append("-------------------------------------------------\n");
        sb.append("           TICKET INFORMATION\n");
        sb.append("-------------------------------------------------\n");
        sb.append("Ticket ID      : #").append(ticket.getId()).append("\n");
        sb.append("Book Title     : ").append(ticket.getBookTitle() != null ? ticket.getBookTitle() : "N/A").append("\n");
        sb.append("Total Amount   : $").append(ticket.getTotalPrice() != null ? ticket.getTotalPrice() : "0.00").append("\n");
        sb.append("Status         : ").append(ticket.getStatus() != null ? ticket.getStatus() : "OPEN").append("\n");
        sb.append("Created Date   : ").append(ticket.getCreatedAt() != null ? DATE_FORMATTER.format(ticket.getCreatedAt()) : "N/A").append("\n");
        
        // Response section
        sb.append("\n-------------------------------------------------\n");
        sb.append("           RESPONSE CONTENT\n");
        sb.append("-------------------------------------------------\n");
        sb.append("From     : ").append(reply.getAuthorName()).append("\n");
        sb.append("Role     : ").append(reply.getAuthorRole()).append("\n");
        sb.append("Date     : ").append(reply.getCreatedAt() != null ? DATE_FORMATTER.format(reply.getCreatedAt()) : "N/A").append("\n");
        sb.append("\n-------------------------------------------------\n");
        sb.append(reply.getContent()).append("\n");
        sb.append("-------------------------------------------------\n\n");
        
        // Contact information
        sb.append("=================================================\n");
        sb.append("           CONTACT INFORMATION\n");
        sb.append("=================================================\n");
        sb.append("If you have any questions, please contact us:\n\n");
        sb.append("   Email   : library@example.com\n");
        sb.append("   Phone   : (028) 1234 5678\n");
        sb.append("   Website : http://localhost\n");
        
        // Footer
        sb.append("Best:8080\n regards,\n");
        sb.append("Library System\n");
        sb.append("=================================================\n\n");
        sb.append("This is an automated message. Please do not reply directly to this email.\n");
        
        return sb.toString();
    }
}
