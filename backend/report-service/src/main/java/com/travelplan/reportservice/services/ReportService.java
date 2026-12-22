package com.travelplan.reportservice.services;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import com.travelplan.reportservice.dto.ReportDTO.ReportInput;
import com.travelplan.reportservice.dto.ReportDTO.ReportOutput;
import com.travelplan.reportservice.dto.ReportDTO.ReportStatusInput;
import com.travelplan.reportservice.dto.TravelDTO;
import com.travelplan.reportservice.dto.UserDTO;
import com.travelplan.reportservice.models.Report;
import com.travelplan.reportservice.models.enums.ReportStatus;
import com.travelplan.reportservice.models.enums.ReportTargetType;
import com.travelplan.reportservice.repository.ReportRepository;
import com.travelplan.reportservice.restApi.TravelClient;
import com.travelplan.reportservice.restApi.UserClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final UserClient userClient;
    private final TravelClient travelClient;

    public ReportOutput createReport(final ReportInput input, final String reporterId) {
        if (input.target_type() == ReportTargetType.TRAVELER
                || input.target_type() == ReportTargetType.MANAGER) {
            if (input.target_id().equals(reporterId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot report yourself.");
            }
            userClient.getById(input.target_id());
        } else if (input.target_type() == ReportTargetType.TRAVEL) {
            TravelDTO travel = travelClient.getById(input.target_id(), UUID.randomUUID().toString());
            if (travel == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Travel not found.");
            }
        }

        UserDTO reporter = userClient.getById(reporterId);

        Report report = Report.builder()
                .reporterId(reporterId)
                .reporterUsername(reporter.username())
                .targetType(input.target_type())
                .targetId(input.target_id())
                .reason(input.reason())
                .status(ReportStatus.PENDING)
                .build();

        return toOutput(reportRepository.save(report));
    }

    public Page<ReportOutput> getMyReports(final String reporterId, final Pageable pageable) {
        return reportRepository.findByReporterId(reporterId, pageable)
                .map(ReportService::toOutput);
    }

    public Page<ReportOutput> getAdminReports(final ReportStatus status, final ReportTargetType targetType,
            final Pageable pageable) {
        return reportRepository.findFiltered(status, targetType, pageable)
                .map(ReportService::toOutput);
    }

    public ReportOutput getReport(final String id) {
        return toOutput(findReport(id));
    }

    public ReportOutput updateStatus(final String id, final ReportStatusInput input) {
        Report report = findReport(id);
        report.setStatus(input.status());
        report.setAdminNote(input.admin_note());
        return toOutput(reportRepository.save(report));
    }

    public long countForTarget(final ReportTargetType targetType, final String targetId) {
        return reportRepository.countByTargetTypeAndTargetId(targetType, targetId);
    }

    // called when the account of the user is deleted
    @Transactional
    public void deleteUserReports(final String userId) {
        reportRepository.deleteByReporterId(userId);
    }

    private Report findReport(final String id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found."));
    }

    private static ReportOutput toOutput(Report report) {
        return new ReportOutput(
                report.getId(),
                report.getReporterId(),
                report.getReporterUsername(),
                report.getTargetType(),
                report.getTargetId(),
                report.getReason(),
                report.getStatus(),
                report.getAdminNote(),
                report.getCreatedAt(),
                report.getUpdatedAt());
    }
}
