package com.lacouf.rsbjwt.seed;

import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.Status;
import com.lacouf.rsbjwt.model.StudentCv;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static com.lacouf.rsbjwt.seed.CvSeeder.*;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.CMRC_LAB_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.HOTEL_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.NEXUS_COMPLETED_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.NEXUS_QA_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.CMRC_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.UserSeeder.*;

@Component
@RequiredArgsConstructor
class JobApplicationSeeder {

    private final CvSeeder cvSeeder;
    private final JobOfferSeeder jobOfferSeeder;
    private final JobApplicationRepository jobApplicationRepository;

    @Transactional
    void seed() {
        JobOffer cmrcOffer = findCmrcOffer(CMRC_OFFER_TITLE);
        JobOffer cmrcLabOffer = findCmrcOffer(CMRC_LAB_OFFER_TITLE);
        JobOffer hotelOffer = jobOfferSeeder.findOffer(HOTEL_EMAIL, HOTEL_OFFER_TITLE)
                .orElseThrow(() -> new IllegalStateException("Seed: offre introuvable " + HOTEL_OFFER_TITLE));
        JobOffer nexusCompletedOffer = jobOfferSeeder.findOffer(NEXUS_EMAIL, NEXUS_COMPLETED_OFFER_TITLE)
                .orElseThrow(() -> new IllegalStateException("Seed: offre introuvable " + NEXUS_COMPLETED_OFFER_TITLE));
        JobOffer nexusQaOffer = jobOfferSeeder.findOffer(NEXUS_EMAIL, NEXUS_QA_OFFER_TITLE)
                .orElseThrow(() -> new IllegalStateException("Seed: offre introuvable " + NEXUS_QA_OFFER_TITLE));

        seedApplication(cmrcOffer, ALICE_EMAIL, ALICE_CV, Status.AWAITING_CONTRACT);
        seedApplication(cmrcOffer, BRUNO_EMAIL, BRUNO_CV, Status.WORKING);
        seedApplication(cmrcOffer, CLARA_EMAIL, CLARA_CV, null);
        seedApplication(cmrcLabOffer, JAIME_EMAIL, JAIME_CV, Status.WORKING);
        seedApplication(nexusCompletedOffer, LUCAS_EMAIL, LUCAS_CV, Status.COMPLETED);
        seedApplication(nexusQaOffer, EMILIE_EMAIL, EMILIE_CV, Status.WORKING);
        seedApplication(nexusQaOffer, THEO_EMAIL, THEO_CV, Status.WORKING);
        seedApplication(hotelOffer, MIKA_EMAIL, MIKA_CV, Status.INTERVIEW_SCHEDULED);
    }

    private JobOffer findCmrcOffer(String title) {
        return jobOfferSeeder.findOffer(CMRC_EMAIL, title)
                .orElseThrow(() -> new IllegalStateException("Seed: offre introuvable " + title));
    }

    private void seedApplication(JobOffer offer, String studentEmail, String cvFileName, Status seededStatus) {
        StudentCv cv = cvSeeder.findCv(studentEmail, cvFileName)
                .orElseThrow(() -> new IllegalStateException("Seed: CV introuvable " + cvFileName));
        var existingApplication = jobApplicationRepository.findByOfferIdAndCvIdWithStudent(offer.getId(), cv.getId());
        if (existingApplication.isPresent()) {
            if (seededStatus != null) {
                existingApplication.get().setStatus(seededStatus);
            }
            return;
        }

        offer.getAppliedCvs().add(cv);
        JobApplication application = new JobApplication();
        application.setJobOffer(offer);
        application.setStudentCv(cv);
        application.setStudent(cv.getStudent());
        if (seededStatus != null) {
            application.setStatus(seededStatus);
        }
        jobApplicationRepository.save(application);
    }
}
