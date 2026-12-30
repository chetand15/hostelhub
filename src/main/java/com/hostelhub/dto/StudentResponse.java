package com.hostelhub.dto;

public record StudentResponse(
    Long id,
    String rollNo,
    String name,
    String email
) {}