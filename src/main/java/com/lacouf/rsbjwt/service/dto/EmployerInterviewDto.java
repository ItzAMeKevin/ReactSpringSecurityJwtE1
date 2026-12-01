package com.lacouf.rsbjwt.service.dto;

import com.lacouf.rsbjwt.model.InterviewStatus;
import com.lacouf.rsbjwt.model.InterviewType;
import com.lacouf.rsbjwt.model.Status;

import java.time.Instant;
import java.util.List;

public record EmployerInterviewDto(Long id,
                                   Long candidatureId,
                                   Long offerId,
                                   String offerTitle,
                                   String studentFirstName,
                                   String studentLastName,
                                   String studentEmail,
                                   InterviewType type,
                                   String videoLink,
                                   AdresseDTO address,
                                   String notes,
                                   Instant scheduledAt,
                                   List<InterviewSlotDto> slots,
                                   InterviewStatus status,
                                   String studentMessage,
                                   Long cvId,
                                   Status applicationStatus
) {}
