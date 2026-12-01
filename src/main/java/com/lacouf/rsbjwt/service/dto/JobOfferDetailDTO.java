package com.lacouf.rsbjwt.service.dto;

import com.lacouf.rsbjwt.model.Status;

import lombok.*;
import lombok.experimental.SuperBuilder;

import com.lacouf.rsbjwt.model.Programe;

import java.time.LocalDate;

@NoArgsConstructor
@AllArgsConstructor
@Data
@SuperBuilder(toBuilder = true)
public class JobOfferDetailDTO {

    private Long id;
    private String title;
    private String description;
    private String prerequisites;
    private AdresseDTO location;
    private String salary;
    private Status status;
    private LocalDate publicationDate;
    private LocalDate startingDate;
    private Integer durationInWeeks;
    private Programe programe;
    private String companyName;
    private boolean applied;
    private Status applicationStatus;
    private String refusalFeedback;
    private Integer numberOfPositions;
    private long hiredCount;
    private long pendingCandidateCount;

    public JobOfferDetailDTO(Long id, String title, String description, String prerequisites,
                             AdresseDTO location, String salary, Status status,
                             LocalDate publicationDate, LocalDate startingDate,
                             Integer durationInWeeks, Programe programe, String companyName) {
        this(id, title, description, prerequisites, location, salary, status,
                publicationDate, startingDate, durationInWeeks, programe, companyName,
                false, null, null, null, 0, 0);
    }

    public JobOfferDetailDTO withApplication(boolean applied, Status applicationStatus) {
        return this.toBuilder()
                .applied(applied)
                .applicationStatus(applicationStatus)
                .build();
    }
}
