package com.example.library.controller;

import com.example.library.entity.Book;
import com.example.library.entity.Category;
import com.example.library.entity.FileResource;
import com.example.library.entity.Reader;
import com.example.library.entity.Role;
import com.example.library.entity.Ticket;
import com.example.library.entity.User;
import com.example.library.entity.BorrowRecord;
import com.example.library.service.RoleService;
import com.example.library.service.BookService;
import com.example.library.service.ReaderService;
import com.example.library.service.BorrowService;
import com.example.library.service.CategoryService;
import com.example.library.service.TicketService;
import com.example.library.service.UserService;
import com.example.library.service.FileResourceService;
import com.example.library.repository.BorrowRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
public class AdminController {

    @Autowired
    private RoleService roleService;

    @Autowired
    private BookService bookService;

    @Autowired
    private ReaderService readerService;

    @Autowired
    private BorrowService borrowService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private UserService userService;
    
    @Autowired
    private FileResourceService fileResourceService;

    @Autowired
    private BorrowRecordRepository borrowRecordRepository;

    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @GetMapping({"/dashboard", "/admin/dashboard"})
    public String dashboard(Model model, @RequestParam(required = false) String query) {
        // Handle global search
        List<Map<String, Object>> results = new ArrayList<>();
        if (query != null && !query.trim().isEmpty()) {
            String searchTerm = query.trim().toLowerCase();
            
            // Search Books
            try {
                List<Book> books = bookService.findAll();
                for (Book book : books) {
                    if (results.size() >= 20) break;
                    if ((book.getTitle() != null && book.getTitle().toLowerCase().contains(searchTerm)) ||
                        (book.getAuthor() != null && book.getAuthor().toLowerCase().contains(searchTerm)) ||
                        (book.getBookCode() != null && book.getBookCode().toLowerCase().contains(searchTerm))) {
                        Map<String, Object> item = new HashMap<>();
                        item.put("type", "book");
                        item.put("title", book.getTitle());
                        item.put("subtitle", book.getAuthor());
                        item.put("icon", "bi-book");
                        item.put("color", "primary");
                        item.put("url", "/admin/books/view/" + book.getBookCode());
                        item.put("meta", book.getBookCode());
                        results.add(item);
                    }
                }
            } catch (Exception e) {
                logger.error("Error searching books", e);
            }
            
            // Search Readers
            try {
                List<Reader> readers = readerService.findAll();
                for (Reader reader : readers) {
                    if (results.size() >= 20) break;
                    if ((reader.getName() != null && reader.getName().toLowerCase().contains(searchTerm)) ||
                        (reader.getEmail() != null && reader.getEmail().toLowerCase().contains(searchTerm))) {
                        Map<String, Object> item = new HashMap<>();
                        item.put("type", "reader");
                        item.put("title", reader.getName());
                        item.put("subtitle", reader.getEmail());
                        item.put("icon", "bi-person");
                        item.put("color", "success");
                        item.put("url", "/admin/readers/view/" + reader.getId());
                        item.put("meta", reader.getPhone());
                        results.add(item);
                    }
                }
            } catch (Exception e) {
                logger.error("Error searching readers", e);
            }
            
            // Search Categories
            try {
                List<Category> categories = categoryService.findAll();
                for (Category category : categories) {
                    if (results.size() >= 20) break;
                    if (category.getName() != null && category.getName().toLowerCase().contains(searchTerm)) {
                        Map<String, Object> item = new HashMap<>();
                        item.put("type", "category");
                        item.put("title", category.getName());
                        item.put("subtitle", category.getDescription());
                        item.put("icon", "bi-tag");
                        item.put("color", "info");
                        item.put("url", "/admin/categories?search=" + category.getName());
                        item.put("meta", category.getId() + " books");
                        results.add(item);
                    }
                }
            } catch (Exception e) {
                logger.error("Error searching categories", e);
            }
            
            // Search Tickets
            try {
                List<Ticket> tickets = ticketService.findAll();
                for (Ticket ticket : tickets) {
                    if (results.size() >= 20) break;
                    if (ticket.getSubject() != null && ticket.getSubject().toLowerCase().contains(searchTerm)) {
                        Map<String, Object> item = new HashMap<>();
                        item.put("type", "ticket");
                        item.put("title", ticket.getSubject());
                        item.put("subtitle", ticket.getStatus());
                        item.put("icon", "bi-ticket");
                        item.put("color", "warning");
                        item.put("url", "/tickets/detail/" + ticket.getId());
                        item.put("meta", "#" + ticket.getId());
                        results.add(item);
                    }
                }
            } catch (Exception e) {
                logger.error("Error searching tickets", e);
            }
            
            // Search Users
            try {
                List<User> users = userService.findAll();
                for (User user : users) {
                    if (results.size() >= 20) break;
                    if (user.getUsername() != null && user.getUsername().toLowerCase().contains(searchTerm)) {
                        Map<String, Object> item = new HashMap<>();
                        item.put("type", "user");
                        item.put("title", user.getUsername());
                        item.put("subtitle", "User");
                        item.put("icon", "bi-person-badge");
                        item.put("color", "danger");
                        item.put("url", "/admin/users?search=" + user.getUsername());
                        item.put("meta", "ID: " + user.getId());
                        results.add(item);
                    }
                }
            } catch (Exception e) {
                logger.error("Error searching users", e);
            }
            
            model.addAttribute("results", results);
        }

        // Statistics - count all books
        long totalBooks = bookService.findAll().size();
        long totalReaders = readerService.findAll().size();
        long totalBorrows = borrowService.findAll().size();

        // Recent books (last 5) - only PUBLISHED and AVAILABLE
        Pageable pageable = PageRequest.of(0, 5);
        Page<Book> recentBooks = bookService.findRecentAvailablePublishedBooks(pageable);

        // Recent books with thumbnails (last 5, show even without thumbnails)
        List<Book> recentBooksWithImages = bookService.findAll().stream()
                .filter(b -> "PUBLISHED".equals(b.getPublicationStatus()))
                .sorted((b1, b2) -> {
                    // Sort by updatedAt descending, then by id descending
                    if (b2.getUpdatedAt() != null && b1.getUpdatedAt() != null) {
                        return b2.getUpdatedAt().compareTo(b1.getUpdatedAt());
                    }
                    return Long.compare(b2.getId(), b1.getId());
                })
                .limit(5)
                .collect(Collectors.toList());
        
        // Fallback to recentBooks if empty
        if (recentBooksWithImages.isEmpty() && recentBooks != null && !recentBooks.isEmpty()) {
            recentBooksWithImages = new ArrayList<Book>(recentBooks.getContent());
        }

        model.addAttribute("totalBooks", totalBooks);
        model.addAttribute("totalReaders", totalReaders);
        model.addAttribute("totalBorrows", totalBorrows);
        model.addAttribute("recentBooks", recentBooks.getContent());
        model.addAttribute("recentBooksWithImages", recentBooksWithImages);
        
        // Calculate total fines from overdue returned borrows
        List<BorrowRecord> fines = borrowRecordRepository.findByStatus("OVERDUE_RETURNED");
        double totalFines = fines.stream()
                .filter(b -> b.getFineAmount() != null)
                .mapToDouble(BorrowRecord::getFineAmount)
                .sum();
        model.addAttribute("totalFines", totalFines);
        
        // Today's summary statistics
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = LocalDateTime.of(today, LocalTime.MIDNIGHT);
        LocalDateTime endOfDay = LocalDateTime.of(today, LocalTime.MAX);
        
        List<BorrowRecord> allBorrows = borrowService.findAll();
        
        // Count borrows created today
        long todayBorrows = allBorrows.stream()
                .filter(b -> b.getBorrowDate() != null)
                .filter(b -> b.getBorrowDate().isAfter(startOfDay.minusSeconds(1)) && b.getBorrowDate().isBefore(endOfDay.plusSeconds(1)))
                .count();
        
        // Count returns processed today (status = RETURNED and return date is today)
        long todayReturns = allBorrows.stream()
                .filter(b -> b.getReturnDate() != null)
                .filter(b -> b.getReturnDate().isAfter(startOfDay.minusSeconds(1)) && b.getReturnDate().isBefore(endOfDay.plusSeconds(1)))
                .count();
        
        // Count overdue borrows (not returned and due date has passed)
        long overdueCount = allBorrows.stream()
                .filter(b -> b.getReturnDate() == null)
                .filter(b -> b.getDueDate() != null && b.getDueDate().toLocalDate().isBefore(today))
                .count();
        
        model.addAttribute("todayBorrows", todayBorrows);
        model.addAttribute("todayReturns", todayReturns);
        model.addAttribute("overdueCount", overdueCount);
        
        // Check if current user is admin
        boolean isAdmin = false;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            isAdmin = true;
        }
        model.addAttribute("isAdmin", isAdmin);

        return "dashboard";
    }

    @GetMapping("/admin/books")
    public String listBooks(Model model, 
            @RequestParam(required = false) Long lastId, 
            @RequestParam(defaultValue = "20") int limit, 
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String sort,
            @RequestParam(defaultValue = "desc") String order) {
        logger.info("Listing books with lastId={}, limit={}, search={}, status={}, sort={}, order={}", lastId, limit, search, status, sort, order);
        try {
            List<Book> books;
            long lastBookId = 0;
            boolean hasMore = false;
            
            // Get books based on search and status
            if (search.isEmpty() && status.isEmpty()) {
                books = bookService.findBooksAfterId(lastId, limit + 1);
            } else if (!search.isEmpty()) {
                books = bookService.searchBooksAfterId(search, lastId, limit + 1);
                // Apply status filter to search results
                if (!status.isEmpty()) {
                    books = filterBooksByStatus(books, status);
                }
            } else {
                // Status filter only
                List<Book> allBooks = bookService.findBooksAfterId(lastId, limit + 1);
                books = filterBooksByStatus(allBooks, status);
            }
            
            // Apply sorting if specified
            if (!sort.isEmpty()) {
                boolean ascending = "asc".equals(order);
                books = bookService.sortBooks(books, sort, ascending);
            }
            
            // Check if there are more results
            if (books.size() > limit) {
                hasMore = true;
                books = books.subList(0, limit);
            }
            
            // Get the last book ID for next page
            if (!books.isEmpty()) {
                lastBookId = books.get(books.size() - 1).getId();
            }
            
            model.addAttribute("books", books);
            model.addAttribute("lastId", lastBookId);
            model.addAttribute("hasMore", hasMore);
            model.addAttribute("limit", limit);
            model.addAttribute("search", search);
            model.addAttribute("status", status);
            model.addAttribute("sort", sort);
            model.addAttribute("order", order);
            model.addAttribute("entityClass", Book.class);
            logger.info("Returning {} books, hasMore={}", books.size(), hasMore);
            return "admin/books";
        } catch (Exception e) {
            logger.error("Error listing books", e);
            throw new RuntimeException("Failed to load books: " + e.getMessage(), e);
        }
    }
    
    /**
     * Filter books by status - handles both circulation and publication status
     */
    private List<Book> filterBooksByStatus(List<Book> books, String status) {
        // Circulation statuses: AVAILABLE, BORROWED, LOST, MAINTENANCE
        // Publication statuses: DRAFT, PENDING, PUBLISHED, ARCHIVED
        return books.stream()
            .filter(b -> {
                // Check circulation status
                if ("AVAILABLE".equals(status) || "BORROWED".equals(status) || 
                    "LOST".equals(status) || "MAINTENANCE".equals(status)) {
                    return status.equals(b.getCirculationStatus());
                }
                // Check publication status (enum comparison)
                if ("DRAFT".equals(status) || "PENDING".equals(status) || 
                    "PUBLISHED".equals(status) || "ARCHIVED".equals(status)) {
                    return b.getPublicationStatus() != null && 
                           status.equals(b.getPublicationStatus().name());
                }
                return true; // No filter applied
            })
            .collect(Collectors.toList());
    }

    @GetMapping("/admin/books/new")
    public String newBookForm(Model model) {
        logger.info("Displaying new book form");
        Book book = new Book();
        List<Category> categories = categoryService.findAll();
        // Get available images for thumbnail selection
        List<FileResource> availableImages = fileResourceService.getFilesByType(FileResource.FileType.IMAGE);
        model.addAttribute("book", book);
        model.addAttribute("categories", categories);
        model.addAttribute("availableImages", availableImages);
        return "admin/book-form";
    }

    @PostMapping("/admin/books")
    public String saveBook(
            @ModelAttribute Book book,
            @RequestParam(value = "thumbnailIds", required = false) List<Long> thumbnailIds,
            @RequestParam(value = "thumbnailFiles", required = false) List<MultipartFile> thumbnailFiles,
            @RequestParam(value = "thumbnailFolder", required = false, defaultValue = "library-thumbnails") String thumbnailFolder,
            RedirectAttributes redirectAttributes) {
        logger.info("Saving book: {}", book.getTitle());
        try {
            // Auto-generate Book Code with format: BKN-[YYYY]-[XXXX]
            String year = String.valueOf(java.time.Year.now().getValue());
            String randomNum = String.format("%04d", (int)(Math.random() * 10000));
            String bookCode = "BKN-" + year + "-" + randomNum;
            book.setBookCode(bookCode);
            logger.info("Generated Book Code: {}", bookCode);
            
            // Auto-generate ISBN with format: 978-0-XXXX-XXXX-X
            String isbnGroup = "978";
            String isbnPublisher = "0";
            String isbnTitle = String.format("%04d", (int)(Math.random() * 10000));
            String isbnItem = String.format("%04d", (int)(Math.random() * 10000));
            String isbn = isbnGroup + "-" + isbnPublisher + "-" + isbnTitle + "-" + isbnItem;
            book.setIsbn(isbn);
            logger.info("Generated ISBN: {}", isbn);
            
            // Save book first to get ID
            book = bookService.save(book);
            
            // Handle thumbnails
            Set<FileResource> thumbnails = new HashSet<>();
            
            // Add selected images from Cloudinary
            if (thumbnailIds != null) {
                for (Long fileId : thumbnailIds) {
                    FileResource file = fileResourceService.getFileById(fileId).orElse(null);
                    if (file != null) {
                        thumbnails.add(file);
                    }
                }
            }
            
            // Upload new files to Cloudinary
            if (thumbnailFiles != null) {
                for (MultipartFile file : thumbnailFiles) {
                    if (!file.isEmpty()) {
                        try {
                            FileResource savedFile = fileResourceService.uploadFileToCloudinary(
                                file, 
                                file.getOriginalFilename(), 
                                "Book thumbnail",
                                FileResource.FileType.IMAGE,
                                "book-thumbnails",
                                "book-" + book.getId(),
                                thumbnailFolder
                            );
                            thumbnails.add(savedFile);
                            logger.info("Uploaded thumbnail: {}", savedFile.getName());
                        } catch (Exception e) {
                            logger.error("Error uploading thumbnail: {}", e.getMessage());
                        }
                    }
                }
            }
            
            // Associate thumbnails with book
            book.setThumbnails(thumbnails);
            bookService.save(book);
            
            logger.info("Book saved successfully with Book Code: {} and ISBN: {}", book.getBookCode(), book.getIsbn());
            redirectAttributes.addFlashAttribute("success", "Create successful!");
            return "redirect:/admin/books";
        } catch (Exception e) {
            logger.error("Error saving book", e);
            redirectAttributes.addFlashAttribute("error", "Create failed: " + e.getMessage());
            return "redirect:/admin/books/new";
        }
    }

    @GetMapping("/admin/books/edit/{bookCode}")
    public String editBookForm(@PathVariable String bookCode, Model model, RedirectAttributes redirectAttributes) {
        logger.info("Editing book with Book Code: {}", bookCode);
        try {
            Book book = bookService.findByBookCode(bookCode);
            if (book == null) {
                logger.error("Book with Book Code {} not found for editing", bookCode);
                redirectAttributes.addFlashAttribute("error", "Book not found!");
                return "redirect:/admin/books";
            }
            List<Category> categories = categoryService.findAll();
            // Get available images for thumbnail selection
            List<FileResource> availableImages = fileResourceService.getFilesByType(FileResource.FileType.IMAGE);
            model.addAttribute("book", book);
            model.addAttribute("categories", categories);
            model.addAttribute("availableImages", availableImages);
            return "admin/book-form";
        } catch (Exception e) {
            logger.error("Error loading book for editing", e);
            redirectAttributes.addFlashAttribute("error", "Load failed: " + e.getMessage());
            return "redirect:/admin/books";
        }
    }

    @GetMapping("/admin/books/view/{bookCode}")
    public String viewBook(@PathVariable String bookCode, Model model, RedirectAttributes redirectAttributes) {
        logger.info("Viewing book with Book Code: {}", bookCode);
        try {
            Book book = bookService.findByBookCode(bookCode);
            if (book == null) {
                logger.error("Book with Book Code {} not found", bookCode);
                redirectAttributes.addFlashAttribute("error", "Book not found!");
                return "redirect:/admin/books";
            }
            model.addAttribute("book", book);
            return "admin/book-view";
        } catch (Exception e) {
            logger.error("Error viewing book", e);
            redirectAttributes.addFlashAttribute("error", "Load failed: " + e.getMessage());
            return "redirect:/admin/books";
        }
    }

    @PostMapping("/admin/books/edit/{bookCode}")
    public String updateBook(@PathVariable String bookCode, @ModelAttribute Book book, RedirectAttributes redirectAttributes) {
        logger.info("Updating book with Book Code: {}", bookCode);
        try {
            Book existingBook = bookService.findByBookCode(bookCode);
            if (existingBook == null) {
                redirectAttributes.addFlashAttribute("error", "Book not found");
                return "redirect:/admin/books";
            }
            
            book.setId(existingBook.getId());
            book.setBookCode(bookCode);
            bookService.save(book);
            logger.info("Book updated successfully");
            redirectAttributes.addFlashAttribute("success", "Update successful!");
            return "redirect:/admin/books";
        } catch (Exception e) {
            logger.error("Error updating book", e);
            redirectAttributes.addFlashAttribute("error", "Update failed: " + e.getMessage());
            return "redirect:/admin/books/edit/" + bookCode;
        }
    }

    @GetMapping("/admin/books/delete/{bookCode}")
    public String deleteBook(@PathVariable String bookCode, RedirectAttributes redirectAttributes) {
        logger.info("Deleting book with Book Code: {}", bookCode);
        try {
            Book book = bookService.findByBookCode(bookCode);
            if (book != null) {
                bookService.deleteById(book.getId());
                logger.info("Book deleted successfully");
                redirectAttributes.addFlashAttribute("success", "Delete successful!");
            } else {
                redirectAttributes.addFlashAttribute("error", "Book not found");
            }
        } catch (Exception e) {
            logger.error("Error deleting book", e);
            redirectAttributes.addFlashAttribute("error", "Delete failed: " + e.getMessage());
        }
        return "redirect:/admin/books";
    }

    @GetMapping("/admin/readers")
    public String listReaders(Model model, 
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String sort,
            @RequestParam(defaultValue = "desc") String order,
            @RequestParam(defaultValue = "0") int page, 
            @RequestParam(defaultValue = "10") int size) {
        logger.info("Listing readers with search='{}', status='{}', sort='{}', order='{}', page={}, size={}", search, status, sort, order, page, size);
        Pageable pageable = PageRequest.of(page, size);
        Page<Reader> readerPage;
        
        if (search.isEmpty()) {
            readerPage = readerService.findAll(pageable);
        } else {
            readerPage = readerService.findByNameContainingOrEmailContaining(search, search, pageable);
        }
        
        List<Reader> readers = readerPage.getContent();
        
        // Apply status filter
        if (!status.isEmpty()) {
            readers = readers.stream()
                .filter(r -> {
                    String readerStatus = r.getStatus();
                    // Treat null status as ACTIVE
                    if (readerStatus == null) {
                        readerStatus = "ACTIVE";
                    }
                    return status.equals(readerStatus);
                })
                .collect(Collectors.toList());
        }
        
        // Apply sorting
        if (!sort.isEmpty()) {
            Comparator<Reader> comparator = null;
            switch (sort.toLowerCase()) {
                case "name":
                    comparator = Comparator.comparing(Reader::getName, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                case "email":
                    comparator = Comparator.comparing(Reader::getEmail, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                case "phone":
                    comparator = Comparator.comparing(Reader::getPhone, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                default:
                    comparator = Comparator.comparing(Reader::getId);
            }
            
            if ("asc".equals(order)) {
                comparator = comparator.reversed();
            }
            
            readers = readers.stream().sorted(comparator).collect(Collectors.toList());
        }

        model.addAttribute("readers", readers);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", readerPage.getTotalPages());
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);
        model.addAttribute("order", order);
        model.addAttribute("entityClass", Reader.class);
        return "admin/readers";
    }

    @GetMapping("/admin/readers/view/{id}")
    public String viewReader(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        logger.info("Viewing reader with ID: {}", id);
        try {
            Reader reader = readerService.findById(id);
            if (reader == null) {
                logger.error("Reader with ID {} not found", id);
                redirectAttributes.addFlashAttribute("error", "Reader not found!");
                return "redirect:/admin/readers";
            }
            model.addAttribute("reader", reader);
            return "admin/reader-view";
        } catch (Exception e) {
            logger.error("Error viewing reader", e);
            redirectAttributes.addFlashAttribute("error", "Load failed: " + e.getMessage());
            return "redirect:/admin/readers";
        }
    }

    @GetMapping("/admin/readers/new")
    public String newReaderForm(Model model) {
        logger.info("Displaying new reader form");
        Reader reader = new Reader();
        model.addAttribute("reader", reader);
        return "admin/reader-form";
    }

    @PostMapping("/admin/readers")
    public String saveReader(@ModelAttribute Reader reader, RedirectAttributes redirectAttributes) {
        logger.info("Saving reader: {}", reader.getName());
        try {
            // Auto-generate User Code with format: USR-[YYYY]-[XXXX]
            String year = String.valueOf(java.time.Year.now().getValue());
            String randomNum = String.format("%04d", (int)(Math.random() * 10000));
            String userCode = "USR-" + year + "-" + randomNum;
            reader.setUserCode(userCode);
            logger.info("Generated User Code: {}", userCode);
            
            // Auto-generate Membership Number with format: MBR-[YYYY]-[XXXX]
            String membershipNum = "MBR-" + year + "-" + randomNum;
            reader.setMembershipNumber(membershipNum);
            logger.info("Generated Membership Number: {}", membershipNum);
            
            // Set default values
            if (reader.getStatus() == null) {
                reader.setStatus("ACTIVE");
            }
            if (reader.getMaxBooksAllowed() == null) {
                reader.setMaxBooksAllowed(5);
            }
            if (reader.getCurrentBooksCount() == null) {
                reader.setCurrentBooksCount(0);
            }
            if (reader.getFines() == null) {
                reader.setFines(0.0);
            }
            
            // Set membership start date to today if not set
            if (reader.getMembershipStartDate() == null) {
                reader.setMembershipStartDate(java.time.LocalDate.now());
            }
            
            // Set membership expiry date to 1 year from now if not set
            if (reader.getMembershipExpiryDate() == null) {
                reader.setMembershipExpiryDate(java.time.LocalDate.now().plusYears(1));
            }
            
            readerService.save(reader);
            logger.info("Reader saved successfully with User Code: {} and Membership Number: {}", reader.getUserCode(), reader.getMembershipNumber());
            redirectAttributes.addFlashAttribute("success", "Create successful!");
            return "redirect:/admin/readers";
        } catch (Exception e) {
            logger.error("Error saving reader", e);
            redirectAttributes.addFlashAttribute("error", "Create failed: " + e.getMessage());
            return "redirect:/admin/readers/new";
        }
    }

    @GetMapping("/admin/readers/edit/{id}")
    public String editReaderForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        logger.info("Editing reader with ID: {}", id);
        try {
            Reader reader = readerService.findById(id);
            if (reader == null) {
                logger.error("Reader with ID {} not found for editing", id);
                redirectAttributes.addFlashAttribute("error", "Reader not found!");
                return "redirect:/admin/readers";
            }
            model.addAttribute("reader", reader);
            return "admin/reader-form";
        } catch (Exception e) {
            logger.error("Error loading reader for editing", e);
            redirectAttributes.addFlashAttribute("error", "Load failed: " + e.getMessage());
            return "redirect:/admin/readers";
        }
    }

    @PostMapping("/admin/readers/edit/{id}")
    public String updateReader(@PathVariable Long id, @ModelAttribute Reader reader, RedirectAttributes redirectAttributes) {
        logger.info("Updating reader with ID: {}", id);
        try {
            Reader existingReader = readerService.findById(id);
            if (existingReader == null) {
                redirectAttributes.addFlashAttribute("error", "Reader not found");
                return "redirect:/admin/readers";
            }
            
            // Keep the original userCode and membershipNumber
            reader.setUserCode(existingReader.getUserCode());
            reader.setMembershipNumber(existingReader.getMembershipNumber());
            reader.setId(id);
            
            readerService.save(reader);
            logger.info("Reader updated successfully");
            redirectAttributes.addFlashAttribute("success", "Update successful!");
            return "redirect:/admin/readers";
        } catch (Exception e) {
            logger.error("Error updating reader", e);
            redirectAttributes.addFlashAttribute("error", "Update failed: " + e.getMessage());
            return "redirect:/admin/readers/edit/" + id;
        }
    }

    @GetMapping("/admin/readers/delete/{id}")
    public String deleteReader(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        logger.info("Deleting reader with ID: {}", id);
        try {
            Reader reader = readerService.findById(id);
            if (reader != null) {
                readerService.deleteById(id);
                logger.info("Reader deleted successfully");
                redirectAttributes.addFlashAttribute("success", "Delete successful!");
            } else {
                redirectAttributes.addFlashAttribute("error", "Reader not found");
            }
        } catch (Exception e) {
            logger.error("Error deleting reader", e);
            redirectAttributes.addFlashAttribute("error", "Delete failed: " + e.getMessage());
        }
        return "redirect:/admin/readers";
    }

    @GetMapping("/admin")
    public String adminDashboard(Model model) {
        // Statistics for admin
        long totalBooks = bookService.findAll().size();
        long totalReaders = readerService.findAll().size();
        long totalBorrows = borrowService.findAll().size();
        long totalRoles = roleService.findAll().size();

        model.addAttribute("totalBooks", totalBooks);
        model.addAttribute("totalReaders", totalReaders);
        model.addAttribute("totalBorrows", totalBorrows);
        model.addAttribute("totalRoles", totalRoles);
        return "admin/dashboard";
    }
}
