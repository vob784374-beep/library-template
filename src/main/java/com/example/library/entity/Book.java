package com.example.library.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.JoinTable;
import javax.persistence.ManyToMany;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.example.library.entity.Category;
import com.example.library.entity.FileResource;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "books")
public class Book {

    public enum BookStatus {
        DRAFT,       // Draft, internal only
        PENDING,     // Pending publication approval
        PUBLISHED,   // Published, visible to users
        ARCHIVED     // Archived / discontinued
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String author;
    private String isbn;
    private String bookCode;
    @Column(name = "image_path")
    private String imagePath; // Kept for backward compatibility, use thumbnails instead
    
    // Book thumbnails - multiple images from FileResource
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "book_thumbnails",
        joinColumns = @JoinColumn(name = "book_id"),
        inverseJoinColumns = @JoinColumn(name = "file_resource_id")
    )
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler", "books"})
    private Set<FileResource> thumbnails = new HashSet<>();
    
    // Additional publication info
    private String publisher;
    private Integer publicationYear;
    private Integer edition;
    private String language;
    private Integer pages;
    private String description;
    
    // Location and management status
    private String shelfLocation;  // Shelf position
    
    // Circulation status (AVAILABLE, BORROWED, LOST, MAINTENANCE) - for borrow management
    private String circulationStatus = "AVAILABLE";
    
    // Publication status (DRAFT, PENDING, PUBLISHED, ARCHIVED) - for content management
    @Enumerated(EnumType.STRING)
    private BookStatus publicationStatus = BookStatus.DRAFT;
    
    private Integer totalCopies;   // Total copies
    private Integer availableCopies; // Available copies
    
    // System management info
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime publishedAt;
    private Long createdBy;  // Creator
    private Long approvedBy; // Approver
    
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "book_categories",
        joinColumns = @JoinColumn(name = "book_id"),
        inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler", "books"})
    private Set<Category> categories = new HashSet<>();

    public Book() {}

    public Book(String title, String author, String isbn) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getBookCode() {
        return bookCode;
    }

    public void setBookCode(String bookCode) {
        this.bookCode = bookCode;
    }
    
    // New fields getters and setters
    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public Integer getEdition() {
        return edition;
    }

    public void setEdition(Integer edition) {
        this.edition = edition;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public void setShelfLocation(String shelfLocation) {
        this.shelfLocation = shelfLocation;
    }

    public String getCirculationStatus() {
        return circulationStatus;
    }

    public void setCirculationStatus(String circulationStatus) {
        this.circulationStatus = circulationStatus;
    }

    public BookStatus getPublicationStatus() {
        return publicationStatus;
    }

    public void setPublicationStatus(BookStatus publicationStatus) {
        this.publicationStatus = publicationStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }

    public Long getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(Long approvedBy) {
        this.approvedBy = approvedBy;
    }

    public Integer getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(Integer totalCopies) {
        this.totalCopies = totalCopies;
    }

    public Integer getAvailableCopies() {
        return availableCopies;
    }

    public void setAvailableCopies(Integer availableCopies) {
        this.availableCopies = availableCopies;
    }

    public Set<Category> getCategories() {
        return categories;
    }

    public void setCategories(Set<Category> categories) {
        this.categories = categories;
    }

    public void addCategory(Category category) {
        this.categories.add(category);
    }

    public void removeCategory(Category category) {
        this.categories.remove(category);
    }

    // Thumbnail management
    public Set<FileResource> getThumbnails() {
        return thumbnails;
    }

    public void setThumbnails(Set<FileResource> thumbnails) {
        this.thumbnails = thumbnails;
    }

    public void addThumbnail(FileResource fileResource) {
        this.thumbnails.add(fileResource);
    }

    public void removeThumbnail(FileResource fileResource) {
        this.thumbnails.remove(fileResource);
    }
}
