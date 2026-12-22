package com.travelplan.reportservice.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.travelplan.reportservice.dto.ReportDTO.ReportInput;
import com.travelplan.reportservice.dto.ReportDTO.ReportOutput;
import com.travelplan.reportservice.dto.TravelDTO;
import com.travelplan.reportservice.dto.UserDTO;
import com.travelplan.reportservice.models.Report;
import com.travelplan.reportservice.models.enums.ReportStatus;
import com.travelplan.reportservice.models.enums.ReportTargetType;
import com.travelplan.reportservice.repository.ReportRepository;
import com.travelplan.reportservice.restApi.TravelClient;
import com.travelplan.reportservice.restApi.UserClient;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private UserClient userClient;

    @Mock
    private TravelClient travelClient;

    @InjectMocks
    private ReportService reportService;

    @Test
    void createReport_onManager_shouldSavePendingReport() {
        when(userClient.getById("reporter")).thenReturn(new UserDTO("reporter", "reporter_name"));
        when(userClient.getById("manager")).thenReturn(new UserDTO("manager", "manager_name"));
        when(reportRepository.save(any(Report.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReportOutput output = reportService.createReport(
                new ReportInput(ReportTargetType.MANAGER, "manager", "  bad behaviour  "), "reporter");

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        Report saved = captor.getValue();
        assertThat(saved.getReporterId()).isEqualTo("reporter");
        assertThat(saved.getReporterUsername()).isEqualTo("reporter_name");
        assertThat(saved.getTargetType()).isEqualTo(ReportTargetType.MANAGER);
        assertThat(saved.getTargetId()).isEqualTo("manager");
        assertThat(saved.getReason()).isEqualTo("bad behaviour");
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.PENDING);
        assertThat(output.status()).isEqualTo(ReportStatus.PENDING);
    }

    @Test
    void createReport_onTravel_shouldValidateTravel() {
        when(travelClient.getById(any(), any())).thenReturn(new TravelDTO("travel-1", "manager"));
        when(userClient.getById("reporter")).thenReturn(new UserDTO("reporter", "reporter_name"));
        when(reportRepository.save(any(Report.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReportOutput output = reportService.createReport(
                new ReportInput(ReportTargetType.TRAVEL, "travel-1", "wrong description"), "reporter");

        assertThat(output.target_type()).isEqualTo(ReportTargetType.TRAVEL);
        assertThat(output.target_id()).isEqualTo("travel-1");
        verify(userClient, never()).getById("travel-1");
    }

    @Test
    void createReport_onSelf_shouldThrowBadRequest() {
        assertThatThrownBy(() -> reportService.createReport(
                new ReportInput(ReportTargetType.TRAVELER, "reporter", "self"), "reporter"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void countForTarget_shouldReturnRepositoryCount() {
        when(reportRepository.countByTargetTypeAndTargetId(ReportTargetType.MANAGER, "m1")).thenReturn(3L);

        assertThat(reportService.countForTarget(ReportTargetType.MANAGER, "m1")).isEqualTo(3L);
    }

    @Test
    void deleteUserReports_shouldDeleteTheReportsOfTheUser() {
        reportService.deleteUserReports("reporter");

        verify(reportRepository).deleteByReporterId("reporter");
    }
}
