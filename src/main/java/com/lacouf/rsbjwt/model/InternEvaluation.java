package com.lacouf.rsbjwt.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class InternEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "job_application_id", nullable = false, unique = true)
    private JobApplication jobApplication;

    // Likert ratings keyed by criterion (TA / PA / PD / TD / NA)
    @ElementCollection
    @BatchSize(size = 50)
    @CollectionTable(name = "intern_evaluation_rating", joinColumns = @JoinColumn(name = "intern_evaluation_id"))
    @MapKeyColumn(name = "criterion")
    @Column(name = "rating", length = 3)
    private Map<String, String> ratings = new HashMap<>();

    @Column(length = 30) private String globalAppraisal;
    @Column(length = 1000) private String appraisalDetails;
    private Boolean discussedWithIntern;
    private Integer supervisionHoursPerWeek;
    @Column(length = 10) private String welcomeAgain;
    @Column(length = 2000) private String comments;

    private String evaluatorName;
    private String evaluatorRole;
    private String signature;
    private String signatureDate;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant submittedAt;
}
