package com.example.library.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.library.entity.Book;
import com.example.library.entity.BorrowRecord;
import com.example.library.entity.Reader;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    @Query("SELECT b FROM BorrowRecord b WHERE b.book.title LIKE %:bookTitle% OR b.reader.name LIKE %:readerName%")
    Page<BorrowRecord> findByBookTitleContainingOrReaderNameContaining(@Param("bookTitle") String bookTitle, @Param("readerName") String readerName, Pageable pageable);
    
    // Methods for BorrowService
    List<BorrowRecord> findByReaderAndStatus(Reader reader, String status);
    
    @Query("SELECT b FROM BorrowRecord b WHERE b.status = :status AND b.dueDate < :dueDate")
    List<BorrowRecord> findByStatusAndDueDateBefore(@Param("status") String status, @Param("dueDate") LocalDateTime dueDate);
    
    @Query("SELECT b FROM BorrowRecord b WHERE b.status = :status AND b.dueDate BETWEEN :startDate AND :endDate")
    List<BorrowRecord> findByStatusAndDueDateBetween(@Param("status") String status, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    // Methods for viewing borrow history by reader or book
    Page<BorrowRecord> findByReader(Reader reader, Pageable pageable);
    
    Page<BorrowRecord> findByBook(Book book, Pageable pageable);
    
    long countByStatus(String status);
    
    List<BorrowRecord> findByStatus(String status);
}
