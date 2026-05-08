package com.example.library.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.library.entity.Book;
import com.example.library.entity.BorrowRecord;
import com.example.library.entity.Category;
import com.example.library.entity.Reader;
import com.example.library.service.BookService;
import com.example.library.service.BorrowService;
import com.example.library.service.CategoryService;
import org.springframework.security.access.prepost.PreAuthorize;
import com.example.library.service.ReaderService;
import com.example.library.utils.DateTimeUtils;

@Controller
@RequestMapping("/admin/reports")
public class ReportController {

    private static final Logger logger = LoggerFactory.getLogger(ReportController.class);

    @Autowired
    private BorrowService borrowService;

    @Autowired
    private BookService bookService;

    @Autowired
    private ReaderService readerService;

    @Autowired
    private CategoryService categoryService;

    @GetMapping
    public String reports(Model model) {
        logger.info("Generating library reports and analytics");

        // ============ BASIC DATA ============
        List<BorrowRecord> allBorrows = borrowService.findAll();
        List<Book> allBooks = bookService.findAll();
        List<Reader> allReaders = readerService.findAll();
        List<Category> allCategories = categoryService.findAll();

        // ============ REPORTS DATA ============
        List<BorrowRecord> overdueBorrows = allBorrows.stream()
            .filter(borrow -> borrow.getReturnDate() == null || DateTimeUtils.isOverdue(borrow.getReturnDate().toLocalDate()))
            .collect(Collectors.toList());

        // Monthly borrow statistics
        Map<String, Long> monthlyBorrows = allBorrows.stream()
            .collect(Collectors.groupingBy(
                borrow -> DateTimeUtils.formatMonthYear(borrow.getBorrowDate().toLocalDate()),
                Collectors.counting()
            ));

        // ============ ANALYTICS DATA ============
        // Basic statistics
        model.addAttribute("totalBooks", allBooks.size());
        model.addAttribute("totalReaders", allReaders.size());
        model.addAttribute("totalBorrows", allBorrows.size());

        // Available and borrowed books
        long availableBooks = allBooks.stream().filter(b -> b.getAvailableCopies() != null && b.getAvailableCopies() > 0).count();
        long borrowedBooks = allBorrows.stream().filter(b -> b.getReturnDate() == null || DateTimeUtils.isOverdue(b.getReturnDate().toLocalDate())).count();
        model.addAttribute("availableBooks", availableBooks);
        model.addAttribute("borrowedBooks", borrowedBooks);
        model.addAttribute("overdueBorrows", overdueBorrows.size());

        // Reader activity (top readers)
        Map<String, Long> readerActivity = allBorrows.stream()
            .filter(borrow -> borrow.getReader() != null)
            .collect(Collectors.groupingBy(
                borrow -> borrow.getReader().getName(),
                Collectors.counting()
            ))
            .entrySet().stream()
            .sorted((e1, e2) -> Long.compare(e2.getValue(), e1.getValue()))
            .limit(10)
            .collect(Collectors.toMap(e -> e.getKey(), e -> e.getValue()));
        model.addAttribute("readerActivity", readerActivity);

        // Book popularity (top books)
        Map<String, Long> bookPopularity = allBorrows.stream()
            .filter(borrow -> borrow.getBook() != null)
            .collect(Collectors.groupingBy(
                borrow -> borrow.getBook().getTitle(),
                Collectors.counting()
            ))
            .entrySet().stream()
            .sorted((e1, e2) -> Long.compare(e2.getValue(), e1.getValue()))
            .limit(10)
            .collect(Collectors.toMap(e -> e.getKey(), e -> e.getValue()));
        model.addAttribute("bookPopularity", bookPopularity);

        // Category distribution
        Map<String, Long> categoryDistribution = allBooks.stream()
            .filter(book -> book.getCategories() != null && !book.getCategories().isEmpty())
            .flatMap(book -> book.getCategories().stream())
            .collect(Collectors.groupingBy(
                category -> category.getName(),
                Collectors.counting()
            ));
        model.addAttribute("categoryDistribution", categoryDistribution);

        // Monthly trends for charts
        Map<String, Long> monthlyTrends = allBorrows.stream()
            .collect(Collectors.groupingBy(
                borrow -> DateTimeUtils.formatMonthYear(borrow.getBorrowDate().toLocalDate()),
                Collectors.counting()
            ));
        model.addAttribute("monthlyTrends", monthlyTrends);

        // ============ REPORTS ATTRIBUTES ============
        model.addAttribute("allBorrows", allBorrows);
        model.addAttribute("overdueBorrowsList", overdueBorrows);
        model.addAttribute("monthlyBorrows", monthlyBorrows);

        logger.info("Library reports generated successfully with {} borrows, {} books, {} readers",
            allBorrows.size(), allBooks.size(), allReaders.size());

        return "admin/analytics";
    }

    @GetMapping("/analytics")
    public String analyticsRedirect() {
        return "redirect:/admin/reports";
    }
}
