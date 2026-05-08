package com.example.library.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.library.entity.BorrowRecord;
import com.example.library.entity.Ticket;
import com.example.library.repository.TicketRepository;

@Service
public class FineReceiptService {

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private BorrowRecordService borrowRecordService;

    public List<Ticket> findAll() {
        return ticketRepository.findAll();
    }

    public Ticket findById(Long id) {
        return ticketRepository.findById(id).orElse(null);
    }

    @Transactional
    public Ticket save(Ticket ticket) {
        if (ticket.getCreatedAt() == null) {
            ticket.setCreatedAt(LocalDateTime.now());
        }
        return ticketRepository.save(ticket);
    }

    @Transactional
    public void deleteById(Long id) {
        ticketRepository.deleteById(id);
    }

    /**
     * Create fine receipt for late book return
     * Suitable for library operations
     */
    public Ticket generateFineReceipt(Long borrowRecordId) {
        BorrowRecord borrowRecord = borrowRecordService.findById(borrowRecordId).orElse(null);
        if (borrowRecord != null) {
            double fineAmount = borrowRecord.getFineAmount() != null ? borrowRecord.getFineAmount() : 0.0;
            
            // Only create receipt if there is fine amount
            if (fineAmount > 0) {
                Ticket ticket = new Ticket(borrowRecord, LocalDateTime.now(), fineAmount);
                
                // Basic info - no need for denormalized data
                ticket.setBookTitle(borrowRecord.getBook().getTitle());
                ticket.setReaderName(borrowRecord.getReader().getName());
                ticket.setReaderEmail(borrowRecord.getReader().getEmail());
                
                // Borrow/Return info
                ticket.setBorrowDate(borrowRecord.getBorrowDate());
                ticket.setReturnDate(borrowRecord.getActualReturnDate());
                
                return save(ticket);
            }
        }
        return null;
    }

    /**
     * Get all fine receipts for a reader
     */
    public List<Ticket> getReceiptsByReaderEmail(String readerEmail) {
        List<Ticket> allTickets = findAll();
        return allTickets.stream()
            .filter(ticket -> readerEmail.equals(ticket.getReaderEmail()))
            .collect(Collectors.toList());
    }

    /**
     * Create sample data for tickets
     */
    private void createSampleTickets() {
        // Ticket 1: On-time return (no fine)
        Ticket t1 = new Ticket();
        t1.setBorrowRecordId(4L);
        t1.setBookTitle("Pride and Prejudice");
        t1.setBookAuthor("Jane Austen");
        t1.setBookIsbn("978-0-14-143951-8");
        t1.setReaderName("Nguyen Van A");
        t1.setReaderEmail("nguyenvana@email.com");
        t1.setTotalPrice(0.0);
        t1.setStatus("RESOLVED");
        t1.setBorrowDate(LocalDateTime.now().minusDays(14));
        t1.setReturnDate(LocalDateTime.now());
        t1.setCreatedAt(LocalDateTime.now().minusDays(14));
        save(t1);

        // Ticket 2: Late return (fine)
        Ticket t2 = new Ticket();
        t2.setBorrowRecordId(5L);
        t2.setBookTitle("To Kill a Mockingbird");
        t2.setBookAuthor("Harper Lee");
        t2.setBookIsbn("978-0-06-112008-4");
        t2.setReaderName("Tran Thi B");
        t2.setReaderEmail("tranthib@email.com");
        t2.setTotalPrice(25000.0);
        t2.setStatus("PENDING");
        t2.setBorrowDate(LocalDateTime.now().minusDays(20));
        t2.setReturnDate(LocalDateTime.now().minusDays(6));
        t2.setCreatedAt(LocalDateTime.now().minusDays(20));
        save(t2);

        // Ticket 3: Lost book (compensation)
        Ticket t3 = new Ticket();
        t3.setBorrowRecordId(6L);
        t3.setBookTitle("1984");
        t3.setBookAuthor("George Orwell");
        t3.setBookIsbn("978-0-452-28423-4");
        t3.setReaderName("Le Van C");
        t3.setReaderEmail("levanc@email.com");
        t3.setTotalPrice(150000.0);
        t3.setStatus("OPEN");
        t3.setBorrowDate(LocalDateTime.now().minusDays(30));
        t3.setReturnDate(null);
        t3.setCreatedAt(LocalDateTime.now().minusDays(30));
        save(t3);

        // Ticket 4: Damaged book
        Ticket t4 = new Ticket();
        t4.setBorrowRecordId(7L);
        t4.setBookTitle("The Great Gatsby");
        t4.setBookAuthor("F. Scott Fitzgerald");
        t4.setBookIsbn("978-0-7432-7356-5");
        t4.setReaderName("Pham Thi D");
        t4.setReaderEmail("phamthid@email.com");
        t4.setTotalPrice(50000.0);
        t4.setStatus("PENDING");
        t4.setBorrowDate(LocalDateTime.now().minusDays(10));
        t4.setReturnDate(LocalDateTime.now().minusDays(3));
        t4.setCreatedAt(LocalDateTime.now().minusDays(10));
        save(t4);

        // Ticket 5: Multiple fees
        Ticket t5 = new Ticket();
        t5.setBorrowRecordId(8L);
        t5.setBookTitle("The Catcher in the Rye");
        t5.setBookAuthor("J.D. Salinger");
        t5.setBookIsbn("978-0-316-76948-0");
        t5.setReaderName("Hoang Van E");
        t5.setReaderEmail("hoangvane@email.com");
        t5.setTotalPrice(85000.0); // 50000 lost book fee + 35000 late fee
        t5.setStatus("OPEN");
        t5.setBorrowDate(LocalDateTime.now().minusDays(25));
        t5.setReturnDate(null);
        t5.setCreatedAt(LocalDateTime.now().minusDays(25));
        save(t5);
    }

    public void initializeSampleData() {
        if (ticketRepository.count() == 0) {
            createSampleTickets();
        }
    }
}
