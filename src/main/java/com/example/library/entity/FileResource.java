package com.example.library.entity;

import javax.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "file_resources")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileResource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FileType type;

    @Column(nullable = false)
    private String fileName;

    @Column
    private String contentType;

    @Column
    private Long fileSize;

    @Column
    private String storagePath;

    @Column
    private String externalUrl;

    @Column(nullable = false)
    private Boolean isLocal = true;

    @Column
    private String category;

    @Column
    private String tags;

    @Column(name = "active", nullable = false)
    private Boolean active = true;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    @Column
    private String createdBy;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Books that use this file as thumbnail
    @ManyToMany(mappedBy = "thumbnails", fetch = FetchType.LAZY)
    private Set<Book> books = new HashSet<>();

    public enum FileType {
        PDF,
        IMAGE,
        DOCUMENT,
        VIDEO,
        AUDIO,
        OTHER
    }
}
