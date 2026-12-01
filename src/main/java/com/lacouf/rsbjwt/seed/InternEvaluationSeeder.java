package com.lacouf.rsbjwt.seed;

import com.lacouf.rsbjwt.model.InternEvaluation;
import com.lacouf.rsbjwt.model.JobApplication;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.StudentCv;
import com.lacouf.rsbjwt.repository.InternEvaluationRepository;
import com.lacouf.rsbjwt.repository.JobApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static com.lacouf.rsbjwt.seed.CvSeeder.LUCAS_CV;
import static com.lacouf.rsbjwt.seed.JobOfferSeeder.NEXUS_COMPLETED_OFFER_TITLE;
import static com.lacouf.rsbjwt.seed.UserSeeder.LUCAS_EMAIL;
import static com.lacouf.rsbjwt.seed.UserSeeder.NEXUS_EMAIL;

@Component
@RequiredArgsConstructor
class InternEvaluationSeeder {

    private static final List<String> CRITERIA = List.of(
            "productivity.planning", "productivity.directives", "productivity.pace", "productivity.priorities",
            "productivity.deadlines", "quality.mandates", "quality.details", "quality.checking",
            "quality.improvement", "quality.analysis", "relations.contacts", "relations.team", "relations.culture",
            "relations.collaboration", "relations.criticism", "relations.respect", "relations.listening",
            "skills.interest", "skills.ideas", "skills.initiative", "skills.safety", "skills.responsibility",
            "skills.punctuality");

    private final CvSeeder cvSeeder;
    private final JobOfferSeeder jobOfferSeeder;
    private final JobApplicationRepository jobApplicationRepository;
    private final InternEvaluationRepository evaluationRepository;

    @Transactional
    void seed() {
        JobOffer offer = jobOfferSeeder.findOffer(NEXUS_EMAIL, NEXUS_COMPLETED_OFFER_TITLE)
                .orElseThrow(() -> new IllegalStateException("Seed: offre introuvable " + NEXUS_COMPLETED_OFFER_TITLE));
        StudentCv cv = cvSeeder.findCv(LUCAS_EMAIL, LUCAS_CV)
                .orElseThrow(() -> new IllegalStateException("Seed: CV introuvable " + LUCAS_CV));
        JobApplication application = jobApplicationRepository.findByOfferIdAndCvIdWithStudent(offer.getId(), cv.getId())
                .orElseThrow(() -> new IllegalStateException("Seed: candidature introuvable pour Lucas"));
        if (evaluationRepository.existsByJobApplicationId(application.getId())) return;

        evaluationRepository.save(buildEvaluation(application));
    }

    private InternEvaluation buildEvaluation(JobApplication application) {
        InternEvaluation evaluation = new InternEvaluation();
        evaluation.setJobApplication(application);
        evaluation.setRatings(CRITERIA.stream().collect(Collectors.toMap(criterion -> criterion, criterion -> "TA")));
        evaluation.getRatings().put("productivity.pace", "PA");
        evaluation.getRatings().put("skills.initiative", "PA");
        evaluation.setGlobalAppraisal("meets");
        evaluation.setAppraisalDetails("Lucas a bien progressé et s'est rapidement intégré à l'équipe de support.");
        evaluation.setDiscussedWithIntern(true);
        evaluation.setSupervisionHoursPerWeek(5);
        evaluation.setWelcomeAgain("oui");
        evaluation.setComments("Stagiaire fiable et autonome. Nous l'accueillerions volontiers à nouveau.");
        evaluation.setEvaluatorName("Karine Roy");
        evaluation.setEvaluatorRole("Superviseure du stage");
        evaluation.setSignature("Karine Roy");
        evaluation.setSignatureDate(LocalDate.now().minusWeeks(1).toString());
        return evaluation;
    }
}
