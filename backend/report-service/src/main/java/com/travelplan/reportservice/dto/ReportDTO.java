package com.travelplan.reportservice.dto;

import java.time.Instant;

import com.travelplan.reportservice.models.enums.ReportStatus;
import com.travelplan.reportservice.models.enums.ReportTargetType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReportDTO {

    public record ReportInput(
            @NotNull(message = "Target type is required")
            ReportTargetType target_type,

            @NotBlank(message = "Target id is required")
            String target_id,

            @NotBlank(message = "Reason is required")
            @Size(max = 1000, message = "Reason must not exceed 1000 characters")
            String reason) {
        public ReportInput {
            target_id = target_id == null ? "" : target_id.trim();
            reason = reason == null ? "" : reason.trim();
        }
    }

    public record ReportStatusInput(
            @NotNull(message = "Status is required")
            ReportStatus status,

            @Size(max = 1000, message = "Admin note must not exceed 1000 characters")
            String admin_note) {
        public ReportStatusInput {
            admin_note = admin_note == null ? "" : admin_note.trim();
        }
    }

    public record ReportOutput(
            String id,
            String reporter_id,
            String reporter_username,
            ReportTargetType target_type,
            String target_id,
            String reason,
            ReportStatus status,
            String admin_note,
            Instant created_at,
            Instant updated_at) {
    }
}
