package com.example.library.repository;

import com.example.library.entity.FileResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FileResourceRepository extends JpaRepository<FileResource, Long> {
    List<FileResource> findByActiveTrue();

    List<FileResource> findByTypeAndActiveTrue(FileResource.FileType type);

    List<FileResource> findByCategoryAndActiveTrue(String category);

    List<FileResource> findByTypeAndCategoryAndActiveTrue(FileResource.FileType type, String category);

    List<FileResource> findByNameContainingIgnoreCaseAndActiveTrue(String name);

    List<FileResource> findByTagsContainingIgnoreCaseAndActiveTrue(String tags);

    List<FileResource> findByIsLocalFalse();
}
