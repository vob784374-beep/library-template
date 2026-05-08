package com.example.library.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.library.entity.TicketReply;

@Repository
public interface TicketReplyRepository extends JpaRepository<TicketReply, Long> {

    List<TicketReply> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

    List<TicketReply> findByTicketIdAndIsInternalNoteFalseOrderByCreatedAtAsc(Long ticketId);

    List<TicketReply> findByTicketIdAndIsInternalNoteTrueOrderByCreatedAtAsc(Long ticketId);

    long countByTicketId(Long ticketId);
}
