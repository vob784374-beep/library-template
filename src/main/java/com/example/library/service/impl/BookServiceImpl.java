package com.example.library.service.impl;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.example.library.entity.Book;
import com.example.library.repository.BookRepository;
import com.example.library.service.BookService;

@Service
public class BookServiceImpl implements BookService {

    @Autowired
    private BookRepository bookRepository;

    @Override
    public List<Book> findAll() {
        return bookRepository.findAll();
    }

    @Override
    public Page<Book> findAll(Pageable pageable) {
        return bookRepository.findAll(pageable);
    }

    @Override
    public Page<Book> findByTitleContainingOrAuthorContaining(String title, String author, Pageable pageable) {
        return bookRepository.findByTitleContainingOrAuthorContaining(title, author, pageable);
    }

    @Override
    public Book findById(Long id) {
        return bookRepository.findById(id).orElse(null);
    }

    @Override
    public Book save(Book book) {
        return bookRepository.save(book);
    }

    @Override
    public void deleteById(Long id) {
        bookRepository.deleteById(id);
    }

    @Override
    public long count() {
        return bookRepository.count();
    }

    @Override
    public List<Book> findBooksAfterId(Long lastId, int limit) {
        if (lastId == null || lastId == 0) {
            return bookRepository.findFirst20ByOrderByIdAsc();
        }
        return bookRepository.findBooksAfterId(lastId, org.springframework.data.domain.PageRequest.of(0, limit));
    }

    @Override
    public List<Book> searchBooksAfterId(String search, Long lastId, int limit) {
        if (lastId == null || lastId == 0) {
            return bookRepository.findByTitleContainingOrAuthorContaining(search, search, org.springframework.data.domain.PageRequest.of(0, limit)).getContent();
        }
        return bookRepository.searchBooksAfterId(search, lastId, org.springframework.data.domain.PageRequest.of(0, limit));
    }

    @Override
    public Book findByBookCode(String bookCode) {
        return bookRepository.findByBookCode(bookCode);
    }
    
    @Override
    public Page<Book> findRecentAvailablePublishedBooks(Pageable pageable) {
        return bookRepository.findRecentAvailablePublishedBooks(pageable);
    }
    
    @Override
    public List<Book> sortBooks(List<Book> books, String sortBy, boolean ascending) {
        Comparator<Book> comparator = null;
        
        switch (sortBy.toLowerCase()) {
            case "title":
                comparator = Comparator.comparing(Book::getTitle, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case "author":
                comparator = Comparator.comparing(Book::getAuthor, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case "date":
                comparator = Comparator.comparing(Book::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case "createdat":
                comparator = Comparator.comparing(Book::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            default:
                comparator = Comparator.comparing(Book::getId);
        }
        
        if (!ascending) {
            comparator = comparator.reversed();
        }
        
        return books.stream().sorted(comparator).collect(Collectors.toList());
    }
}
