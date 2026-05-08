package com.example.library.service;

import com.example.library.entity.Book;
import com.example.library.entity.BorrowRecord;
import com.example.library.entity.Reader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BorrowService {
    // Circulation business logic methods
    BorrowRecord borrowBook(Long bookId, Long readerId, Long userId);
    BorrowRecord returnBook(Long borrowRecordId);
    BorrowRecord renewBook(Long borrowRecordId);
    double calculateReaderFines(Long readerId);
    List<BorrowRecord> getOverdueBooks();
    List<BorrowRecord> getDueSoonBooks();
    
    // CRUD methods for controllers
    List<BorrowRecord> findAll();
    Page<BorrowRecord> findAll(Pageable pageable);
    BorrowRecord findById(Long id);
    BorrowRecord save(BorrowRecord borrowRecord);
    void deleteById(Long id);
    
    // Search methods
    Page<BorrowRecord> findByBookTitleContainingOrReaderNameContaining(String bookTitle, String readerName, Pageable pageable);
    
    // Count methods for filter tabs
    long countByStatus(String status);
    long countByStatusAndDueDateBefore(String status, java.time.LocalDateTime dueDate);
    long countDueSoon();
    long countAll();
}
