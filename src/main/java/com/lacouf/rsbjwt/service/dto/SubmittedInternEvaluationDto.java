package com.lacouf.rsbjwt.service.dto;

import java.time.Instant;
import java.util.Map;

public record SubmittedInternEvaluationDto(
        Long id,
        String studentFirstName,
        String studentLastName,
        String companyName,
        String jobTitle,
        Map<String, String> ratings,
        String globalAppraisal,
        String appraisalDetails,
        Boolean discussedWithIntern,
        Integer supervisionHoursPerWeek,
        String welcomeAgain,
        String comments,
        String evaluatorName,
        String evaluatorRole,
        String signature,
        String signatureDate,
        Instant submittedAt
) {}
