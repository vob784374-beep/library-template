package com.example.library.service;

import com.cloudinary.Cloudinary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Service
public class CloudinaryService {

    private static final Logger logger = LoggerFactory.getLogger(CloudinaryService.class);

    private final Cloudinary cloudinary;

    @Value("${cloudinary.cloud-name:}")
    private String cloudName;

    @Value("${cloudinary.api-key:}")
    private String apiKey;

    @Value("${cloudinary.api-secret:}")
    private String apiSecret;

    @Autowired
    public CloudinaryService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public boolean isConfigured() {
        return cloudName != null && !cloudName.isEmpty() && 
               apiKey != null && !apiKey.isEmpty() &&
               apiSecret != null && !apiSecret.isEmpty();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> uploadFile(MultipartFile file, String folder) {
        try {
            // Check if file is null
            if (file == null) {
                logger.error("File is null - no file was uploaded");
                throw new RuntimeException("File is null - no file was uploaded");
            }
            
            // Check if file is empty
            if (file.isEmpty()) {
                logger.error("File is empty - file size: 0 bytes, original filename: {}", file.getOriginalFilename());
                throw new RuntimeException("File is empty or not provided");
            }
            
            logger.info("Uploading file to Cloudinary: name={}, size={}, contentType={}", 
                file.getOriginalFilename(), file.getSize(), file.getContentType());
            
            Map<String, Object> params = new HashMap<>();
            params.put("resource_type", "auto");
            params.put("folder", folder != null ? folder : "library-files");
            
            Map<String, Object> response = (Map<String, Object>) cloudinary.uploader().upload(file.getBytes(), params);
            
            logger.info("File uploaded to Cloudinary successfully: {}", response.get("public_id"));
            return response;
        } catch (IOException e) {
            logger.error("Error uploading file to Cloudinary: {}", e.getMessage());
            throw new RuntimeException("Failed to upload file to Cloudinary: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> uploadFile(MultipartFile file, String folder, Map<String, Object> additionalParams) {
        try {
            // Check if file is null
            if (file == null) {
                logger.error("File is null - no file was uploaded");
                throw new RuntimeException("File is null - no file was uploaded");
            }
            
            // Check if file is empty
            if (file.isEmpty()) {
                logger.error("File is empty - file size: 0 bytes, original filename: {}", file.getOriginalFilename());
                throw new RuntimeException("File is empty or not provided");
            }
            
            logger.info("Uploading file to Cloudinary: name={}, size={}, contentType={}", 
                file.getOriginalFilename(), file.getSize(), file.getContentType());
            
            Map<String, Object> params = new HashMap<>();
            params.put("resource_type", "auto");
            params.put("folder", folder != null ? folder : "library-files");
            
            if (additionalParams != null) {
                params.putAll(additionalParams);
            }
            
            Map<String, Object> response = (Map<String, Object>) cloudinary.uploader().upload(file.getBytes(), params);
            
            logger.info("File uploaded to Cloudinary successfully: {}", response.get("public_id"));
            return response;
        } catch (IOException e) {
            logger.error("Error uploading file to Cloudinary: {}", e.getMessage());
            throw new RuntimeException("Failed to upload file to Cloudinary: " + e.getMessage(), e);
        }
    }

    public void deleteFile(String publicId) {
        try {
            cloudinary.uploader().destroy(publicId, new HashMap<>());
            logger.info("File deleted from Cloudinary: {}", publicId);
        } catch (Exception e) {
            logger.error("Error deleting file from Cloudinary: {}", e.getMessage());
            throw new RuntimeException("Failed to delete file from Cloudinary: " + e.getMessage(), e);
        }
    }

    public String getFileUrl(String publicId) {
        try {
            return cloudinary.url().generate(publicId);
        } catch (Exception e) {
            logger.error("Error generating file URL: {}", e.getMessage());
            return null;
        }
    }
    
    @SuppressWarnings("unchecked")
    public void createFolder(String folderName) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("folder", folderName);
            Map<String, Object> response = (Map<String, Object>) cloudinary.api().createFolder(folderName, params);
            logger.info("Cloudinary folder created: {}", response.get("path"));
        } catch (Exception e) {
            logger.error("Error creating Cloudinary folder: {}", e.getMessage());
            throw new RuntimeException("Failed to create folder on Cloudinary: " + e.getMessage(), e);
        }
    }
    
    @SuppressWarnings("unchecked")
    public Map<String, Object> listFolders(String rootFolder) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("max_results", 100);
            if (rootFolder != null && !rootFolder.isEmpty()) {
                params.put("root_folder", rootFolder);
            }
            Map<String, Object> response = (Map<String, Object>) cloudinary.api().subFolders(rootFolder, params);
            return response;
        } catch (Exception e) {
            logger.error("Error listing Cloudinary folders: {}", e.getMessage());
            throw new RuntimeException("Failed to list folders on Cloudinary: " + e.getMessage(), e);
        }
    }
    
    public void deleteFolder(String folderPath) {
        try {
            // Cloudinary API requires the folder to be empty before deletion
            // First, check if folder has resources
            Map<String, Object> resources = listFolderResources(folderPath);
            Long totalCount = (Long) resources.get("total_count");
            
            if (totalCount != null && totalCount > 0) {
                // Delete all resources in the folder
                deleteFolderResources(folderPath);
            }
            
            // Now delete the folder
            cloudinary.api().deleteFolder(folderPath, new HashMap<>());
            logger.info("Cloudinary folder deleted: {}", folderPath);
        } catch (Exception e) {
            logger.error("Error deleting Cloudinary folder: {}", e.getMessage());
            throw new RuntimeException("Failed to delete folder on Cloudinary: " + e.getMessage(), e);
        }
    }
    
    @SuppressWarnings("unchecked")
    private Map<String, Object> listFolderResources(String folderPath) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("prefix", folderPath);
            params.put("max_results", 500);
            return (Map<String, Object>) cloudinary.api().resources(params);
        } catch (Exception e) {
            logger.error("Error listing folder resources: {}", e.getMessage());
            return new HashMap<>();
        }
    }
    
    private void deleteFolderResources(String folderPath) {
        try {
            Map<String, Object> resources = listFolderResources(folderPath);
            java.util.List<Map<String, Object>> resourceList = (java.util.List<Map<String, Object>>) resources.get("resources");
            
            if (resourceList != null) {
                for (Map<String, Object> resource : resourceList) {
                    String publicId = (String) resource.get("public_id");
                    if (publicId != null) {
                        cloudinary.uploader().destroy(publicId, new HashMap<>());
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("Error deleting some folder resources: {}", e.getMessage());
        }
    }
}
