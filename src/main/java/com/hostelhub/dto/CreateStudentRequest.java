package com.hostelhub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CreateStudentRequest(
    @NotBlank String rollNo,
    @NotBlank String name,
    @NotBlank @Email String email
) {}