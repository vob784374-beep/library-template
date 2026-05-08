package com.example.library.service.impl;

import com.example.library.entity.Report;
import com.example.library.entity.Report.ReportStatus;
import com.example.library.entity.Report.ReportType;
import com.example.library.entity.User;
import com.example.library.repository.ReportRepository;
import com.example.library.service.GoogleDocsService;
import com.example.library.service.GoogleSheetsService;
import com.example.library.service.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ReportRepository reportRepository;
    private final GoogleDocsService googleDocsService;
    private final GoogleSheetsService googleSheetsService;

    @Override
    public Page<Report> findAll(Pageable pageable) {
        return reportRepository.findAll(pageable);
    }

    @Override
    public Report findById(Long id) {
        return reportRepository.findById(id).orElse(null);
    }

    @Override
    public Report save(Report report) {
        return reportRepository.save(report);
    }

    @Override
    public void deleteById(Long id) {
        reportRepository.deleteById(id);
    }

    @Override
    public Report createReport(String title, ReportType type, String description, String dataSource, User createdBy) {
        Report report = new Report();
        report.setTitle(title);
        report.setType(type);
        report.setDescription(description);
        report.setCreatedBy(createdBy);
        report.setStatus(ReportStatus.ACTIVE);

        log.info("Creating report: title={}, type={}, docsEnabled={}, sheetsEnabled={}", 
                title, type, googleDocsService.isEnabled(), googleSheetsService.isEnabled());

        // Create Google file if API is enabled
        if (type == ReportType.DOC && googleDocsService.isEnabled()) {
            try {
                GoogleDocsService.DocumentResult result = googleDocsService.createDocument(title, "");
                report.setGoogleFileId(result.getId());
                report.setGoogleFileUrl(result.getUrl());
                log.info("Created Google Doc: {}", result.getUrl());
            } catch (Exception e) {
                log.warn("Failed to create Google Doc: {}. Report saved without file.", e.getMessage());
            }
        } else if (type == ReportType.SHEET && googleSheetsService.isEnabled()) {
            try {
                GoogleSheetsService.SpreadsheetResult result = googleSheetsService.createSpreadsheet(title, "");
                report.setGoogleFileId(result.getId());
                report.setGoogleFileUrl(result.getUrl());
                log.info("Created Google Sheet: {}", result.getUrl());
            } catch (Exception e) {
                log.warn("Failed to create Google Sheet: {}. Report saved without file.", e.getMessage());
            }
        }

        return reportRepository.save(report);
    }

    @Override
    public Page<Report> findByType(ReportType type, Pageable pageable) {
        return reportRepository.findByTypeOrderByCreatedAtDesc(type, pageable);
    }

    @Override
    public List<Report> findByCreatedBy(User user) {
        return reportRepository.findByCreatedBy(user);
    }

    @Override
    public List<Report> findByStatus(ReportStatus status) {
        return reportRepository.findByStatus(status);
    }

    @Override
    public Page<Report> findByStatus(ReportStatus status, Pageable pageable) {
        return reportRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
    }

    @Override
    public void updateStatus(Long id, ReportStatus status) {
        Report report = reportRepository.findById(id).orElse(null);
        if (report != null) {
            report.setStatus(status);
            reportRepository.save(report);
        }
    }

    @Override
    public long countByStatus(ReportStatus status) {
        return reportRepository.countByStatus(status);
    }

    @Override
    public long countByType(ReportType type) {
        return reportRepository.countByType(type);
    }
}
