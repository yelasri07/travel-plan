package com.travelplan.reportservice.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.travelplan.reportservice.models.Report;
import com.travelplan.reportservice.models.enums.ReportStatus;
import com.travelplan.reportservice.models.enums.ReportTargetType;

public interface ReportRepository extends JpaRepository<Report, String> {

    void deleteByReporterId(String reporterId);

    Page<Report> findByReporterId(String reporterId, Pageable pageable);

    long countByTargetTypeAndTargetId(ReportTargetType targetType, String targetId);

    @Query("""
            SELECT r FROM Report r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:targetType IS NULL OR r.targetType = :targetType)
            """)
    Page<Report> findFiltered(
            @Param("status") ReportStatus status,
            @Param("targetType") ReportTargetType targetType,
            Pageable pageable);
}
