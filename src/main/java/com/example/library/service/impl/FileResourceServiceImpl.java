package com.example.library.service.impl;

import com.example.library.entity.FileResource;
import com.example.library.repository.FileResourceRepository;
import com.example.library.service.CloudinaryService;
import com.example.library.service.FileResourceService;
import com.example.library.utils.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@Service
@Transactional
public class FileResourceServiceImpl implements FileResourceService {

    private static final Logger logger = LoggerFactory.getLogger(FileResourceServiceImpl.class);

    private final FileResourceRepository fileResourceRepository;
    private final FileUtils fileUtils;
    private final CloudinaryService cloudinaryService;

    @Autowired
    public FileResourceServiceImpl(FileResourceRepository fileResourceRepository, FileUtils fileUtils, CloudinaryService cloudinaryService) {
        this.fileResourceRepository = fileResourceRepository;
        this.fileUtils = fileUtils;
        this.cloudinaryService = cloudinaryService;
    }

    @Value("${app.upload.directory:uploads}")
    private String uploadDirectory;

    @Value("${app.upload.image.max-width:2048}")
    private int maxImageWidth;

    @Value("${app.upload.image.max-height:2048}")
    private int maxImageHeight;

    @Value("${app.upload.image.min-width:100}")
    private int minImageWidth;

    @Value("${app.upload.image.min-height:100}")
    private int minImageHeight;

    @Value("${app.upload.image.min-size:1024}")
    private long minImageSize; // in bytes (1KB)

    @Value("${app.upload.image.max-size:10485760}")
    private long maxImageSize; // in bytes (10MB)

    @Override
    public List<FileResource> getAllActiveFiles() {
        return fileResourceRepository.findByActiveTrue();
    }

    @Override
    public List<FileResource> getFilesByType(FileResource.FileType type) {
        return fileResourceRepository.findByTypeAndActiveTrue(type);
    }

    @Override
    public List<FileResource> getFilesByCategory(String category) {
        return fileResourceRepository.findByCategoryAndActiveTrue(category);
    }

    @Override
    public Optional<FileResource> getFileById(Long id) {
        return fileResourceRepository.findById(id);
    }

    @Override
    public FileResource saveFile(FileResource fileResource) {
        return fileResourceRepository.save(fileResource);
    }

    @Override
    public FileResource uploadFile(MultipartFile file, String name, String description,
                                    FileResource.FileType type, String category, String tags) {
        try {
            String originalFilename = file.getOriginalFilename();
            String extension = FileUtils.getFileExtension(originalFilename);
            
            // Create clean filename: sanitize original name + timestamp + extension
            String baseName = originalFilename != null ? originalFilename.substring(0, originalFilename.lastIndexOf('.')) : "file";
            // Sanitize: lowercase, replace spaces with hyphens, remove special chars
            String sanitizedName = baseName.toLowerCase()
                    .replaceAll("[^a-z0-9]", "-")
                    .replaceAll("-+", "-")
                    .replaceAll("^-|-$", "");
            // Add timestamp for uniqueness
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            String fileName = sanitizedName + "-" + timestamp + "." + extension;
            
            Path uploadPath = Paths.get(uploadDirectory);
            FileUtils.createDirectoriesIfNotExist(uploadPath);
            
            Path targetPath = uploadPath.resolve(fileName);
            FileUtils.saveFile(file, targetPath);
            
            String mimeType = file.getContentType();
            long fileSize = file.getSize();

            FileResource fileResource = new FileResource();
            fileResource.setName(name != null && !name.isEmpty() ? name : file.getOriginalFilename());
            fileResource.setDescription(description);
            fileResource.setType(type);
            fileResource.setCategory(category);
            fileResource.setStoragePath(targetPath.toString());
            fileResource.setFileName(fileName);
            fileResource.setContentType(mimeType);
            fileResource.setFileSize(fileSize);
            fileResource.setTags(tags);
            fileResource.setIsLocal(true);
            fileResource.setActive(true);
            fileResource.setCreatedAt(LocalDateTime.now());
            fileResource.setUpdatedAt(LocalDateTime.now());

            return fileResourceRepository.save(fileResource);
        } catch (IOException e) {
            logger.error("Error uploading file: {}", e.getMessage());
            throw new RuntimeException("Failed to upload file: " + e.getMessage(), e);
        }
    }

    @Override
    public FileResource uploadFileFromUrl(String url, String name, String description,
                                          FileResource.FileType type, String category, String tags) {
        try {
            // Download file from URL
            java.net.URL downloadUrl = new java.net.URL(url);
            java.net.HttpURLConnection connection = (java.net.HttpURLConnection) downloadUrl.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(30000);
            connection.setReadTimeout(30000);
            // Add browser-like headers to avoid 403 from some servers
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            connection.setRequestProperty("Accept", "*/*");
            connection.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
            connection.setRequestProperty("Connection", "keep-alive");
            connection.connect();

            if (connection.getResponseCode() != java.net.HttpURLConnection.HTTP_OK) {
                throw new RuntimeException("Failed to download file from URL: HTTP error code " + connection.getResponseCode());
            }

            String originalFilename = getFileNameFromUrl(url);
            String extension = FileUtils.getFileExtension(originalFilename);
            String fileName = UUID.randomUUID().toString() + "." + extension;

            Path uploadPath = Paths.get(uploadDirectory);
            FileUtils.createDirectoriesIfNotExist(uploadPath);

            Path targetPath = uploadPath.resolve(fileName);

            // Download and save file
            try (InputStream inputStream = connection.getInputStream()) {
                Files.copy(inputStream, targetPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

            String contentType = connection.getContentType() != null ? connection.getContentType() : determineMimeType(url);
            long fileSize = Files.size(targetPath);

            FileResource fileResource = new FileResource();
            fileResource.setName(name != null && !name.isEmpty() ? name : originalFilename);
            fileResource.setDescription(description);
            fileResource.setType(type);
            fileResource.setCategory(category);
            fileResource.setStoragePath(targetPath.toString());
            fileResource.setFileName(fileName);
            fileResource.setContentType(contentType);
            fileResource.setFileSize(fileSize);
            fileResource.setTags(tags);
            fileResource.setIsLocal(true);
            fileResource.setActive(true);
            fileResource.setCreatedAt(LocalDateTime.now());
            fileResource.setUpdatedAt(LocalDateTime.now());

            connection.disconnect();
            return fileResourceRepository.save(fileResource);
        } catch (IOException e) {
            logger.error("Error downloading file from URL: {}", e.getMessage());
            throw new RuntimeException("Failed to download file from URL: " + e.getMessage(), e);
        }
    }

    @Override
    public FileResource saveFileFromUrl(String url, String name, String description,
                                         FileResource.FileType type, String category, String tags) {
        FileResource fileResource = new FileResource();
        fileResource.setName(name);
        fileResource.setDescription(description);
        fileResource.setType(type);
        fileResource.setCategory(category);
        fileResource.setExternalUrl(url);
        fileResource.setIsLocal(false);
        fileResource.setFileName(name);
        fileResource.setContentType(determineMimeType(url));
        fileResource.setTags(tags);
        fileResource.setActive(true);
        fileResource.setCreatedAt(LocalDateTime.now());
        fileResource.setUpdatedAt(LocalDateTime.now());

        return fileResourceRepository.save(fileResource);
    }

    @Override
    public FileResource uploadFileToCloudinary(MultipartFile file, String name, String description,
                                                 FileResource.FileType type, String category, String tags, String folder) {
        // Upload file to Cloudinary using CloudinaryService with specified folder
        java.util.Map<String, Object> uploadResult = cloudinaryService.uploadFile(file, folder);

        String publicId = (String) uploadResult.get("public_id");
        String url = (String) uploadResult.get("secure_url");
        String format = (String) uploadResult.get("format");
        // Cloudinary returns Integer for bytes, need to convert to Long
        Object bytesObj = uploadResult.get("bytes");
        Long size = bytesObj != null ? ((Number) bytesObj).longValue() : null;
        String contentType = (String) uploadResult.get("resource_type");

        FileResource fileResource = new FileResource();
        fileResource.setName(name != null && !name.isEmpty() ? name : file.getOriginalFilename());
        fileResource.setDescription(description);
        fileResource.setType(type);
        fileResource.setCategory(category);
        fileResource.setExternalUrl(url);
        fileResource.setFileName(publicId + "." + format);
        fileResource.setContentType(contentType);
        fileResource.setFileSize(size);
            fileResource.setTags(tags);
            fileResource.setIsLocal(false);
            fileResource.setActive(true);
            fileResource.setCreatedAt(LocalDateTime.now());
            fileResource.setUpdatedAt(LocalDateTime.now());

            logger.info("File uploaded to Cloudinary successfully: {}", publicId);
            return fileResourceRepository.save(fileResource);
    }

    @Override
    public FileResource updateFile(Long id, FileResource fileDetails) {
        FileResource existingFile = fileResourceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found with id: " + id));

        existingFile.setName(fileDetails.getName());
        existingFile.setDescription(fileDetails.getDescription());
        existingFile.setType(fileDetails.getType());
        existingFile.setCategory(fileDetails.getCategory());
        existingFile.setTags(fileDetails.getTags());
        existingFile.setUpdatedAt(LocalDateTime.now());

        return fileResourceRepository.save(existingFile);
    }

    @Override
    public void deleteFile(Long id) {
        FileResource fileResource = fileResourceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found with id: " + id));

        // Delete from local storage if local file
        try {
            if (Boolean.TRUE.equals(fileResource.getIsLocal()) && fileResource.getStoragePath() != null) {
                Path filePath = Paths.get(fileResource.getStoragePath());
                if (Files.exists(filePath)) {
                    Files.delete(filePath);
                }
            }
            // Delete from Cloudinary if external file
            else if (!Boolean.TRUE.equals(fileResource.getIsLocal()) && fileResource.getFileName() != null) {
                // Extract public_id from filename (filename is public_id.format)
                String publicId = fileResource.getFileName();
                if (publicId != null && publicId.contains(".")) {
                    publicId = publicId.substring(0, publicId.lastIndexOf("."));
                }
                try {
                    cloudinaryService.deleteFile(publicId);
                    logger.info("File deleted from Cloudinary: {}", publicId);
                } catch (Exception e) {
                    logger.error("Error deleting file from Cloudinary: {}", e.getMessage());
                }
            }
        } catch (IOException e) {
            logger.error("Error deleting file from storage: {}", e.getMessage());
        }

        fileResourceRepository.delete(fileResource);
    }

    @Override
    public void deactivateFile(Long id) {
        FileResource fileResource = fileResourceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found with id: " + id));

        fileResource.setActive(false);
        fileResource.setUpdatedAt(LocalDateTime.now());
        fileResourceRepository.save(fileResource);
    }

    @Override
    public List<FileResource> searchFiles(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getAllActiveFiles();
        }

        String searchTerm = query.toLowerCase().trim();
        return fileResourceRepository.findByActiveTrue().stream()
                .filter(file -> file.getName().toLowerCase().contains(searchTerm) ||
                        file.getDescription().toLowerCase().contains(searchTerm) ||
                        file.getTags().toLowerCase().contains(searchTerm) ||
                        file.getCategory().toLowerCase().contains(searchTerm))
                .collect(Collectors.toList());
    }

    @Override
    public List<FileResource> getFilesByTypeAndCategory(FileResource.FileType type, String category) {
        return fileResourceRepository.findByTypeAndCategoryAndActiveTrue(type, category);
    }

    @Override
    public FileResource processFileSelection(MultipartFile file, Long existingFileId, String name, String description,
                                             FileResource.FileType type, String category, String tags) {
        // Option 1: Upload from local
        if (file != null && !file.isEmpty()) {
            return uploadFile(file, name, description, type, category, tags);
        } else if (existingFileId != null) {
            // Option 2: Select from existing resources
            return fileResourceRepository.findById(existingFileId)
                    .orElseThrow(() -> new RuntimeException("File not found with id: " + existingFileId));
        }
        return null;
    }

    @Override
    public Set<String> getCloudinaryFolders() {
        try {
            Set<String> folders = new HashSet<>();
            
            // Add default folders
            folders.add("library-files");
            folders.add("library-images");
            folders.add("library-documents");
            folders.add("library-videos");
            folders.add("library-audio");
            
            // Try to get folders from Cloudinary API
            try {
                // Try root folders first
                Map<String, Object> response = cloudinaryService.listFolders("");
                if (response != null && response.containsKey("folders")) {
                    java.util.List<Map<String, Object>> cloudinaryFolders = (java.util.List<Map<String, Object>>) response.get("folders");
                    for (Map<String, Object> folder : cloudinaryFolders) {
                        String path = (String) folder.get("path");
                        if (path != null) {
                            folders.add(path);
                        }
                    }
                    logger.info("Fetched {} folders from Cloudinary", cloudinaryFolders.size());
                }
            } catch (Exception e) {
                logger.warn("Could not fetch folders from Cloudinary API: {}", e.getMessage());
            }
            
            // Also add folders from existing Cloudinary files in database
            List<FileResource> cloudinaryFiles = fileResourceRepository.findByIsLocalFalse();
            for (FileResource file : cloudinaryFiles) {
                String externalUrl = file.getExternalUrl();
                if (externalUrl != null && externalUrl.contains("cloudinary.com")) {
                    String publicId = file.getFileName();
                    if (publicId != null && publicId.contains("/")) {
                        String folder = publicId.substring(0, publicId.lastIndexOf('/'));
                        folders.add(folder);
                    }
                }
            }
            
            logger.info("Total folders available: {}", folders.size());
            return folders;
        } catch (Exception e) {
            logger.error("Error getting Cloudinary folders", e);
            // Return at least default folders
            Set<String> defaultFolders = new HashSet<>();
            defaultFolders.add("library-files");
            defaultFolders.add("library-images");
            defaultFolders.add("library-documents");
            defaultFolders.add("library-videos");
            defaultFolders.add("library-audio");
            return defaultFolders;
        }
    }

    @Override
    public void createCloudinaryFolder(String folderName) {
        try {
            logger.info("Creating Cloudinary folder: {}", folderName);
            cloudinaryService.createFolder(folderName);
            logger.info("Cloudinary folder created successfully: {}", folderName);
        } catch (Exception e) {
            logger.error("Error creating Cloudinary folder: {}", e.getMessage());
            throw new RuntimeException("Failed to create folder: " + e.getMessage());
        }
    }
    
    @Override
    public void deleteCloudinaryFolder(String folderPath) {
        try {
            logger.info("Deleting Cloudinary folder: {}", folderPath);
            cloudinaryService.deleteFolder(folderPath);
            logger.info("Cloudinary folder deleted successfully: {}", folderPath);
        } catch (Exception e) {
            logger.error("Error deleting Cloudinary folder: {}", e.getMessage());
            throw new RuntimeException("Failed to delete folder: " + e.getMessage());
        }
    }

    private String getFileNameFromUrl(String url) {
        if (url == null) {
            return "downloaded_file";
        }
        String path = url;
        if (url.contains("?")) {
            path = url.substring(0, url.indexOf("?"));
        }
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        if (fileName.isEmpty()) {
            fileName = "downloaded_file";
        }
        return fileName;
    }

    private String determineMimeType(String url) {
        if (url == null) {
            return "application/octet-stream";
        }

        String lowerUrl = url.toLowerCase();
        if (lowerUrl.endsWith(".pdf")) {
            return "application/pdf";
        } else if (lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (lowerUrl.endsWith(".png")) {
            return "image/png";
        } else if (lowerUrl.endsWith(".gif")) {
            return "image/gif";
        } else if (lowerUrl.endsWith(".svg")) {
            return "image/svg+xml";
        } else if (lowerUrl.endsWith(".doc")) {
            return "application/msword";
        } else if (lowerUrl.endsWith(".docx")) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        } else if (lowerUrl.endsWith(".xls")) {
            return "application/vnd.ms-excel";
        } else if (lowerUrl.endsWith(".xlsx")) {
            return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        } else if (lowerUrl.endsWith(".ppt")) {
            return "application/vnd.ms-powerpoint";
        } else if (lowerUrl.endsWith(".pptx")) {
            return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        } else if (lowerUrl.endsWith(".txt")) {
            return "text/plain";
        } else if (lowerUrl.endsWith(".zip")) {
            return "application/zip";
        }

        return "application/octet-stream";
    }
}
