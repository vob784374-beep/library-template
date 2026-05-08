package com.example.library.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.library.entity.Ticket;
import com.example.library.entity.TicketReply;
import com.example.library.service.FineReceiptService;

/**
 * Bot service that simulates reader email responses to tickets
 * Useful for testing and demonstrating the reply feature
 * 
 * Scenario:
 * 1. Staff sends reply → Email sent to reader
 * 2. Bot simulates reader receiving email
 * 3. Bot simulates reader replying to email
 * 4. Reply is added to ticket conversation
 */
@Service
public class TicketBotService {

    @Autowired
    private FineReceiptService fineReceiptService;

    @Autowired
    private TicketReplyService ticketReplyService;

    @Autowired
    private EmailService emailService;

    private Random random = new Random();

    // Email conversation templates - simulates reader replying to staff
    private static final String[][] EMAIL_CONVERSATIONS = {
        // Staff asks about payment, reader replies
        {
            "Dear reader,\n\nWe note your situation. Please settle the fine within 7 days.",
            "Thank you for the notification. I will come to pay this week. What are your operating hours?"
        },
        // Staff explains fine, reader responds
        {
            "Late fees are calculated based on the number of overdue days. You are 5 days late so the fee is $25.00.",
            "I understand. I had an emergency that day so I couldn't return the book on time. Can the fee be reduced?"
        },
        // Staff requests book return, reader replies
        {
            "The book is 2 weeks overdue. Please return the book or contact for renewal.",
            "I'm holding the book and will return it this weekend. Can I get an extension?"
        },
        // Staff notifies about lost book, reader responds
        {
            "The book has been reported lost. Please compensate according to library policy.",
            "I'm very sorry about this. I will compensate for the book. Please let me know the price and procedure."
        },
        // Staff confirms receipt, reader thanks
        {
            "We have received your payment. Thank you for your cooperation.",
            "Thank you for the quick response. I really appreciate your support!"
        },
        // Staff explains policy, reader understands
        {
            "According to regulations, late fees cannot be waived. However, you can renew your membership.",
            "I understand the policy now. Thank you for explaining. I will pay the fine on time."
        }
    };

    // Reader-initiated inquiries
    private static final String[] READER_INQUIRIES = {
        "Hello,\n\nI would like to check my account status. Are there any outstanding fees?",
        "Dear Library,\n\nI didn't receive the book return reminder email. Can you verify my email address?",
        "Hello,\n\nI would like to know how to renew books online. I don't know how to do it.",
        "Dear Library,\n\nI returned the book but the system still shows it as not returned. Please check.",
        "Hello,\n\nI would like to register for library events. Can you provide more details?"
    };

    // Quick responses for simulated email reply
    private static final String[] QUICK_REPLIES = {
        "Thank you for the notification. I will review and respond as soon as possible.",
        "I received the email. Thank you, Library!",
        "Acknowledged. I will get back to you shortly.",
        "Thank you for your support. I really appreciate it!",
        "Received. I will visit the library to resolve this week."
    };

    /**
     * Simulate an email conversation: staff sends reply → reader receives → reader replies
     * This creates a realistic email thread simulation
     */
    @Transactional
    public Map<String, Object> simulateEmailConversation(Long ticketId) {
        Map<String, Object> result = new HashMap<>();
        Ticket ticket = fineReceiptService.findById(ticketId);
        
        if (ticket == null) {
            result.put("success", false);
            result.put("message", "Ticket not found");
            return result;
        }

        // Step 1: Simulate staff's last reply (get existing or create new)
        List<TicketReply> existingReplies = ticketReplyService.getRepliesByTicketId(ticketId);
        String staffMessage = "";
        
        if (!existingReplies.isEmpty()) {
            // Get the last staff reply as context
            for (int i = existingReplies.size() - 1; i >= 0; i--) {
                if ("STAFF".equals(existingReplies.get(i).getAuthorRole())) {
                    staffMessage = existingReplies.get(i).getContent();
                    break;
                }
            }
        }

        // Step 2: Bot simulates reader reading email and replying
        String readerReply = generateEmailResponse(staffMessage, ticket);
        
        // Step 3: Add the reply to the ticket
        String readerName = ticket.getReaderName() != null ? ticket.getReaderName() : "Reader";
        TicketReply reply = ticketReplyService.addReply(ticket, readerReply, readerName, "READER");

        result.put("success", true);
        result.put("ticketId", ticketId);
        result.put("readerName", readerName);
        result.put("readerEmail", ticket.getReaderEmail());
        result.put("staffMessage", staffMessage);
        result.put("readerReply", readerReply);
        result.put("reply", reply);

        return result;
    }

    /**
     * Generate a realistic email response based on context
     */
    private String generateEmailResponse(String context, Ticket ticket) {
        // If there's context from staff's message, find matching conversation
        if (context != null && !context.isEmpty()) {
            for (String[] conversation : EMAIL_CONVERSATIONS) {
                if (context.toLowerCase().contains(conversation[0].toLowerCase().substring(0, 20))) {
                    return conversation[1]; // Return reader's response
                }
            }
        }

        // Otherwise, generate appropriate response based on ticket status
        String status = ticket.getStatus();
        if ("PENDING".equals(status)) {
            return READER_INQUIRIES[random.nextInt(READER_INQUIRIES.length)];
        } else if ("OPEN".equals(status)) {
            String[] responses = {
                "Thank you for the reminder. I will visit the library to resolve this soon.",
                "I received the notification. Please provide more details about this fee.",
                "Hello, I would like to know if I can pay the fine online."
            };
            return responses[random.nextInt(responses.length)];
        } else {
            return QUICK_REPLIES[random.nextInt(QUICK_REPLIES.length)];
        }
    }

    /**
     * Simulate reader sending an inquiry (without staff prompting)
     */
    @Transactional
    public TicketReply simulateReaderInquiry(Long ticketId) {
        Ticket ticket = fineReceiptService.findById(ticketId);
        if (ticket == null) {
            return null;
        }

        String readerName = ticket.getReaderName() != null ? ticket.getReaderName() : "Reader";
        String inquiry = READER_INQUIRIES[random.nextInt(READER_INQUIRIES.length)];
        
        return ticketReplyService.addReply(ticket, inquiry, readerName, "READER");
    }

    /**
     * Simulate a quick acknowledgment response
     */
    @Transactional
    public TicketReply simulateQuickReply(Long ticketId) {
        Ticket ticket = fineReceiptService.findById(ticketId);
        if (ticket == null) {
            return null;
        }

        String readerName = ticket.getReaderName() != null ? ticket.getReaderName() : "Reader";
        String quickReply = QUICK_REPLIES[random.nextInt(QUICK_REPLIES.length)];
        
        return ticketReplyService.addReply(ticket, quickReply, readerName, "READER");
    }

    /**
     * Simulate multiple email conversations across tickets
     */
    @Transactional
    public int simulateBatchConversations(int count) {
        List<Ticket> tickets = fineReceiptService.findAll();
        if (tickets.isEmpty()) {
            return 0;
        }

        int conversationsCreated = 0;
        for (int i = 0; i < count; i++) {
            Ticket ticket = tickets.get(random.nextInt(tickets.size()));
            Map<String, Object> result = simulateEmailConversation(ticket.getId());
            if ((boolean) result.get("success")) {
                conversationsCreated++;
            }
        }

        return conversationsCreated;
    }

    /**
     * Simulate a reader responding to a ticket
     */
    @Transactional
    public TicketReply simulateReaderResponse(Long ticketId) {
        Ticket ticket = fineReceiptService.findById(ticketId);
        if (ticket == null) {
            return null;
        }

        String readerName = ticket.getReaderName() != null ? ticket.getReaderName() : "Reader";
        String response = QUICK_REPLIES[random.nextInt(QUICK_REPLIES.length)];
        
        return ticketReplyService.addReply(ticket, response, readerName, "READER");
    }

    /**
     * Simulate multiple reader responses to random tickets
     */
    @Transactional
    public int simulateMultipleResponses(int count) {
        List<Ticket> tickets = fineReceiptService.findAll();
        if (tickets.isEmpty()) {
            return 0;
        }

        int responsesCreated = 0;
        for (int i = 0; i < count; i++) {
            Ticket ticket = tickets.get(random.nextInt(tickets.size()));
            TicketReply reply = simulateReaderResponse(ticket.getId());
            if (reply != null) {
                responsesCreated++;
            }
        }

        return responsesCreated;
    }

    /**
     * Simulate a reader asking about their ticket
     */
    @Transactional
    public TicketReply simulateInquiry(Long ticketId) {
        Ticket ticket = fineReceiptService.findById(ticketId);
        if (ticket == null) {
            return null;
        }

        String readerName = ticket.getReaderName() != null ? ticket.getReaderName() : "Reader";
        String[] inquiryTemplates = {
            "Hello, I would like to check the status of my ticket #" + ticket.getId(),
            "Hi, can you please explain the charges on this ticket?",
            "I have a question about my borrow record. Can you provide more details?",
            "When is the due date for my borrowed book?",
            "I need to check my account balance and outstanding charges."
        };

        String responseContent = inquiryTemplates[random.nextInt(inquiryTemplates.length)];
        return ticketReplyService.addReply(ticket, responseContent, readerName, "READER");
    }

    /**
     * Get bot statistics
     */
    public Map<String, Object> getBotStats() {
        Map<String, Object> stats = new HashMap<>();
        List<Ticket> tickets = fineReceiptService.findAll();
        
        stats.put("totalTickets", tickets.size());
        
        long ticketsWithReaderReplies = tickets.stream()
            .filter(t -> {
                List<TicketReply> replies = ticketReplyService.getRepliesByTicketId(t.getId());
                return replies.stream().anyMatch(r -> "READER".equals(r.getAuthorRole()));
            })
            .count();
        
        stats.put("ticketsWithReaderReplies", ticketsWithReaderReplies);
        stats.put("responseRate", tickets.isEmpty() ? 0 : 
            Math.round(ticketsWithReaderReplies * 100.0 / tickets.size()));

        return stats;
    }
}
