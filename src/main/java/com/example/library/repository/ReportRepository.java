package com.example.library.repository;

import com.example.library.entity.Report;
import com.example.library.entity.Report.ReportStatus;
import com.example.library.entity.Report.ReportType;
import com.example.library.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for Report entity operations.
 */
@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {

    /**
     * Find all reports by status
     */
    List<Report> findByStatus(ReportStatus status);

    /**
     * Find all reports by type
     */
    List<Report> findByType(ReportType type);

    /**
     * Find all reports created by a specific user
     */
    List<Report> findByCreatedBy(User createdBy);

    /**
     * Find all reports by status with pagination
     */
    Page<Report> findByStatusOrderByCreatedAtDesc(ReportStatus status, Pageable pageable);

    /**
     * Find all reports by type with pagination
     */
    Page<Report> findByTypeOrderByCreatedAtDesc(ReportType type, Pageable pageable);

    /**
     * Find all active reports with pagination
     */
    Page<Report> findAllByStatusOrderByCreatedAtDesc(ReportStatus status, Pageable pageable);

    /**
     * Count reports by status
     */
    long countByStatus(ReportStatus status);

    /**
     * Count reports by type
     */
    long countByType(ReportType type);
}
