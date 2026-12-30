package com.hostelhub.dto;

import com.hostelhub.entity.ComplaintCategory;
import com.hostelhub.entity.ComplaintStatus;
import java.time.Instant;

public record ComplaintResponse(
    Long id,
    Long studentId,
    String studentRollNo,
    Long roomId,
    String roomNumber,
    ComplaintCategory category,
    ComplaintStatus status,
    String description,
    String resolutionNotes,
    Instant createdAt,
    Instant updatedAt
) {}