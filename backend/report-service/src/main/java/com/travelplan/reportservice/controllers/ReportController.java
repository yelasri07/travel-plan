package com.travelplan.reportservice.controllers;

import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.travelplan.reportservice.dto.ReportDTO.ReportInput;
import com.travelplan.reportservice.dto.ReportDTO.ReportOutput;
import com.travelplan.reportservice.dto.ReportDTO.ReportStatusInput;
import com.travelplan.reportservice.models.enums.ReportStatus;
import com.travelplan.reportservice.models.enums.ReportTargetType;
import com.travelplan.reportservice.services.ReportService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @PreAuthorize("hasAuthority('REPORT_CREATE')")
    public ReportOutput createReport(@Valid @RequestBody ReportInput input,
            @AuthenticationPrincipal String userId) {
        return reportService.createReport(input, userId);
    }

    @GetMapping("/me")
    public Page<ReportOutput> getMyReports(
            @AuthenticationPrincipal String userId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return reportService.getMyReports(userId, pageable);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('REPORT_READ')")
    public Page<ReportOutput> getAdminReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportTargetType targetType,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return reportService.getAdminReports(status, targetType, pageable);
    }

    @GetMapping("/admin/{id}")
    @PreAuthorize("hasAuthority('REPORT_READ')")
    public ReportOutput getReport(@PathVariable String id) {
        return reportService.getReport(id);
    }

    @PatchMapping("/admin/{id}/status")
    @PreAuthorize("hasAuthority('REPORT_UPDATE')")
    public ReportOutput updateStatus(@PathVariable String id, @Valid @RequestBody ReportStatusInput input) {
        return reportService.updateStatus(id, input);
    }

    @GetMapping("/targets/{targetType}/{targetId}/count")
    public Map<String, Long> countForTarget(@PathVariable ReportTargetType targetType,
            @PathVariable String targetId) {
        return Map.of("count", reportService.countForTarget(targetType, targetId));
    }
}
