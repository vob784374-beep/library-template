package com.example.library.controller;

import com.example.library.entity.FileResource;
import com.example.library.service.FileResourceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/admin/files")
@PreAuthorize("hasAnyRole('ADMIN', 'MASTER')")
public class FileResourceController {

    private static final Logger logger = LoggerFactory.getLogger(FileResourceController.class);

    @Value("${app.upload.directory:uploads}")
    private String uploadDirectory;

    @Autowired
    private FileResourceService fileResourceService;

    @GetMapping
    public String listFiles(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) FileResource.FileType type,
            @RequestParam(required = false) String category,
            Model model) {

        List<FileResource> files;

        if (search != null && !search.trim().isEmpty()) {
            files = fileResourceService.searchFiles(search);
        } else if (type != null && category != null && !category.trim().isEmpty()) {
            files = fileResourceService.getFilesByTypeAndCategory(type, category);
        } else if (type != null) {
            files = fileResourceService.getFilesByType(type);
        } else if (category != null && !category.trim().isEmpty()) {
            files = fileResourceService.getFilesByCategory(category);
        } else {
            files = fileResourceService.getAllActiveFiles();
        }

        model.addAttribute("files", files);
        model.addAttribute("search", search);
        model.addAttribute("selectedType", type);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("fileTypes", FileResource.FileType.values());

        return "admin/files";
    }

    // Folder Management Endpoints - HTMX Support
    
    @GetMapping("/upload")
    public String showUploadForm(Model model, 
            @ModelAttribute(value = "newFolderName") String newFolderName,
            @RequestParam(value = "tab", required = false) String tab,
            @RequestParam(value = "refresh", required = false) String refresh) {
        model.addAttribute("fileTypes", FileResource.FileType.values());
        
        // Get folders and add new folder if provided
        Set<String> folders = fileResourceService.getCloudinaryFolders();
        if (newFolderName != null && !newFolderName.isEmpty()) {
            folders.add(newFolderName);
        }
        model.addAttribute("cloudinaryFolders", folders);
        
        // Set active tab based on parameter
        boolean isCloudinaryTab = "cloudinary".equals(tab);
        model.addAttribute("isCloudinaryTab", isCloudinaryTab);
        
        // If this is a refresh request, return only the select fragment
        if ("true".equals(refresh)) {
            model.addAttribute("cloudinaryFolders", folders);
            return "admin/fragments/folder-select :: select";
        }
        
        return "admin/file-upload";
    }

    @PostMapping("/upload")
    public String uploadFile(
            @RequestParam("uploadMethod") String uploadMethod,
            @RequestParam(value = "files", required = false) List<MultipartFile> files,
            @RequestParam(value = "externalUrl", required = false) String externalUrl,
            @RequestParam(value = "name", required = false, defaultValue = "") String name,
            @RequestParam(value = "description", required = false, defaultValue = "") String description,
            @RequestParam("type") FileResource.FileType type,
            @RequestParam(value = "category", required = false, defaultValue = "") String category,
            @RequestParam(value = "tags", required = false, defaultValue = "") String tags,
            @RequestParam(value = "cloudinaryFolder", required = false, defaultValue = "library-files") String cloudinaryFolder,
            @RequestParam(value = "customFolder", required = false) String customFolder,
            RedirectAttributes redirectAttributes) {

        try {
            if (files == null || files.isEmpty()) {
                throw new RuntimeException("No files selected for upload");
            }
            
            List<FileResource> savedFiles = new ArrayList<>();
            int successCount = 0;
            
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    FileResource savedFile;
                    if ("cloudinary".equals(uploadMethod)) {
                        // Determine the folder to use
                        String folder = cloudinaryFolder;
                        if ("custom".equals(cloudinaryFolder) && customFolder != null && !customFolder.isEmpty()) {
                            folder = customFolder;
                        }
                        // Upload to Cloudinary
                        savedFile = fileResourceService.uploadFileToCloudinary(file, name, description, type, category, tags, folder);
                        logger.info("File uploaded to Cloudinary folder '{}' successfully: {}", folder, savedFile.getName());
                    } else {
                        // Upload to local storage
                        savedFile = fileResourceService.uploadFile(file, name, description, type, category, tags);
                        logger.info("File uploaded successfully: {}", savedFile.getName());
                    }
                    savedFiles.add(savedFile);
                    successCount++;
                }
            }
            
            if (successCount == 0) {
                throw new RuntimeException("All files were empty");
            }
            
            String message = successCount + " file(s) uploaded successfully";
            redirectAttributes.addFlashAttribute("successMessage", message);
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to upload files: " + e.getMessage());
            logger.error("Failed to upload files", e);
        }

        return "redirect:/admin/files";
    }

    @GetMapping("/{id}")
    public String viewFile(@PathVariable Long id, Model model) {
        Optional<FileResource> fileOpt = fileResourceService.getFileById(id);
        if (fileOpt.isPresent()) {
            model.addAttribute("file", fileOpt.get());
            return "admin/file-view";
        } else {
            return "redirect:/admin/files";
        }
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        Optional<FileResource> fileOpt = fileResourceService.getFileById(id);
        if (fileOpt.isPresent()) {
            model.addAttribute("file", fileOpt.get());
            model.addAttribute("fileTypes", FileResource.FileType.values());
            return "admin/file-edit";
        } else {
            return "redirect:/admin/files";
        }
    }

    @PostMapping("/{id}/edit")
    public String updateFile(
            @PathVariable Long id,
            @ModelAttribute FileResource fileDetails,
            RedirectAttributes redirectAttributes) {

        try {
            FileResource updatedFile = fileResourceService.updateFile(id, fileDetails);
            redirectAttributes.addFlashAttribute("successMessage", "File updated successfully: " + updatedFile.getName());
            logger.info("File updated successfully: {}", updatedFile.getName());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to update file: " + e.getMessage());
            logger.error("Failed to update file", e);
        }

        return "redirect:/admin/files";
    }

    @PostMapping("/{id}/delete")
    public String deleteFile(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            fileResourceService.deleteFile(id);
            redirectAttributes.addFlashAttribute("successMessage", "File deleted successfully");
            logger.info("File deleted successfully: {}", id);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to delete file: " + e.getMessage());
            logger.error("Failed to delete file", e);
        }

        return "redirect:/admin/files";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivateFile(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            fileResourceService.deactivateFile(id);
            redirectAttributes.addFlashAttribute("successMessage", "File deactivated successfully");
            logger.info("File deactivated successfully: {}", id);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to deactivate file: " + e.getMessage());
            logger.error("Failed to deactivate file", e);
        }

        return "redirect:/admin/files";
    }

    @GetMapping("/download")
    public ResponseEntity<Resource> downloadFile(@RequestParam Long id) {
        Optional<FileResource> fileOpt = fileResourceService.getFileById(id);
        if (fileOpt.isPresent()) {
            FileResource fileResource = fileOpt.get();

            try {
                if (Boolean.TRUE.equals(fileResource.getIsLocal()) && fileResource.getStoragePath() != null) {
                    Path filePath = Paths.get(fileResource.getStoragePath());
                    Resource resource = new UrlResource(filePath.toUri());

                    if (resource.exists() && resource.isReadable()) {
                        return ResponseEntity.ok()
                                .contentType(MediaType.parseMediaType(fileResource.getContentType() != null ?
                                        fileResource.getContentType() : "application/octet-stream"))
                                .header(HttpHeaders.CONTENT_DISPOSITION,
                                        "attachment; filename=\"" + fileResource.getFileName() + "\"")
                                .body(resource);
                    }
                } else if (!Boolean.TRUE.equals(fileResource.getIsLocal()) && fileResource.getExternalUrl() != null) {
                    // For external URLs, redirect to the URL
                    return ResponseEntity.status(HttpStatus.FOUND)
                            .header(HttpHeaders.LOCATION, fileResource.getExternalUrl())
                            .build();
                }
            } catch (MalformedURLException e) {
                logger.error("Error downloading file", e);
            }
        }

        return ResponseEntity.notFound().build();
    }
    
    // Serve local files via URL path (e.g., /admin/files/serve/filename)
    @GetMapping("/serve/{filename:.+}")
    public ResponseEntity<Resource> serveFile(@PathVariable String filename) {
        logger.info("Serving file: {}", filename);
        
        try {
            // First, try to find the file by filename in database
            Optional<FileResource> fileOpt = fileResourceService.getAllActiveFiles().stream()
                    .filter(f -> Boolean.TRUE.equals(f.getIsLocal()) && 
                                 f.getFileName() != null && 
                                 f.getFileName().equals(filename))
                    .findFirst();
            
            if (fileOpt.isPresent()) {
                FileResource fileResource = fileOpt.get();
                logger.info("Found file in database: storagePath={}", fileResource.getStoragePath());
                
                if (fileResource.getStoragePath() != null) {
                    Path filePath = Paths.get(fileResource.getStoragePath()).toAbsolutePath().normalize();
                    logger.info("Looking for file at: {}", filePath);
                    
                    Resource resource = new UrlResource(filePath.toUri());
                    
                    if (resource.exists() && resource.isReadable()) {
                        // Determine content type
                        String contentType = fileResource.getContentType();
                        if (contentType == null || contentType.isEmpty()) {
                            contentType = "application/octet-stream";
                        }
                        
                        logger.info("File found, serving with content type: {}", contentType);
                        return ResponseEntity.ok()
                                .contentType(MediaType.parseMediaType(contentType))
                                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileResource.getFileName() + "\"")
                                .body(resource);
                    } else {
                        logger.warn("File exists in database but not found on disk: {}", filePath);
                    }
                }
            } else {
                logger.warn("File not found in database: {}", filename);
            }
            
            // Fallback: Try to find file in configured upload directory
            Path uploadPath = Paths.get(uploadDirectory).toAbsolutePath().normalize();
            logger.info("Trying upload directory: {}", uploadPath);
            
            if (Files.exists(uploadPath) && Files.isDirectory(uploadPath)) {
                Path filePath = uploadPath.resolve(filename);
                logger.info("Looking for file at: {}", filePath);
                
                if (Files.exists(filePath) && Files.isReadable(filePath)) {
                    // Determine content type from file extension
                    String contentType = Files.probeContentType(filePath);
                    if (contentType == null) {
                        contentType = "application/octet-stream";
                    }
                    
                    logger.info("File found in uploads directory, content type: {}", contentType);
                    return ResponseEntity.ok()
                            .contentType(MediaType.parseMediaType(contentType))
                            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                            .body(new UrlResource(filePath.toUri()));
                }
            } else {
                logger.warn("Upload directory does not exist: {}", uploadPath);
            }
            
            logger.warn("File not found: {}", filename);
            
        } catch (MalformedURLException e) {
            logger.error("Error serving file: {}", filename, e);
        } catch (IOException e) {
            logger.error("Error determining content type for file: {}", filename, e);
        } catch (Exception e) {
            logger.error("Unexpected error serving file: {}", filename, e);
        }
        
        return ResponseEntity.notFound().build();
    }

    // Folder Management Endpoints - HTMX Support
    
    @GetMapping("/folders")
    @ResponseBody
    public ResponseEntity<?> getCloudinaryFoldersJson() {
        Set<String> folders = fileResourceService.getCloudinaryFolders();
        logger.info("JSON GET folders: found {} folders: {}", folders.size(), folders);
        
        // Return JSON with folders array
        StringBuilder json = new StringBuilder("{\"folders\":[");
        String[] folderArray = folders.stream().map(f -> "\"" + f + "\"").toArray(String[]::new);
        json.append(String.join(",", folderArray));
        json.append("]}");
        return ResponseEntity.ok().body(json.toString());
    }
    
    @GetMapping("/api/folders")
    @ResponseBody
    public ResponseEntity<?> getCloudinaryFolders(
            @RequestHeader(value = "HX-Request", required = false) String hxRequest) {
        
        Set<String> folders = fileResourceService.getCloudinaryFolders();
        logger.info("API GET folders: found {} folders: {}", folders.size(), folders);
        
        // Return JSON for API requests
        return ResponseEntity.ok(folders);
    }

    @PostMapping("/api/folders")
    @ResponseBody
    public ResponseEntity<?> createFolder(
            @RequestParam String folderName,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            Model model) {
        try {
            if (folderName == null || folderName.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Folder name cannot be empty");
            }
            
            // Normalize folder name - Cloudinary uses lowercase with hyphens
            String normalizedFolder = folderName.trim().toLowerCase().replaceAll("[^a-z0-9-_]", "-");
            
            // Create folder on Cloudinary
            fileResourceService.createCloudinaryFolder(normalizedFolder);
            
            logger.info("Cloudinary folder created: {}", normalizedFolder);
            
            // Check if this is an HTMX request - return HTML fragment with updated dropdown
            boolean isHtmx = hxRequest != null;
            
            if (isHtmx) {
                // Get updated folders list
                Set<String> folders = fileResourceService.getCloudinaryFolders();
                model.addAttribute("cloudinaryFolders", folders);
                
                // Return HTML with select inside the existing container (no ID to avoid conflict)
                String html = "<select class=\"form-select\" id=\"cloudinaryFolder\" name=\"cloudinaryFolder\" onchange=\"window.toggleCustomFolder(this)\">" +
                    "<option value=\"library-files\">library-files (Default)</option>";
                
                for (String folder : folders) {
                    if (!folder.equals("library-files")) {
                        boolean isSelected = folder.equals(normalizedFolder);
                        html += "<option value=\"" + folder + "\"" + (isSelected ? " selected" : "") + ">" + folder + "</option>";
                    }
                }
                
                html += "<option value=\"custom\">Custom Folder...</option></select>";
                
                return ResponseEntity.ok()
                        .header("HX-Retarget", "#cloudinaryFolder")
                        .header("HX-Reswap", "outerHTML")
                        .contentType(MediaType.TEXT_HTML)
                        .body(html);
            }
            
            // Return JSON for regular API requests
            return ResponseEntity.ok().body("{\"message\": \"Folder created successfully\", \"folder\": \"" + normalizedFolder + "\"}");
        } catch (Exception e) {
            logger.error("Failed to create Cloudinary folder", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to create folder: " + e.getMessage());
        }
    }
    
    // Form-based endpoint for creating folder (no API)
    @PostMapping("/create-folder")
    @ResponseBody
    public ResponseEntity<?> createFolderForm(
            @RequestParam String folderName,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith,
            RedirectAttributes redirectAttributes) {
        try {
            if (folderName == null || folderName.trim().isEmpty()) {
                if ("XMLHttpRequest".equals(requestedWith)) {
                    return ResponseEntity.badRequest().body("{\"error\": \"Folder name cannot be empty\"}");
                }
                redirectAttributes.addFlashAttribute("errorMessage", "Folder name cannot be empty");
                return ResponseEntity.ok().header("HX-Redirect", "/admin/files/upload").body("");
            }
            
            // Normalize folder name
            String normalizedFolder = folderName.trim().toLowerCase().replaceAll("[^a-z0-9-_]", "-");
            
            fileResourceService.createCloudinaryFolder(normalizedFolder);
            
            logger.info("Cloudinary folder created: {}", normalizedFolder);
            
            // For AJAX requests, return success without redirect
            if ("XMLHttpRequest".equals(requestedWith)) {
                return ResponseEntity.ok().body("{\"success\": true, \"folder\": \"" + normalizedFolder + "\"}");
            }
            
            // Pass the new folder name to be added to the dropdown
            redirectAttributes.addFlashAttribute("newFolderName", normalizedFolder);
            redirectAttributes.addFlashAttribute("successMessage", "Folder '" + normalizedFolder + "' created successfully!");
            return ResponseEntity.ok().header("HX-Redirect", "/admin/files/upload").body("");
        } catch (Exception e) {
            logger.error("Failed to create Cloudinary folder", e);
            if ("XMLHttpRequest".equals(requestedWith)) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("{\"error\": \"Failed to create folder: " + e.getMessage() + "\"}");
            }
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to create folder: " + e.getMessage());
            return ResponseEntity.ok().header("HX-Redirect", "/admin/files/upload").body("");
        }
    }
    
    // Delete Cloudinary folder endpoint
    @PostMapping("/delete-folder")
    @ResponseBody
    public ResponseEntity<?> deleteFolder(
            @RequestParam String folderPath,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith) {
        try {
            if (folderPath == null || folderPath.trim().isEmpty()) {
                if ("XMLHttpRequest".equals(requestedWith)) {
                    return ResponseEntity.badRequest().body("{\"error\": \"Folder path cannot be empty\"}");
                }
                return ResponseEntity.badRequest().body("Folder path cannot be empty");
            }
            
            // Prevent deleting the default folder
            if ("library-files".equals(folderPath)) {
                if ("XMLHttpRequest".equals(requestedWith)) {
                    return ResponseEntity.badRequest().body("{\"error\": \"Cannot delete the default folder\"}");
                }
                return ResponseEntity.badRequest().body("Cannot delete the default folder");
            }
            
            fileResourceService.deleteCloudinaryFolder(folderPath);
            logger.info("Cloudinary folder deleted: {}", folderPath);
            
            if ("XMLHttpRequest".equals(requestedWith)) {
                return ResponseEntity.ok().body("{\"success\": true, \"message\": \"Folder deleted successfully\"}");
            }
            
            return ResponseEntity.ok().body("Folder deleted successfully");
        } catch (Exception e) {
            logger.error("Failed to delete Cloudinary folder", e);
            if ("XMLHttpRequest".equals(requestedWith)) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("{\"error\": \"Failed to delete folder: " + e.getMessage() + "\"}");
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to delete folder: " + e.getMessage());
        }
    }
}
