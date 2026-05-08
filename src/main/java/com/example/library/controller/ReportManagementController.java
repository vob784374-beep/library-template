package com.example.library.controller;

import com.example.library.entity.Report;
import com.example.library.entity.Report.ReportType;
import com.example.library.entity.User;
import com.example.library.service.ReportService;
import com.example.library.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.*;

@Slf4j
@Controller
@RequestMapping("/admin/report-management")
@RequiredArgsConstructor
public class ReportManagementController {

    private final ReportService reportService;
    private final UserService userService;
    private final HttpSession httpSession;

    private static final List<String> DATA_SOURCES = Arrays.asList(
            "books", "readers", "borrows", "categories",
            "overdue-borrows", "reader-activity", "book-popularity", "category-distribution"
    );

    @GetMapping
    public String listReports(Model model,
                              @RequestParam(required = false) String type,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Report> reports = (type != null && !type.isEmpty())
                ? reportService.findByType(parseType(type), pageable)
                : reportService.findAll(pageable);

        // Check OAuth2 connection status
        boolean googleConnected = isGoogleConnected();

        Map<String, Object> attrs = new HashMap<>();
        attrs.put("reports", reports);
        attrs.put("filterType", type);
        attrs.put("activeReports", reportService.countByStatus(Report.ReportStatus.ACTIVE));
        attrs.put("docReports", reportService.countByType(ReportType.DOC));
        attrs.put("sheetReports", reportService.countByType(ReportType.SHEET));
        attrs.put("currentPage", page);
        attrs.put("pageSize", size);
        attrs.put("googleConnected", googleConnected);
        model.addAllAttributes(attrs);
        return "admin/report-management";
    }

    private boolean isGoogleConnected() {
        String accessToken = (String) httpSession.getAttribute("accessToken");
        Long expiry = (Long) httpSession.getAttribute("tokenExpiry");
        return accessToken != null && (expiry == null || System.currentTimeMillis() < expiry);
    }

    @GetMapping("/view/{id}")
    public String viewReport(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Report report = reportService.findById(id);
        if (report == null) {
            redirect.addFlashAttribute("error", "Report not found");
            return "redirect:/admin/report-management";
        }
        model.addAttribute("report", report);
        model.addAttribute("googleConnected", isGoogleConnected());
        return "admin/report-view";
    }

    @GetMapping("/new")
    public String newReportForm(Model model) {
        model.addAttribute("reportTypes", ReportType.values());
        model.addAttribute("report", new Report());
        model.addAttribute("dataSources", DATA_SOURCES);
        model.addAttribute("googleConnected", isGoogleConnected());
        return "admin/report-form";
    }

    @PostMapping("/create")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createReport(@RequestBody Map<String, Object> request) {
        try {
            User user = getCurrentUser();
            Report report = reportService.createReport(
                    (String) request.get("title"),
                    parseType((String) request.get("type")),
                    (String) request.getOrDefault("description", ""),
                    (String) request.getOrDefault("dataSource", ""),
                    user
            );

            Map<String, Object> reportMap = new HashMap<>();
            reportMap.put("id", report.getId());
            reportMap.put("title", report.getTitle());
            reportMap.put("type", report.getType().name());
            reportMap.put("googleFileUrl", report.getGoogleFileUrl());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Report created successfully");
            response.put("report", reportMap);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Create report failed", e);
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Failed: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/share/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> shareReport(@PathVariable Long id,
                                                           @RequestBody Map<String, Object> request) {
        try {
            Report report = reportService.findById(id);
            if (report == null || report.getGoogleFileId() == null) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Report not found");
                return ResponseEntity.badRequest().body(response);
            }
            @SuppressWarnings("unchecked")
            List<String> emails = (List<String>) request.get("emails");
            String role = (String) request.getOrDefault("role", "reader");

            // Sharing requires Drive API - not available in OAuth2 mode
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Sharing requires Google Drive API");
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            log.error("Share report failed", e);
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Failed: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteReport(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            reportService.deleteById(id);
            redirect.addFlashAttribute("success", "Report deleted");
        } catch (Exception e) {
            log.error("Delete report failed", e);
            redirect.addFlashAttribute("error", "Failed: " + e.getMessage());
        }
        return "redirect:/admin/report-management";
    }

    @PostMapping("/archive/{id}")
    public String archiveReport(@PathVariable Long id, RedirectAttributes redirect) {
        return updateStatus(id, Report.ReportStatus.ARCHIVED, "Archived", redirect);
    }

    @PostMapping("/restore/{id}")
    public String restoreReport(@PathVariable Long id, RedirectAttributes redirect) {
        return updateStatus(id, Report.ReportStatus.ACTIVE, "Restored", redirect);
    }

    private String updateStatus(Long id, Report.ReportStatus status, String action, RedirectAttributes redirect) {
        try {
            reportService.updateStatus(id, status);
            redirect.addFlashAttribute("success", "Report " + action);
        } catch (Exception e) {
            log.error("Update status failed", e);
            redirect.addFlashAttribute("error", "Failed: " + e.getMessage());
        }
        return "redirect:/admin/report-management";
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userService.findByUsername(auth.getName());
    }

    private ReportType parseType(String type) {
        return ReportType.valueOf(type.toUpperCase());
    }
}
