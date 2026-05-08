package com.example.library.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.library.entity.Ticket;
import com.example.library.entity.TicketReply;
import com.example.library.repository.TicketReplyRepository;

@Service
public class TicketReplyService {

    @Autowired
    private TicketReplyRepository ticketReplyRepository;

    @Autowired
    private EmailService emailService;

    @Transactional
    public TicketReply addReply(Ticket ticket, String content, String authorName, String authorRole) {
        TicketReply reply = new TicketReply(ticket, content, authorName, authorRole);
        reply = ticketReplyRepository.save(reply);
        
        // Send email notification to reader (only for public replies)
        emailService.sendReplyNotification(ticket, reply);
        
        return reply;
    }

    @Transactional
    public TicketReply addInternalNote(Ticket ticket, String content, String authorName) {
        TicketReply reply = new TicketReply(ticket, content, authorName, "STAFF");
        reply.setIsInternalNote(true);
        return ticketReplyRepository.save(reply);
    }

    public List<TicketReply> getRepliesByTicketId(Long ticketId) {
        return ticketReplyRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    public List<TicketReply> getPublicRepliesByTicketId(Long ticketId) {
        return ticketReplyRepository.findByTicketIdAndIsInternalNoteFalseOrderByCreatedAtAsc(ticketId);
    }

    public List<TicketReply> getInternalNotesByTicketId(Long ticketId) {
        return ticketReplyRepository.findByTicketIdAndIsInternalNoteTrueOrderByCreatedAtAsc(ticketId);
    }

    public long countRepliesByTicketId(Long ticketId) {
        return ticketReplyRepository.countByTicketId(ticketId);
    }

    @Transactional
    public void deleteReply(Long replyId) {
        ticketReplyRepository.deleteById(replyId);
    }

    @Transactional
    public TicketReply updateReply(Long replyId, String newContent) {
        TicketReply reply = ticketReplyRepository.findById(replyId).orElse(null);
        if (reply != null) {
            reply.setContent(newContent);
            reply.setCreatedAt(LocalDateTime.now());
            return ticketReplyRepository.save(reply);
        }
        return null;
    }
}
