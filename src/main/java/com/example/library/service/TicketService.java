package com.example.library.service;

import com.example.library.entity.Ticket;
import java.util.List;

public interface TicketService {
    List<Ticket> findAll();
    Ticket findById(Long id);
    Ticket save(Ticket ticket);
    void deleteById(Long id);
    List<Ticket> findByStatus(String status);
}
