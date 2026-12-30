package com.hostelhub.dto;

import java.time.LocalDate;

public record AllocationResponse(
    Long id,
    Long studentId,
    String studentRollNo,
    Long roomId,
    String roomNumber,
    LocalDate allocatedOn,
    boolean active
) {}