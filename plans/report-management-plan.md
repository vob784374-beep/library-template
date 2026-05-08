# Report Management System Implementation Plan

## Overview
This plan outlines the implementation of a comprehensive report management system with Google Docs and Google Sheets integration for staff users.

## Architecture Diagram

```mermaid
flowchart TB
    subgraph Controller Layer
        RMC[ReportManagementController]
    end
    
    subgraph Service Layer
        GDS[GoogleDocsService]
        GSS[GoogleSheetsService]
        RMS[ReportService]
    end
    
    subgraph Repository Layer
        RR[ReportRepository]
    end
    
    subgraph Entity Layer
        RE[Report - Entity]
        P[Permission - Enum]
    end
    
    subgraph External APIs
        GD[Google Docs API]
        GS[Google Sheets API]
    end
    
    subgraph Templates
        RM[report-management.html]
        RF[report-form.html]
    end
    
    RMC --> GDS
    RMC --> GSS
    RMC --> RMS
    RMS --> RR
    RR --> RE
    GDS --> GD
    GSS --> GS
    RMC --> RM
    RMC --> RF
```

## Components to Create

### 1. Entity Layer

#### Report Entity
**File**: `src/main/java/com/example/library/entity/Report.java`

Purpose: Store metadata for reports exported to Google Docs/Sheets

```java
@Entity
@Table(name = "reports")
public class Report {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String title;
    
    @Enumerated(EnumType.STRING)
    private ReportType type; // DOC, SHEET
    
    private String googleFileId;
    
    private String googleFileUrl;
    
    private String description;
    
    private String reportData; // JSON or serialized data
    
    @ManyToOne(fetch = FetchType.LAZY)
    private User createdBy;
    
    private LocalDateTime createdAt;
    
    private LocalDateTime updatedAt;
    
    @Enumerated(EnumType.STRING)
    private ReportStatus status; // ACTIVE, ARCHIVED
}
```

#### Permission Enum Updates
**File**: `src/main/java/com/example/library/entity/Permission.java`

Add new permissions:
```java
// Existing
VIEW_REPORTS("View Reports"),

// New permissions to add
CREATE_REPORTS("Create Reports"),
MANAGE_REPORTS("Manage Reports"),
```

### 2. Repository Layer

#### ReportRepository
**File**: `src/main/java/com/example/library/repository/ReportRepository.java`

```java
public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByStatus(ReportStatus status);
    
    List<Report> findByType(ReportType type);
    
    List<Report> findByCreatedBy(User user);
    
    Page<Report> findByStatusOrderByCreatedAtDesc(ReportStatus status, Pageable pageable);
}
```

### 3. Service Layer

#### GoogleDocsService Interface
**File**: `src/main/java/com/example/library/service/GoogleDocsService.java`

```java
public interface GoogleDocsService {
    /**
     * Create a new Google Doc
     * @param title Document title
     * @param content Document content (HTML or plain text)
     * @return Document ID and URL
     */
    DocumentResult createDocument(String title, String content);
    
    /**
     * Update existing document content
     * @param documentId Google Doc ID
     * @param content New content
     */
    void updateDocument(String documentId, String content);
    
    /**
     * Share document with specific users
     * @param documentId Google Doc ID
     * @param emails List of email addresses to share with
     * @param role Permission role (reader, writer, commenter)
     */
    void shareDocument(String documentId, List<String> emails, String role);
    
    /**
     * Get document content
     * @param documentId Google Doc ID
     * @return Document content as HTML
     */
    String getDocumentContent(String documentId);
    
    /**
     * Delete document
     * @param documentId Google Doc ID
     */
    void deleteDocument(String documentId);
}
```

#### GoogleDocsServiceImpl
**File**: `src/main/java/com/example/library/service/impl/GoogleDocsServiceImpl.java`

Implementation using Google Docs API with OAuth2 authentication.

#### GoogleSheetsService Interface
**File**: `src/main/java/com/example/library/service/GoogleSheetsService.java`

```java
public interface GoogleSheetsService {
    /**
     * Create a new Google Sheet
     * @param title Spreadsheet title
     * @param data Data to populate (List of Lists)
     * @return Spreadsheet ID and URL
     */
    SheetResult createSpreadsheet(String title, List<List<String>> data);
    
    /**
     * Update spreadsheet data
     * @param spreadsheetId Google Sheet ID
     * @param data New data
     * @param range Cell range (e.g., "A1:D5")
     */
    void updateSpreadsheet(String spreadsheetId, List<List<String>> data, String range);
    
    /**
     * Share spreadsheet with specific users
     * @param spreadsheetId Google Sheet ID
     * @param emails List of email addresses
     * @param role Permission role
     */
    void shareSpreadsheet(String spreadsheetId, List<String> emails, String role);
    
    /**
     * Get spreadsheet data
     * @param spreadsheetId Google Sheet ID
     * @param range Cell range
     * @return Data as List of Lists
     */
    List<List<String>> getSpreadsheetData(String spreadsheetId, String range);
    
    /**
     * Export data to spreadsheet format
     * @param data Map of sheet name to data
     * @return Spreadsheet ID and URL
     */
    SheetResult exportDataToSheets(Map<String, List<List<String>>> data);
    
    /**
     * Delete spreadsheet
     * @param spreadsheetId Google Sheet ID
     */
    void deleteSpreadsheet(String spreadsheetId);
}
```

#### GoogleSheetsServiceImpl
**File**: `src/main/java/com/example/library/service/impl/GoogleSheetsServiceImpl.java`

Implementation using Google Sheets API v4.

#### ReportService Interface
**File**: `src/main/java/com/example/library/service/ReportService.java`

```java
public interface ReportService {
    List<Report> findAll();
    
    Page<Report> findAll(Pageable pageable);
    
    Report findById(Long id);
    
    Report save(Report report);
    
    void deleteById(Long id);
    
    Report createReport(String title, ReportType type, String description, User createdBy);
    
    List<Report> findByType(ReportType type);
    
    List<Report> findByCreatedBy(User user);
}
```

#### ReportServiceImpl
**File**: `src/main/java/com/example/library/service/impl/ReportServiceImpl.java`

Implementation with local metadata management.

### 4. Controller Layer

#### ReportManagementController
**File**: `src/main/java/com/example/library/controller/ReportManagementController.java`

```java
@Controller
@RequestMapping("/admin/report-management")
public class ReportManagementController {
    
    // List all reports
    @GetMapping
    public String listReports(Model model, Pageable pageable);
    
    // View report details
    @GetMapping("/view/{id}")
    public String viewReport(@PathVariable Long id, Model model);
    
    // Show create report form
    @GetMapping("/new")
    public String newReportForm(Model model);
    
    // Create new report
    @PostMapping("/create")
    @ResponseBody
    public ResponseEntity<ReportDTO> createReport(@RequestBody CreateReportRequest request);
    
    // Export data to Google Docs
    @PostMapping("/export/doc")
    @ResponseBody
    public ResponseEntity<ReportDTO> exportToDoc(@RequestBody ExportDocRequest request);
    
    // Export data to Google Sheets
    @PostMapping("/export/sheet")
    @ResponseBody
    public ResponseEntity<ReportDTO> exportToSheet(@RequestBody ExportSheetRequest request);
    
    // Share report with users
    @PostMapping("/share/{id}")
    @ResponseBody
    public ResponseEntity<Void> shareReport(@PathVariable Long id, @RequestBody ShareReportRequest request);
    
    // Delete report
    @PostMapping("/delete/{id}")
    public String deleteReport(@PathVariable Long id, RedirectAttributes redirectAttributes);
}
```

### 5. Configuration Layer

#### Update PermissionBasedAuthorizationManager
Add routes for report management:
```java
// Report Management routes
if (requestURI.matches("/admin/report-management/?$") && "GET".equals(method)) {
    return Permission.VIEW_REPORTS;
}
if (requestURI.matches("/admin/report-management/new") && "GET".equals(method)) {
    return Permission.CREATE_REPORTS;
}
if (requestURI.matches("/admin/report-management/create") && "POST".equals(method)) {
    return Permission.CREATE_REPORTS;
}
if (requestURI.matches("/admin/report-management/export") && "POST".equals(method)) {
    return Permission.CREATE_REPORTS;
}
if (requestURI.matches("/admin/report-management/delete/.*")) {
    return Permission.MANAGE_REPORTS;
}
if (requestURI.matches("/admin/report-management/share/.*") && "POST".equals(method)) {
    return Permission.MANAGE_REPORTS;
}
```

### 6. Templates

#### report-management.html
**Location**: `src/main/resources/templates/admin/report-management.html`

Features:
- List all reports with pagination
- Filter by report type (Doc/Sheet)
- Search functionality
- Actions: View, Share, Delete
- Export buttons to create new reports

#### report-form.html
**Location**: `src/main/resources/templates/admin/report-form.html`

Features:
- Report title input
- Report type selection (Doc/Sheet)
- Data source selection (Books, Readers, Borrows, etc.)
- Column selection for spreadsheets
- Template selection for documents

### 7. Navigation Update

Update `navbar.html` to add Report Management link:
```html
<li class="nav-item" sec:authorize="hasAuthority('VIEW_REPORTS')">
    <a class="nav-link text-dark" th:href="@{/admin/report-management}">
        <i class="bi bi-file-earmark-text me-1"></i><span th:text="#{nav.reports}">Reports</span>
    </a>
</li>
```

### 8. Configuration

Add to `.env` or `application.properties`:
```properties
# Google API Configuration
google.client.id=YOUR_CLIENT_ID
google.client.secret=YOUR_CLIENT_SECRET
google.api.key=YOUR_API_KEY
google.redirect.uri=http://localhost:8080/oauth2/callback/google
```

## Role-Based Access Control

| Permission | Required Role |
|------------|---------------|
| VIEW_REPORTS | STAFF, ADMIN, MANAGER, MASTER |
| CREATE_REPORTS | STAFF, ADMIN, MANAGER, MASTER |
| MANAGE_REPORTS | ADMIN, MANAGER, MASTER |

## Implementation Sequence

1. Add permissions to Permission enum
2. Create Report entity
3. Create ReportRepository
4. Create GoogleDocsService interface
5. Create GoogleDocsServiceImpl
6. Create GoogleSheetsService interface
7. Create GoogleSheetsServiceImpl
8. Create ReportService interface and impl
9. Update PermissionBasedAuthorizationManager
10. Update ThymeleafSecurityConfig
11. Create ReportManagementController
12. Create report-management.html template
13. Create report-form.html template
14. Update navbar.html
15. Update messages.properties for i18n

## Dependencies to Add

```xml
<!-- Google API Client -->
<dependency>
    <groupId>com.google.api-client</groupId>
    <artifactId>google-api-client</artifactId>
    <version>2.2.0</version>
</dependency>
<dependency>
    <groupId>com.google.apis</groupId>
    <artifactId>google-api-services-docs</artifactId>
    <version>v1-rev20220928-2.0.0</version>
</dependency>
<dependency>
    <groupId>com.google.apis</groupId>
    <artifactId>google-api-services-sheets</artifactId>
    <version>v4-re20220915-2.0.0</version>
</dependency>
<dependency>
    <groupId>com.google.oauth-client</groupId>
    <artifactId>google-oauth-client</artifactId>
    <version>1.34.1</version>
</dependency>
```

## Next Steps

1. Switch to Code mode to implement each component
2. Start with entity and repository layer
3. Implement service layer
4. Create controller and templates
5. Test integration with Google APIs (requires credentials)

---

**Plan created**: 2026-02-01
**Status**: Ready for implementation
