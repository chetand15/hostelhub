package com.hostelhub.dto;

import com.hostelhub.entity.ComplaintCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateComplaintRequest(
    @NotNull Long studentId,
    Long roomId,
    @NotNull ComplaintCategory category,
    @NotBlank String description
) {}