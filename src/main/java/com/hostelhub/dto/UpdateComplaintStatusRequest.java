package com.hostelhub.dto;

import com.hostelhub.entity.ComplaintStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateComplaintStatusRequest(
    @NotNull ComplaintStatus status,
    String resolutionNotes
) {}