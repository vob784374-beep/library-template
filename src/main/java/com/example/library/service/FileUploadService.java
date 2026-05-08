package com.example.library.service;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.library.utils.DateTimeUtils;
import com.example.library.utils.FileUtils;

@Service
public class FileUploadService {

    private static final Logger logger = LoggerFactory.getLogger(FileUploadService.class);
    private static final String UPLOAD_DIR = "src/main/resources/static/images/books/";
    private static final String AVATARS_UPLOAD_DIR = "src/main/resources/static/images/avatars/";

    public String uploadImage(MultipartFile file, Long bookId) throws IOException, IllegalArgumentException {
        if (file.isEmpty()) {
            return null;
        }

        // Validate image file using utility
        FileUtils.validateImageFile(file);

        // Create upload directory if it doesn't exist
        Path uploadPath = Paths.get(UPLOAD_DIR);
        FileUtils.createDirectoriesIfNotExist(uploadPath);

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String fileExtension = FileUtils.getFileExtension(originalFilename);
        String fileName = bookId + "_" + DateTimeUtils.getTimestampForFilename() + "." + fileExtension;

        // Save file
        Path filePath = uploadPath.resolve(fileName);
        FileUtils.saveFile(file, filePath);

        logger.info("Image uploaded successfully: {} ({}x{} pixels, {} bytes)",
                   fileName, FileUtils.getImageDimensions(filePath), file.getSize());

        // Return relative path for web access
        return "/images/books/" + fileName;
    }

    public String uploadAvatar(MultipartFile file, Long userId) throws IOException, IllegalArgumentException {
        if (file.isEmpty()) {
            return null;
        }

        // Validate image file using utility
        FileUtils.validateImageFile(file);

        // Create upload directory if it doesn't exist
        Path uploadPath = Paths.get(AVATARS_UPLOAD_DIR);
        FileUtils.createDirectoriesIfNotExist(uploadPath);

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String fileExtension = FileUtils.getFileExtension(originalFilename);
        String fileName = userId + "_" + DateTimeUtils.getTimestampForFilename() + "." + fileExtension;

        // Save file
        Path filePath = uploadPath.resolve(fileName);
        FileUtils.saveFile(file, filePath);

        logger.info("Avatar uploaded successfully: {} ({}x{} pixels, {} bytes)",
                   fileName, FileUtils.getImageDimensions(filePath), file.getSize());

        // Return relative path for web access
        return "/images/avatars/" + fileName;
    }

    public void deleteImage(String imagePath) {
        if (imagePath != null && !imagePath.isEmpty()) {
            // Remove the web path prefix to get filesystem path
            String fileName = imagePath.replace("/images/books/", "");
            Path filePath = Paths.get(UPLOAD_DIR).resolve(fileName);
            if (FileUtils.deleteFileIfExists(filePath)) {
                logger.info("Image deleted successfully: {}", fileName);
            } else {
                logger.warn("Failed to delete image: {}", fileName);
            }
        }
    }

    public void deleteAvatar(String avatarPath) {
        if (avatarPath != null && !avatarPath.isEmpty()) {
            // Remove the web path prefix to get filesystem path
            String fileName = avatarPath.replace("/images/avatars/", "");
            Path filePath = Paths.get(AVATARS_UPLOAD_DIR).resolve(fileName);
            if (FileUtils.deleteFileIfExists(filePath)) {
                logger.info("Avatar deleted successfully: {}", fileName);
            } else {
                logger.warn("Failed to delete avatar: {}", fileName);
            }
        }
    }
}
