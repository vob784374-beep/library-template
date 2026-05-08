package com.example.library.service.impl;

import com.example.library.entity.Book;
import com.example.library.entity.BorrowRecord;
import com.example.library.entity.Reader;
import com.example.library.exception.ResourceNotFoundException;
import com.example.library.repository.BookRepository;
import com.example.library.repository.BorrowRecordRepository;
import com.example.library.repository.ReaderRepository;
import com.example.library.service.BookService;
import com.example.library.service.BorrowRecordService;
import com.example.library.service.BorrowService;
import com.example.library.service.ReaderService;
import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BorrowServiceImpl implements BorrowService {

    private static final double FINE_PER_DAY = 3.0;
    private static final int MAX_RENEWALS = 3;
    private static final double FINE_PER_RENEWAL = 5.0;  // Phí gia hạn mỗi lần
    
    private final BorrowRecordRepository borrowRecordRepository;
    private final ReaderRepository readerRepository;
    private final BookRepository bookRepository;
    private final ReaderService readerService;
    private final BookService bookService;
    private final BorrowRecordService borrowRecordService;
    private final UserService userService;

    @Autowired
    public BorrowServiceImpl(
            BorrowRecordRepository borrowRecordRepository,
            ReaderRepository readerRepository,
            BookRepository bookRepository,
            ReaderService readerService,
            BookService bookService,
            BorrowRecordService borrowRecordService,
            UserService userService) {
        this.borrowRecordRepository = borrowRecordRepository;
        this.readerRepository = readerRepository;
        this.bookRepository = bookRepository;
        this.readerService = readerService;
        this.bookService = bookService;
        this.borrowRecordService = borrowRecordService;
        this.userService = userService;
    }

    @Override
    @Transactional
    public BorrowRecord borrowBook(Long bookId, Long readerId, Long userId) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + bookId));
        
        Reader reader = readerRepository.findById(readerId)
            .orElseThrow(() -> new ResourceNotFoundException("Reader not found with id: " + readerId));
        
        if (book.getAvailableCopies() <= 0) {
            throw new IllegalStateException("No available copies of this book");
        }
        
        int currentBooksCount = reader.getCurrentBooksCount() != null ? reader.getCurrentBooksCount() : 0;
        if (currentBooksCount >= 10) {
            throw new IllegalStateException("Reader has reached maximum book limit (10 books)");
        }
        
        BorrowRecord borrowRecord = new BorrowRecord();
        borrowRecord.setBook(book);
        borrowRecord.setReader(reader);
        borrowRecord.setUser(userService.findById(userId));
        borrowRecord.setBorrowDate(LocalDateTime.now());
        borrowRecord.setDueDate(LocalDateTime.now().plusDays(14));
        borrowRecord.setStatus("BORROWED");
        borrowRecord.setRenewalCount(0);
        borrowRecord.setFineAmount(0.0);
        
        BorrowRecord saved = borrowRecordRepository.save(borrowRecord);
        
        // Update book available copies
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        if (book.getAvailableCopies() <= 0) {
            book.setCirculationStatus("BORROWED");
        }
        bookRepository.save(book);
        
        // Update reader's current books count
        reader.setCurrentBooksCount(currentBooksCount + 1);
        readerRepository.save(reader);
        
        return saved;
    }

    @Override
    @Transactional
    public BorrowRecord returnBook(Long borrowRecordId) {
        BorrowRecord borrowRecord = borrowRecordService.findById(borrowRecordId)
            .orElseThrow(() -> new ResourceNotFoundException("Borrow record not found"));

        if (!"BORROWED".equals(borrowRecord.getStatus()) && !"OVERDUE".equals(borrowRecord.getStatus())) {
            throw new IllegalStateException("Book is not currently borrowed");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime dueDate = borrowRecord.getDueDate();
        
        long daysOverdue = 0;
        if (dueDate != null) {
            daysOverdue = ChronoUnit.DAYS.between(dueDate.toLocalDate(), now.toLocalDate());
        }
        double fineAmount = 0.0;

        if (daysOverdue > 0) {
            fineAmount = daysOverdue * FINE_PER_DAY;
            borrowRecord.setStatus("OVERDUE_RETURNED");
        } else {
            borrowRecord.setStatus("RETURNED");
        }

        borrowRecord.setActualReturnDate(now);
        borrowRecord.setFineAmount(fineAmount);

        Reader reader = borrowRecord.getReader();
        if (fineAmount > 0) {
            double currentFines = reader.getFines() != null ? reader.getFines() : 0.0;
            reader.setFines(currentFines + fineAmount);
        }
        int currentBooks = reader.getCurrentBooksCount() != null ? reader.getCurrentBooksCount() : 0;
        reader.setCurrentBooksCount(Math.max(0, currentBooks - 1));
        readerService.save(reader);

        Book book = borrowRecord.getBook();
        book.setCirculationStatus("AVAILABLE");
        Integer currentCopies = book.getAvailableCopies();
        book.setAvailableCopies(currentCopies != null ? currentCopies + 1 : 1);
        bookService.save(book);

        return borrowRecordService.save(borrowRecord);
    }

    @Override
    @Transactional
    public BorrowRecord renewBook(Long borrowRecordId) {
        BorrowRecord borrowRecord = borrowRecordService.findById(borrowRecordId)
            .orElseThrow(() -> new ResourceNotFoundException("Borrow record not found"));

        if (!"BORROWED".equals(borrowRecord.getStatus()) && !"OVERDUE".equals(borrowRecord.getStatus())) {
            throw new IllegalStateException("Only borrowed or overdue books can be renewed");
        }

        int currentRenewalCount = borrowRecord.getRenewalCount() != null ? borrowRecord.getRenewalCount() : 0;
        
        if (currentRenewalCount >= MAX_RENEWALS) {
            // Biện pháp mạnh: Đánh dấu làm mất sách và khóa tài khoản độc giả
            Reader reader = borrowRecord.getReader();
            reader.setStatus("SUSPENDED");
            reader.setSuspensionReason("Quá 3 lần gia hạn sách mượn");
            readerService.save(reader);
            
            Book book = borrowRecord.getBook();
            book.setCirculationStatus("LOST");
            book.setAvailableCopies(0);
            bookService.save(book);
            
            borrowRecord.setStatus("LOST");
            borrowRecord.setFineAmount(borrowRecord.getFineAmount() != null ? borrowRecord.getFineAmount() + 100000.0 : 100000.0);
            return borrowRecordService.save(borrowRecord);
        }

        // Tính phí gia hạn
        double currentFine = borrowRecord.getFineAmount() != null ? borrowRecord.getFineAmount() : 0.0;
        borrowRecord.setFineAmount(currentFine + FINE_PER_RENEWAL);
        
        // Cập nhật độc giả: thêm tiền phạt
        Reader reader = borrowRecord.getReader();
        double readerFines = reader.getFines() != null ? reader.getFines() : 0.0;
        reader.setFines(readerFines + FINE_PER_RENEWAL);
        readerService.save(reader);

        // Gia hạn thêm 14 ngày
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime newDueDate = now.plusDays(14);
        borrowRecord.setDueDate(newDueDate);
        borrowRecord.setRenewalCount(currentRenewalCount + 1);
        
        // Nếu quá hạn mà gia hạn thì chuyển trạng thái về BORROWED
        if ("OVERDUE".equals(borrowRecord.getStatus())) {
            borrowRecord.setStatus("BORROWED");
        }

        return borrowRecordService.save(borrowRecord);
    }

    @Override
    public double calculateReaderFines(Long readerId) {
        // Get all borrow records for the reader with OVERDUE_RETURNED status
        List<BorrowRecord> overdueBorrows = borrowRecordRepository.findByStatusAndDueDateBefore("OVERDUE_RETURNED", LocalDateTime.now());
        return overdueBorrows.stream()
                .filter(borrow -> borrow.getReader() != null && borrow.getReader().getId().equals(readerId))
                .mapToDouble(BorrowRecord::getFineAmount)
                .sum();
    }

    @Override
    public List<BorrowRecord> getOverdueBooks() {
        return borrowRecordRepository.findByStatusAndDueDateBefore("OVERDUE", LocalDateTime.now());
    }

    @Override
    public List<BorrowRecord> getDueSoonBooks() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threeDaysFromNow = now.plusDays(3);
        return borrowRecordRepository.findByStatusAndDueDateBetween("BORROWED", now, threeDaysFromNow);
    }

    @Override
    public List<BorrowRecord> findAll() {
        return borrowRecordRepository.findAll();
    }

    @Override
    public Page<BorrowRecord> findAll(Pageable pageable) {
        return borrowRecordRepository.findAll(pageable);
    }

    @Override
    public BorrowRecord findById(Long id) {
        return borrowRecordRepository.findById(id).orElse(null);
    }

    @Override
    public BorrowRecord save(BorrowRecord borrowRecord) {
        return borrowRecordRepository.save(borrowRecord);
    }

    @Override
    public void deleteById(Long id) {
        borrowRecordRepository.deleteById(id);
    }

    @Override
    public Page<BorrowRecord> findByBookTitleContainingOrReaderNameContaining(String bookTitle, String readerName, Pageable pageable) {
        return borrowRecordRepository.findByBookTitleContainingOrReaderNameContaining(bookTitle, readerName, pageable);
    }
    
    @Override
    public long countByStatus(String status) {
        return borrowRecordRepository.countByStatus(status);
    }
    
    @Override
    public long countByStatusAndDueDateBefore(String status, LocalDateTime dueDate) {
        return borrowRecordRepository.countByStatus(status);
    }
    
    @Override
    public long countDueSoon() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threeDaysFromNow = now.plusDays(3);
        return borrowRecordRepository.findByStatusAndDueDateBetween("BORROWED", now, threeDaysFromNow).size();
    }
    
    @Override
    public long countAll() {
        return borrowRecordRepository.count();
    }
}
