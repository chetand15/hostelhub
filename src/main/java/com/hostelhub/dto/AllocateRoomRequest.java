package com.hostelhub.dto;

import jakarta.validation.constraints.NotNull;

public record AllocateRoomRequest(
    @NotNull Long studentId,
    @NotNull Long roomId
) {}