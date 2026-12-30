package com.hostelhub.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CreateRoomRequest(
    @NotBlank String roomNumber,
    @Min(1) int capacity
) {}