package com.hostelhub.dto;

import com.hostelhub.entity.RoomStatus;

public record RoomResponse(
    Long id,
    String roomNumber,
    int capacity,
    int occupiedBeds,
    RoomStatus status
) {}