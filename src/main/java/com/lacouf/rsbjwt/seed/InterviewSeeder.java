package com.lacouf.rsbjwt.seed;

import com.lacouf.rsbjwt.model.Interview;
import com.lacouf.rsbjwt.model.InterviewSlot;
import com.lacouf.rsbjwt.model.InterviewType;
import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.StudentCv;
import com.lacouf.rsbjwt.repository.InterviewRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static com.lacouf.rsbjwt.seed.CvSeeder.MIKA_CV;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.HOTEL_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.UserSeeder.HOTEL_EMAIL;
import static com.lacouf.rsbjwt.seed.UserSeeder.MIKA_EMAIL;

@Component
@RequiredArgsConstructor
class InterviewSeeder {

    private static final String EXPIRED_INTERVIEW_NOTES = "Merci de confirmer l'un des créneaux proposés.";

    private final CvSeeder cvSeeder;
    private final JobOfferSeeder jobOfferSeeder;
    private final JobApplicationRepository jobApplicationRepository;
    private final InterviewRepository interviewRepository;

    @Transactional
    void seed() {
        JobOffer offer = jobOfferSeeder.findOffer(HOTEL_EMAIL, HOTEL_OFFER_TITLE)
                .orElseThrow(() -> new IllegalStateException("Seed: offre introuvable " + HOTEL_OFFER_TITLE));
        StudentCv cv = cvSeeder.findCv(MIKA_EMAIL, MIKA_CV)
                .orElseThrow(() -> new IllegalStateException("Seed: CV introuvable " + MIKA_CV));
        JobApplication application = jobApplicationRepository.findByOfferIdAndCvIdWithStudent(offer.getId(), cv.getId())
                .orElseThrow(() -> new IllegalStateException("Seed: candidature introuvable pour Mika"));
        if (interviewRepository.existsByJobApplicationId(application.getId())) return;

        interviewRepository.save(buildExpiredInterview(application));
    }

    private Interview buildExpiredInterview(JobApplication application) {
        Interview interview = new Interview();
        interview.setJobApplication(application);
        interview.setType(InterviewType.ONLINE);
        interview.setVideoLink("https://meet.example.com/hotel-lumiere-entrevue");
        interview.setNotes(EXPIRED_INTERVIEW_NOTES);
        interview.setSlots(List.of(
                buildPastSlot(interview, LocalDate.now().minusDays(3), LocalTime.of(10, 0)),
                buildPastSlot(interview, LocalDate.now().minusDays(2), LocalTime.of(14, 0))));
        return interview;
    }

    private InterviewSlot buildPastSlot(Interview interview, LocalDate date, LocalTime start) {
        InterviewSlot slot = new InterviewSlot();
        slot.setInterview(interview);
        slot.setDate(date);
        slot.setStartTime(start);
        slot.setEndTime(start.plusHours(1));
        return slot;
    }
}
