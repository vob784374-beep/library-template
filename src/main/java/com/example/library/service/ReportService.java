package com.example.library.service;

import com.example.library.entity.Report;
import com.example.library.entity.Report.ReportStatus;
import com.example.library.entity.Report.ReportType;
import com.example.library.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ReportService {

    Page<Report> findAll(Pageable pageable);

    Report findById(Long id);

    Report save(Report report);

    void deleteById(Long id);

    Report createReport(String title, ReportType type, String description, String dataSource, User createdBy);

    Page<Report> findByType(ReportType type, Pageable pageable);

    List<Report> findByCreatedBy(User user);

    List<Report> findByStatus(ReportStatus status);

    Page<Report> findByStatus(ReportStatus status, Pageable pageable);

    void updateStatus(Long id, ReportStatus status);

    long countByStatus(ReportStatus status);

    long countByType(ReportType type);
}
