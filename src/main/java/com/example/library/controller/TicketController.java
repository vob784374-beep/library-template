package com.example.library.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import com.example.library.entity.Ticket;
import com.example.library.entity.TicketReply;
import com.example.library.entity.User;
import com.example.library.service.FineReceiptService;
import com.example.library.service.TicketBotService;
import com.example.library.service.TicketExportService;
import com.example.library.service.TicketReplyService;
import com.example.library.service.TicketService;
import com.example.library.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;

@Controller
@RequestMapping("/admin/tickets")
public class TicketController {

    private static final Logger logger = LoggerFactory.getLogger(TicketController.class);

    @Autowired
    private FineReceiptService fineReceiptService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private TicketExportService ticketExportService;

    @Autowired
    private TicketReplyService ticketReplyService;

    @Autowired
    private TicketBotService ticketBotService;

    @Autowired
    private UserService userService;

    @GetMapping
    @Transactional
    public String listTickets(Model model,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String priority,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String order) {
        logger.info("Loading tickets list with search='{}', status='{}', priority='{}', sort='{}', order='{}'", 
            search, status, priority, sort, order);
        
        List<Ticket> allTickets = fineReceiptService.findAll();
        
        // Apply search filter
        if (!search.isEmpty()) {
            allTickets = allTickets.stream()
                .filter(t -> t.getSubject() != null && t.getSubject().toLowerCase().contains(search.toLowerCase()))
                .collect(Collectors.toList());
        }
        
        // Apply status filter
        if (!status.isEmpty()) {
            allTickets = allTickets.stream()
                .filter(t -> status.equals(t.getStatus()))
                .collect(Collectors.toList());
        }
        
        // Apply priority filter (derived from totalPrice)
        if (!priority.isEmpty()) {
            allTickets = allTickets.stream()
                .filter(t -> {
                    Double price = t.getTotalPrice();
                    if (price == null) return false;
                    switch (priority.toUpperCase()) {
                        case "HIGH":
                            return price > 50;
                        case "MEDIUM":
                            return price > 20 && price <= 50;
                        case "LOW":
                            return price <= 20;
                        default:
                            return true;
                    }
                })
                .collect(Collectors.toList());
        }
        
        // Apply sorting
        switch (sort.toLowerCase()) {
            case "title":
            case "subject":
                allTickets.sort((a, b) -> {
                    String aVal = a.getSubject() != null ? a.getSubject() : "";
                    String bVal = b.getSubject() != null ? b.getSubject() : "";
                    return "asc".equals(order) ? aVal.compareTo(bVal) : bVal.compareTo(aVal);
                });
                break;
            case "date":
            case "createdat":
                allTickets.sort((a, b) -> {
                    LocalDateTime aVal = a.getCreatedAt();
                    LocalDateTime bVal = b.getCreatedAt();
                    if (aVal == null) return 1;
                    if (bVal == null) return -1;
                    return "asc".equals(order) ? aVal.compareTo(bVal) : bVal.compareTo(aVal);
                });
                break;
            case "amount":
            case "price":
                allTickets.sort((a, b) -> {
                    Double aVal = a.getTotalPrice() != null ? a.getTotalPrice() : 0.0;
                    Double bVal = b.getTotalPrice() != null ? b.getTotalPrice() : 0.0;
                    return "asc".equals(order) ? aVal.compareTo(bVal) : bVal.compareTo(aVal);
                });
                break;
            default:
                allTickets.sort((a, b) -> {
                    LocalDateTime aVal = a.getCreatedAt();
                    LocalDateTime bVal = b.getCreatedAt();
                    if (aVal == null) return 1;
                    if (bVal == null) return -1;
                    return "desc".equals(order) ? bVal.compareTo(aVal) : aVal.compareTo(bVal);
                });
        }
        
        logger.info("Found {} tickets after filtering", allTickets.size());
        model.addAttribute("tickets", allTickets);
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("priority", priority);
        model.addAttribute("sort", sort);
        model.addAttribute("order", order);
        model.addAttribute("totalCount", allTickets.size());
        return "tickets/list";
    }

    @GetMapping("/{id}")
    @Transactional
    public String viewTicket(@PathVariable Long id, Model model) {
        Ticket ticket = fineReceiptService.findById(id);
        model.addAttribute("ticket", ticket);
        
        // Load replies
        List<TicketReply> replies = ticketReplyService.getRepliesByTicketId(id);
        model.addAttribute("replies", replies);
        
        return "tickets/detail";
    }

    /**
     * Add a reply to a ticket
     */
    @PostMapping("/{id}/reply")
    @Transactional
    public String addReply(@PathVariable Long id, 
                           @RequestParam String content,
                           @RequestParam(defaultValue = "false") Boolean isInternalNote,
                           @RequestParam(defaultValue = "STAFF") String authorRole,
                           Authentication authentication,
                           Model model) {
        Ticket ticket = fineReceiptService.findById(id);
        if (ticket != null && content != null && !content.trim().isEmpty()) {
            // Get current user name from security context
            String authorName = authentication.getName();
            
            if (isInternalNote) {
                ticketReplyService.addInternalNote(ticket, content.trim(), authorName);
            } else {
                ticketReplyService.addReply(ticket, content.trim(), authorName, authorRole);
            }
        }
        return "redirect:/admin/tickets/" + id;
    }

    /**
     * Delete a reply
     */
    @PostMapping("/reply/{replyId}/delete")
    @Transactional
    public String deleteReply(@PathVariable Long replyId, 
                              @RequestParam Long ticketId) {
        ticketReplyService.deleteReply(replyId);
        return "redirect:/admin/tickets/" + ticketId;
    }

    @PostMapping("/generate")
    public String generateTicket(@RequestParam Long borrowRecordId) {
        fineReceiptService.generateFineReceipt(borrowRecordId);
        return "redirect:/admin/tickets";
    }

    private String getExportedBy(Authentication authentication) {
        if (authentication != null) {
            String username = authentication.getName();
            User user = userService.findByUsername(username);
            if (user != null) {
                return user.getFullName();
            }
            return username;
        }
        return null;
    }
    
    /**
     * Export single ticket to PDF (legacy - auto download)
     */
    @GetMapping("/export/{id}")
    @Transactional
    public void exportTicketToPdf(@PathVariable Long id, HttpServletResponse response, Authentication authentication) {
        try {
            Ticket ticket = ticketService.findById(id);
            String exportedBy = getExportedBy(authentication);
            if (ticket != null) {
                byte[] pdfContent = ticketExportService.exportTicketToPdf(ticket, null, exportedBy);
                
                response.setContentType("application/pdf");
                response.setHeader("Content-Disposition", "inline; filename=ticket-" + id + ".pdf");
                response.getOutputStream().write(pdfContent);
                response.getOutputStream().flush();
            }
        } catch (Exception e) {
            logger.error("Error exporting ticket to PDF", e);
        }
    }

    /**
     * Show PDF preview page with download/cancel buttons
     */
    @GetMapping("/export/{id}/preview")
    @Transactional
    public String previewTicketPdf(@PathVariable Long id, Model model, Authentication authentication) {
        Ticket ticket = ticketService.findById(id);
        if (ticket != null) {
            model.addAttribute("ticket", ticket);
            model.addAttribute("displayId", "TKT-" + String.format("%05d", id));
            model.addAttribute("exportedBy", getExportedBy(authentication));
            return "tickets/pdf-preview";
        }
        return "redirect:/admin/tickets/" + id;
    }

    /**
     * Display PDF inline in browser
     */
    @GetMapping("/export/{id}/inline")
    @Transactional
    public void exportTicketInline(@PathVariable Long id, HttpServletResponse response, Authentication authentication) {
        try {
            Ticket ticket = ticketService.findById(id);
            String exportedBy = getExportedBy(authentication);
            if (ticket != null) {
                List<TicketReply> replies = ticketReplyService.getPublicRepliesByTicketId(id);
                byte[] pdfContent = ticketExportService.exportTicketToPdf(ticket, replies, exportedBy);
                
                response.setContentType("application/pdf");
                response.setHeader("Content-Disposition", "inline; filename=ticket-" + id + ".pdf");
                response.setContentLength(pdfContent.length);
                response.getOutputStream().write(pdfContent);
                response.getOutputStream().flush();
            }
        } catch (Exception e) {
            logger.error("Error displaying ticket PDF inline", e);
        }
    }

    /**
     * Force download PDF
     */
    @GetMapping("/export/{id}/download")
    @Transactional
    public void downloadTicketPdf(@PathVariable Long id, HttpServletResponse response, Authentication authentication) {
        try {
            Ticket ticket = ticketService.findById(id);
            String exportedBy = getExportedBy(authentication);
            if (ticket != null) {
                List<TicketReply> replies = ticketReplyService.getPublicRepliesByTicketId(id);
                byte[] pdfContent = ticketExportService.exportTicketToPdf(ticket, replies, exportedBy);
                
                response.setContentType("application/pdf");
                response.setHeader("Content-Disposition", "attachment; filename=ticket-" + id + ".pdf");
                response.setContentLength(pdfContent.length);
                response.getOutputStream().write(pdfContent);
                response.getOutputStream().flush();
            }
        } catch (Exception e) {
            logger.error("Error downloading ticket PDF", e);
        }
    }

    /**
     * Export all tickets to PDF
     */
    @GetMapping("/export/all")
    @Transactional
    public void exportAllTicketsToPdf(HttpServletResponse response, Authentication authentication) {
        try {
            List<Ticket> tickets = ticketService.findAll();
            String exportedBy = getExportedBy(authentication);
            if (!tickets.isEmpty()) {
                byte[] pdfContent = ticketExportService.exportTicketsToPdf(tickets, exportedBy);
                
                response.setContentType("application/pdf");
                response.setHeader("Content-Disposition", "attachment; filename=tickets-all-" + 
                    LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".pdf");
                response.getOutputStream().write(pdfContent);
                response.getOutputStream().flush();
            }
        } catch (Exception e) {
            logger.error("Error exporting all tickets to PDF", e);
        }
    }

    /**
     * Export selected tickets to PDF
     */
    @PostMapping("/export/selected")
    @Transactional
    public void exportSelectedTicketsToPdf(@RequestParam List<Long> ticketIds, HttpServletResponse response, Authentication authentication) {
        try {
            List<Ticket> tickets = ticketService.findAll().stream()
                .filter(t -> ticketIds.contains(t.getId()))
                .collect(Collectors.toList());
            String exportedBy = getExportedBy(authentication);
            
            if (!tickets.isEmpty()) {
                byte[] pdfContent = ticketExportService.exportTicketsToPdf(tickets, exportedBy);
                
                response.setContentType("application/pdf");
                response.setHeader("Content-Disposition", "attachment; filename=tickets-selected-" + 
                    LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".pdf");
                response.getOutputStream().write(pdfContent);
                response.getOutputStream().flush();
            }
        } catch (Exception e) {
            logger.error("Error exporting selected tickets to PDF", e);
        }
    }

    // ==================== BOT FEATURES ====================

    /**
     * Simulate a reader responding to a specific ticket
     */
    @PostMapping("/bot/respond/{ticketId}")
    @Transactional
    public String botRespond(@PathVariable Long ticketId) {
        TicketReply reply = ticketBotService.simulateReaderResponse(ticketId);
        if (reply != null) {
            logger.info("Bot responded to ticket #{} with: {}", ticketId, reply.getContent());
        }
        return "redirect:/admin/tickets/" + ticketId;
    }

    /**
     * Simulate multiple reader responses to random tickets
     */
    @PostMapping("/bot/simulate")
    @Transactional
    public String botSimulate(@RequestParam(defaultValue = "3") int count, Model model) {
        int created = ticketBotService.simulateMultipleResponses(count);
        model.addAttribute("message", "Bot created " + created + " simulated responses");
        return "redirect:/admin/tickets";
    }

    /**
     * Simulate a reader inquiry about a ticket
     */
    @PostMapping("/bot/inquire/{ticketId}")
    @Transactional
    public String botInquire(@PathVariable Long ticketId) {
        TicketReply reply = ticketBotService.simulateInquiry(ticketId);
        if (reply != null) {
            logger.info("Bot inquired about ticket #{}", ticketId);
        }
        return "redirect:/admin/tickets/" + ticketId;
    }

    /**
     * Get bot statistics
     */
    @GetMapping("/bot/stats")
    @ResponseBody
    public Map<String, Object> botStats() {
        return ticketBotService.getBotStats();
    }

    /**
     * Simulate email conversation: staff sends reply → reader receives → reader replies
     * This creates a realistic email thread simulation
     */
    @PostMapping("/bot/email-conversation/{ticketId}")
    @Transactional
    public String botEmailConversation(@PathVariable Long ticketId) {
        ticketBotService.simulateEmailConversation(ticketId);
        return "redirect:/admin/tickets/" + ticketId;
    }

    /**
     * Simulate batch email conversations
     */
    @PostMapping("/bot/batch-email")
    public String botBatchEmail(@RequestParam(defaultValue = "5") int count, Model model) {
        int created = ticketBotService.simulateBatchConversations(count);
        model.addAttribute("message", "Bot created " + created + " simulated email conversations");
        return "redirect:/admin/tickets";
    }
}
