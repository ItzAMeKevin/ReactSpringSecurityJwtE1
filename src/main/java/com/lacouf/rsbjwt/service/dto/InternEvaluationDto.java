package com.lacouf.rsbjwt.service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.Map;

public record InternEvaluationDto(
        @NotEmpty Map<String, String> ratings,
        String globalAppraisal,
        String appraisalDetails,
        Boolean discussedWithIntern,
        @Min(0) Integer supervisionHoursPerWeek,
        String welcomeAgain,
        String comments,
        @NotBlank String evaluatorName,
        String evaluatorRole,
        @NotBlank String signature,
        String signatureDate
) {}
