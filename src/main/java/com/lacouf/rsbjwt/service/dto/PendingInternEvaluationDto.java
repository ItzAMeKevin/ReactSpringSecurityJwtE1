package com.lacouf.rsbjwt.service.dto;

public record PendingInternEvaluationDto(
        Long id,
        String studentFirstName,
        String studentLastName,
        String jobTitle,
        String startDate,
        String endDate
) {}
