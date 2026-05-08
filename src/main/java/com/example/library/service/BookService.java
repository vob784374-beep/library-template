package com.example.library.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.example.library.entity.Book;

public interface BookService {

    List<Book> findAll();

    Page<Book> findAll(Pageable pageable);

    Page<Book> findByTitleContainingOrAuthorContaining(String title, String author, Pageable pageable);

    Book findById(Long id);

    Book save(Book book);

    void deleteById(Long id);

    long count();

    List<Book> findBooksAfterId(Long lastId, int limit);

    List<Book> searchBooksAfterId(String search, Long lastId, int limit);

    Book findByBookCode(String bookCode);
    
    Page<Book> findRecentAvailablePublishedBooks(Pageable pageable);
    
    List<Book> sortBooks(List<Book> books, String sortBy, boolean ascending);
}
