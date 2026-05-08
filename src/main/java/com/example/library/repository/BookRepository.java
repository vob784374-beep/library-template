package com.example.library.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.library.entity.Book;
import java.util.List;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    Page<Book> findByTitleContainingOrAuthorContaining(String title, String author, Pageable pageable);

    List<Book> findFirst20ByOrderByIdAsc();
    
    List<Book> findByCirculationStatus(String circulationStatus);
    
    @Query("SELECT b FROM Book b WHERE b.id > :lastId ORDER BY b.id ASC")
    List<Book> findBooksAfterId(@Param("lastId") Long lastId, Pageable pageable);
    
    @Query("SELECT b FROM Book b WHERE (b.title LIKE %:search% OR b.author LIKE %:search%) AND b.id > :lastId ORDER BY b.id ASC")
    List<Book> searchBooksAfterId(@Param("search") String search, @Param("lastId") Long lastId, Pageable pageable);
    
    Book findByBookCode(String bookCode);
    
    @Query(value = "SELECT COUNT(*) FROM book_categories WHERE category_id = :categoryId", nativeQuery = true)
    Long countByCategoryId(@Param("categoryId") Long categoryId);
    
    @Query("SELECT b FROM Book b WHERE b.publicationStatus = 'PUBLISHED' AND b.circulationStatus = 'AVAILABLE' ORDER BY b.createdAt DESC")
    Page<Book> findRecentAvailablePublishedBooks(Pageable pageable);
}
