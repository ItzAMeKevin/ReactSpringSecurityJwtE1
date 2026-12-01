package com.lacouf.rsbjwt.model;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class JobOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 2000)
    private String prerequisites;

    private String salary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDate publicationDate;

    @Column(nullable = false)
    private LocalDate startingDate;

    @Column(nullable = false)
    private int durationInWeeks;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employer_id", nullable = false)
    private Employer employer;

    @Embedded
    private Adresse adresse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Programe programe;

    @Column(length = 2000)
    private String refusalFeedback;

    @OneToMany(mappedBy = "jobOffer", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<JobApplication> jobApplications = new ArrayList<>();

    @Column(nullable = false)
    private int numberOfPositions;

    @ManyToMany(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(name = "job_offer_student_cv", joinColumns = @JoinColumn(name = "job_offer_id"),
            inverseJoinColumns = @JoinColumn(name = "student_cv_id"))
    private List<StudentCv> appliedCvs = new ArrayList<>();
    
    @Builder
    public JobOffer(String title, String description, String prerequisites,
                    Adresse adresse, String salary,
                    LocalDate startingDate, int durationInWeeks, Programe programe, Employer employer,
                    int numberOfPositions) {
        this.title = title;
        this.description = description;
        this.prerequisites = prerequisites;
        this.adresse = adresse;
        this.salary = salary;
        this.startingDate = startingDate;
        this.durationInWeeks = durationInWeeks;
        this.programe = programe;
        this.employer = employer;
        this.numberOfPositions = numberOfPositions > 0 ? numberOfPositions : 1;
    }

    @PrePersist
    void onCreate() {
        if (publicationDate == null) {
            publicationDate = LocalDate.now();
        }
        if (status == null) {
            status = Status.PENDING;
        }
    }

    public LocalDate getEndDate() {
        return startingDate == null ? null : startingDate.plusWeeks(durationInWeeks);
    }
}
