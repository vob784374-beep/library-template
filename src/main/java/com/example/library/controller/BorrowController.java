package com.example.library.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.access.prepost.PreAuthorize;

import com.example.library.entity.Book;
import com.example.library.entity.BorrowRecord;
import com.example.library.entity.Reader;
import com.example.library.entity.User;
import com.example.library.repository.BookRepository;
import com.example.library.repository.BorrowRecordRepository;
import com.example.library.repository.ReaderRepository;
import com.example.library.repository.UserRepository;
import com.example.library.service.BorrowService;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/admin/borrows")
public class BorrowController {

    private static final Logger logger = LoggerFactory.getLogger(BorrowController.class);

    @Autowired
    private BorrowService borrowService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private ReaderRepository readerRepository;

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private BorrowRecordRepository borrowRecordRepository;

    @GetMapping
    public String listBorrows(Model model, 
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String sort,
            @RequestParam(defaultValue = "desc") String order,
            @RequestParam(defaultValue = "0") int page, 
            @RequestParam(defaultValue = "10") int size) {
        logger.info("Listing borrow records with search='{}', status='{}', sort='{}', order='{}', page={}, size={}", search, status, sort, order, page, size);
        Pageable pageable = PageRequest.of(page, size);
        
        List<BorrowRecord> allBorrows;
        int totalPages;
        
        // Get data based on status filter
        if (!status.isEmpty()) {
            if ("DUE_SOON".equals(status)) {
                // Due Soon: books due within 3 days
                allBorrows = borrowService.getDueSoonBooks();
            } else if ("ALL".equals(status)) {
                allBorrows = borrowService.findAll();
            } else {
                // Filter by status
                allBorrows = borrowService.findAll().stream()
                    .filter(b -> status.equals(b.getStatus()))
                    .collect(java.util.stream.Collectors.toList());
            }
        } else {
            // Default: show all
            allBorrows = borrowService.findAll();
        }
        
        // Apply search filter
        if (!search.isEmpty()) {
            allBorrows = allBorrows.stream()
                .filter(b -> (b.getBook() != null && b.getBook().getTitle() != null && b.getBook().getTitle().toLowerCase().contains(search.toLowerCase())) ||
                             (b.getReader() != null && b.getReader().getName() != null && b.getReader().getName().toLowerCase().contains(search.toLowerCase())))
                .collect(java.util.stream.Collectors.toList());
        }
        
        // Apply sorting
        if (!sort.isEmpty()) {
            Comparator<BorrowRecord> comparator = null;
            switch (sort.toLowerCase()) {
                case "borrowdate":
                    comparator = Comparator.comparing(BorrowRecord::getBorrowDate, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                case "duedate":
                    comparator = Comparator.comparing(BorrowRecord::getDueDate, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                case "returndate":
                    comparator = Comparator.comparing(BorrowRecord::getActualReturnDate, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                default:
                    comparator = Comparator.comparing(BorrowRecord::getId, Comparator.nullsLast(Comparator.naturalOrder()));
            }
            
            if ("asc".equals(order)) {
                comparator = comparator.reversed();
            }
            
            allBorrows = allBorrows.stream().sorted(comparator).collect(java.util.stream.Collectors.toList());
        }
        
        // Calculate pagination for filtered list
        totalPages = (int) Math.ceil((double) allBorrows.size() / size);
        int start = page * size;
        int end = Math.min(start + size, allBorrows.size());
        List<BorrowRecord> paginatedBorrows = allBorrows.subList(start, end);
        
        model.addAttribute("borrows", paginatedBorrows);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", totalPages > 0 ? totalPages : 1);
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("order", order);
        model.addAttribute("entityClass", BorrowRecord.class);
        
        // Add counts for filter tabs
        model.addAttribute("totalCount", borrowService.countAll());
        model.addAttribute("borrowedCount", borrowService.countByStatus("BORROWED"));
        model.addAttribute("overdueCount", borrowService.countByStatus("OVERDUE"));
        model.addAttribute("returnedCount", borrowService.countByStatus("RETURNED"));
        model.addAttribute("overdueReturnedCount", borrowService.countByStatus("OVERDUE_RETURNED"));
        model.addAttribute("renewedCount", borrowService.countByStatus("RENEWED"));
        model.addAttribute("lostCount", borrowService.countByStatus("LOST"));
        model.addAttribute("dueSoonCount", borrowService.countDueSoon());
        
        // Load books and readers for the New Borrow modal
        List<Book> availableBooks = bookRepository.findByCirculationStatus("AVAILABLE");
        List<Reader> activeReaders = readerRepository.findByStatus("ACTIVE");
        model.addAttribute("books", availableBooks);
        model.addAttribute("readers", activeReaders);
        
        logger.info("Returning {} borrow records for page {}", paginatedBorrows.size(), page);
        return "admin/borrows";
    }

    @GetMapping("/new")
    public String newBorrowForm(Model model) {
        logger.info("Displaying new borrow record form");
        model.addAttribute("borrow", new BorrowRecord());
        
        // Load books and readers for dropdowns
        List<Book> availableBooks = bookRepository.findByCirculationStatus("AVAILABLE");
        List<Reader> activeReaders = readerRepository.findByStatus("ACTIVE");
        model.addAttribute("books", availableBooks);
        model.addAttribute("readers", activeReaders);
        
        return "admin/borrows"; // Show the same page with modal
    }

    @PostMapping
    public String saveBorrow(
            @RequestParam Long bookId,
            @RequestParam Long readerId,
            @RequestParam String dueDate,
            Authentication authentication,
            Model model
    ) {
        logger.info("Saving borrow record for bookId={}, readerId={}", bookId, readerId);
        
        try {
            Book book = bookRepository.findById(bookId).orElse(null);
            Reader reader = readerRepository.findById(readerId).orElse(null);
            
            if (book == null || reader == null) {
                logger.error("Book or Reader not found");
                model.addAttribute("error", "Book or Reader not found");
                return "admin/borrows";
            }
            
            // Get current user from authentication
            String username = authentication.getName();
            User user = userRepository.findByUsername(username);
            
            BorrowRecord borrow = new BorrowRecord();
            borrow.setBook(book);
            borrow.setReader(reader);
            borrow.setUser(user);
            borrow.setBorrowDate(LocalDateTime.now());
            borrow.setDueDate(LocalDateTime.parse(dueDate + "T00:00:00"));
            borrow.setStatus("BORROWED");
            borrow.setRenewalCount(0);
            borrow.setFineAmount(0.0);
            
            borrowService.save(borrow);
            logger.info("Borrow record saved successfully");
            
            // Update book available copies
            book.setAvailableCopies(book.getAvailableCopies() - 1);
            if (book.getAvailableCopies() <= 0) {
                book.setCirculationStatus("BORROWED");
            }
            bookRepository.save(book);
            
        } catch (Exception e) {
            logger.error("Error saving borrow record", e);
            model.addAttribute("error", "Error saving borrow: " + e.getMessage());
        }
        
        return "redirect:/admin/borrows";
    }

    @GetMapping("/edit/{id}")
    public String editBorrowForm(@PathVariable Long id, Model model) {
        logger.info("Editing borrow record with id: {}", id);
        BorrowRecord borrow = borrowService.findById(id);
        if (borrow == null) {
            logger.error("Borrow record with id {} not found for editing", id);
            return "redirect:/admin/borrows";
        }
        model.addAttribute("borrow", borrow);
        return "admin/borrows";
    }

    @GetMapping("/delete/{id}")
    public String deleteBorrow(@PathVariable Long id) {
        logger.info("Deleting borrow record with id: {}", id);
        borrowService.deleteById(id);
        logger.info("Borrow record deleted successfully, redirecting to list");
        return "redirect:/admin/borrows";
    }

    // Return book endpoint
    @PostMapping("/return/{id}")
    public String returnBook(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        logger.info("Returning borrow record with id: {}", id);
        try {
            borrowService.returnBook(id);
            redirectAttributes.addFlashAttribute("success", "Trả sách thành công!");
        } catch (Exception e) {
            logger.error("Error returning book", e);
            redirectAttributes.addFlashAttribute("error", "Lỗi khi trả sách: " + e.getMessage());
        }
        return "redirect:/admin/borrows";
    }

    // Renew book endpoint
    @PostMapping("/renew/{id}")
    public String renewBook(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        logger.info("Renewing borrow record with id: {}", id);
        try {
            borrowService.renewBook(id);
            redirectAttributes.addFlashAttribute("success", "Gia hạn sách thành công!");
        } catch (Exception e) {
            logger.error("Error renewing book", e);
            redirectAttributes.addFlashAttribute("error", "Lỗi khi gia hạn: " + e.getMessage());
        }
        return "redirect:/admin/borrows";
    }
    
    // Quick status update endpoint (for admin to handle exceptional circumstances)
    @PostMapping("/status/{id}")
    public String updateStatus(@PathVariable Long id, 
                               @RequestParam String status,
                               RedirectAttributes redirectAttributes) {
        logger.info("=== Quick status update START ===");
        logger.info("Borrow record id: {}, new status: {}", id, status);
        try {
            BorrowRecord borrow = borrowService.findById(id);
            logger.info("Found borrow record: {}", borrow);
            if (borrow == null) {
                logger.warn("Borrow record not found for id: {}", id);
                redirectAttributes.addFlashAttribute("error", "Borrow record not found!");
                return "redirect:/admin/borrows";
            }
            
            // Validate status (Java 8 compatible)
            if (!status.matches("BORROWED|RETURNED|OVERDUE|OVERDUE_RETURNED|RENEWED|LOST")) {
                logger.warn("Invalid status: {}", status);
                redirectAttributes.addFlashAttribute("error", "Invalid status!");
                return "redirect:/admin/borrows";
            }
            
            // Update status
            String oldStatus = borrow.getStatus();
            logger.info("Old status: {}, updating to: {}", oldStatus, status);
            borrow.setStatus(status);
            
            // Handle specific status changes
            if ("RETURNED".equals(status) || "OVERDUE_RETURNED".equals(status)) {
                if (borrow.getActualReturnDate() == null) {
                    borrow.setActualReturnDate(java.time.LocalDateTime.now());
                }
                // Update book availability
                Book book = borrow.getBook();
                if (book != null) {
                    Integer currentCopies = book.getAvailableCopies();
                    book.setAvailableCopies(currentCopies != null ? currentCopies + 1 : 1);
                    book.setCirculationStatus("AVAILABLE");
                    bookRepository.save(book);
                    logger.info("Book updated: availableCopies={}, status={}", book.getAvailableCopies(), book.getCirculationStatus());
                }
                // Update reader's current books count
                Reader reader = borrow.getReader();
                if (reader != null) {
                    int currentBooks = reader.getCurrentBooksCount() != null ? reader.getCurrentBooksCount() : 0;
                    reader.setCurrentBooksCount(Math.max(0, currentBooks - 1));
                    readerRepository.save(reader);
                    logger.info("Reader updated: currentBooksCount={}", reader.getCurrentBooksCount());
                }
            } else if ("LOST".equals(status)) {
                // Mark book as lost
                Book book = borrow.getBook();
                if (book != null) {
                    book.setCirculationStatus("LOST");
                    book.setAvailableCopies(0);
                    bookRepository.save(book);
                    logger.info("Book marked as lost: {}", book.getTitle());
                }
            } else if ("BORROWED".equals(status) && "RETURNED".equals(oldStatus)) {
                // Re-borrow: decrease book availability
                Book book = borrow.getBook();
                if (book != null) {
                    Integer currentCopies = book.getAvailableCopies();
                    if (currentCopies != null && currentCopies > 0) {
                        book.setAvailableCopies(currentCopies - 1);
                    }
                    book.setCirculationStatus("BORROWED");
                    bookRepository.save(book);
                }
                // Update reader's current books count
                Reader reader = borrow.getReader();
                if (reader != null) {
                    int currentBooks = reader.getCurrentBooksCount() != null ? reader.getCurrentBooksCount() : 0;
                    reader.setCurrentBooksCount(currentBooks + 1);
                    readerRepository.save(reader);
                }
                borrow.setActualReturnDate(null);
            }
            
            logger.info("Saving borrow record...");
            borrowService.save(borrow);
            logger.info("Borrow record saved successfully!");
            redirectAttributes.addFlashAttribute("success", "Status updated successfully! (" + oldStatus + " -> " + status + ")");
            logger.info("=== Quick status update END ===");
        } catch (Exception e) {
            logger.error("Error updating status", e);
            redirectAttributes.addFlashAttribute("error", "Error updating status: " + e.getMessage());
        }
        return "redirect:/admin/borrows";
    }
    
    // Get borrow history for a specific reader
    @GetMapping("/reader/{readerId}")
    public String listBorrowsByReader(
            @PathVariable Long readerId,
            Model model,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        logger.info("Listing borrow records for reader id: {}", readerId);
        
        Reader reader = readerRepository.findById(readerId).orElse(null);
        if (reader == null) {
            return "redirect:/admin/borrows";
        }
        
        Pageable pageable = PageRequest.of(page, size);
        Page<BorrowRecord> borrowPage = borrowRecordRepository.findByReader(reader, pageable);
        
        model.addAttribute("borrows", borrowPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", borrowPage.getTotalPages());
        model.addAttribute("reader", reader);
        model.addAttribute("search", "");
        model.addAttribute("status", "");
        model.addAttribute("entityClass", BorrowRecord.class);
        
        return "admin/reader-borrows";
    }
    
    // Get borrow history for a specific book
    @GetMapping("/book/{bookId}")
    public String listBorrowsByBook(
            @PathVariable Long bookId,
            Model model,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        logger.info("Listing borrow records for book id: {}", bookId);
        
        Book book = bookRepository.findById(bookId).orElse(null);
        if (book == null) {
            return "redirect:/admin/borrows";
        }
        
        Pageable pageable = PageRequest.of(page, size);
        Page<BorrowRecord> borrowPage = borrowRecordRepository.findByBook(book, pageable);
        
        model.addAttribute("borrows", borrowPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", borrowPage.getTotalPages());
        model.addAttribute("book", book);
        model.addAttribute("search", "");
        model.addAttribute("status", "");
        model.addAttribute("entityClass", BorrowRecord.class);
        
        return "admin/book-borrows";
    }
    
    // Get fines for a specific reader
    @GetMapping("/reader/{readerId}/fines")
    public String listFinesByReader(@PathVariable Long readerId, Model model) {
        logger.info("Listing fines for reader id: {}", readerId);
        
        Reader reader = readerRepository.findById(readerId).orElse(null);
        if (reader == null) {
            return "redirect:/admin/borrows";
        }
        
        List<BorrowRecord> fines = borrowRecordRepository.findByReaderAndStatus(reader, "OVERDUE_RETURNED");
        double totalFines = fines.stream()
                .filter(b -> b.getFineAmount() != null)
                .mapToDouble(BorrowRecord::getFineAmount)
                .sum();
        
        model.addAttribute("reader", reader);
        model.addAttribute("fines", fines);
        model.addAttribute("totalFines", totalFines);
        
        return "admin/reader-fines";
    }
}
