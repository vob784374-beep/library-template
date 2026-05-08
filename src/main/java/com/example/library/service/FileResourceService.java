package com.example.library.service;

import com.example.library.entity.FileResource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

public interface FileResourceService {
    List<FileResource> getAllActiveFiles();

    List<FileResource> getFilesByType(FileResource.FileType type);

    List<FileResource> getFilesByCategory(String category);

    Optional<FileResource> getFileById(Long id);

    FileResource saveFile(FileResource fileResource);

    FileResource uploadFile(MultipartFile file, String name, String description, FileResource.FileType type, String category, String tags);

    FileResource saveFileFromUrl(String url, String name, String description, FileResource.FileType type, String category, String tags);

    FileResource uploadFileFromUrl(String url, String name, String description, FileResource.FileType type, String category, String tags);

    FileResource uploadFileToCloudinary(MultipartFile file, String name, String description, FileResource.FileType type, String category, String tags, String folder);

    FileResource updateFile(Long id, FileResource fileDetails);

    void deleteFile(Long id);

    void deactivateFile(Long id);

    List<FileResource> searchFiles(String query);

    List<FileResource> getFilesByTypeAndCategory(FileResource.FileType type, String category);

    FileResource processFileSelection(MultipartFile file, Long existingFileId, String name, String description, FileResource.FileType type, String category, String tags);

    // Cloudinary Folder Management
    java.util.Set<String> getCloudinaryFolders();

    void createCloudinaryFolder(String folderName);
    
    void deleteCloudinaryFolder(String folderPath);
}
